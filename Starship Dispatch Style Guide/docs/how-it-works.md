# How the style-guide loop works

## Where the rules come from

`styleguide/guide.py` reads GDD v1.5 (`gdd/`; runs 1–4 read v1.4, whose 2.14 had the same rules) and builds the style guide by code:

- **Every 2.14 item is one rule** (W1–W10, C1–C5, T1–T4, G1–G6), with the GDD's text copied verbatim. T4's table of right and wrong lines becomes `voiceReferences`.
- **Content-kind rules** come from the sections that define each kind:
  - 4.9: Crew screen memory lines are first-person templates of up to 120 characters.
  - 2.13: Crew Log lines, with the GDD's example *"Lin: hurt at the acid storm because Okafor pushed deeper."*
  - A.7: what each memory type is recorded for.
- **1.4,** "explains it in their own voice", is the rule behind the distinctness check for crew quotes.
- **Limits, crew, hazards, upgrades and banned phrases** are read from the GDD's tables by the reader the assignment 4 pipeline already used (`styleguide/gdd.py`, copied unchanged).

What the code adds is the enforcement plan: which dimension each rule is scored under, and which rules code also checks. That's in `CODE_CHECKED` in `guide.py`.

| Dimension (0–25) | Rules |
|---|---|
| world | W1–W10, C3–C5 |
| voice | T1–T4, C1–C2 |
| form | G1–G6 |
| fit | 4.9, 2.13, A.7, 1.4, and the GDD section of the slot (2.7, 2.9, 2.11...) |

**Three rules came out of the runs.** The Crew Log limit (G3), sensory detail in hazard text, and failed Opportunity hazards (both W8) were decided on 2026-11-22, the first before run 1 and the other two between runs, and added to the GDD in v1.4. Runs 1–3 used them as rulings layered on v1.3. The guide now reads them from the GDD like every other rule. The runs' own copies of the style guide (`output/runs/*/style-guide.json`) show what each run used. After grading, GDD v1.5 added a voice reference for a failed Opportunity hazard to T4, a right line and a wrong one, because the three such lines all copied the ruling's "went wrong".

## The two evaluation layers

**Code first** (`styleguide/checks.py`). Each check names its rule and quotes the words that break it:

| Rule | Check |
|---|---|
| 4.9 | Only the type's placeholders, each required one exactly once; no literal crew names in a template |
| 2.14 C1 | No he/she/him/her in a line with a placeholder |
| 2.14 G2, 2.13 | Crew screen lines in first person; Crew Log lines in third person and lowercase; no quotation marks |
| 2.14 G3 | Limit, counted with the longest name (Vasquez) and hazard (Storm-tracking beacon) filled in |
| 2.14 G4, W6, W9, T2 | Banned words, "the Wayfarer", "the void", profanity |
| 2.14 W8, G6 | Numbers and counts the line can't state |
| 2.14 W10 | Upgrades named as if aboard |
| 2.14 G5, G6 | Weapons in hazard text; "the storm arrived" in events |
| 2.9 | A "passed" hazard line can't send the crew or cargo back to the shuttle (added after run 2, when the Evaluator let two through) |
| 2.14 W6 | A refined line that had "Wayfarer" can't say "the ship" or "the vessel" instead; the violation quotes those words. An Evaluator W6 claim quoting only "Wayfarer" is dropped (added after grading: run 2 lost the name from 8 event lines) |
| 2.14 W8 | A failed Opportunity hazard line never says "went wrong" (added after grading) |
| 1.4 | A crew quote can't share 4 words in a row with another crew member's quote for the same vote or memory (assignment 4's check; added after run 2, when a fix copied Vasquez's line into Kade's) |

**Then the Evaluator agent** (`.claude/agents/evaluator.md`). It sees the style guide and the GDD sections the lines depend on: the premise, 2.5–2.13, 3.2–3.3, 4.9, A.2–A.10. It returns, for each line:
- the four dimension scores;
- the violations, each with a rule, the exact quote, a severity (major or minor), the problem and a fix;
- a reason.

**Code verifies the Evaluator** (`Loop.score`):
- A violation is dropped if its quote isn't in the line, or its rule isn't in the style guide or in the GDD sections the agent was given.
- Scores are limited to 0–25.
- Dropped claims are listed in the run report.

**Score and pass:**
- score = the Evaluator's total − 20 × code violations;
- pass = score ≥ 85 and no major violation.

A minor violation can pass, so the score carries the nuance and the threshold makes the decision.

## Refining

A line that fails goes to the Refiner (`.claude/agents/refiner.md`) with:
- its current text, score, reason and violations;
- its slot and limits;
- every earlier attempt, so it doesn't repeat one.

The instruction tightens with each pass:

1. Make the smallest edit that fixes every listed violation, and keep everything else word for word.
2. Fix the same reasons more firmly; it may rewrite the clause that carries the problem.
3. The last try: it may rewrite the sentence, but keeps its job, placeholders, person and limit.

Each refined line is evaluated again from scratch. The Evaluator isn't told it's a revision.

The report shows each fixed line's **edit size**: the share of the first text that changed. It shows whether fixes were targeted.

## The circuit breaker

After pass 3, a line that never passed is escalated, with:
- the best version and its score;
- the rules it still breaks;
- the Evaluator's last reason;
- everything that was tried.

The loop never waits for a person. Escalated memory lines are left out of `memory-lines.json`, and the game shows its plain line for that type (GDD 4.9). Escalated audit lines keep their shipped text.

## Files

| Path | What it is |
|---|---|
| `output/style-guide.json` | The style guide |
| `output/memory-lines.json` | The new memory lines, valid against `schemas/memory-lines.schema.json` |
| `output/audit/*.json` | Fixed copies of assignment 4's files, still valid against their JSON Schemas (`audit-input/schemas/`) |
| `output/run-report.md` | Every line that changed, every attempt, score, violation and reason; escalations; dropped claims; questions |
| `output/runs/<time>/calls/` | Every request and reply, saved before it's used |
| `output/runs/<time>/context.md` | The exact context the agents read |

## In the game

**How the lines get there:** `run_style_guide.py --publish-to-game` (`styleguide/publish.py`), after the developer has read the run report. It validates `output/` against the schemas, lists every change (line text old → new, plus any other field the game reads), copies the files into `../Starship Dispatch/content/` on a "y", runs the game's content tests, and puts the old files back if they fail. Gradle's `generateBundledContent` embeds `content/*.json` at build time; `ContentLoader.kt` and `MemoryLines.kt` read them on every platform, including the web build.

`MemoryLines.kt` (`:core:domain`, package `content`) parses `memory-lines.json` and returns a typed `Result`.

**It rejects a file with:**
- an unknown field or memory type;
- the wrong content type or schema version;
- a duplicate line;
- a placeholder that type doesn't use;
- a required placeholder missing or repeated.

**It fills a template from a real `CrewMemory`.** The F08 code gives the name in `crewmate` and the hazard name, which is lowercased. Okafor's backstory reads *"Tomas died at the cave-in. I pushed us deeper."*

**Tests:**
- 19 unit tests in `commonTest`.
- `PublishedMemoryLinesTest` in `desktopTest` fills every published line in for every crew member and hazard, and checks the limit.

## Cost

A dry run estimates the cost from text length, plus an allowance for thinking calibrated on the assignment 4 Critic. It estimated $0.39 for all 113 lines, and run 1 actually cost $1.01. The real Evaluator writes more per line than the fake, so the estimate is a floor. Every real run needs `--cap`, and stops before the next call once it has spent that much; calls already running can take it slightly over. `--lines` and `--audit-from output/audit` rerun just a few lines from the last run's fixes (run 3: 5 lines, $0.14; run 4: 1 line, $0.10). The agents and the code checks still see every line in the slot.
