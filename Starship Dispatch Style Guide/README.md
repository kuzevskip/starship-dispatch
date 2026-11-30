# Starship Dispatch Style Guide Agent

**Game:** Starship Dispatch, my capstone: a mobile idle crew-management RPG. The Captain of Wayfarer, a worn utility ship fleeing the void storm toward Haven, sends small crews to planets for fuel and ore. The crew decide for themselves what to do when things go wrong, and they remember it.

**What this is:** an automated Generator → Evaluator → Refiner loop. It enforces the game's own style rules on text written for the game, with no person in the loop.

## The style guide

The guide is GDD Section 2.14 World and Tone, which I wrote for the game, turned into rules a program can enforce. Code builds `output/style-guide.json` from the GDD, so every rule's text is the GDD's own. It has 30 rules:
- **W1–W10, the world:** for example, "Wayfarer", never "the Wayfarer"; no aliens or factions; nothing invented.
- **C1–C5, the crew:** pronouns; Tomas; the unknown cause of every wreck.
- **T1–T4, the tone:** "Tense, not frantic. Humane, not sentimental. Bleak, not hopeless."
- **G1–G6, the game text:** limits; banned words such as "loot"; no numbers in event results.
- **4.9, 2.13, A.7 and 2.9:** the rules for the content kinds and hazard outcomes.
- **1.4:** each crew member explains their choice "in their own voice".

No one touches a run while it's running. I made three rulings, before run 1 or between runs; each went into the GDD (v1.4: W8 and G3), and the next run read it like any other rule.

Each rule is scored under one of four dimensions: world, voice, form and fit.

## The loop

1. **Generate:** the Generator drafts each new line.
2. **Evaluate,** in two layers:
   - **Code** checks everything a program can decide: limits, placeholders, names, pronouns, banned words, numbers, upgrades, passed hazard lines that end the mission, and crew quotes that copy another crew member's words.
   - **The Evaluator agent** scores the rest on four dimensions, 0–25 each. It lists every violation with a rule ID and the exact words that break it, and gives a reason.
   - **The score** is the Evaluator's total minus 20 for each code violation. A line passes at **85 or more, with no major violation**.
   - **Code checks the Evaluator:** a violation that quotes words not in the line, or cites a rule that doesn't exist, is dropped.
3. **Refine:** the Refiner gets the line, its score, the reason and the violations, and edits only what they point to. It has up to **3 passes**: the smallest fix, then a tighter fix, then a final attempt.
4. **Circuit breaker:** a line still failing after pass 3 is escalated in the run report, with a problem statement for the developer.

Every request and reply is saved in the run folder. The model is Claude Sonnet 5.5 for all three agents.

## What it works on

- **New lines:** `memory-lines.json`, planned in GDD 4.9 but not written until now. For each of the 7 memory types, there's a first-person Crew screen line and a third-person end-of-run Crew Log line, so 14 lines. The game loads them with `MemoryLines.kt` in `../Starship Dispatch/core/domain/`.
- **Audit:** the 99 lines my assignment 4 pipeline shipped (crew quotes, hazard text and sector events), scored again against this guide. Fixed copies go to `output/audit/`; the originals are never changed.

## Results

Four real runs cost $2.14 in total. Details are in [the results](docs/results.md).

- **New lines:** all 14 memory lines passed first time (scores 95–100) and are published in the game. Okafor's backstory reads *"Tomas died at the cave-in. I pushed us deeper."*
- **Audit:** 23 of the 99 shipped lines were fixed, including all 5 weak lines the assignment 4 README admitted to. For example, *"…and the haul was lost"* became *"…and the crew left with what they already had"* (2.9).
- **Calibration:** run 1's Evaluator read W8 as "no detail at all" and flattened good lines, such as *"the groaning shaft…"* → *"The crew got past the collapsing shaft."* After my ruling on W8, run 2 kept the detail, but missed two lines run 1 had caught. That rule is now a code check: rules that must always hold belong in code.
- **Circuit breaker:** run 2 escalated two lines it couldn't fix without inventing a design fact (what makes an Opportunity hazard fail). I ruled on it after the run, and run 3 fixed them.
- **Opportunity voice (after grading):** GDD v1.5 T4 has a reference for a failed Opportunity hazard: *"The cargo pod stayed out of reach. Reyes was hurt in the attempt, and the shuttle left with what it already carried."*, and a wrong one that invents a mechanism. The 3 flat lines aren't rerun yet.
- **Ship name (after grading):** a refined line that had "Wayfarer" can't call it "the ship" or "the vessel" instead (it may drop the ship altogether), and an Evaluator W6 claim against "Wayfarer" itself is dropped. A rerun from `output/audit` still compares with assignment 4's text, so it catches them on the first evaluation. The first version of the guard quoted no words, and the Refiner misread it in the rerun of 2026-11-29 (`output/runs/20261129-220739`, $0.35, 7 of 11 escalated); it now quotes the words to replace.
- **"Went wrong" (after grading):** a failed Opportunity line can't say "went wrong" (GDD v1.5 W8, changelog row 36). The same rerun showed all three lines still copying it, with the Evaluator passing them.
- **Distinctness:** run 2's fix for Kade's death memory copied Vasquez's line word for word. The Evaluator noticed but called it minor, so the line passed. That's a code check now too (1.4), and run 4 gave Kade their own words.
- **Still weak:** the Opportunity failures read flatly (*"The beacon went wrong."*); 8 event lines lost the name "Wayfarer" after the Evaluator misread W6 (now guarded in code, below); and the Evaluator sometimes cites the wrong rule.

## Running it

```bash
python3 -m venv .venv && .venv/bin/pip install -r requirements.txt
.venv/bin/python run_style_guide.py --guide-only    # write output/style-guide.json (no API)
.venv/bin/python run_style_guide.py --dry-run       # offline, no key, no cost
.venv/bin/python -m pytest                          # 71 tests
.venv/bin/python run_style_guide.py --cap 3         # real run; needs ANTHROPIC_API_KEY
.venv/bin/python run_style_guide.py --publish-to-game [--build-web]   # after you've read the report
```

A real run stops before the next call once it has spent `--cap` dollars. A run that doesn't finish changes nothing in `output/`, and no run changes the game.

**Getting the lines into the game** is a separate step, after you've read the run report (Generate → Validate → Review → Import). `--publish-to-game`:
1. checks every file in `output/` against its JSON schema, and stops if one fails;
2. lists every line that would change in the game, old → new (and any other field, such as a hazard's name), and asks you to confirm;
3. copies the files into the game's `content/` and runs its content tests (`PublishedContentTest`, `PublishedMemoryLinesTest`); if they fail, the game's old files go back;
4. logs what it published in `output/publish-log.md`.

`--build-web` then builds the web game and zips it for itch.io (`../Release/starship-dispatch-web.zip`). Gradle embeds `content/` at build time, and the game's loaders read it as it is: nothing is reformatted.

See [how it works](docs/how-it-works.md).
