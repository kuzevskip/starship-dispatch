# Results in detail

Reference tables behind `README.md`. The published output is run 4 (GDD v1.2); runs 1–3 are kept in `output/history/` with their reports.

## The three outputs

| File | What's in it | Where the game uses it |
|---|---|---|
| `output/crew-lines.json` | **29 crew quotes.** For each of the 6 crew members: a line for every action their trait allows, a memory quote for every strong memory they can form, and a refusal. Plus Okafor's *"Not again. Not like Tomas."*, copied from the GDD | The fixed quotes of the rules version (GDD 3.5), whenever the AI layer is off |
| `output/hazard-text.json` | **48 narration lines.** For each of the 12 hazards: a setup line, and a line for got past it, failed (someone hurt) and turned back | Mission Report templates (2.3, 3.4) |
| `output/sector-events.json` | **The 6 sector events:** 6 introductions and 16 result lines. Titles, choice labels and effects are copied from A.10 by code | Sector events (2.11, A.10) |

Which memories each crew member can form is worked out from GDD A.2 and A.7. Lin, who is Cautious, can form neither memory; Reyes and Mira, who are Loyal, can form only the "a crewmate died after my decision" memory.

Each line records `provenance` (`ai-generated`, `gdd-fixed` or `default-template`), `loreVerified`, and `sources`, the GDD sections the Critic checked it against:

```json
"failed": { "text": "The nest burst into a roaring cloud. {crewmate} was swarmed and stung, and the crew ran for the shuttle.",
            "provenance": "ai-generated", "loreVerified": true, "sources": ["2.9", "A.3"] }
```

## A case only the Blind Reader caught

**Vasquez's memory quote, run 4 (the published run).** The game shows this line when Vasquez, who is Greedy and normally pushes deeper on rich planets, votes **Abort** because a crewmate died after a push he voted for (GDD A.5, A.7). That reversal is the game's defining moment (1.1), so the player has to understand why he turned back.

The Line Writer wrote three candidates. One of them:

> *"I ran the numbers on {crewmate}. Abort."*

| Check | What it had | Verdict |
|---|---|---|
| Code checks | The rules that must always hold: at most 80 characters (2.14 G3), names, placeholders, banned words, no four words in a row shared with another crew member's line | Pass |
| Critic | The GDD sections for the crew job, the voice sheets, and which moment the line is for | No failure recorded |
| Blind Reader | Only the game's premise (1.1, 1.3) and the line without its label. Question: *"What is happening when this crew member says this?"* | **Misread.** It picked *"Refusing to fly with a crewmate they distrust"*; the answer was *"Voting to turn back because a crewmate died after their own earlier decision"* |

**Why the Critic let it through:** the line breaks no rule. It's in Vasquez's money-minded voice, it's short, it invents nothing, and Abort is the action this memory adds (A.5). The Critic also knew which moment the line was for, so it read the line in that light.

**Why a player would misread it:** the line never says the crewmate died. In a report, *"I ran the numbers on Reyes. Abort."* sounds as if Vasquez judged Reyes a bad bet, which is how he talks when he refuses to fly with someone. His refusal line in the same file is *"{crewmate} costs me more than the haul pays. Pass."* A player would take the moment as a grudge, not grief.

**What shipped instead:** another of the three candidates, which passed all three checks in the same round:

> *"{crewmate} died on a push I voted for. The math changed."*

It keeps the numbers voice and says what happened. It is the line in `output/crew-lines.json`.

**The Blind Reader's other catches** were the same kind of mistake: a disobedience memory that read as a death.

| Run | Line | Read as | What happened |
|---|---|---|---|
| 1 | Kade: *"Not doing that again. {crewmate} was hurt over my call."* | A death memory | Another candidate shipped; run 4's line is *"Orders first. Last time I skipped them, {crewmate} paid."* |
| 2 | Mira: *"I should have listened. {crewmate} bore it for me."* | A death memory | Another candidate shipped. From run 3 the item was dropped: Mira is Loyal, so she can never be marked Disobeyed (A.2, A.5) and can't form this memory |

**Limits of this evidence:**
- The run reports record each Critic failure, but not each pass. "No failure recorded" means the Critic reviewed every candidate that passed the code checks (`pipeline/loop.py`) and failed none of these three.
- The Blind Reader reads each line once, choosing among the options it is given. In 4 runs it misread 3 of 363 crew candidates (and none of the hazard or event lines). Every misread was a memory quote, the lines whose meaning depends most on what happened before.

## Baseline comparison

From `compare_baseline.py`, run against run 2's lines (`output/history/run-2-baseline-comparison.md`). The same two lines were written with no game documents, and then both versions went through the same code checks and Critic.

| Line | Baseline (no GDD) | Pipeline (run 2) |
|---|---|---|
| A crew member is hurt at the swarm nest | *"Mission Report: {crewmate} was torn open by swarm drones at the nest and is bleeding badly. The team dragged them out, but they need medical care now."* **Critic: fail.** It invents drones, a bleeding wound and a rescue (2.14 W8, A.3) | *"The swarm boiled out of the nest and {crewmate} was stung repeatedly. The crew retreated with what they already carried."* **Critic: pass** |
| The Ion current event's introduction | *"Sensors flare as a shimmering ion current sweeps across your path, its violet ribbons humming against the hull. Riding it could save fuel and time, but the turbulence is unpredictable. Do you ride the current or hold your course?"* **Critic: fail.** Riding actually costs 40 fuel, and the line talks to the player as "you" (A.10, 2.14 G1) | *"A river of ionized gas cuts through the sector ahead. Hull plating ticks as the charge builds. Wayfarer can commit its drives to the current or keep its present line."* **Critic: fail** here, but **pass** during run 2 |

The Critic judged the same Ion current line twice and gave two verdicts. The second one misread 2.14 W6, and it also asked whether W8's sensory detail covers events. GDD v1.2 now says it does.

## Crew voices (run 4)

| Crew member | Action lines | Memory quotes and refusal |
|---|---|---|
| Reyes, Pilot, Loyal | *"Holding course, Captain. Carrying on as ordered."* · *"Turning us back, Captain. This isn't worth the crew."* | *"I won't push us into another loss. Not after {crewmate}."* · *"Captain, flying beside {crewmate} is more than I can do right now."* |
| Okafor, Soldier, Reckless | *"Push through. Keep moving."* · *"On target. Continue. Try not to make it interesting."* | *"Turn us around. I won't lose anyone else the way I lost {crewmate}."* · *"{crewmate} stays off my shuttle."* |
| Lin, Medic, Cautious | *"Okay, carrying on. Is everyone still standing?"* · *"Turn back. Now. This is how people get hurt."* | *"I can't share a shuttle with {crewmate}. What if it goes wrong?"* |
| Vasquez, Engineer, Greedy | *"Bigger haul if we lean in. Worth the extra minutes."* · *"Standard take. Nothing exciting, nothing broken."* | *"{crewmate} died on a push I voted for. The math changed."* · *"{crewmate} costs me more than the haul pays. Pass."* |
| Kade, Pilot, Reckless | *"Floor it! I can make that angle."* · *"Straight line, no tricks. Let's fly."* | *"Orders first. Last time I skipped them, {crewmate} paid."* · *"I'd rather go solo than sit beside {crewmate}."* |
| Mira, Medic, Loyal | *"Understood, Captain. We go deeper, together."* · *"Let's go home. Nobody here needs to be hurt."* | *"We pushed, and {crewmate} died. Captain, please, let's turn back."* · *"I'm sorry, Captain. Trust with {crewmate} is broken for now."* |

## What the checks caught (run 4)

| Job | Candidates | Rejected by code | Misread by the Blind Reader | Failed by the Critic |
|---|---|---|---|---|
| Crew lines | 87 | 0 | 1 | 12 (all not distinct) |
| Hazard text | 144 | 1 | 0 | 4 (2 contradict the GDD, 1 invented fact, 1 off voice) |
| Event text | 66 | 2 | 0 | 5 (3 contradict the GDD, 2 invented facts) |

One crew line had no candidate pass in round 1, which is the first time that happened in a real run. Mira's memory quote went back with its reasons and passed in round 2.

**Examples from all four runs:**

| Rejected line | Caught by | Why (GDD) |
|---|---|---|
| Kade: *"Carry on. I'll take the lead from here."* | Critic | The player picks the leader, and Kade is Rank 1 (2.6, A.2) |
| Lin: *"I pushed and {crewmate} died. I can't, not again."* | Critic | Lin is Cautious and can't vote Push deeper (A.5, A.7) |
| Okafor: *"{crewmate} fell on my call. We pull out."* | Critic | Invents how the crewmate died (2.14 W8) |
| *"…hauled out the share and returned to the shuttle."* | Critic | Getting past a hazard doesn't end the mission (2.9) |
| *"…the crew retreated to the shuttle empty-handed."* | Critic | The crew keep what earlier hazards gave them (2.9, A.3) |
| *"The crew judged the roof too loose to enter…"* | Critic | The report records actions, not invented thoughts (2.14 G1) |
| *"…The work ran long, and the storm's arrival moved sooner."* | Critic | Invents a cause for the storm shift (A.10, 2.14 G6) |
| *"…the mess hall goes quiet when they share it."* | Critic | The GDD has no mess hall (2.14 W8) |
| *"The crew find a hive of grey paste…"* | Critic | US spelling (2.14 G4) |
| *"A hearing took place in the shuttle bay's lamplight…"* | Code | Upgrades exist only once bought (2.14 W10) |
| *"…The storm arrived 1h sooner."* (run 3) | Missed in run 3; a code check since GDD v1.2 | The storm never "arrives" in a result line (2.14 G6) |
| Vasquez: *"I ran the numbers on {crewmate}. Abort."* | Blind Reader | A player reads it as a refusal, not a death memory |
| Mira: *"I should have listened. {crewmate} bore it for me."* | Blind Reader | Reads as a death, not a disobedience; the Critic had passed it |
| Vasquez: *"I ignored the order and {crewmate} got hurt. Order wins."* | Critic | Same frame as Okafor's and Kade's lines for that moment |

**Code checks that misfired** in runs 1–2: "the drill dead", "winged bodies", "the two crew members" (E6 really involves two) and "gained 2 hours". A false rejection only costs one of three candidates, so the checks started strict. These were narrowed and tested before run 3.

## Four runs

| | Run 1 | Run 2 | Run 3 | Run 4 |
|---|---|---|---|---|
| GDD | v1.1 | v1.1 | v1.1 | v1.2 |
| Lines generated | 102 | 102 | 98 | 98 |
| Critic failures | 10 (0 not distinct) | 33 (21 not distinct) | 22 (15 not distinct) | 21 (12 not distinct) |
| Pairs of crew members' lines sharing 4 words | 16 | 0 | 0 | 0 |
| Lines that needed round 2 | 0 | 0 | 0 | 1 |
| Time, cost | 183 s, $1.10 | 196 s, $1.16 | 146 s, $1.04 | 176 s, $1.14 |

- **Run 1 → 2.** A read of every line by the Claude Code session that built the pipeline found that the memory quotes ran on one template. All six disobedience quotes were some form of *"I ignored the order and {crewmate} got hurt…"*, and the Critic had passed them. Fixes for run 2:
  - A code check rejects a crew line that shares four words in a row with another crew member's line.
  - The Line Writer and the Critic were told to keep each speaker distinct.
  - The crew job now reads GDD 2.3.
- **Run 2 → 3.** Dropped the four memory quotes the rules make impossible, and narrowed the code checks that misfired.
- **Run 3 → 4.** GDD v1.2 answers four questions the agents had raised. The new rules are W8 for events, W10 for upgrades, G5 for gear and weapons, and G6 for numbers and storm wording. Their code checks apply only because those items exist in the GDD.

Total API spend: $4.46 (four runs and one baseline comparison).

## Questions the agents raised

The agents never invent an answer. They list the question in the run report:

- **Answered in GDD v1.2:**
  - Is the Medbay always on board? (W10)
  - May hazard text mention gear or weapons? (G5)
  - Does W8's sensory detail cover events? (W8)
  - Should event results repeat numbers? (G6)
- **Fixed in the pipeline:** 4 of the 12 memory quotes could never appear in play (run 1's Critic questions).
- **Still open (run 4):**
  - Are fixtures such as an airlock or cargo hold allowed as sensory detail?
  - Do hand-held radiation counters count as generic gear?
  - May a crew line name the order in force, such as *"You said bring it home"*? Under the fallback rules, Reyes only pushes under that order, so the line is right there.
  - May a "failed" line say "the cargo was lost", when only that hazard's share is?

## Where run 4 falls short

From a read of every line:
- Three "got past it" lines (rich deep vein, derelict cargo pod, beacon) end with the crew going back to the shuttle, though a second hazard may follow (2.9). The Critic failed this in runs 1 and 2 but passed it here.
- Two "failed" lines say *"the haul was lost"* and *"the cargo was lost"*, but only this hazard's share is lost (2.9).
- The E4 and E6 texts say "the crew" decide, but it's the Captain's choice.
