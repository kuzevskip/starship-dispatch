# Pipeline Audit: Starship Dispatch

Game: https://pavleku.itch.io/starship-dispatch · Source: https://github.com/kuzevskip/starship-dispatch

## Pipeline production and functionality

**What the pipeline produced, in the playable build** (`Starship Dispatch/content/`, embedded at build time):
- **Hazard text, 48 lines:** what the crew find, and what happens when they get past, fail or abort, for all 12 hazards. Shown in every Mission Report. Example (a cave-in): *"Dust sifts from the tunnel ceiling and loose rock clatters down the walls. The passage ahead is half buried in fresh rubble."*
- **Crew quotes, 29:** each crew member's one-line reason for their vote, in their own voice, shown under each vote in the report. Example: Okafor, *"Not again. Not like Tomas."*
- **Memory lines, 14:** templates for what a crew member remembers, filled in by the game and shown on the Crew screen. Example: *"{crewmate} died at the {hazard}. I pushed us deeper."*, which Okafor shows as *"Tomas died at the cave-in. I pushed us deeper."*
- **Sector events, 22 lines (E1–E6):** in the build, but not on screen yet, because their design questions are still open.
- **Game rules code (the Builder, my coding agent):** 24 of the GDD's features, including the two added for the final build: **F28 ship upgrades** (Shuttle Bay, Fuel Refinery, Medbay, bought with ore) and **F07 the Bonded state**. Each was written from the GDD's feature checklist, tested, and reviewed by me; the screens around them were written by hand with Claude Code.

Two agent systems made them: a 5-agent content pipeline wrote the first version (Line Writer, Critic, Blind Reader…), and the style-guide loop (Generator → Evaluator → Refiner) audited all 99 lines against the GDD's style rules, fixed the ones that failed, and wrote the memory lines.

**Manual steps that remain:**
1. **Review before import (on purpose).** I read the run report; `run_style_guide.py --publish-to-game` lists every changed line and waits for my "y". Then it copies, runs the game's content tests, and rolls back if they fail.
2. **Hand edits when the Evaluator is wrong.** One in the last run (the recorded one): it passed *"The crew stripped the refinery with cutters and drills…"* (88/100), but the GDD names no such tools (rule W8), and earlier runs had failed the same kind of detail. I rewrote it by hand before publishing. The run also left the three failed Opportunity lines sharing one frame (*"… stayed out of reach. {crewmate} was hurt…"*): not a rule break, but flat, and I shipped them as the run wrote them.
3. **Running a paid run.** Runs happen on my Mac with my API key, after a dry-run estimate and a dollar cap I approve.
4. **Uploading the build.** `--build-web` makes the itch.io zip; I upload it on the itch.io page.

**What it would take to eliminate them:**
- Steps 3–4: a GitHub Action that runs the pipeline with the key as a secret and a fixed cap, then publishes the build with itch.io's `butler push`.
- Step 2: code checks for the rules the Evaluator misjudges (like the ship-name and "went wrong" checks I added), and two independent evaluations that must agree before a line passes.
- Step 1: auto-publish only lines that pass both code and both evaluations; anything else waits for me. I'd keep a human review for anything players read, so "100%" here means automating everything except that decision.

## Architectural reflection

**Decision I'd change:** one Evaluator call decides whether a line passes (a 0–100 score, pass at 85). It isn't consistent: the same line scored a major failure in one run and 94 in the next, and a single misleading message from my own code check made the Refiner loop 3 times on 7 lines (run 5, $0.35, nothing usable).

**Specific alternative:** split the judgment. Code checks every rule that can be checked mechanically (many of the 30 already are). Each remaining rule gets a narrow yes/no question to a small model (Haiku), asked twice; a line passes only when both answers agree, and any disagreement goes to me. One expensive open-ended score becomes many cheap, repeatable checks.

## Cost analysis

**Total actual run cost** (from each run's own token counts):
- **Content in the shipped build: $3.52.** The content pipeline's run 4 wrote it ($1.14). Style-guide runs 1–4 audited and fixed it ($1.01 + $0.89 + $0.14 + $0.10), and run 7, the one in the video, redid the 11 lines the game shows from it now ($0.24); $2.38 in all.
- **All content generation, including superseded and discarded runs: $7.47** (content pipeline $4.46 over 4 runs and a baseline test; style guide $3.01 over 7 runs).
- For scale: the Builder, my coding agent, cost $19.29 for 25 runs on Opus (the last two, F28 and F07, $0.56 and $0.66). That's code, not content.

**Most expensive step: the judging agents' output tokens.**
- The content pipeline's **Critic** cost about $0.60 of run 4's $1.14 (43k output tokens, mostly reasoning).
- The style guide's **Evaluator** cost about $0.70 of run 1's $1.01.
- Writing the lines is cheap. Checking them is what costs.

**Solo/small-team sustainability: yes.** A full content pass is about $1–2, and a targeted fix a few cents to $0.30. Even 20 iterations a month is under $50. The real cost is my review time, not the API.

## Mid-project cost-reduction change

**Strategy:**
- **Before:** fixing any line meant rerunning the whole 99-line audit (run 2).
- **After:** I added `--lines` and `--audit-from output/audit`, which rerun only the failing lines and start from the last run's fixes. Run 3 fixed the 5 lines run 2 had left wrong.

**Token / API cost:**
- **Before** (run 2, 99 lines): 445k tokens (112k input, 103k cache write, 193k cache read, 37k output), **$0.89**.
- **After** (run 3, 5 lines): 59k tokens (10k input, 30k cache write, 15k cache read, 4k output), **$0.14**, which is 84% less.

Prompt caching was on from the start: the shared GDD context is written to the cache once per job, then read at a tenth of the price.
