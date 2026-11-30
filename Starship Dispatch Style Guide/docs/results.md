# Results

Seven real runs between 2026-11-22 and 2026-11-30, all on Claude Sonnet 5.5, for **$3.01** in total (four for the submission, $2.14; three after grading, $0.87). The reports, and every request and reply, are in `output/runs/`.

| Run | What it ran on | Cost | First evaluation | Fixed | Escalated |
|---|---|---|---|---|---|
| 1 (`20261122-225531`) | 14 new memory lines + 99 audit lines | $1.01 | 72 of 113 pass | 41 | 0 |
| 2 (`20261122-230413`) | 99 audit lines, after calibrating the Evaluator | $0.89 | 78 of 99 pass | 19 | 2 |
| 3 (`20261122-231314`) | the 5 lines run 2 left wrong, after two developer rulings | $0.14 | 0 of 5 pass | 5 | 0 |
| 4 (`20261123-002557`) | Kade's death memory, after adding the distinctness check | $0.10 | 0 of 1 pass | 1 | 0 |
| 5 (`20261129-220739`) | after grading: the 8 lines that lost "Wayfarer" and the 3 Opportunity failures | $0.35 | 3 of 11 pass | 1 | 7 |
| 6 (`20261129-221941`) | the same 11 lines, after fixing the ship-name guard and adding the "went wrong" rule | $0.28 | 2 of 11 pass | 9 | 0 |
| 7 (`20261130-001210`) | the same 11 lines again, from their assignment 4 text (`video-input/`), recorded for assignment 7; published with `--publish-to-game` | $0.24 | 6 of 11 pass | 5 | 0 |

No run was changed while it ran. The rulings and the Evaluator's calibration came before run 1 or between runs, and each run's own copy of the style guide (`output/runs/*/style-guide.json`) shows what it used.

## The new memory lines

All 14 passed the first evaluation (scores 95–100). The loop published them into the game (`Starship Dispatch/content/memory-lines.json`), and the game's content check fills every line in for every crew member and hazard, within the 120-character limit.

| Memory type | Crew screen | Crew Log ("<Name>: …") |
|---|---|---|
| `CREWMATE_DIED_AFTER_MY_DECISION` | {crewmate} died at the {hazard}. I pushed us deeper. | carried the loss of {crewmate} after pushing deeper at the {hazard}. |
| `MY_DISOBEDIENCE_HURT_CREWMATE` | I went against the Captain's order at the {hazard}, and {crewmate} was hurt. | went against the Captain's order at the {hazard}, and {crewmate} was hurt. |
| `HURT_BY_CREWMATE_PUSH` | {leader} pushed deeper at the {hazard} and I was hurt. | hurt at the {hazard} because {leader} pushed deeper. |
| `OVERRULED_BY` | {leader} overruled me at the {hazard}. | overruled by {leader} at the {hazard}. |
| `INJURED_AT_HAZARD` | I was hurt at the {hazard}. | hurt at the {hazard}. |
| `PROTECTED_BY` | {crewmate} protected me at the {hazard}. | protected by {crewmate} at the {hazard}. |
| `BIG_HAUL` | We brought back a big haul. | helped bring back a big haul. |

In the game, Okafor's backstory reads *"Tomas died at the cave-in. I pushed us deeper."*: GDD 2.6's line, with the 3.3 template filled in.

Because every new line passed first time, the refine path on new content was only exercised by the dry run. Everything the loop fixed for real was in the audit. One line passed that I'd still reword: the Crew Log death line, *"carried the loss of…"*, is wordier and more sentimental than the others.

## The audit: what the loop fixed

In the final files (`output/audit/`), 23 of the 99 shipped lines changed. All of these were real errors:

| Line | Shipped | Now | Rule |
|---|---|---|---|
| Rich deep vein, failed | …and the haul was lost. | The deep vein went wrong. {crewmate} was hurt, and the crew left with what they already had. | 2.9: only that hazard's share is lost |
| Derelict cargo pod, passed | …hauled out its contents and carried them to the shuttle. | The crew worked at the battered, sealed pod and got past it. | 2.9, A.8: another hazard may follow |
| Acid storm, passed | …kept their suits covered and got the cargo aboard. | Acid rain hissed against the crew's suits and lamps, and the crew got past the storm. | 2.9, A.8 |
| Storm-tracking beacon, failed | The crew pushed on at the beacon and its mast came down. | The beacon went wrong. {crewmate} was hurt, and the crew left with what they already had. | W8 (developer ruling): no invented cause |
| E2, Search the wreck | The search ran deep into the wreck. Mira, a medic from the frigate, came back with the crew… | The crew searched the wreck. Mira joined the crew, and the storm's arrival moved sooner. | W8: no invented search; C4 |

All 5 weak lines the assignment 4 README admitted to are fixed: 3 passed lines that sent the crew back, and 2 failed lines that lost the whole haul. So is a sixth that it missed (acid storm: "got the cargo aboard").

## Calibrating the Evaluator

This is the main thing the runs taught me. The Evaluator is only as good as its reading of the rules, and the first reading was wrong.

**Run 1: too strict.** The Evaluator read W8 ("Use only these facts") as "no detail at all", although W8 says sensory detail *may* illustrate existing hazards. Removing detail never breaks a rule, so the barest line always scored highest:
- *"The crew went down the groaning shaft and back up again before the walls closed in, and brought the cargo with them."* became *"The crew got past the collapsing shaft."* (100/100).
- Vasquez's *"{crewmate} died on a push I voted for. The math changed."*, the line assignment 4's Blind Reader case is about, lost its ending: *"The math changed."* became the generic *"We turn back this time."*

It was the lecture's "infinite boredom" problem, coming from the Evaluator instead of the generator. The Evaluator flagged it itself, asking five times where sensory detail ends and invention begins.

**The fix, before run 2:**
- My ruling on W8: hazard text may describe what the hazard itself looks, sounds and moves like, but may not add objects, terrain, mechanisms, causes or tactics.
- Removing allowed detail now costs fit points.
- A violation must cite the rule the words actually break.
- The Evaluator and Refiner see the other lines in the same slot, so lines stay distinct and quotes keep their speaker's trait.

**Run 2: the detail stayed**:
- the shaft now *"shifted around them"*;
- the beacon *"blinks in the dark"*;
- the refinery keeps *"rust along its gantries"*.

Vasquez's line and the Reyes and Okafor quotes passed first time. Run 2 changed 19 lines where run 1 had changed 41, and the fixed lines averaged 97 characters, where run 1's averaged 84.

**But run 2 missed two errors.** It passed *"carried them to the shuttle"*, which run 1 had fixed, and *"got the cargo aboard"*. Same model, same line, different verdict. Assignment 4 taught the same thing: an agent's judgment varies, so a rule that must always hold belongs in code. "A passed line can't send the crew back" is now a code check (2.9). In assignment 4's original lines it flags exactly the 4 passed lines that end the mission, and nothing else.

## The circuit breaker

Run 2 escalated two lines after 3 refinement passes: the failed lines for the derelict cargo pod and the storm-tracking beacon. Both are Opportunity hazards, and the GDD never says what physically goes wrong when one fails. Each pass either invented a cause (a collapsing pod, a falling mast) or a mechanism, and the Evaluator rejected it. The problem statement read:

> After 3 refinement passes, the best version scores 84/100 (pass mark 85) and still breaks 2.14 W8.

That was the right outcome. The loop couldn't fix the lines without inventing a design fact, so it stopped and handed the question to me. My second ruling, also under W8: failed Opportunity lines name no cause. The hazard went wrong, {crewmate} was hurt, and the crew came home with what they had. Run 3 fixed both, and the rich deep vein too, in one pass.

## A fix that copied another crew member's line

Run 2 rewrote Kade's death memory as *"{crewmate} died on a push I voted for. Abort, Captain. Turn us back."* Its first sentence is Vasquez's, word for word, for the same memory, so a player could hear two crew members say the same thing. The Evaluator noticed and quoted Vasquez's line, but its instructions made copied wording a minor problem, so the line passed with 94.

Assignment 4 had a code check for this, and now this loop has one too (1.4: each crew member explains their choice "in their own voice"). A crew quote can't share 4 words in a row with another crew member's quote for the same vote or memory. It flags none of the shipped lines, and in run 2's output only Kade's. A run on a few lines (`--lines`) now also shows the agents and the check the whole slot; before, it saw only the lines being run.

Run 4 reran Kade's line alone ($0.10). The Refiner fixed it in one pass (89/100): *"I voted to push, and {crewmate} paid for it. I'm not doing that twice."* The words are Kade's own now, but "paid for it" doesn't say plainly that {crewmate} died (T2), and the Evaluator counted that only as a minor problem.

## After grading: runs 5 and 6

Run 5 failed its purpose. The ship-name guard's violation quoted no words, and the Refiner read it backwards ("Wayfarer was not named, so W6 is satisfied"), so 7 lines escalated. The three Opportunity failures still said "went wrong", and the Evaluator passed them. Its output was discarded. Two fixes followed: the guard now quotes the words to replace ("write 'Wayfarer' in place of 'the ship'") and fails only "the ship" or "the vessel", not a line that drops the ship; and a new rule, checked in code (GDD v1.5 W8, row 36): a failed Opportunity line never says "went wrong".

Run 6 fixed all 9 flagged lines, 8 of them in one pass. Examples: *"Wayfarer held course, and the ion current glowed and drifted past."* and *"The vein's bright ore stayed out of reach. {crewmate} was hurt, and the crew came home with the cargo already aboard."* Still imperfect: the cargo pod line copies the T4 reference word for word, and all three Opportunity lines now share "out of reach".

**One developer edit.** Run 6's Evaluator passed E1's rescue line (94): *"The miners were taken aboard. Kade joined the crew, …"* That breaks W1 (the other miners aren't mentioned after the rescue; there are no passengers). Run 5's Evaluator had caught it as a major violation. I cut the first sentence by hand: *"Kade joined the crew, and the storm's arrival moved sooner."* The same Evaluator can pass a line one run and fail it the next; code checks can't catch a rule like W1.

**Run 7, for the video.** The same 11 lines, started from their assignment 4 text so the run had real work to do (`video-input/` is today's files with only those 11 lines reset). 6 originals passed first time, 5 were fixed in one pass; the game now has this run's lines, published with `--publish-to-game` (logged in `output/publish-log.md`). One developer edit: the Evaluator passed E4's strip line with "cutters and drills" (88), tools the GDD doesn't name (W8), so it was rewritten by hand: *"The crew stripped the refinery and brought its ore aboard Wayfarer."* The three failed Opportunity lines came out sharing one frame ("… stayed out of reach …"); they shipped as written.

## What's still weak

- **"Went wrong" was used literally** (fixed after grading, runs 5 and 6, above). *"The beacon went wrong."* was accurate but flat, and all three Opportunity failures shared the same frame. My ruling gave a meaning, not a phrasing, and the Refiner copied its words.
- **"This stretch's share"** survived in two passed lines as a minor violation, and passed. It's game mechanics in narration.
- **"Wayfarer" got lost.** In run 2, the Evaluator cited W6 three times against "Wayfarer", which W6 allows. The Refiner then dropped the name more widely than it was told to: of the 12 event lines that named Wayfarer, 4 still do, 6 now say "the ship", and 2 name no ship. "The ship" is allowed, but the text is less specific to this game, and in three of those lines (E2 search, E2 leave, E4 restart) no violation asked for the change. Code checked that a cited rule exists, not that it fits. **Added after grading:** two code guards. A refined line that drops "Wayfarer" fails with a W6 violation and goes back to the Refiner, and an Evaluator W6 claim that quotes only "Wayfarer" is dropped. The ship's name is read from W6 in the GDD. Rerun in runs 5 and 6 (above).
- **Kade's death memory** says *"paid for it"* instead of stating the death plainly (above).
- **Questions only I can answer.** The agents logged 30 open questions in run 1, all in `output/runs/20261122-225531/run-report.md`. Whether a crew quote may name the Captain's order is still undecided, and the Evaluator is told not to score it.

## Decisions I made between runs

All three are now in GDD v1.4 (2.14 W8 and G3, changelog in Section 5). The first came before run 1 and the other two between runs. Runs 1–3 read them as rulings layered on v1.3; run 4 read them from v1.4:
- **Crew Log lines** use the 120-character memory-line limit (2.14 G3 sets none).
- **W8, sensory detail:** hazard text may describe what the hazard itself looks, sounds and moves like (dust, rock, jets, the swarm). It may not add objects, terrain features, mechanisms, causes or tactics the GDD doesn't name.
- **W8, Opportunity failures:** failed Opportunity lines name no cause.
