# Starship Dispatch Content Crew

**Game:** [Starship Dispatch](#the-game), a mobile idle crew-management RPG (my capstone game).

**What this crew produces:** `output/crew-quotes.json`, a game-ready file of **33 in-character lines** for the game's 6 crew members. The game shows these lines in mission reports and on the Dispatch screen when it runs without its live AI (GDD section 3.5).

```json
{
  "slot_id": "okafor.memory.CREWMATE_DIED_AFTER_MY_DECISION",
  "speaker_id": "okafor",
  "kind": "memory",
  "action": "abort",
  "memory_type": "CREWMATE_DIED_AFTER_MY_DECISION",
  "tone": "haunted",
  "line": "I pushed. {crewmate} died. We turn back.",
  "provenance": "ai-generated",
  "status": "approved"
}
```

The game replaces `{crewmate}` with the right name when it shows the line.

## The agents

3 agents, plain Python with the official Anthropic SDK, run in order on Claude Sonnet 5.5. Each agent's definition is a Claude Code subagent file in `.claude/agents/`, and `run_crew.py` loads the body of that file as its system prompt.

| Agent | Owns | Input | Output and format | Must never | Done when |
|---|---|---|---|---|---|
| **Voice Designer** | How each crew member talks | Crew, traits, world facts, tone list | **JSON:** one sheet per crew member with `speaker_id`, `default_tone` (fixed list), `speech_style` (≤ 30 words), `never_says` (2–4 items), plus `open_questions` | Write dialogue; invent biography; assume gender | 6 valid sheets pass the bridge |
| **Line Writer** | The text of every line | Voice sheets, required line slots, revision notes | **JSON:** `slot_id`, `tone`, `line` (≤ 80 characters) per slot, plus `open_questions` | Name crew directly (only `{crewmate}`); mention fuel or ore; reuse a line | Every requested slot has a line that passes the bridge |
| **Line Reviewer** | The verdict on every line | Lines, voice sheets, world facts | **JSON:** `slot_id`, `verdict` (`pass`/`fail`), `failed_check` (fixed list), one-sentence `reason`, plus `open_questions` | Rewrite a line; fail a line on taste; pass an invented fact | Every line has a verdict |

**The rule all three share:** never invent design facts. Anything the GDD doesn't define goes into `open_questions` and is listed in the run report for me to decide.

## Run it

```bash
python3 -m venv .venv
.venv/bin/pip install -r requirements.txt
```

No key needed. This runs offline with a scripted fake API that misbehaves on purpose, to show self-correction:

```bash
.venv/bin/python run_crew.py --dry-run
```

The real run needs `ANTHROPIC_API_KEY` in your environment and costs about $0.19:

```bash
.venv/bin/python run_crew.py
```

Run the tests (no key, no cost):

```bash
.venv/bin/python -m pytest
```

## Architecture

```mermaid
flowchart TD
    DATA[/"game-data/crew.json<br/>crew, traits, memories, world facts"/]
    ORCH["Orchestrator (run_crew.py)<br/>works out the 32 required lines"]
    STATE[("output/run-state/<br/>shared record of checked JSON")]

    subgraph CREW["The crew, in order"]
        VD["Voice Designer<br/>owns how each person talks"]
        LW["Line Writer<br/>owns the text of every line"]
        LR["Line Reviewer<br/>owns the verdict on every line"]
    end

    B1{{"Bridge check<br/>6 sheets, tone rules, no assumed gender"}}
    B2{{"Bridge check<br/>length, placeholder, names, duplicates"}}
    D{"All lines<br/>passed?"}
    DEF["Flagged default line"]
    FIX[/"Okafor's Tomas line<br/>fixed in the GDD"/]
    FINAL{{"Final check<br/>schema + all 33 lines present"}}

    OUT[/"output/crew-quotes.json<br/>33 lines with tone and provenance"/]
    REP[/"output/run-report.md<br/>decisions, open questions, cost"/]
    GAME["Starship Dispatch<br/>rules version loads the lines"]

    DATA --> ORCH
    ORCH -.->|"saves each stage"| STATE
    ORCH -->|"crew, traits, world facts"| VD
    VD -->|"voice-sheets JSON"| B1
    B1 -->|"errors, max 3 attempts"| VD
    B1 -->|"valid: Writer kicks off"| LW
    ORCH -->|"32 line slots"| LW
    LW -->|"candidate-lines JSON"| B2
    B2 -->|"rejected lines + error"| LW
    B2 -->|"valid lines"| LR
    LR -->|"review JSON: verdict per line"| D
    D -->|"failed lines only, max 3 rounds"| LW
    D -->|"yes"| FINAL
    D -->|"rounds used up"| DEF
    DEF --> FINAL
    FIX --> FINAL
    FINAL --> OUT
    FINAL --> REP
    OUT -.-> GAME
```

Also in `docs/`, as `crew-diagram.mmd` and `crew-diagram.png`.

## How the agents coordinate

- **Sequential, on purpose.** Each step needs the previous step's output, and nothing can run in parallel, so a manager agent would add cost and unpredictability without a benefit.
- **Kick-off pattern.** An agent starts only after its input has passed the bridge. The Writer never sees unchecked voice sheets.
- **Structured message passing.** Agents never talk directly. They exchange checked JSON through the orchestrator, saved in `output/run-state/`, which is created on each run. That folder isn't included here because the submitted run's working files were removed during later testing; its lines and decision log are in `output/crew-quotes.json` and `output/run-report.md`.
- **Self-correction.** The bridge (`crew/bridge.py`) catches malformed or rule-breaking output and sends the exact error back to the agent responsible, without human help.
- **Preventing context collapse.** Approved lines leave the active work. Only rejected lines go back, and each call is stateless, so context never builds up.
- **Code does what shouldn't be left to AI.** Code decides which lines are required, checks the rules it can verify, and is the only part that writes files.

## Failure handling

| What goes wrong | What the crew does |
|---|---|
| Malformed or rule-breaking output | Sends the error back, up to 3 attempts per step |
| Reply refused, cut off or not valid JSON | Counts as a failed attempt; checked before parsing |
| A line keeps failing review | After 3 rounds, uses a default line marked `default_needs_review` |
| Rate limit, server or network failure | The SDK retries, then a failed attempt; a full outage still finishes with a valid, flagged file |
| Reviewer unavailable | Keeps the lines, marked `unreviewed` |
| Rejected key, no credit, unknown model | Stops with a clear message; the existing game file isn't touched |

Files are written through a temp file, so a failed run can't leave a half-written game file. **34 tests** cover these cases with a fake API. Refusal fallback is on (`fallbacks: "default"`), so some kinds of refusal are retried automatically on another model.

## What the real runs showed

Run 1 passed all its own checks, but a separate read of the output (by the Claude Code session that built this crew) turned up issues the Reviewer had approved. They became new rules for run 2:

| Found in run 1 | What changed |
|---|---|
| The Voice Designer assumed a crew member's gender, which the GDD doesn't define | The bridge rejects gendered words in voice sheets |
| Kade (Reckless) sounded haunted, implying a past the GDD doesn't give | `haunted` is reserved for memory lines; only Okafor has a backstory |
| A line put a crewmate "in the void," but crew die on planets | Added `world_facts`, which agents must not contradict |
| A line mentioned "fuel," but it also plays on ore planets | The bridge rejects fuel and ore in reusable lines |
| Mira's `push_deeper` line didn't sound like pushing deeper | The Writer and Reviewer must make each action unmistakable |
| Agents asked questions the GDD could answer | Answers added to the input |

| | Run 1 | Run 2 (submitted) |
|---|---|---|
| Lines sent back | 23 | **5** |
| Approved / default | 32 / 0 | **32 / 0** |
| Tokens | 52,068 | 49,452 |
| Cost | $0.19 | $0.19 |

Run 1's output is kept in `output/history/` for comparison. The final run's decision log and open questions are in `output/run-report.md`.

**From the final file:**

| Crew member | Trait | Pushing deeper | Refusing to fly |
|---|---|---|---|
| Okafor | Reckless | *Forward. Take it all.* | *Not flying with {crewmate}. Don't trust them. Done.* |
| Kade | Reckless | *Go deeper? Buckle up, this is where the fun is!* | *Nope, not sharing a cockpit with {crewmate}. Zero trust, zero seat.* |
| Vasquez | Greedy | *Bigger haul's further in. Worth the risk, on paper.* | *Not flying with {crewmate}. I don't trust them, and trust is priced in.* |

## Provenance

Every line records where it came from: `ai-generated` (written by this crew), `gdd-fixed` (Okafor's Tomas line, taken directly from the GDD) or `default-template` (a generic line used when a line can't be approved). The final file has 32 `ai-generated` lines, 1 `gdd-fixed` and no defaults.

## Limits

- **The game doesn't exist yet.** The file follows the data model in the GDD and passes its schema, but no game code has loaded it.
- **The Reviewer doesn't catch everything.** It approved problems in run 1 that only a separate read caught, so the lines still need a human read. They haven't been tested with players.
- **The agent count goes beyond the GDD.** GDD v1.0 lists 4 agent types and the course flags 5+ for a solo developer. This crew is a small build-time tool that ships only a JSON file, so no new agent runs in the game. The GDD will need updating to mention it.

## The game

In **Starship Dispatch**, you command a spaceship fleeing a deadly storm. You send small crews to planets on timed missions to bring back fuel, but the crew decide for themselves what to do when things go wrong. Reach Sector 5 before the storm catches you to win. You lose if the storm reaches you or your whole crew dies.

The moment the game is built around: a crew member acts against their personality because of something that happened to them, and says why. The lines this crew writes keep that moment working even when the live AI isn't available.

## Project layout

```
run_crew.py                 Command-line entry point
.claude/agents/             The 3 agent definitions
game-data/crew.json         Input: crew, traits, memories and rules from the GDD
crew/contracts.py           Required lines and output schemas
crew/bridge.py              Checks and file writing
crew/agents.py              Agent loading and API calls
crew/pipeline.py            The coordination
crew/report.py              The run report
crew/fake_client.py         Offline stand-in for the API
tests/test_crew.py          Tests
docs/                       The Mermaid diagram
output/                     crew-quotes.json, run-report.md, run-state/, history/
```
