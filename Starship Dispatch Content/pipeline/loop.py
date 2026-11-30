"""The consistency loop for one job: crew lines, hazard text or event text.

Each round:
  1. Write:  the writer drafts several candidates per item ("generate several, keep the best").
  2. Code:   checks.py rejects anything a rule can decide; items left with no valid candidate
             go straight back to the writer with the errors (up to MAX_WRITER_ATTEMPTS).
  3. Judge:  in parallel, the Blind Reader guesses what each line is without its label, and the
             Critic checks each line against the GDD, citing sections.
  4. Keep:   per item, the best candidate that passed all three (highest Critic quality).
  5. Revise: items with no winner go back next round with every rejection reason attached.
After MAX_ROUNDS, an item still without a line gets a plain default, flagged in the report.
"""
import random
import re
import threading
from concurrent.futures import ThreadPoolExecutor
from dataclasses import dataclass, field

from .agents import Agent, AgentCallFailed, Runner
from .checks import check_answers, check_reviews, check_text, shared_phrase
from .contracts import CRITIC_CHECKS, PLACEHOLDERS, Item, blind_schema, critic_schema, writer_schema
from .defaults import default_text
from .gdd import GDD, Facts

MAX_ROUNDS = 3              # write-and-review rounds per item
MAX_WRITER_ATTEMPTS = 3     # writer tries per round while code checks reject every candidate of an item
MAX_REVIEW_ATTEMPTS = 2     # tries for the Critic and the Blind Reader when a reply is malformed


@dataclass
class Candidate:
    id: str
    item_id: str
    round: int
    text: str
    tone: str | None
    code_errors: list[str]
    blind_answer: str | None = None
    review: dict | None = None


@dataclass
class Outcome:
    """The line that goes into the game file for one item."""
    item_id: str
    text: str
    tone: str | None
    provenance: str            # ai-generated | default-template
    lore_verified: bool
    sources: list[str]
    round: int
    note: str = ""


@dataclass
class JobStats:
    items: int = 0
    candidates: int = 0
    code_rejected: int = 0
    blind_misread: int = 0
    critic_failed: int = 0
    critic_failed_by_check: dict = field(default_factory=dict)
    approved_by_round: dict = field(default_factory=dict)
    defaults: int = 0
    writer_retries: int = 0
    review_retries: int = 0


@dataclass
class Shared:
    """What every job needs. Lists are appended to from several threads, so use `add`."""
    runner: Runner
    agents: dict[str, Agent]
    gdd: GDD
    facts: Facts
    contexts: dict[str, str]
    log: callable
    candidates_per_item: int = 3
    seed: int = 7
    caught: list = field(default_factory=list)
    decisions: list = field(default_factory=list)
    open_questions: list = field(default_factory=list)
    lock: threading.Lock = field(default_factory=threading.Lock)

    def add(self, name: str, entry) -> None:
        with self.lock:
            getattr(self, name).append(entry)


def _key(text: str) -> str:
    return re.sub(r"[^a-z0-9{} ]", "", text.lower()).strip()


class JobLoop:
    def __init__(self, job: str, items: list[Item], shared: Shared, voice_sheets: list[dict] | None = None):
        self.job = job
        self.items = items
        self.by_id = {i.id: i for i in items}
        self.s = shared
        self.voice_sheets = voice_sheets
        self.writer = shared.agents["line-writer" if job == "crew" else "report-writer"]
        self.stats = JobStats(items=len(items))
        self.history: dict[str, list[dict]] = {}

    def _too_close(self, item: Item, text: str, selected: dict[str, Outcome]) -> str | None:
        """Crew lines only: a reason if the line shares 4 words in a row with another speaker's line."""
        if self.job != "crew":
            return None
        speaker = item.spec["speakerId"]
        for other in selected.values():
            other_item = self.by_id[other.item_id]
            if other_item.spec["speakerId"] != speaker:
                phrase = shared_phrase(text, other.text)
                if phrase:
                    return (f"Shares '{phrase}' with {other_item.spec['speaker']}'s line \"{other.text}\". "
                            f"Give {item.spec['speaker']} their own words and sentence shape.")
        return None

    def log(self, message: str) -> None:
        self.s.log(f"[{self.job}] {message}")

    # --- The loop ----------------------------------------------------------------------------

    def run(self) -> dict[str, Outcome]:
        selected: dict[str, Outcome] = {}
        pending = list(self.items)
        for rnd in range(1, MAX_ROUNDS + 1):
            if not pending:
                break
            self.log(f"round {rnd}: writing {self.s.candidates_per_item} candidates for {len(pending)} items")
            cands = self._write(pending, selected, rnd)
            valid = [c for cs in cands.values() for c in cs if not c.code_errors]
            if valid:
                with ThreadPoolExecutor(max_workers=2) as pool:
                    blind = pool.submit(self._blind, valid, rnd)
                    critic = pool.submit(self._critic, pending, cands, selected, rnd)
                    blind.result()
                    critic.result()
            still = []
            for item in pending:
                outcome = self._select(item, cands.get(item.id, []), selected, rnd)
                if outcome:
                    selected[item.id] = outcome
                else:
                    still.append(item)
            approved = len(pending) - len(still)
            self.stats.approved_by_round[rnd] = approved
            self.s.add("decisions", f"[{self.job}] Round {rnd}: {len(pending)} items, "
                                    f"{sum(len(c) for c in cands.values())} candidates. "
                                    f"{approved} items approved, {len(still)} sent back.")
            self.log(f"round {rnd}: {approved} approved, {len(still)} sent back")
            pending = still
        for item in pending:
            selected[item.id] = self._default(item)
        return selected

    # --- 1-2. Write, with code checks and self-correction ------------------------------------

    def _write(self, pending: list[Item], selected: dict[str, Outcome], rnd: int) -> dict[str, list[Candidate]]:
        cands: dict[str, list[Candidate]] = {}
        taken = {_key(o.text): o.item_id for o in selected.values()}
        need = list(pending)
        code_notes: dict[str, list] = {}
        for attempt in range(1, MAX_WRITER_ATTEMPTS + 1):
            payload = self._writer_payload(need, code_notes, selected)
            try:
                reply = self.s.runner.call(self.writer, self.s.contexts[self.job], payload,
                                           writer_schema(self.job, self.s.facts))
            except AgentCallFailed as e:
                self.log(f"round {rnd}: writer attempt {attempt} failed: {e}")
                self.stats.writer_retries += 1
                continue
            self._questions(reply, self.writer.name)
            returned = {}
            for entry in reply["items"]:
                returned.setdefault(entry["itemId"], []).extend(entry["candidates"])
            this_round = {_key(c.text): c.item_id for cs in cands.values() for c in cs if not c.code_errors}
            for item in need:
                for c in returned.get(item.id, [])[: self.s.candidates_per_item]:
                    text, tone = (c.get("text") or "").strip(), c.get("tone")
                    errors = check_text(text, item, self.s.facts, tone)
                    other = taken.get(_key(text)) or this_round.get(_key(text))
                    if other:
                        errors.append(f"Same as another line ({other}); every line must be different.")
                    close = self._too_close(item, text, selected)
                    if close:
                        errors.append(close)
                    n = len(cands.get(item.id, [])) + 1
                    cand = Candidate(f"{item.id}#r{rnd}c{n}", item.id, rnd, text, tone, errors)
                    cands.setdefault(item.id, []).append(cand)
                    self.stats.candidates += 1
                    if errors:
                        self.stats.code_rejected += 1
                        self._caught("code", cand, errors[0], [])
                    else:
                        this_round[_key(text)] = item.id
            need = [i for i in need if not any(not c.code_errors for c in cands.get(i.id, []))]
            if not need:
                break
            code_notes = {i.id: [{"text": c.text, "rejectedBecause": c.code_errors}
                                 for c in cands.get(i.id, []) if c.code_errors] or ["No candidates were returned."]
                          for i in need}
            if attempt < MAX_WRITER_ATTEMPTS:
                self.stats.writer_retries += 1
                self.log(f"round {rnd}: code checks rejected every candidate for {len(need)} items; asking again")
        return cands

    def _writer_payload(self, items: list[Item], code_notes: dict, selected: dict[str, Outcome]) -> dict:
        entries = []
        for item in items:
            entry = {"itemId": item.id, **item.spec}
            if self.history.get(item.id):
                entry["previousAttempts"] = self.history[item.id][-6:]
            if item.id in code_notes:
                entry["rejectedByCodeChecks"] = code_notes[item.id]
            entries.append(entry)
        payload = {
            "job": self.job,
            "candidatesPerItem": self.s.candidates_per_item,
            "items": entries,
            "placeholders": {p: PLACEHOLDERS[p] for p in sorted({p for i in items for p in i.allowed_placeholders})},
            "neverUse": self.s.facts.banned_phrases,
        }
        if self.voice_sheets is not None:
            payload["voiceSheets"] = self.voice_sheets
        if self.job == "crew" and selected:
            payload["linesAlreadyApproved"] = [{"itemId": o.item_id, "text": o.text} for o in selected.values()]
        return payload

    # --- 3a. Blind Reader --------------------------------------------------------------------

    def _blind(self, valid: list[Candidate], rnd: int) -> None:
        order = list(valid)
        random.Random(f"{self.s.seed}-{self.job}-{rnd}").shuffle(order)
        by_qid, questions = {}, {}
        for n, cand in enumerate(order, 1):
            item = self.by_id[cand.item_id]
            qid = f"q{n:03d}"
            by_qid[qid] = cand
            questions[qid] = {"questionId": qid, "line": cand.text,
                              "question": item.blind["question"], "options": item.blind["options"]}
        agent = self.s.agents["blind-reader"]
        remaining = dict(questions)
        for attempt in range(1, MAX_REVIEW_ATTEMPTS + 1):
            try:
                reply = self.s.runner.call(agent, self.s.contexts["blind"],
                                           {"questions": list(remaining.values())}, blind_schema())
            except AgentCallFailed as e:
                self.log(f"round {rnd}: Blind Reader attempt {attempt} failed: {e}")
                continue
            answers, errors = check_answers(reply["answers"], remaining)
            for qid, answer in answers.items():
                by_qid[qid].blind_answer = answer
            remaining = {q: v for q, v in remaining.items() if q not in answers}
            if not remaining:
                break
            self.stats.review_retries += 1
            self.log(f"round {rnd}: Blind Reader reply had problems ({errors[0]}); asking again for {len(remaining)}")
        for cand in valid:
            truth = self.by_id[cand.item_id].blind["answer"]
            if cand.blind_answer is not None and cand.blind_answer != truth:
                self.stats.blind_misread += 1
                self._caught("blind", cand, f"Read as '{cand.blind_answer}', but it should read as '{truth}'.", [])

    # --- 3b. Critic --------------------------------------------------------------------------

    def _critic(self, pending: list[Item], cands: dict[str, list[Candidate]],
                selected: dict[str, Outcome], rnd: int) -> None:
        valid = {c.id: c for cs in cands.values() for c in cs if not c.code_errors}
        agent = self.s.agents["critic"]
        todo = set(valid)
        problems: list[str] = []
        for attempt in range(1, MAX_REVIEW_ATTEMPTS + 1):
            payload = self._critic_payload(pending, valid, todo, selected, problems)
            try:
                reply = self.s.runner.call(agent, self.s.contexts[self.job], payload, critic_schema())
            except AgentCallFailed as e:
                self.log(f"round {rnd}: Critic attempt {attempt} failed: {e}")
                continue
            self._questions(reply, agent.name)
            reviews, problems = check_reviews(reply["reviews"], todo, self.s.gdd)
            for cid, review in reviews.items():
                valid[cid].review = review
            todo -= set(reviews)
            if not todo:
                break
            self.stats.review_retries += 1
            self.log(f"round {rnd}: Critic reply had problems ({problems[0]}); asking again for {len(todo)}")
        for cand in valid.values():
            r = cand.review
            if r and r["verdict"] == "fail":
                self.stats.critic_failed += 1
                by = self.stats.critic_failed_by_check
                by[r["failedCheck"]] = by.get(r["failedCheck"], 0) + 1
                self._caught("critic", cand, r["reason"], r["gddRefs"], check=r["failedCheck"])

    def _critic_payload(self, pending, valid, todo, selected, problems) -> dict:
        items = []
        for item in pending:
            cs = [c for c in valid.values() if c.item_id == item.id and c.id in todo]
            if cs:
                items.append({"itemId": item.id, **item.spec,
                              "candidates": [{"candidateId": c.id, "text": c.text,
                                              **({"tone": c.tone} if c.tone else {})} for c in cs]})
        payload = {
            "job": self.job,
            "checks": [{"name": k, "meaning": v} for k, v in CRITIC_CHECKS.items()],
            "items": items,
            "approvedElsewhere": [{"itemId": o.item_id, "text": o.text} for o in selected.values()],
        }
        if self.voice_sheets is not None:
            payload["voiceSheets"] = self.voice_sheets
        if problems:
            payload["problemsWithYourLastReply"] = problems
        return payload

    # --- 4-5. Keep the best, or send back with reasons -----------------------------------------

    def _select(self, item: Item, cands: list[Candidate], selected: dict[str, Outcome], rnd: int) -> Outcome | None:
        taken = {_key(o.text) for o in selected.values()}
        truth = item.blind["answer"]
        ok = [c for c in cands if not c.code_errors and c.blind_answer == truth
              and c.review and c.review["verdict"] == "pass" and _key(c.text) not in taken]
        ok.sort(key=lambda c: (-c.review["quality"], cands.index(c)))
        too_close = {c.id: self._too_close(item, c.text, selected) for c in ok}
        distinct = [c for c in ok if not too_close[c.id]]
        if distinct:
            best = distinct[0]
            return Outcome(item.id, best.text, best.tone, "ai-generated", True, best.review["gddRefs"], rnd,
                           note=best.review["reason"])
        notes = self.history.setdefault(item.id, [])
        for c in cands:
            reasons = list(c.code_errors)
            if not c.code_errors:
                if c.blind_answer is None:
                    reasons.append("The Blind Reader gave no answer for it.")
                elif c.blind_answer != truth:
                    reasons.append(f"A player reading it without its label took it as '{c.blind_answer}', "
                                   f"not '{truth}'.")
                if c.review is None:
                    reasons.append("The Critic didn't review it.")
                elif c.review["verdict"] == "fail":
                    refs = ", ".join(c.review["gddRefs"])
                    reasons.append(f"Critic, {c.review['failedCheck']} ({refs}): {c.review['reason']}")
                if not reasons and too_close.get(c.id):
                    reasons.append(too_close[c.id])
                if not reasons:
                    reasons.append("Same as a line already approved.")
            notes.append({"round": rnd, "text": c.text, "rejectedBecause": reasons})
        return None

    def _default(self, item: Item) -> Outcome:
        self.stats.defaults += 1
        tone = None
        if self.job == "crew":
            sheet = next((v for v in self.voice_sheets or [] if v["speakerId"] == item.spec["speakerId"]), None)
            tone = "haunted" if item.kind == "memory" else (sheet or {}).get("defaultTone", self.s.facts.tones[0])
        text = default_text(item, self.s.facts)
        self.s.add("decisions", f"[{self.job}] {item.id}: no line passed after {MAX_ROUNDS} rounds; "
                                f"using the default '{text}' (flagged for a human).")
        return Outcome(item.id, text, tone, "default-template", False, [], MAX_ROUNDS,
                       note="No candidate passed every check; replace by hand.")

    # --- Helpers -----------------------------------------------------------------------------

    def _caught(self, stage: str, cand: Candidate, reason: str, refs: list[str], check: str = "") -> None:
        self.s.add("caught", {"job": self.job, "round": cand.round, "stage": stage, "itemId": cand.item_id,
                              "text": cand.text, "check": check, "refs": refs, "reason": reason})

    def _questions(self, reply: dict, agent: str) -> None:
        for q in reply.get("openQuestions", []):
            self.s.add("open_questions", {"agent": agent, "job": self.job, **q})
