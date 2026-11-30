"""The Generate → Evaluate → Refine loop.

1. Generate: the Generator drafts every new line (audit lines start from their shipped text).
2. Evaluate, in two layers: code checks (checks.py), then the Evaluator agent, which scores four
   dimensions 0–25 and lists violations with rule IDs and quoted words. Code verifies the Evaluator:
   a violation that quotes words not in the line, or cites a rule not in the style guide, is dropped.
   Score = the Evaluator's total − 20 per code violation. Pass = 85 or more and no major violation.
3. Refine: each failing line goes to the Refiner with its score, reason and violations, for at most
   3 passes (smallest fix → tighter fix → final attempt). Each refined line is evaluated again.
4. Circuit breaker: a line still failing after pass 3 is escalated with a problem statement. The
   loop never asks a person; the developer reads the escalations afterwards.

Every request and reply is saved under the run folder before it's used.
"""
import difflib
import json
import re
import threading
from concurrent.futures import ThreadPoolExecutor
from dataclasses import dataclass, field
from pathlib import Path

from .agents import Agent, AgentCallFailed, FatalAPIError, Runner, RunStopped, load_agent
from .checks import Violation, check
from .guide import CODE_VIOLATION_PENALTY, DIMENSION_MAX, DIMENSIONS, PASS_SCORE, StyleGuide
from .items import Line

MAX_REFINE_PASSES = 3
BATCH = 10          # lines per Evaluator or Refiner call
ATTEMPTS_PER_CALL = 2
PASS_INSTRUCTIONS = {
    1: "Pass 1 of 3: make the smallest edit that fixes every listed violation. Keep everything else word for word.",
    2: "Pass 2 of 3: your first fix didn't pass. Fix the same reasons more firmly; you may rewrite the clause "
       "that carries the problem.",
    3: "Pass 3 of 3, the last before this line is escalated to the developer: you may rewrite the sentence, "
       "but keep its job, placeholders, person and limit.",
}
CONTEXT_SECTIONS = ["1.1", "1.2", "1.3", "1.4", "2.2", "2.5", "2.6", "2.7", "2.8", "2.9", "2.10", "2.11",
                    "2.12", "2.13", "3.2", "3.3", "4.9", "A.2", "A.3", "A.5", "A.7", "A.8", "A.10"]


class BudgetReached(Exception):
    pass


# --- Reply schemas (structured output) -------------------------------------------------------

def _obj(props: dict) -> dict:
    return {"type": "object", "properties": props, "required": list(props), "additionalProperties": False}


_S = {"type": "string"}
_QUESTIONS = {"type": "array", "items": _obj({"question": _S, "whyItMatters": _S})}
GENERATOR_SCHEMA = _obj({"lines": {"type": "array", "items": _obj({"lineId": _S, "text": _S})},
                         "openQuestions": _QUESTIONS})
EVALUATOR_SCHEMA = _obj({
    "reviews": {"type": "array", "items": _obj({
        "lineId": _S,
        "scores": _obj({d: {"type": "integer"} for d in DIMENSIONS}),
        "violations": {"type": "array", "items": _obj({
            "rule": _S, "quote": _S, "severity": {"type": "string", "enum": ["major", "minor"]},
            "problem": _S, "fix": _S})},
        "reason": _S})},
    "openQuestions": _QUESTIONS})
REFINER_SCHEMA = _obj({"lines": {"type": "array", "items": _obj({"lineId": _S, "text": _S, "changed": _S})}})


# --- Results ------------------------------------------------------------------------------------

@dataclass
class Evaluation:
    text: str
    scores: dict[str, int]
    violations: list[dict]        # code first, then the Evaluator's (kept ones)
    dropped: list[dict]           # Evaluator violations that code rejected, with why
    reason: str
    score: int
    passed: bool
    changed: str = ""             # the Refiner's note, for refined attempts
    pass_no: int = 0              # 0 = draft or shipped text

    def to_json(self) -> dict:
        return {"pass": self.pass_no, "text": self.text, "score": self.score, "passed": self.passed,
                "scores": self.scores, "violations": self.violations, "dropped": self.dropped,
                "reason": self.reason, **({"changed": self.changed} if self.changed else {})}


@dataclass
class Outcome:
    line: Line
    attempts: list[Evaluation] = field(default_factory=list)
    escalation: dict | None = None

    @property
    def final(self) -> Evaluation:
        passing = [a for a in self.attempts if a.passed]
        return passing[-1] if passing else max(self.attempts, key=lambda a: a.score)

    @property
    def status(self) -> str:
        if self.escalation:
            return "escalated"
        if len(self.attempts) == 1:
            return "passed first time"
        return f"fixed in pass {self.final.pass_no}"

    def edit_size(self) -> float:
        """Share of the first text that changed in the final one (0 = untouched, 1 = all new)."""
        return round(1 - difflib.SequenceMatcher(None, self.attempts[0].text, self.final.text).ratio(), 2)


# --- The loop -----------------------------------------------------------------------------------

class Loop:
    def __init__(self, guide: StyleGuide, runner: Runner, run_dir: Path, agents_dir: Path,
                 cap_usd: float | None = None, workers: int = 4, log=print):
        self.guide = guide
        self.runner = runner
        self.run_dir = run_dir
        self.cap_usd = cap_usd
        self.workers = workers
        self.log = log
        self.agents = {n: load_agent(agents_dir / f"{n}.md") for n in ("generator", "evaluator", "refiner")}
        self.context = self._context()
        self.questions: list[dict] = []
        self.current: dict[str, tuple[str, str]] = {}    # lineId -> (group, latest text), for sibling lists
        self.by_id: dict[str, Line] = {}
        self._n = 0
        self._lock = threading.Lock()
        (run_dir / "calls").mkdir(parents=True, exist_ok=True)
        (run_dir / "context.md").write_text(self.context, encoding="utf-8")

    def _context(self) -> str:
        gdd = self.guide.gdd
        parts = [self.guide.prompt_text(), "", f"# GDD v{gdd.version}: sections the lines depend on", ""]
        parts += [gdd.section(s).text for s in CONTEXT_SECTIONS]
        return "\n\n".join(parts)

    # Calls -----------------------------------------------------------------------------

    def _call(self, agent: str, payload: dict, schema: dict) -> dict:
        if self.cap_usd is not None and self.runner.cost_usd() >= self.cap_usd:
            raise BudgetReached(f"Spent ${self.runner.cost_usd():.2f}, at the ${self.cap_usd:.2f} cap.")
        with self._lock:
            self._n += 1
            n = self._n
        path = self.run_dir / "calls" / f"{n:03d}-{agent}.json"
        record = {"agent": agent, "request": payload}
        path.write_text(json.dumps(record, ensure_ascii=False, indent=2), encoding="utf-8")
        last = None
        for attempt in range(1, ATTEMPTS_PER_CALL + 1):
            try:
                reply = self.runner.call(self.agents[agent], self.context, payload, schema)
                record["reply"] = reply
                path.write_text(json.dumps(record, ensure_ascii=False, indent=2), encoding="utf-8")
                return reply
            except AgentCallFailed as e:
                last = e
                self.log(f"  {agent} call {n} failed (attempt {attempt}): {e}")
        record["error"] = str(last)
        path.write_text(json.dumps(record, ensure_ascii=False, indent=2), encoding="utf-8")
        raise last

    def _parallel(self, fn, batches: list) -> list:
        with ThreadPoolExecutor(max_workers=self.workers) as pool:
            return list(pool.map(fn, batches))

    @staticmethod
    def _batches(seq: list, size: int = BATCH) -> list[list]:
        return [seq[i:i + size] for i in range(0, len(seq), size)]

    def _entry(self, line: Line, text: str | None = None) -> dict:
        kind = self.guide.kinds[line.kind]
        e = {"lineId": line.id, "kind": line.kind, "maxChars": kind.limit, "person": kind.person, "spec": line.spec}
        if line.required:
            e["requiredPlaceholders"] = line.required
        if text is not None:
            e["text"] = text
        siblings = [t for _, t in self._siblings(line)]
        if siblings:
            e["otherLinesInThisSlot"] = siblings
        return e

    def _siblings(self, line: Line) -> list[tuple[str, str]]:
        """(lineId, latest text) of the other lines that fill the same slot and must stay distinct from it."""
        return [(lid, t) for lid, (g, t) in self.current.items() if g and g == line.group and lid != line.id and t]

    # Generate --------------------------------------------------------------------------

    def generate(self, lines: list[Line]) -> None:
        todo = [ln for ln in lines if ln.text is None]
        if not todo:
            return
        self.log(f"Generate: {len(todo)} new lines")
        replies = self._parallel(
            lambda b: self._call("generator", {"lines": [self._entry(ln) for ln in b]}, GENERATOR_SCHEMA),
            self._batches(todo, 14))
        by_id = {}
        for r in replies:
            by_id.update({x["lineId"]: x["text"] for x in r["lines"]})
            self._questions(r, "generator")
        for ln in todo:
            ln.text = by_id.get(ln.id, "")
            if not ln.text:
                self.log(f"  the Generator wrote nothing for {ln.id}; it goes to the Refiner empty")

    # Evaluate --------------------------------------------------------------------------

    def evaluate(self, pairs: list[tuple[Line, str]], pass_no: int, notes: dict[str, str] | None = None) -> list[Evaluation]:
        def run(batch):
            reply = self._call("evaluator", {"lines": [self._entry(ln, t) for ln, t in batch]}, EVALUATOR_SCHEMA)
            self._questions(reply, "evaluator")
            return {r["lineId"]: r for r in reply["reviews"]}
        reviews = {}
        for part in self._parallel(run, self._batches(pairs)):
            reviews.update(part)
        out = []
        for ln, text in pairs:
            review = reviews.get(ln.id)
            if review is None:      # the Evaluator skipped it: ask once more, alone
                review = run([(ln, text)]).get(ln.id) or {"scores": {d: 0 for d in DIMENSIONS}, "violations": [],
                                                          "reason": "The Evaluator returned no review for this line."}
            out.append(self.score(ln, text, review, pass_no, (notes or {}).get(ln.id, "")))
        return out

    def score(self, line: Line, text: str, review: dict, pass_no: int = 0, changed: str = "") -> Evaluation:
        """Combine code checks with the Evaluator's review. Code verifies the Evaluator's claims."""
        others = [(self.by_id[lid].spec.get("speaker", "") if lid in self.by_id else "", t)
                  for lid, t in self._siblings(line)]
        code = [v.to_json() for v in check(line, text, self.guide, others, original=line.shipped or line.text)]
        kept, dropped = [], []
        for v in review.get("violations", []):
            rule = self._rule_id(v.get("rule", ""))
            quote = v.get("quote", "")
            if rule is None:
                dropped.append({**v, "droppedBecause": "cites a rule that isn't in the style guide"})
            elif quote and quote.lower() not in text.lower():
                dropped.append({**v, "droppedBecause": "quotes words that aren't in the line"})
            elif rule == "2.14 W6" and self._ship_used_correctly(quote):
                dropped.append({**v, "droppedBecause": f"W6 allows '{self.guide.facts.ship}'; "
                                                       f"only 'the {self.guide.facts.ship}' is ruled out"})
            else:
                kept.append({**v, "rule": rule, "by": "evaluator"})
        scores = {d: max(0, min(DIMENSION_MAX, int(review.get("scores", {}).get(d, 0)))) for d in DIMENSIONS}
        total = max(0, sum(scores.values()) - CODE_VIOLATION_PENALTY * len(code))
        violations = code + kept
        major = any(v["severity"] == "major" for v in violations)
        return Evaluation(text=text, scores=scores, violations=violations, dropped=dropped,
                          reason=review.get("reason", ""), score=total,
                          passed=total >= PASS_SCORE and not major, changed=changed, pass_no=pass_no)

    def _ship_used_correctly(self, quote: str) -> bool:
        """A W6 claim that quotes only the ship's name (or its possessive), used as W6 allows. Run 2's
        Evaluator cited W6 against "Wayfarer" three times."""
        return bool(re.fullmatch(rf"\s*{re.escape(self.guide.facts.ship)}(?:['’]s)?[\s.,;:!?]*", quote, re.I))

    def _rule_id(self, ref: str) -> str | None:
        """A style-guide rule, or a GDD section in the agents' context (a fact the line contradicts)."""
        valid = set(self.guide.rules) | set(CONTEXT_SECTIONS)
        ref = ref.strip()
        if ref in valid:
            return ref
        norm = self.guide.gdd.normalize_ref(ref)
        return norm if norm in valid else None

    # Refine ----------------------------------------------------------------------------

    def refine(self, outcomes: list[Outcome], pass_no: int) -> dict[str, tuple[str, str]]:
        def entry(o: Outcome) -> dict:
            last = o.attempts[-1]
            return {**self._entry(o.line, last.text), "score": last.score, "reason": last.reason,
                    "violations": [{k: v[k] for k in ("rule", "quote", "severity", "problem") if k in v}
                                   | ({"fix": v["fix"]} if "fix" in v else {}) for v in last.violations],
                    "previousAttempts": [{"text": a.text, "score": a.score} for a in o.attempts[:-1]]}

        def run(batch):
            reply = self._call("refiner", {"pass": PASS_INSTRUCTIONS[pass_no], "lines": [entry(o) for o in batch]},
                               REFINER_SCHEMA)
            return {x["lineId"]: (x["text"], x["changed"]) for x in reply["lines"]}
        fixes = {}
        for part in self._parallel(run, self._batches(outcomes)):
            fixes.update(part)
        return fixes

    # The whole loop --------------------------------------------------------------------

    def run(self, lines: list[Line], context: list[Line] | None = None) -> list[Outcome]:
        """`context`: every line of the job, when `lines` is only some of them (--lines), so the agents and
        the distinctness check still see the whole slot. Only `lines` are evaluated and refined."""
        self.generate(lines)
        self.by_id = {ln.id: ln for ln in (context or []) + lines}
        self.current = {ln.id: (ln.group, ln.text or "") for ln in self.by_id.values()}
        outcomes = {ln.id: Outcome(ln) for ln in lines}
        self.log(f"Evaluate: {len(lines)} lines")
        for ev in zip(lines, self.evaluate([(ln, ln.text or "") for ln in lines], 0)):
            outcomes[ev[0].id].attempts.append(ev[1])
        self._log_round(outcomes.values(), 0)

        for pass_no in range(1, MAX_REFINE_PASSES + 1):
            failing = [o for o in outcomes.values() if not o.attempts[-1].passed]
            if not failing:
                break
            self.log(f"Refine pass {pass_no}: {len(failing)} lines")
            fixes = self.refine(failing, pass_no)
            pairs, notes = [], {}
            for o in failing:
                text, changed = fixes.get(o.line.id, (o.attempts[-1].text, "The Refiner returned no fix."))
                pairs.append((o.line, text))
                notes[o.line.id] = changed
            for ln, text in pairs:
                self.current[ln.id] = (ln.group, text)
            for (ln, _), ev in zip(pairs, self.evaluate(pairs, pass_no, notes)):
                outcomes[ln.id].attempts.append(ev)
            self._log_round(failing, pass_no)

        for o in outcomes.values():
            if not o.attempts[-1].passed and not any(a.passed for a in o.attempts):
                o.escalation = self._escalate(o)
        return list(outcomes.values())

    def _escalate(self, o: Outcome) -> dict:
        best = o.final
        rules = sorted({v["rule"] for v in best.violations if v["severity"] == "major"})
        problem = (f"After {MAX_REFINE_PASSES} refinement passes, the best version scores {best.score}/100 "
                   f"(pass mark {PASS_SCORE})")
        problem += f" and still breaks {', '.join(rules)}." if rules else "."
        return {"lineId": o.line.id, "problem": problem, "bestText": best.text, "bestScore": best.score,
                "remainingViolations": best.violations, "lastReason": best.reason,
                "tried": [a.text for a in o.attempts]}

    def _log_round(self, outcomes, pass_no: int) -> None:
        outcomes = list(outcomes)
        ok = sum(1 for o in outcomes if o.attempts[-1].passed)
        label = "first evaluation" if pass_no == 0 else f"after pass {pass_no}"
        self.log(f"  {label}: {ok} of {len(outcomes)} pass · spent so far ${self.runner.cost_usd():.2f}")

    def _questions(self, reply: dict, agent: str) -> None:
        for q in reply.get("openQuestions", []) or []:
            self.questions.append({**q, "agent": agent})
