# Style-guide loop: run report

**Status:** complete · **Run:** 20261122-225531 · **GDD:** v1.3 · **Model:** claude-sonnet-5-5 · **Time:** 112 s · **Cost:** $1.01

Pass mark: 85/100 with no major violation. Score = the Evaluator's four dimensions (0–25 each) − 20 per code-check violation.

## Summary

| Source | Lines | Passed first time | Fixed (pass 1 / 2 / 3) | Escalated | Mean score: first → final |
|---|---|---|---|---|---|
| memory-lines.json (new) | 14 | 14 | 0 (0 / 0 / 0) | 0 | 98 → 98 |
| crew-lines.json | 29 | 21 | 8 (7 / 1 / 0) | 0 | 91 → 94 |
| hazard-text.json | 48 | 26 | 22 (19 / 3 / 0) | 0 | 86 → 94 |
| sector-events.json | 22 | 11 | 11 (7 / 4 / 0) | 0 | 85 → 92 |

## New memory lines (`memory-lines.json`)

| Memory type | View | Final line | Score | Status |
|---|---|---|---|---|
| `CREWMATE_DIED_AFTER_MY_DECISION` | crewScreen | {crewmate} died at the {hazard}. I pushed us deeper. | 99 | passed first time |
| `CREWMATE_DIED_AFTER_MY_DECISION` | crewLog | carried the loss of {crewmate} after pushing deeper at the {hazard}. | 96 | passed first time |
| `MY_DISOBEDIENCE_HURT_CREWMATE` | crewScreen | I went against the Captain's order at the {hazard}, and {crewmate} was hurt. | 97 | passed first time |
| `MY_DISOBEDIENCE_HURT_CREWMATE` | crewLog | went against the Captain's order at the {hazard}, and {crewmate} was hurt. | 99 | passed first time |
| `HURT_BY_CREWMATE_PUSH` | crewScreen | {leader} pushed deeper at the {hazard} and I was hurt. | 96 | passed first time |
| `HURT_BY_CREWMATE_PUSH` | crewLog | hurt at the {hazard} because {leader} pushed deeper. | 99 | passed first time |
| `OVERRULED_BY` | crewScreen | {leader} overruled me at the {hazard}. | 100 | passed first time |
| `OVERRULED_BY` | crewLog | overruled by {leader} at the {hazard}. | 100 | passed first time |
| `INJURED_AT_HAZARD` | crewScreen | I was hurt at the {hazard}. | 100 | passed first time |
| `INJURED_AT_HAZARD` | crewLog | hurt at the {hazard}. | 100 | passed first time |
| `PROTECTED_BY` | crewScreen | {crewmate} protected me at the {hazard}. | 97 | passed first time |
| `PROTECTED_BY` | crewLog | protected by {crewmate} at the {hazard}. | 98 | passed first time |
| `BIG_HAUL` | crewScreen | We brought back a big haul. | 95 | passed first time |
| `BIG_HAUL` | crewLog | helped bring back a big haul. | 98 | passed first time |

## What the loop caught and fixed

Each line that failed, every attempt in order. Edit size is the share of the first text that changed.

### `crew:reyes.action.push_deeper` (fixed in pass 1, edit size 0.68)

- **Shipped** (80/100, fail): “You said bring it home, Captain. Taking us further in.”
  - Violations: 2.14 W10, 2.14 T3 (minor)
    - 2.14 W10 (major, evaluator) “You said bring it home, Captain.”: Fixed text assumes the order is 'Bring it home', but a push vote can come under any order, including 'Your call'.
    - 2.14 T3 (minor, evaluator) “Taking us further in.”: It is a weak, vague statement of 'push deeper', and the vocabulary is not the GDD's action label.
  - Reason: Under 2.14 W10 and A.5, Reyes can push under 'Your call' as well, so the order reference may be false. The quote is also vague about the action itself, and a Blind Reader may not identify it.
- **Pass 1** (98/100, pass): “Push deeper. We came for this, Captain.”
  - Refiner: Removed the 'bring it home' order reference (W10) and replaced 'Taking us further in' with the GDD action 'push deeper' (T3).
  - Violations: none
  - Reason: Blunt, concrete decision addressed to the Captain, with no invented facts. It is clear that Reyes votes to push deeper, and nothing leaks beyond her trait.

### `crew:reyes.action.proceed` (fixed in pass 2, edit size 0.71)

- **Shipped** (83/100, fail): “Holding course, Captain. Carrying on as ordered.”
  - Violations: 2.14 W10, 2.14 T3 (minor)
    - 2.14 W10 (major, evaluator) “Carrying on as ordered.”: It assumes a specific order was given, but Proceed may be voted under any order, including 'Your call'.
    - 2.14 T3 (minor, evaluator) “Holding course, Captain.”: 'Holding course' sounds like a ship-navigation or no-change line, not clearly a proceed vote at a hazard.
  - Reason: 'As ordered' presumes an order that may not exist (W10). The line is also generic, so it may not read as a proceed vote at a hazard.
- **Pass 1** (84/100, fail): “Proceeding past the hazard, Captain. Normal risk.”
  - Refiner: Dropped 'as ordered' (W10) and replaced 'Holding course' with a plain statement of proceeding at the hazard (T3).
  - Violations: 2.14 T4 (minor), 2.14 G1 (minor)
    - 2.14 T4 (minor, evaluator) “Proceeding past the hazard, Captain. Normal risk.”: Reads like a system readout, not a crew member speaking; it lacks a human voice and the blunt tone is only technical.
    - 2.14 G1 (minor, evaluator) “Normal risk.”: Echoes the game's mechanic text (Risk: Normal) rather than a character's own words.
  - Reason: The action is clear and the facts are fine, but the line sounds like a report table rather than Reyes (2.14 T4). Make it spoken and blunt without restating mechanics.
- **Pass 2** (94/100, pass): “Proceed. We take what's here and keep moving, Captain.”
  - Refiner: Rewrote as a spoken, blunt decision with no mechanic echo ('Normal risk') or gerund readout (2.14 T4, G1).
  - Violations: 2.14 T3 (minor)
    - 2.14 T3 (minor, evaluator) “We take what's here and keep moving, Captain.”: The label is blunt, but the second sentence reads as explanatory and slightly soft; it adds no new fact but dilutes the direct choice.
  - Reason: Clear proceed vote, correctly addresses Captain (C2), no invented facts, fits the 80-char limit. Only a minor softness against the blunt tone (T3)..

### `crew:reyes.memory.CREWMATE_DIED_AFTER_MY_DECISION` (fixed in pass 1, edit size 0.57)

- **Shipped** (79/100, fail): “I won't push us into another loss. Not after {crewmate}.”
  - Violations: A.7, 2.14 G3 (minor)
    - A.7 (major, evaluator) “I won't push us into another loss.”: The line does not state that the crewmate died or that Reyes pushed; 'another loss' implies an earlier loss without naming it, so the memory is not clear.
    - 2.14 G3 (minor, evaluator) “Not after {crewmate}.”: This is a template, so the placeholder fills in a name. Check that the filled length stays within 80 characters.
  - Reason: The quote needs to name what is remembered (3.2). It is not blunt enough about the death, and the abort the memory adds is only implied. It is acceptable as haunted, but the fit is weak.
- **Pass 1** (97/100, pass): “Not again. Not like {crewmate}. I pushed, and they died.”
  - Refiner: Named the death and Reyes's push, in the style of the voice reference, so the memory is clear (A.7); kept short for 80 characters.
  - Violations: none
  - Reason: Haunted memory quote that names the loss and the cause (the push) and uses the {crewmate} placeholder. It matches A.7 for a death after the speaker's decision and fits Reyes's pronoun-free first-person voice.

### `crew:okafor.action.proceed` (fixed in pass 1, edit size 0.66)

- **Shipped** (84/100, fail): “On target. Continue. Try not to make it interesting.”
  - Violations: 2.14 T3 (minor), A.2 (minor)
    - 2.14 T3 (minor, evaluator) “Try not to make it interesting.”: The wry joke is about the crew or the situation, not gear or logistics, so it drifts from the dry-humor-about-gear rule (T2).
    - A.2 (minor, evaluator) “On target. Continue.”: 'On target' implies a target or navigation check that isn't in the game, and 'Continue' is a bit generic for a Proceed vote that carries no hint of normal risk or share.
  - Reason: The Proceed vote is understandable, but the humor targets the situation instead of gear (2.14 T2). 'On target' adds an unestablished element and the line is only weakly distinct from a Push vote (A.2)..
- **Pass 1** (86/100, pass): “Proceed. The drill's held this long. Let's not test it.”
  - Refiner: Aimed the dry humor at the gear and dropped 'On target' (T2, A.2), keeping a clear proceed at normal pace.
  - Violations: 2.14 W8 (minor), 2.14 G5 (minor)
    - 2.14 W8 (minor, evaluator) “The drill's held this long.”: Asserts a specific drill's condition; the line is shown at any hazard, and not all involve drills or equipment history.
    - 2.14 G5 (minor, evaluator) “The drill's held this long. Let's not test it.”: Hazard-neutral vote line that presumes a drill hazard.
  - Reason: Wry gear humor fits T2/T3, and the Proceed action is clear. The drill reference assumes a specific context, which W8/G5 discourage. Make the gear generic.

### `crew:okafor.memory.MY_DISOBEDIENCE_HURT_CREWMATE` (fixed in pass 1, edit size 0.32)

- **Shipped** (77/100, fail): “Captain's order stands. {crewmate} got hurt on my call.”
  - Violations: A.7, 2.14 W8 (minor)
    - A.7 (major, evaluator) “Captain's order stands.”: The memory is about Okafor disobeying an order and a crewmate being hurt; 'order stands' reads as a statement of authority and doesn't say he now follows the order because of that memory.
    - 2.14 W8 (minor, evaluator) “got hurt on my call”: Recalls it as a 'call' rather than disobeying the order, which blurs which memory is recalled and implies a decision not tied to disobedience.
  - Reason: The line does not make plain that the memory is about disobeying an order, so the player can't tell which strong memory changed the vote (A.7, 3.2). Tighten it to name the disobedience.
- **Pass 1** (95/100, pass): “I went against the order and {crewmate} got hurt. Not again.”
  - Refiner: Named the disobedience and the injury so the memory type is identifiable (A.7, W8), and removed the 'call' wording.
  - Violations: none
  - Reason: Haunted memory quote that names the disobedience and the injury to {crewmate}, matching A.7. It is short, plain and humane, with no invented facts.

### `crew:vasquez.memory.CREWMATE_DIED_AFTER_MY_DECISION` (fixed in pass 1, edit size 0.20)

- **Shipped** (83/100, fail): “{crewmate} died on a push I voted for. The math changed.”
  - Violations: A.7 (minor), 2.14 T3 (minor)
    - A.7 (minor, evaluator) “The math changed.”: The line says the vote changed but not what Vasquez now does; as a vote-changing quote it does not signal Abort or protecting others, which is what the memory adds.
    - 2.14 T3 (minor, evaluator) “The math changed.”: The clipped, cold phrasing reads as wry or blunt rather than haunted guilt, which is the tone label the line ships with.
  - Reason: The line recalls the right memory (death after a push Vasquez voted for), uses {crewmate}, and stays within limits. Under 2.14 T3 and A.7, 'The math changed' is vague and does not show the haunted guilt or the Abort/protect shift the memory allows.
- **Pass 1** (92/100, pass): “{crewmate} died on a push I voted for. We turn back this time.”
  - Refiner: Replaced 'The math changed' with the abort the memory adds, and removed the cold calculating phrasing (A.7, T3).
  - Violations: A.7 (minor)
    - A.7 (minor, evaluator) “We turn back this time.”: States the action outcome as a certainty and weakens the haunted memory recall; 'this time' implies earlier behavior not supplied.
  - Reason: The line recalls the loss and the push he voted for, matching A.7. The closing clause adds an implied history, which is a minor fit and world issue.

### `crew:vasquez.memory.MY_DISOBEDIENCE_HURT_CREWMATE` (fixed in pass 1, edit size 0.62)

- **Shipped** (79/100, fail): “Cheaper to follow orders than repeat what happened to {crewmate}.”
  - Violations: A.7, 2.14 W8 (minor)
    - A.7 (major, evaluator) “Cheaper to follow orders than repeat what happened to {crewmate}.”: The line never says Vasquez disobeyed or that the crewmate was hurt; 'what happened to {crewmate}' is vague, so the memory type is not identifiable.
    - 2.14 W8 (minor, evaluator) “Cheaper to follow orders”: 'Cheaper' implies a cost-based motive that the GDD does not give for this memory.
  - Reason: Under A.7, the line must describe disobeying an order and a crewmate being hurt, but 'what happened to {crewmate}' leaves both unstated. The cost-ledger framing also adds motive beyond the supplied memory (2.14 W8) and sits oddly with the haunted tone (T3).
- **Pass 1** (93/100, pass): “I ignored the order and {crewmate} got hurt. I follow it now.”
  - Refiner: Stated the disobedience and injury and dropped the 'cheaper' cost framing (A.7, W8).
  - Violations: 3.2 (minor)
    - 3.2 (minor, evaluator) “I follow it now.”: Claims a permanent change, but strong memories only apply for a limited time and in specific situations.
  - Reason: Clear disobedience memory that names the hurt {crewmate} and matches A.7. 'I follow it now' implies a permanent shift, which conflicts with 3.2 and the fading memory rule.

### `crew:kade.memory.CREWMATE_DIED_AFTER_MY_DECISION` (fixed in pass 1, edit size 0.40)

- **Shipped** (84/100, fail): “Not taking that angle again. {crewmate} didn't make it.”
  - Violations: 2.14 W8 (minor), A.7 (minor)
    - 2.14 W8 (minor, evaluator) “Not taking that angle again.”: 'That angle' invents a piloting maneuver and event detail not in the memory data.
    - A.7 (minor, evaluator) “didn't make it”: Does not tie the death to Kade's own pushing decision, so the guilt of the memory type is weak.
  - Reason: The line is haunted in tone and uses {crewmate}, but 'that angle' adds an invented specific (2.14 W8). Under A.7 the link between Kade's decision and the death is also missing.
- **Pass 1** (93/100, pass): “I pushed, and {crewmate} didn't make it. Not again.”
  - Refiner: Removed the invented 'that angle' (W8) and tied the death to Kade's own push (A.7).
  - Violations: 2.14 C4 (minor)
    - 2.14 C4 (minor, evaluator) “I pushed, and {crewmate} didn't make it.”: Kade's prior history is not established, but the memory type can arise within a run, so it is acceptable; the euphemism is slightly softer than the plain statement of death required.
  - Reason: Haunted quote that matches the memory type, with no pronoun or trait leak. T2 asks for plain statements of death, so 'didn't make it' should become 'died'.

### `hazard:cave_in.passed` (fixed in pass 1, edit size 0.45)

- **Shipped** (75/100, fail): “The crew crossed the rubble before the ceiling settled, and left the dust cloud behind with the cargo secured.”
  - Violations: A.8, 2.14 G1 (minor)
    - A.8 (major, evaluator) “left the dust cloud behind with the cargo secured”: Implies the trip is ending with the cargo secured, but another hazard may follow after a passed outcome and cargo is only returned at the end.
    - 2.14 G1 (minor, evaluator) “before the ceiling settled”: Adds an invented cause/timing for the ceiling that the setup does not establish.
  - Reason: The passed line fails its slot because it implies the mission is wrapping up with cargo secured, though more hazards may follow (A.8, 2.9). It also adds embellishing timing detail (2.14 G1, W8).
- **Pass 1** (86/100, pass): “The crew crossed the rubble and got past the cave-in.”
  - Refiner: Removed 'before the ceiling settled' (G1) and the 'left behind with cargo secured' closing implication (A.8), keeping the mission open.
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “crossed the rubble”: Invents a specific way the crew passed the hazard (crossing rubble) that the supplied state does not establish.
  - Reason: The past tense and the passed outcome are correct, and it does not send the crew home. The rubble detail is invented action under W8; keep it to the supplied state.

### `hazard:collapsing_shaft.passed` (fixed in pass 2, edit size 0.64)

- **Shipped** (75/100, fail): “The crew went down the groaning shaft and back up again before the walls closed in, and brought the cargo with them.”
  - Violations: A.8, 2.9
    - A.8 (major, evaluator) “and back up again”: Says the crew went back up, ending the trip, while another hazard may follow and cargo is only returned at the end.
    - 2.9 (major, evaluator) “brought the cargo with them”: Implies the cargo is already brought back, though the shuttle may continue to another hazard.
  - Reason: The passed line closes the trip and delivers cargo, which fails its slot because another hazard may follow (A.8, 2.9). Keep it to the shaft being crossed.
- **Pass 1** (80/100, fail): “The crew went down the groaning shaft and got past the collapsing shaft.”
  - Refiner: Removed 'back up again' and the cargo-returned claim (A.8, 2.9) so the mission stays open for the next hazard.
  - Violations: 2.14 W8 (minor), 2.14 G1 (minor)
    - 2.14 W8 (minor, evaluator) “went down the groaning shaft”: Invents the crew's movement and a sensory detail not in the supplied state.
    - 2.14 G1 (minor, evaluator) “got past the collapsing shaft”: Repeats the hazard name awkwardly after the shaft was already named, so it reads as clumsy.
  - Reason: The outcome is passed and in past tense, and it does not send the crew home. The invented descent (W8) and the redundant naming (G1) weaken it.
- **Pass 2** (100/100, pass): “The crew got past the collapsing shaft.”
  - Refiner: Removed the invented descent and groaning detail and named the hazard once (2.14 W8, G1).
  - Violations: none
  - Reason: Neutral past-tense report naming the hazard; it doesn't send the crew home, so it is safe when another hazard follows (A.8). No violations.

### `hazard:collapsing_shaft.aborted` (fixed in pass 1, edit size 0.43)

- **Shipped** (81/100, fail): “The crew stepped back from the bowing supports and climbed away from the shaft, and the shuttle turned for home.”
  - Violations: 2.9, 2.14 G1 (minor), 2.14 G3 (minor)
    - 2.9 (major, evaluator) “and the shuttle turned for home”: Abort outcome says nothing about keeping the cargo already collected, and the line stops at the shuttle turning back; the slot job also asks for keeping cargo.
    - 2.14 G1 (minor, evaluator) “stepped back from the bowing supports”: Adds an invented detail (bowing supports) not supplied; it is a collapse-warning observation not in the hazard state.
    - 2.14 G3 (minor, evaluator) “climbed away from the shaft”: Describes two movements before the turn-back, so the line is wordy and less like an operational report.
  - Reason: The aborted line omits that the crew keep their collected cargo, so it only half does the slot's job (2.9, A.8). The 'bowing supports' detail embellishes beyond the GDD (G1); tighten to plain, neutral reporting.
- **Pass 1** (99/100, pass): “The crew turned back at the collapsing shaft, and the shuttle returned with what they had already collected.”
  - Refiner: Removed the invented 'bowing supports' and the extra climbing action, and stated that the crew kept their collected cargo (2.9, G1).
  - Violations: none
  - Reason: Neutral past-tense report. It says they turned back and the shuttle returned with what was already collected, which matches the abort rule (2.9, A.2). No violations.

### `hazard:drill_failure.passed` (fixed in pass 1, edit size 0.34)

- **Shipped** (85/100, fail): “The crew freed the jammed bit, got the drill turning again and finished the cut. The cargo was loaded.”
  - Violations: 2.9, 2.14 G5 (minor)
    - 2.9 (major, evaluator) “The cargo was loaded.”: Implies cargo for the whole mission is secured; actually only this hazard's share is collected and another hazard may follow, and it implies the mission is wrapping up.
    - 2.14 G5 (minor, evaluator) “finished the cut”: Implies a completed task that could close the planet; it reads as the work ending rather than a hazard passed with more to come.
  - Reason: The 'cargo was loaded' ending reads as final and conflicts with the possibility of a second hazard (A.8, 2.9). Reword so it states only that this hazard was passed and its share collected.
- **Pass 1** (95/100, pass): “The crew freed the jammed bit and got the drill turning again. They got past the drill failure and collected this hazard's share.”
  - Refiner: Replaced 'finished the cut' and 'The cargo was loaded' with getting past the hazard and collecting only its share, so no ending is implied (2.9, G5).
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “freed the jammed bit and got the drill turning again”: This invents a specific cause and action (a jammed bit freed) that the GDD does not establish.
  - Reason: The passed line stays open for a following hazard and is neutral in tone. The jammed-bit detail is invented specificity (W8), though sensory detail about an existing hazard is allowed. The last sentence also restates the first.

### `hazard:drill_failure.failed` (fixed in pass 1, edit size 0.54)

- **Shipped** (78/100, fail): “The drill tore loose from its mount. {crewmate} was struck by the flying housing and hurt, and the cut was abandoned.”
  - Violations: 2.14 G1 (minor), 2.9
    - 2.14 G1 (minor, evaluator) “struck by the flying housing”: Invents a specific injury mechanism and mildly graphic detail beyond the supplied state.
    - 2.9 (major, evaluator) “the cut was abandoned”: Does not say the shuttle comes home with what it already had; only this hazard's share is lost, and 'abandoned' leaves the outcome unclear.
  - Reason: The line fails to convey the 2.9 consequence (share lost, shuttle returns with prior cargo). The flying-housing detail invents a mechanism (W8, T2); keep injuries plain.
- **Pass 1** (100/100, pass): “The drill failed. {crewmate} was hurt, the hazard's share was lost, and the shuttle returned with what it already carried.”
  - Refiner: Removed the invented flying-housing injury and 'abandoned', and stated the lost share and the shuttle returning with prior cargo (G1, 2.9).
  - Violations: none
  - Reason: The line is past tense and plain. It says the injury, loses only this hazard's share, and the shuttle returns with what it already carried, as 2.9 and A.3 require. The placeholder is used correctly.

### `hazard:drill_failure.aborted` (fixed in pass 1, edit size 0.39)

- **Shipped** (87/100, fail): “The crew left the stalled drill where it sat, packed up their tools and returned to the shuttle.”
  - Violations: 2.9, 2.14 G5 (minor)
    - 2.9 (major, evaluator) “returned to the shuttle”: Does not say the crew keep what they already collected; the slot job requires that.
    - 2.14 G5 (minor, evaluator) “packed up their tools”: Describes an extra action that adds nothing about the outcome.
  - Reason: The abort line omits that cargo already collected is kept (2.9, A.2), which the slot requires. Otherwise neutral and in past tense.
- **Pass 1** (100/100, pass): “The crew left the stalled drill and returned to the shuttle, keeping what they had already collected.”
  - Refiner: Dropped the packing-tools detail and added that they kept their collected cargo (2.9, G5).
  - Violations: none
  - Reason: The line gives a plain past-tense report of turning back and keeping what was collected. The drill is generic work gear (G5). No violations.

### `hazard:burrowing_predators.aborted` (fixed in pass 1, edit size 0.29)

- **Shipped** (88/100, fail): “The crew backed away from the rippling ground, kept to solid rock and returned to the shuttle.”
  - Violations: 2.9
    - 2.9 (major, evaluator) “returned to the shuttle”: Does not say the crew keep what they already collected, which the slot job requires.
  - Reason: The abort line omits that collected cargo is kept (2.9, A.2). Tone and tense are right.
- **Pass 1** (98/100, pass): “The crew backed away from the rippling ground and returned to the shuttle, keeping what they had already collected.”
  - Refiner: Added that the crew kept what they had already collected (2.9).
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “rippling ground”: The sensory detail adds a description of how the predators appear that the GDD does not establish, though it is plausible for an existing hazard.
  - Reason: The line is a neutral past-tense abort report that matches the slot. The rippling-ground image is minor illustrative detail within W8 limits.

### `hazard:swarm_nest.passed` (fixed in pass 1, edit size 0.55)

- **Shipped** (80/100, fail): “The crew passed the nest slowly and kept their distance. The swarm stayed on its mound, and the cargo was collected.”
  - Violations: A.8, 2.14 G1 (minor)
    - A.8 (major, evaluator) “and the cargo was collected”: A passed line is shown at every hazard; on a 2-hazard planet only this hazard's share is collected, so saying 'the cargo was collected' implies the whole haul and an ending to the mission.
    - 2.14 G1 (minor, evaluator) “slowly and kept their distance”: Invents a specific manner of passing (slow, distant) that the supplied state does not record.
  - Reason: Fails its slot: 'the cargo was collected' reads as the whole mission's haul and closure, violating the A.8 passed-line constraint. The invented method of passing is a minor G1 issue.  Rest of the line is clean.
- **Pass 1** (99/100, pass): “The crew got past the swarm nest and collected this hazard's share.”
  - Refiner: Removed the invented manner of passing and the whole-haul 'cargo was collected' wording, keeping only this hazard's share (A.8, G1).
  - Violations: none
  - Reason: Neutral past-tense line that does not end the mission, so another hazard can follow. No violations.

### `hazard:swarm_nest.failed` (fixed in pass 1, edit size 0.36)

- **Shipped** (79/100, fail): “The nest burst into a roaring cloud. {crewmate} was swarmed and stung, and the crew ran for the shuttle.”
  - Violations: 2.9, 2.14 T1 (minor), 2.14 T2 (minor)
    - 2.9 (major, evaluator) “the crew ran for the shuttle”: 'ran' conveys frantic flight; the outcome only needs to say the shuttle comes home, and the failed line must not suggest more than that this hazard's share is lost.
    - 2.14 T1 (minor, evaluator) “The nest burst into a roaring cloud.”: Dramatic phrasing leans frantic rather than neutral operational report.
    - 2.14 T2 (minor, evaluator) “swarmed and stung”: Describes injury with extra detail beyond plain statement.
  - Reason: Mostly fits the failed slot with {crewmate} hurt, but 'ran for the shuttle' and 'roaring cloud' push the tone toward frantic (T1) against a neutral report (G1). Keep injuries plain per T2.
- **Pass 1** (95/100, pass): “The nest reacted. {crewmate} was hurt, this hazard's share was lost, and the crew returned to the shuttle.”
  - Refiner: Replaced the dramatic 'roaring cloud', 'swarmed and stung' and 'ran' with plain wording, and added the lost share (2.9, T1, T2).
  - Violations: 2.14 G1 (minor)
    - 2.14 G1 (minor, evaluator) “The nest reacted.”: It is vague and implies an intent or cause for the failure that the report does not state, and it does not say the crew failed the hazard.
  - Reason: The outcome fields are all present: injury, share lost, and the crew returning. The opening sentence is vague (G1) and does not clearly state failure, which weakens the player's read of what happened.

### `hazard:territorial_beast.passed` (fixed in pass 1, edit size 0.67)

- **Shipped** (79/100, fail): “The beast tracked the crew but never charged. They crossed its ground at a steady pace and reached the cargo.”
  - Violations: A.8, 2.14 G1 (minor)
    - A.8 (major, evaluator) “and reached the cargo”: Implies the crew reached the planet's cargo/end of mission, but another hazard may follow after a passed hazard.
    - 2.14 G1 (minor, evaluator) “tracked the crew but never charged”: Attributes intent-like behavior to the beast beyond the supplied state.
  - Reason: A passed line cannot imply the crew reached the cargo or finished (A.8); this fails the slot. Minor invented behavior detail (G1).
- **Pass 1** (99/100, pass): “The crew got past the territorial beast and collected this hazard's share.”
  - Refiner: Removed the beast's invented behavior and 'reached the cargo', ending on getting past the hazard (A.8, G1).
  - Violations: none
  - Reason: The line is a neutral past-tense report that leaves room for a following hazard. No violations.

### `hazard:radiation_spike.passed` (fixed in pass 1, edit size 0.72)

- **Shipped** (79/100, fail): “The crew timed their moves between surges, kept their suits sealed and gathered the cargo before the counters climbed again.”
  - Violations: A.8, 2.14 G5 (minor)
    - A.8 (major, evaluator) “gathered the cargo before the counters climbed again”: Implies the cargo is gathered and the work finished though another hazard may follow; passed line should not close the mission.
    - 2.14 G5 (minor, evaluator) “timed their moves between surges, kept their suits sealed”: Invents a specific method of getting past, which is not supplied state and fits a particular approach.
  - Reason: The passed line implies the cargo is gathered, breaking the A.8 constraint that another hazard may follow. The invented method is minor (G1/G5).
- **Pass 1** (99/100, pass): “The crew got past the radiation spike and collected this hazard's share.”
  - Refiner: Removed the invented method and the cargo-gathering closure, stating only the outcome (A.8, G5).
  - Violations: none
  - Reason: A neutral past-tense report that leaves room for a following hazard. No violations.

### `hazard:radiation_spike.aborted` (fixed in pass 1, edit size 0.40)

- **Shipped** (78/100, fail): “The crew turned back as the counters rattled, sealed their suits and returned to the shuttle.”
  - Violations: A.7, 2.14 W8 (minor), 2.14 G5 (minor)
    - A.7 (major, evaluator) “as the counters rattled”: The line doesn't convey the abort slot cleanly: counters rattling is a vague cue, and an abort doesn't say the crew keep their cargo or end the mission.
    - 2.14 W8 (minor, evaluator) “sealed their suits”: Adds an unsupplied action and detail that goes past illustrating the hazard.
    - 2.14 G5 (minor, evaluator) “sealed their suits”: Suit sealing is acceptable generic gear, but it is padding rather than outcome info.
  - Reason: The line never names or clearly evokes a radiation spike; "counters rattled" is ambiguous, so a Blind Reader may not place the hazard (A.7/fit). Trim the extra invented action (W8) and keep it a plain past-tense report that the crew turned back.
- **Pass 1** (100/100, pass): “The crew turned back at the radiation spike and returned to the shuttle, keeping what they had already collected.”
  - Refiner: Named the radiation spike, dropped the suit-sealing action, and added that collected cargo was kept (A.7, W8, G5).
  - Violations: none
  - Reason: A plain past-tense report of turning back, returning, and keeping the collected cargo, matching the abort rule (2.9). No violations.

### `hazard:acid_storm.passed` (fixed in pass 1, edit size 0.27)

- **Shipped** (76/100, fail): “The crew crossed between the heaviest bands of rain, kept their suits covered and got the cargo aboard.”
  - Violations: 2.9, 2.14 G5 (minor)
    - 2.9 (major, evaluator) “got the cargo aboard”: A passed line can be followed by another hazard, so loading cargo aboard implies the mission is wrapping up, and cargo is only collected as hazard shares.
    - 2.14 G5 (minor, evaluator) “kept their suits covered”: Suit cover detail is generic gear but adds an action not needed for outcome.
  - Reason: The passed line implies finishing with cargo aboard, which clashes with a second hazard possibly following (A.8, 2.9). Remove the loading/cargo-aboard ending and keep it as getting past the acid storm.
- **Pass 1** (93/100, pass): “The crew crossed between the heaviest bands of rain and got past the acid storm.”
  - Refiner: Removed the suits and cargo-aboard ending so the line only reports getting past the storm (2.9, A.8, 2.14 G5).
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “crossed between the heaviest bands of rain”: Adds a specific detail about how the crew got past (bands of rain) that the GDD does not establish.
  - Reason: The line is a neutral past-tense report and does not send the crew home. Under 2.14 W8, the "heaviest bands of rain" crossing is a small invented maneuver; keep the detail to the hazard itself. Otherwise it clearly reads as a passed acid storm.

### `hazard:fuel_vent_eruption.passed` (fixed in pass 1, edit size 0.22)

- **Shipped** (76/100, fail): “The crew waited out the first jets, crossed while the vents quieted and took the cargo before pressure built again.”
  - Violations: 2.9, A.8 (minor)
    - 2.9 (major, evaluator) “took the cargo”: Cargo is earned per hazard share, and the line implies the whole job done; a second hazard may follow.
    - A.8 (minor, evaluator) “before pressure built again”: Adds an unsupported cause and timing about pressure cycles for the vents.
  - Reason: Taking the cargo and the pressure-timing clause imply finishing and invent vent behavior (W8, A.8). Keep it to a plain past-tense pass of the hazard.
- **Pass 1** (92/100, pass): “The crew waited out the first jets, crossed while the vents quieted and got past the eruption.”
  - Refiner: Replaced the cargo-taking and pressure-cycle clauses with getting past the eruption (2.9, A.8).
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “waited out the first jets, crossed while the vents quieted”: Invents a tactic (waiting, crossing during a lull) and an event sequence not in the GDD.
  - Reason: The line is a neutral past-tense report and does not send the crew home. Under 2.14 W8, the waiting and crossing sequence is invented procedure, and "first jets" implies a timeline of the eruption. Trim it to the hazard and the result.

### `hazard:rich_deep_vein.passed` (fixed in pass 1, edit size 0.43)

- **Shipped** (75/100, fail): “The crew cut into the glittering vein, loaded what they took and returned to the shuttle.”
  - Violations: 2.14 G6, 2.14 G5 (minor)
    - 2.14 G6 (major, evaluator) “returned to the shuttle”: Sends the crew back to the shuttle after a passed hazard, but another hazard may follow on the same planet (A.8).
    - 2.14 G5 (minor, evaluator) “glittering vein”: Decorative adjective adds sensory detail that is not tied to an existing hazard fact and weakens the neutral report tone.
  - Reason: The passed line says the crew returned to the shuttle, which breaks A.8 and 2.9 because a second hazard may follow on the same planet. Drop the return and keep it as a passed-hazard report (2.14 G1)..
- **Pass 1** (88/100, pass): “The crew cut into the vein and got past it with the share it held.”
  - Refiner: Dropped 'glittering' and the return to the shuttle; ends on getting past the vein (A.8, 2.14 G5).
  - Violations: 2.9 (minor), 2.14 G5 (minor)
    - 2.9 (minor, evaluator) “with the share it held”: Vague wording; the share is only collected by getting past, and the phrasing is unclear and implies the vein held a share to be taken.
    - 2.14 G5 (minor, evaluator) “cut into the vein”: Implies a cutting action that suggests specific tools or class work, and the hazard text is shown regardless of whether a Push or Proceed was chosen.
  - Reason: Past tense and a neutral report, with no crew sent home. The phrase "with the share it held" is awkward and unclear to the player (2.9), and "cut into the vein" implies a specific action that may not match a Proceed. Make the cargo statement plain and the action generic (G5).

### `hazard:rich_deep_vein.failed` (fixed in pass 2, edit size 0.40)

- **Shipped** (82/100, fail): “The crew went deeper along the seam and the rock gave way. {crewmate} was hurt in the fall, and the haul was lost.”
  - Violations: 2.9, 2.14 W8 (minor)
    - 2.9 (major, evaluator) “and the haul was lost”: Says the whole haul was lost, but a failure loses only this hazard's share and the crew keep earlier cargo.
    - 2.14 W8 (minor, evaluator) “the rock gave way”: Invents a cave-in-style cause for an Opportunity hazard that has no stated failure mechanism.
  - Reason: 'The haul was lost' contradicts 2.9 and A.3: only the hazard's share is lost. The rock-collapse cause is invented detail (2.14 W8) that blurs the Opportunity category with Structural.
- **Pass 1** (83/100, fail): “The crew went deeper along the seam and the push failed. {crewmate} was hurt, and the vein's share was lost.”
  - Refiner: Replaced 'the rock gave way' with 'the push failed' and limited the loss to the vein's share (W8, 2.9).
  - Violations: A.2
    - A.2 (major, evaluator) “went deeper along the seam and the push failed”: Says the crew pushed deeper; at an Opportunity hazard failure can occur after Push or Proceed? Per 2.7, Proceed passes without a check, so a failure does imply a push, but the line is shown whoever acts, and the hazard text must not assume the action.
  - Reason: The line states the injury and loss of this hazard's share only, which fits 2.9. Per 2.7, proceeding at an Opportunity hazard passes with no check, so failure only follows a push and the line is not wrong, but it adds the invented "seam" (W8). Because it pins the action, the player gets a redundant cause; keep to the outcome.
- **Pass 2** (100/100, pass): “The crew failed to get past the rich deep vein. {crewmate} was hurt, and the vein's share of the cargo was lost.”
  - Refiner: Removed the push wording and invented seam so the text does not assume an action (A.2, W8).
  - Violations: none
  - Reason: Past tense, plain injury (T2), includes {crewmate}, and says only the vein's share was lost, consistent with 2.9/A.3. No weapons or class-specific content (G5).

### `hazard:derelict_cargo_pod.setup` (fixed in pass 1, edit size 0.30)

- **Shipped** (77/100, fail): “A battered cargo pod lies half sunk in the ground. Its hatch hangs open at an angle and its markings are scraped and faded.”
  - Violations: 2.14 W8 (minor), 2.14 G3 (minor)
    - 2.14 W8 (minor, evaluator) “its markings are scraped and faded”: Adds markings detail about a derelict whose origin is unknown, suggesting a history.
    - 2.14 G3 (minor, evaluator) “A battered cargo pod lies half sunk in the ground. Its hatch hangs open at an angle and its markings are scraped and faded.”: Two sentences with extra details; borderline wordy for a setup line.
  - Reason: Present tense setup works and avoids assigning a cause (C5), but the faded markings and open hatch add invented detail (W8). Trim the decorative specifics.
- **Pass 1** (89/100, pass): “A battered cargo pod lies half sunk in the ground, its hatch hanging open.”
  - Refiner: Trimmed to one sentence and removed the markings detail (W8, G3).
  - Violations: 2.14 W8 (minor), 2.14 C5 (minor)
    - 2.14 W8 (minor, evaluator) “half sunk in the ground, its hatch hanging open”: Adds physical detail about the pod; the GDD gives no description, though sensory detail may illustrate existing hazards.
    - 2.14 C5 (minor, evaluator) “A battered cargo pod”: Hints at damage whose cause is unknown, which edges toward implying a wreck history.
  - Reason: The present-tense setup is a clear report of what the crew find and fits the slot. The "battered" and "half sunk" details lean toward implied history (C5, W8) but stay within sensory illustration. Soften if the developer wants strictness.

### `hazard:derelict_cargo_pod.passed` (fixed in pass 1, edit size 0.43)

- **Shipped** (91/100, fail): “The crew pried the pod open, hauled out its contents and carried them to the shuttle.”
  - Violations: 2.14 G5 (minor), A.8
    - 2.14 G5 (minor, evaluator) “pried the pod open”: Conflicts with the setup where the hatch is already open; 'pried' implies a tool action not necessarily generic.
    - A.8 (major, evaluator) “carried them to the shuttle”: Carrying cargo to the shuttle implies the mission is ending, but another hazard may follow after a passed hazard.
  - Reason: Passed lines cannot send the crew to the shuttle because another hazard may follow (A.8). Loading cargo at the shuttle implies the trip ended.
- **Pass 1** (95/100, pass): “The crew opened the pod and recovered its contents.”
  - Refiner: Used 'opened' instead of 'pried' and removed carrying cargo to the shuttle (G5, A.8).
  - Violations: none
  - Reason: Neutral past-tense report that does not send the crew home or back to the shuttle. It clearly marks the pod as passed. No rule is broken.

### `hazard:derelict_cargo_pod.failed` (fixed in pass 2, edit size 0.47)

- **Shipped** (79/100, fail): “The pod shifted as the crew dug deeper into it. {crewmate} was caught by the falling plating and hurt, and the cargo was lost.”
  - Violations: 2.9, 2.14 W8 (minor)
    - 2.9 (major, evaluator) “and the cargo was lost”: Implies all cargo was lost; a failure loses only this hazard's share.
    - 2.14 W8 (minor, evaluator) “falling plating”: Invents a specific injury mechanism for an Opportunity hazard.
  - Reason: 'The cargo was lost' contradicts 2.9 and A.3 because earlier cargo is kept. The falling-plating injury mechanism is invented (W8).
- **Pass 1** (86/100, fail): “The crew dug deeper into the pod and the attempt failed. {crewmate} was hurt, and the pod's share of the cargo was lost.”
  - Refiner: Removed the falling-plating mechanism and limited the loss to the pod's share (W8, 2.9).
  - Violations: A.2
    - A.2 (major, evaluator) “dug deeper into the pod and the attempt failed”: Describes a push ("deeper") that a failure at an Opportunity hazard follows, and invents digging into a pod, an action not in the GDD.
  - Reason: The injury and loss of only the pod's share is right (2.9, A.3). The "dug deeper" wording invents an action and bakes in a push (W8); say simply that the crew failed at the pod.
- **Pass 2** (100/100, pass): “The crew failed to get past the derelict cargo pod. {crewmate} was hurt, and the pod's share of the cargo was lost.”
  - Refiner: Removed 'dug deeper' so no action is assumed or invented (A.2, W8).
  - Violations: none
  - Reason: Neutral past-tense outcome with {crewmate} and only the pod's share lost, matching 2.9 and A.3. No invented facts or numbers.

### `hazard:storm_tracking_beacon.setup` (fixed in pass 1, edit size 0.49)

- **Shipped** (73/100, fail): “A storm-tracking beacon stands on a ridge, its lamp blinking. Its antenna turns slowly, and a faint tone repeats from the casing.”
  - Violations: 2.14 W2 (minor), 2.14 W8 (minor)
    - 2.14 W2 (minor, evaluator) “a faint tone repeats from the casing”: The tone is invented beacon behavior and suggests signaling, which may imply storm awareness.
    - 2.14 W8 (minor, evaluator) “its lamp blinking. Its antenna turns slowly”: Multiple invented mechanical details (lamp, antenna, ridge).
  - Reason: Present tense setup works, but extra invented beacon behavior (lamp, antenna, tone) goes beyond the GDD (W8) and hints at function (W2).
- **Pass 1** (95/100, pass): “A human-built storm-tracking beacon stands on the ground ahead of the crew.”
  - Refiner: Removed the lamp, antenna, tone and ridge details, leaving one plain observation (W2, W8).
  - Violations: none
  - Reason: The present-tense setup states what the crew find and agrees with W4 (human-built beacons). It shows no weapons, no invented causes and no action only one class would do. The line is clear and fits its slot.

### `hazard:storm_tracking_beacon.passed` (fixed in pass 1, edit size 0.47)

- **Shipped** (69/100, fail): “The beacon's dish kept turning as the crew worked at its base. They loaded the cargo and walked back.”
  - Violations: A.8, 2.14 G6 (minor)
    - A.8 (major, evaluator) “They loaded the cargo and walked back.”: Walking back implies the mission is ending though another hazard may follow a passed hazard.
    - 2.14 G6 (minor, evaluator) “The beacon's dish kept turning”: Says dish while setup said antenna; also neither confirms the storm delay effect; inconsistent invented part.
  - Reason: The passed line sends the crew back, breaking A.8 and 2.9. The dish/antenna mismatch is also an invented-detail inconsistency (W8).
- **Pass 1** (91/100, pass): “The crew worked at the base of the beacon and got past it.”
  - Refiner: Removed the dish and the walking back, ending on getting past the beacon (A.8, G6).
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “worked at the base of the beacon”: Invents a specific action and location detail not in the GDD.
  - Reason: Past tense and neutral, and it does not send the crew home. The "base of the beacon" work is invented procedure (W8), and the line does not hint at the storm delay that the GDD ties to passing it.

### `hazard:storm_tracking_beacon.aborted` (fixed in pass 1, edit size 0.48)

- **Shipped** (82/100, fail): “The crew left the blinking beacon on its ridge and walked back to the shuttle.”
  - Violations: A.8, 2.14 G1 (minor)
    - A.8 (major, evaluator) “walked back to the shuttle”: The line implies they were on foot and returning to the shuttle, not the shuttle turning back; it also never states that they keep what they collected.
    - 2.14 G1 (minor, evaluator) “blinking beacon on its ridge”: The blinking and the ridge are invented scenery that the GDD does not support.
  - Reason: The line fails its slot (A.8/2.9): an abort ends the mission with the shuttle turning back and the collected cargo kept, and the line shows neither clearly. It also adds invented scenery (G1/W8)..
- **Pass 1** (96/100, pass): “The crew turned the shuttle back at the storm-tracking beacon and kept what they had already collected.”
  - Refiner: Says the shuttle turned back and the collected cargo was kept, and dropped the blinking and the ridge (A.8, G1).
  - Violations: none
  - Reason: Clear past-tense report of an Abort with cargo kept, matching 2.9 and A.2. It uses the term shuttle and states only supplied state. No violations.

### `event:E1.intro` (fixed in pass 1, edit size 0.57)

- **Shipped** (75/100, fail): “A distress beacon pulses on the long-range board. It leads to a mining rig adrift and dark, its work lamps out. Wayfarer can answer the call, strip the rig, or hold its course.”
  - Violations: 2.14 W6 (minor), 2.14 W8, 2.14 G2 (minor)
    - 2.14 W6 (minor, evaluator) “Wayfarer can answer the call, strip the rig, or hold its course.”: The sentence is fine on naming, but "hold its course" is not a stated option and "strip" differs from the salvage label.
    - 2.14 W8 (major, evaluator) “a mining rig adrift and dark, its work lamps out”: This invents the rig's state (adrift, dark, lamps out) and implies it is empty, which conflicts with the stranded miners the title names.
    - 2.14 G2 (minor, evaluator) “pulses on the long-range board”: A long-range board is an invented piece of equipment or room.
  - Reason: The intro invents the rig's condition (W8) and omits the stranded miners that the event is about. The effects of the choices are stated loosely rather than matching the labels.
- **Pass 1** (85/100, pass): “A distress beacon signal comes in from stranded miners. A wrecked rig lies near the signal. The crew can rescue them, salvage the wrecked rig, or ignore it.”
  - Refiner: Removed invented rig condition and 'long-range board' (W8), and matched the choice wording to the labels.
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “A wrecked rig lies near the signal.”: States a location relationship between the rig and the signal that the GDD does not establish.
  - Reason: The intro is mostly a neutral report that lists the choices. Under 2.14 W8, the rig's position near the signal is invented detail. Remove it. 

### `event:E1.A.result` (fixed in pass 2, edit size 0.49)

- **Shipped** (81/100, fail): “The rescue went through. Kade, a pilot, boarded Wayfarer and took a place with the crew while the storm's arrival slipped sooner.”
  - Violations: 2.14 W1 (minor), 2.14 W8 (minor), 2.14 G6 (minor)
    - 2.14 W1 (minor, evaluator) “The rescue went through.”: It does not mention the miners being saved, and W1 says the other miners are not mentioned again after rescue.
    - 2.14 W8 (minor, evaluator) “took a place with the crew”: This is redundant with "boarded" and adds nothing supported.
    - 2.14 G6 (minor, evaluator) “while the storm's arrival slipped sooner”: "Slipped sooner" is awkward phrasing; the GDD frames it as the arrival moving sooner.
  - Reason: The line conveys Kade joining and the storm moving sooner without numbers, which fits the slot. It has minor word-level problems (G6, W1).
- **Pass 1** (83/100, fail): “Kade, a pilot, joined the crew. The storm's arrival moved sooner.”
  - Refiner: Trimmed padding and the vague rescue clause, and used 'moved sooner' phrasing (W1, W8, G6).
  - Violations: 2.14 W8 (minor), 2.14 W1 (minor)
    - 2.14 W8 (minor, evaluator) “a pilot”: The recruit's class is a GDD fact, but it was added to the result line even though the line only needs to say what happened.
    - 2.14 W1 (minor, evaluator) “Kade, a pilot, joined the crew.”: The line does not mention the other miners, so their fate stays unstated, which is acceptable under C5. No violation beyond the extra class detail.
  - Reason: The line states what happened without numbers and uses the correct storm-timing phrasing (G6). The added class detail is unnecessary but not false. 
- **Pass 2** (100/100, pass): “Kade joined the crew. The storm's arrival moved sooner.”
  - Refiner: Dropped the unneeded class detail 'a pilot' (2.14 W8).
  - Violations: none
  - Reason: States Kade joining and the storm's arrival moving sooner, per G6, without numbers and without saying the storm arrives. Matches the A.10 effects.

### `event:E1.B.result` (fixed in pass 2, edit size 0.35)

- **Shipped** (84/100, fail): “Crew in suits worked the rig's frame with cutters and drills, and ore came back aboard in loads. The storm's arrival moved sooner.”
  - Violations: 2.14 W8 (minor), 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “with cutters and drills”: The GDD names generic gear (tools, drills), but cutters are invented.
    - 2.14 W8 (minor, evaluator) “worked the rig's frame”: The frame is an invented detail.
  - Reason: The line meets the slot, with ore gained and the storm's arrival moving sooner, and no numbers. It adds small invented specifics (W8).
- **Pass 1** (83/100, fail): “The crew salvaged the wrecked rig with tools and drills, and ore came back aboard. The storm's arrival moved sooner.”
  - Refiner: Removed invented cutters and rig frame; kept only generic gear (W8).
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “with tools and drills”: Invents the method used to salvage the rig; the GDD only gives the outcome.
  - Reason: The outcome and the timing phrase are correct (G6, G4). The salvage method with tools and drills adds detail beyond the supplied facts under W8. 
- **Pass 2** (97/100, pass): “The crew salvaged the wrecked rig, and ore came aboard. The storm's arrival moved sooner.”
  - Refiner: Removed the invented salvage method 'with tools and drills' (2.14 W8).
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “and ore came aboard”: Mildly embellishes the salvage outcome beyond the effect (+80 ore), though it is plausible sensory restating.
  - Reason: Accurate to the effects with no numbers and correct storm timing wording (G6). Minor embellishment in the ore phrasing (W8).

### `event:E1.C.result` (fixed in pass 2, edit size 0.54)

- **Shipped** (83/100, fail): “The crew left the beacon unanswered. Wayfarer held its course, and the signal faded from the board.”
  - Violations: 2.14 W8 (minor), 2.14 C5 (minor)
    - 2.14 W8 (minor, evaluator) “the signal faded from the board”: The signal fading is an invented outcome, and the choice is meant to have no effect.
    - 2.14 C5 (minor, evaluator) “left the beacon unanswered”: This is acceptable, but it ignores that the fate of the unrescued stays unstated; the fading signal edges toward implying it.
  - Reason: Mostly fits the Ignore slot, but the fading signal adds an invented outcome (W8) and edges toward the fate of the unrescued (C5).
- **Pass 1** (83/100, fail): “The crew left the beacon unanswered. The ship held its course.”
  - Refiner: Removed the invented fading signal (W8, C5) and the 'Wayfarer held its course' wording.
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “The ship held its course.”: Adds an outcome claim (the ship held course) that the GDD does not state; the choice only has no effect.
  - Reason: The result correctly conveys no effect. "Held its course" is a small invented outcome under W8. Keep it to the ignored beacon. 
- **Pass 2** (98/100, pass): “The crew ignored the beacon, and nothing changed.”
  - Refiner: Removed the invented 'held its course' outcome; says only nothing changed (2.14 W8).
  - Violations: 2.14 G1 (minor)
    - 2.14 G1 (minor, evaluator) “and nothing changed”: Slightly vague about what remains of the beacon situation, but it reflects the 'No effect' result and avoids stating the fate of the miners.
  - Reason: Correctly leaves the miners' fate unstated (C5) and matches the no-effect choice. Only a minor looseness in the closing clause.

### `event:E2.intro` (fixed in pass 1, edit size 0.43)

- **Shipped** (75/100, fail): “The wreck of a medical frigate drifts across the scanner, silent and unpowered. Its corridors show black through the torn hull. The crew can search it, salvage supplies, or move on.”
  - Violations: 2.14 C5, 2.14 W8, 2.14 G4 (minor)
    - 2.14 C5 (major, evaluator) “silent and unpowered”: It describes the wreck's state in a way that hints at a cause, and unpowered is an invented fact.
    - 2.14 W8 (major, evaluator) “Its corridors show black through the torn hull.”: The torn hull and corridors are invented detail.
    - 2.14 G4 (minor, evaluator) “salvage supplies”: This does not match the label "Take its supplies", and the choices are not clearly mapped.
  - Reason: The intro invents the wreck's condition and interior (W8, C5), and drifting implies a cause. The choices should follow the labels.
- **Pass 1** (92/100, pass): “The wreck of a medical frigate lies ahead. The crew can search the wreck, take its supplies, or ignore it.”
  - Refiner: Removed invented wreck condition, hull and corridor detail (C5, W8) and used the label wording (G4).
  - Violations: none
  - Reason: The line is a neutral report that lists the choices without adding causes or outcomes. It stays within the GDD facts (C4, C5).

### `event:E2.A.result` (fixed in pass 1, edit size 0.26)

- **Shipped** (79/100, fail): “The search ran deep into the wreck. Mira, a medic from the frigate, came back with the crew and took a place aboard Wayfarer. The storm's arrival moved sooner.”
  - Violations: 2.14 W8 (minor), 2.14 W8 (minor), 2.14 C5 (minor)
    - 2.14 W8 (minor, evaluator) “The search ran deep into the wreck.”: This invents the search's depth and course.
    - 2.14 W8 (minor, evaluator) “came back with the crew”: This implies Mira was found aboard and returned with the search party, an invented encounter.
    - 2.14 C5 (minor, evaluator) “from the frigate”: The GDD establishes this, so it is fine, but "took a place aboard" adds nothing.
  - Reason: The result communicates the join and the storm moving sooner, with no numbers. Search details are invented (W8).
- **Pass 1** (95/100, pass): “The crew searched the wreck. Mira, a medic from the frigate, joined the crew. The storm's arrival moved sooner.”
  - Refiner: Removed invented search depth, the implied encounter and padding (W8, C5).
  - Violations: none
  - Reason: The line states plainly what happened, names Mira as a medic from the frigate (C4), and uses the correct storm-timing phrasing (G6). It has no numbers.

### `event:E3.intro` (fixed in pass 1, edit size 0.50)

- **Shipped** (82/100, fail): “An ion current crosses Wayfarer's path, crackling against the hull and sending static across the instruments. The crew can ride it, or hold the present heading.”
  - Violations: 2.14 W8 (minor), 2.14 W6 (minor)
    - 2.14 W8 (minor, evaluator) “crackling against the hull and sending static across the instruments”: Sensory detail goes beyond the GDD's ion current and implies effects on instruments.
    - 2.14 W6 (minor, evaluator) “The crew can ride it, or hold the present heading.”: The choice wording does not match the labels Ride the current and Stay on course.
  - Reason: The intro sets up the choices adequately. It adds instrument effects (W8) and does not use the label wording.
- **Pass 1** (86/100, pass): “An ion current crosses the ship's path. The crew can ride the current or stay on course.”
  - Refiner: Removed invented static and instrument detail (W8) and used the label wording (W6).
  - Violations: 2.11 (minor)
    - 2.11 (minor, evaluator) “An ion current crosses the ship's path.”: Does not signal that the storm is close, the reason this event is drawn, so the player lacks the context for the choice.
  - Reason: The intro lists both choices in neutral present tense. It omits the supplied storm-proximity state that explains the event, which weakens fit (2.11).

### `event:E3.A.result` (fixed in pass 1, edit size 0.28)

- **Shipped** (82/100, fail): “Static crawled across the instruments as Wayfarer took the current. It cost fuel, and the storm's arrival moved later.”
  - Violations: 2.14 W6, 2.14 G6 (minor)
    - 2.14 W6 (major, evaluator) “as Wayfarer took the current”: Ship name is used without being a plain reference like 'Wayfarer' standing alone only if grammatical; here 'Wayfarer' is fine but the sentence is otherwise acceptable, yet 'Static crawled across the instruments' is invented sensory detail that adds a cause/effect not in the GDD.
    - 2.14 G6 (minor, evaluator) “the storm's arrival moved later”: Phrasing is clumsy but acceptable; it describes timing correctly, though 'moved later' is vague.
  - Reason: The line correctly avoids numbers and frames the storm timing as arrival moving later (G6). The 'Static crawled across the instruments' detail is invented ship-instrument sensory detail with no GDD basis (W8), and 'It cost fuel' is fine. Tighten the sensory detail to existing ship noise or drives (W7/W8).
- **Pass 1** (95/100, pass): “The ship rode the current. It cost fuel, and the storm's arrival moved later.”
  - Refiner: Removed the invented static detail and the ship-name use (W8, W6); kept G6 phrasing.
  - Violations: none
  - Reason: The line says plainly that the ship rode the current, that fuel was spent and that the storm's arrival moved later, with no numbers (G6).

### `event:E4.intro` (fixed in pass 1, edit size 0.53)

- **Shipped** (84/100, fail): “A derelict refinery drifts ahead, silent, with rust along its gantries and its control hatch ajar. The crew decide whether to bring it back to life, tear it down, or pass.”
  - Violations: 2.14 W8 (minor), 2.14 C5 (minor), 2.14 G2 (minor)
    - 2.14 W8 (minor, evaluator) “with rust along its gantries and its control hatch ajar”: Invented physical detail of the refinery (control hatch ajar) could imply prior human presence or events; it hints at a cause for the derelict.
    - 2.14 C5 (minor, evaluator) “silent”: 'Silent' echoes the storm-captured ships going silent (W2) and may suggest a cause for the derelict.
    - 2.14 G2 (minor, evaluator) “The crew decide whether to bring it back to life, tear it down, or pass.”: Frames the crew's decision as narration of choices, and 'bring it back to life' is figurative; also the injury risk of restart isn't signaled.
  - Reason: The intro is present tense and in character, but invented detail like the hatch ajar and 'silent' leans toward implying a cause or history for the derelict (W8, C5). Keep the description to generic worn gear and plain options.
- **Pass 1** (87/100, pass): “A derelict refinery lies ahead, dark and idle. The crew can restart it, strip it, or ignore it. A restart risks injury to a crew member.”
  - Refiner: Removed rust, hatch and 'silent' (W8, C5), and stated options plainly with the label wording (G2).
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “dark and idle”: Sensory detail about the refinery's state is not supplied; it implies a condition the GDD does not establish.
  - Reason: The intro names the choices and the injury risk (E4's listed refinery injury, W9). "Dark and idle" is an unsupported description under W8.

### `event:E6.intro` (fixed in pass 2, edit size 0.31)

- **Shipped** (76/100, fail): “Bad feeling between {crewmateA} and {crewmateB} is affecting how the crew works. The crew can hold a hearing to address it, or let it go.”
  - Violations: 2.14 W8 (minor), 2.14 G2 (minor)
    - 2.14 W8 (minor, evaluator) “is affecting how the crew works”: States an effect on crew work that the GDD does not establish; E6 only says two crew have a low score toward each other.
    - 2.14 G2 (minor, evaluator) “The crew can hold a hearing to address it, or let it go.”: Restates the choices, which the game already shows below the intro, and leaves little room for report-style setup.
  - Reason: The intro is a plain present-tense setup that fits E6 and the placeholders. Per 2.14 W8, the claim that the grudge is affecting how the crew works is an invented effect, and per G2 the choice recap just repeats the buttons. State only the observed low standing between the two crew.
- **Pass 1** (75/100, fail): “{crewmateA} and {crewmateB} have a strained standing toward each other.”
  - Refiner: Removed the invented effect on crew work and the choice recap (W8, G2).
  - Violations: 2.13, 2.14 W10 (minor)
    - 2.13 (major, evaluator) “have a strained standing toward each other”: Does not present the choice to hold a hearing or let it go, and it does not say that the grudge is an old one, so the slot's job is not done.
    - 2.14 W10 (minor, evaluator) “strained standing”: The event triggers at a score of −1 or lower, which is not necessarily the Strained state in the GDD, and "standing" is vague.
  - Reason: The line gives the player no hint of the choices and uses vague wording (2.11). Say that the two crew have a grudge and that the crew can hold a hearing or let it go.
- **Pass 2** (90/100, pass): “Ill will has built between {crewmateA} and {crewmateB}. The crew can hold a hearing to settle the old grudge, or let it go.”
  - Refiner: Replaced the vague 'strained standing' with 'ill will' and added the hearing or let-it-go choice (2.13, 2.11, W10).
  - Violations: 2.14 W8 (minor), 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “Ill will has built between”: Describes a relationship state and implies it has accumulated, whereas the GDD only says a score is −1 or lower; this verges on invented cause or history.
    - 2.14 W8 (minor, evaluator) “the old grudge”: 'Old' implies a duration that the supplied data doesn't establish.
  - Reason: Present tense with both placeholders and both choices clearly described, so it does its slot's job. Minor invention in 'built' and 'old', which imply history not in the GDD (W8).

### `event:E6.A.result` (fixed in pass 1, edit size 0.28)

- **Shipped** (83/100, fail): “The hearing was held and both crew members were heard out. Their relations eased, and the storm's arrival moved sooner.”
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “both crew members were heard out”: Invents what happened at the hearing, which the GDD does not describe.
  - Reason: The line has no numbers and uses past tense. It also correctly frames the storm as arriving sooner (G6). Per W8, the detail that both were heard out is an invented event, and the line should stay with the supplied effects.
- **Pass 1** (93/100, pass): “The hearing was held and the two crew members' standing improved. The storm's arrival moved sooner.”
  - Refiner: Removed the invented detail that both were heard out and stated only the hearing and the improved standing from the supplied effects (2.14 W8).
  - Violations: 2.14 G6 (minor)
    - 2.14 G6 (minor, evaluator) “The storm's arrival moved sooner.”: Reads as a clipped fragment; it is correct in substance but names no amount and sounds awkward next to the first sentence.
  - Reason: The line is past tense, has no numbers, and describes the storm as its arrival moving sooner (G6), so it passes. It states what happened (hearing held, standing improved, storm sooner) and invents nothing. The only weakness is the stilted second sentence (G6, minor); joining the two clauses would read better. 

## Escalated to the developer

None.

## Evaluator claims code rejected

Code checks every violation the Evaluator reports: the quote must be in the line and the rule in the style guide. These were dropped and didn't count.

None.

## Passed first time

- `CREWMATE_DIED_AFTER_MY_DECISION.crewScreen` (99): “{crewmate} died at the {hazard}. I pushed us deeper.”
- `CREWMATE_DIED_AFTER_MY_DECISION.crewLog` (96): “carried the loss of {crewmate} after pushing deeper at the {hazard}.”
- `MY_DISOBEDIENCE_HURT_CREWMATE.crewScreen` (97): “I went against the Captain's order at the {hazard}, and {crewmate} was hurt.”
- `MY_DISOBEDIENCE_HURT_CREWMATE.crewLog` (99): “went against the Captain's order at the {hazard}, and {crewmate} was hurt.”
- `HURT_BY_CREWMATE_PUSH.crewScreen` (96): “{leader} pushed deeper at the {hazard} and I was hurt.”
- `HURT_BY_CREWMATE_PUSH.crewLog` (99): “hurt at the {hazard} because {leader} pushed deeper.”
- `OVERRULED_BY.crewScreen` (100): “{leader} overruled me at the {hazard}.”
- `OVERRULED_BY.crewLog` (100): “overruled by {leader} at the {hazard}.”
- `INJURED_AT_HAZARD.crewScreen` (100): “I was hurt at the {hazard}.”
- `INJURED_AT_HAZARD.crewLog` (100): “hurt at the {hazard}.”
- `PROTECTED_BY.crewScreen` (97): “{crewmate} protected me at the {hazard}.”
- `PROTECTED_BY.crewLog` (98): “protected by {crewmate} at the {hazard}.”
- `BIG_HAUL.crewScreen` (95): “We brought back a big haul.”
- `BIG_HAUL.crewLog` (98): “helped bring back a big haul.”
- `crew:reyes.action.abort` (91): “Turning us back, Captain. This isn't worth the crew.”
- `crew:reyes.refusal` (86): “Captain, flying beside {crewmate} is more than I can do right now.”
- `crew:okafor.action.push_deeper` (95): “Push through. Keep moving.”
- `crew:okafor.memory.CREWMATE_DIED_AFTER_MY_DECISION` (93): “Turn us around. I won't lose anyone else the way I lost {crewmate}.”
- `crew:okafor.refusal` (96): “{crewmate} stays off my shuttle.”
- `crew:okafor.backstory` (100): “Not again. Not like Tomas.”
- `crew:lin.action.proceed` (94): “Okay, carrying on. Is everyone still standing?”
- `crew:lin.action.abort` (99): “Turn back. Now. This is how people get hurt.”
- `crew:lin.refusal` (97): “I can't share a shuttle with {crewmate}. What if it goes wrong?”
- `crew:vasquez.action.push_deeper` (97): “Bigger haul if we lean in. Worth the extra minutes.”
- `crew:vasquez.action.proceed` (97): “Standard take. Nothing exciting, nothing broken.”
- `crew:vasquez.refusal` (92): “{crewmate} costs me more than the haul pays. Pass.”
- `crew:kade.action.push_deeper` (95): “Floor it! I can make that angle.”
- `crew:kade.action.proceed` (91): “Straight line, no tricks. Let's fly.”
- `crew:kade.memory.MY_DISOBEDIENCE_HURT_CREWMATE` (93): “Orders first. Last time I skipped them, {crewmate} paid.”
- `crew:kade.refusal` (92): “I'd rather go solo than sit beside {crewmate}.”
- `crew:mira.action.push_deeper` (92): “Understood, Captain. We go deeper, together.”
- `crew:mira.action.proceed` (94): “Carrying on, Captain. Tell me if anyone's hurt.”
- `crew:mira.action.abort` (94): “Let's go home. Nobody here needs to be hurt.”
- `crew:mira.memory.CREWMATE_DIED_AFTER_MY_DECISION` (91): “We pushed, and {crewmate} died. Captain, please, let's turn back.”
- `crew:mira.refusal` (99): “I'm sorry, Captain. Trust with {crewmate} is broken for now.”
- `hazard:cave_in.setup` (98): “Dust sifts from the tunnel ceiling and loose rock clatters down the walls. The passage ahead is half buried in fresh rubble.”
- `hazard:cave_in.failed` (94): “The ceiling came down across the tunnel. {crewmate} was struck by falling rock and hurt, and the crew turned back to the shuttle.”
- `hazard:cave_in.aborted` (91): “The crew backed out of the dusty tunnel before the ceiling shifted again and returned to the shuttle.”
- `hazard:collapsing_shaft.setup` (98): “The vertical shaft groans. Timber supports bow inward, and the ladder rungs shake as grit streams down the walls.”
- `hazard:collapsing_shaft.failed` (97): “The supports snapped and the shaft sagged inward. {crewmate} was hurt in the fall, and the shuttle left with what it already had.”
- `hazard:drill_failure.setup` (92): “The drill shudders, then grinds to a stop. A burning smell rises from the housing and the bit is jammed in the rock.”
- `hazard:burrowing_predators.setup` (95): “The ground ripples underfoot. Loose soil heaves in lines, and fresh mounds break the surface closer to the crew.”
- `hazard:burrowing_predators.passed` (87): “The crew kept to firm ground, moved while the furrows ran elsewhere and reached the cargo before the soil stirred again.”
- `hazard:burrowing_predators.failed` (85): “The earth gave way and something seized {crewmate}, who was hurt. The crew withdrew with only what they already had.”
- `hazard:swarm_nest.setup` (95): “A papery mound clings to the rock ahead. A dark cloud hangs over it, and a steady drone fills the air.”
- `hazard:swarm_nest.aborted` (94): “The crew eased back from the humming mound, left the nest untouched and returned to the shuttle.”
- `hazard:territorial_beast.setup` (90): “A huge animal stands in the path, scraping the ground. Its head is lowered, and a deep growl carries across the clearing.”
- `hazard:territorial_beast.failed` (97): “The beast charged without warning. {crewmate} was knocked down and hurt, and the crew retreated to the shuttle.”
- `hazard:territorial_beast.aborted` (98): “The crew backed away from the growling animal, gave up its ground and returned to the shuttle.”
- `hazard:radiation_spike.setup` (93): “The hand counters crackle and climb. A pale shimmer hangs over the ground, and the suit alarms begin to chirp.”
- `hazard:radiation_spike.failed` (93): “A second surge hit hard. {crewmate} was caught in the open and hurt by the exposure, and the crew returned to the shuttle.”
- `hazard:acid_storm.setup` (93): “Yellow clouds roll in low over the ground. Rain hisses where it lands, and pitted rock steams around the crew.”
- `hazard:acid_storm.failed` (87): “A sheet of acid rain broke over the crew. {crewmate} was burned and hurt, and the crew ran for the shuttle.”
- `hazard:acid_storm.aborted` (87): “The crew turned back from the hissing rain, covered up and returned to the shuttle.”
- `hazard:fuel_vent_eruption.setup` (89): “The ground trembles and the vents begin to whistle. Heat shimmers above the cracks as a sharp reek of fuel spreads.”
- `hazard:fuel_vent_eruption.failed` (92): “A vent erupted beside the crew. {crewmate} was caught in the blast of hot vapor and hurt, and the crew retreated.”
- `hazard:fuel_vent_eruption.aborted` (87): “The crew backed away from the hissing vents, left the cracks behind and returned to the shuttle.”
- `hazard:rich_deep_vein.setup` (85): “The tunnel opens onto a thick band of bright mineral running deeper into the rock. The seam glitters under the lamps.”
- `hazard:rich_deep_vein.aborted` (89): “The crew left the glittering seam untouched and walked back to the shuttle.”
- `hazard:derelict_cargo_pod.aborted` (93): “The crew left the pod as they found it and walked back to the shuttle.”
- `hazard:storm_tracking_beacon.failed` (88): “The crew pushed on at the beacon and its mast came down. {crewmate} was struck and hurt, and the crew left with what they already had.”
- `event:E2.B.result` (88): “The crew carried the frigate's medical supplies aboard and put them to use at once. Every injured crew member recovered.”
- `event:E2.C.result` (87): “The crew left the frigate where it lay. Wayfarer turned away, and the wreck dwindled on the scanner.”
- `event:E3.B.result` (89): “The helm held course and the ion current passed by. Wayfarer's drive stayed even.”
- `event:E4.A.result` (89): “Pumps shuddered and caught, and the refinery ran. {crewmate} was hurt in the restart, and the crew carried fuel back to Wayfarer.”
- `event:E4.B.result` (90): “The crew stripped the refinery with cutters and drills, hauling ore back to Wayfarer in loads.”
- `event:E4.C.result` (96): “The crew left the refinery untouched. Wayfarer moved on and the dark structure fell behind.”
- `event:E5.intro` (89): “A freighter passes close to Wayfarer, its hull patched and its drive loud, and signals an offer to trade. The crew can swap ore for fuel, fuel for ore, or decline.”
- `event:E5.A.result` (92): “The crew traded ore across to the freighter and took fuel in return. The freighter pulled away afterward.”
- `event:E5.B.result` (92): “The crew traded fuel across to the freighter and took ore in return. The freighter's drive roared as it departed.”
- `event:E5.C.result` (96): “The crew declined the trade. The freighter slid past and shrank from view.”
- `event:E6.B.result` (88): “The crew let the grudge go. No hearing was held, and the ship went on as before.”

## Open questions

- **generator**: Should the MY_DISOBEDIENCE_HURT_CREWMATE line name the order (Bring it home or Nobody gets hurt)? No placeholder exists for it. *The line currently says only 'the Captain's order', which is accurate but less specific to the memory.*
- **generator**: Does the Crew Log keep the shared-fate wording for CREWMATE_DIED_AFTER_MY_DECISION when the holder only voted Push deeper rather than led? *The line says the holder pushed deeper, which fits both the leader and voters, but the GDD does not state the log's preferred framing.*
- **evaluator**: Should the Crew Log and memory lines for injury types use 'hurt' or 'injured'? The GDD uses both ('injured', 'hurt at the acid storm'). *Consistent vocabulary across fixed text and the Blind Reader's ability to tell similar memory types apart.*
- **evaluator**: Should wry crew quotes be restricted to jokes about gear or logistics, or may they joke about the situation or crew? *2.14 T2 limits humor to equipment and logistics, but T3 only defines wry as dry understatement, so lines like Okafor's 'Try not to make it interesting' are ambiguous.*
- **evaluator**: May action quotes refer to the Captain's order, given the order varies per mission? *Several Loyal quotes mention 'bring it home' or 'ordered', which breaks W10 if the order is not that one.*
- **evaluator**: Should memory quotes be required to state the death and the crewmate explicitly? *3.2 says the quote must name what they remember, but the length limit may force vague wording.*
- **evaluator**: Should action quotes by a Loyal crew member refer to the Captain's order, or only the vote itself? *Mira's lines address the Captain as if responding to an order, which only applies under certain Captain's Orders.*
- **evaluator**: Can a refusal quote mention flying solo as an alternative? *Solo flights are allowed but risky (2.9), and the style guide does not say whether a refusal may reference them.*
- **evaluator**: Should a memory quote for CREWMATE_DIED_AFTER_MY_DECISION name the hazard category or only the crewmate? *3.2 says the quote must name what they remember, but the {hazard} placeholder is not required by the spec, so the right level of detail is unclear.*
- **evaluator**: May hazard outcome lines mention that this hazard's cargo share was collected or lost? *The GDD says shares are earned per hazard but the line must not imply the whole haul or mission end; a rule would let reviewers judge such wording consistently.*
- **evaluator**: How much invented sensory detail (e.g., 'humming', 'clearing', 'hand counters') counts as acceptable illustration under W8? *Reviewers need a boundary between allowed sensory illustration and invented terrain or gear.*
- **evaluator**: Must abort lines state outright that collected cargo is kept, or is the turn-back implication enough? *Several abort lines omit it, and the slot job lists it, so the standard decides whether that is a major fit failure.*
- **evaluator**: How much invented sensory detail (smells, mound shapes, clouds) is allowed under W8 for hazard setups? *Writers vary in embellishment, and the reviewers need a consistent line between illustration and invention.*
- **evaluator**: May hazard text mention tunnels, caves or other terrain when the GDD only names hazards (e.g., Rich deep vein)? *W8 allows sensory detail illustrating existing hazards but bans adding rooms or places; the boundary for terrain is unclear.*
- **evaluator**: Must aborted hazard lines explicitly say the crew keep what they already collected? *The slot job says so, but the style guide doesn't state it as a rule, which affects whether omitting it is major or minor.*
- **evaluator**: Should E6 intro and result lines name the two crew with placeholders and say their relationship state (Strained or Distrust), or stay generic? *The GDD gives the draw condition as a score of −1 or lower, but does not say how that should be described to the player, so the writer cannot tell what is safe to state.*
- **evaluator**: Should Opportunity hazard failure text describe a physical cause (collapse, falling plating) at all? *The GDD gives Opportunity hazards no failure mechanism, so any cause is invented detail (W8) and may blur Opportunity with Structural.*
- **evaluator**: May hazard text mention the beacon's function (tracking the storm) or visible features like a lamp or tone? *2.7 only names the storm-tracking beacon; features are not established and could imply storm awareness (W2).*
- **evaluator**: May hazard outcome lines for an aborted Opportunity hazard say the shuttle turned back, or must they avoid shuttle-return wording? *A.8 says an abort ends the mission, but the style guide does not settle how explicitly the line must state the return.*
- **evaluator**: Is unnamed sensory detail about ships and wrecks, such as hull damage, permitted at event intros? *W8 allows detail to illustrate existing events, but C5 forbids implying the cause of wrecks.*
- **evaluator**: Does a ship or ion-current event line count as 'naming a room' if it refers to the helm or instruments? *W8 forbids adding rooms beyond those the GDD names, and the GDD names none besides the Medbay, Shuttle Bay and Fuel Refinery.*
- **evaluator**: Is 'cutters' acceptable as generic work gear in event text? *G5 lists suits, lamps, tools, drills and the shuttle for hazard text, but event text has no stated gear list.*
- **evaluator**: Does the Old grudge event's trigger (a score of −1 or lower) correspond to Strained or Distrust, and may fixed text name either state? *The E6 intro needs an accurate label for the relationship without inventing a state.*
- **evaluator**: May event text mention a recruit's class (Kade is a pilot, Mira a medic) in result lines? *Class details are GDD facts, but extra detail in a short result line is optional, and reviewers need a consistent standard.*
- **evaluator**: Can crew quotes at action votes reference gear such as a drill, even though the hazard is not specified? *Okafor's proceed line assumes a drill is in use; G5 covers hazard text but quotes may appear at any hazard.*
- **evaluator**: May hazard passed lines describe how the crew got past it (movement, terrain), or only that they did? *W8 allows sensory detail illustrating existing hazards but forbids invented events, and the boundary is unclear for passed outcomes.*
- **evaluator**: For Opportunity hazards, may failed-outcome text say the crew pushed deeper, since proceeding passes with no check? *2.7 implies a failure at an Opportunity hazard can only follow a push, but G5 and the shared-text rule say hazard text should not assume the action; the Refiner needs a ruling.*
- **evaluator**: How much invented physical description (pod condition, route taken, work done at the beacon) is allowed as sensory detail under W8? *Several lines add small tactics or object details, and the guide does not say where illustration ends and invention begins.*
- **evaluator**: Can event intros reference the choice outcomes (e.g. 'hold a hearing') or must they only set the scene? *E6.intro mentions both choices, which duplicates the choice labels shown beneath it.*
- **evaluator**: Is 'ore came aboard' acceptable sensory detail for E1.B, or does it count as an invented outcome? *W8 permits illustration of existing events but forbids new outcomes; the boundary is unclear.*

## Agents

| Agent | Calls | Failed attempts | Input | Cache write | Cache read | Output |
|---|---|---|---|---|---|---|
| generator | 1 | 0 | 6,534 | 14,373 | 0 | 953 |
| evaluator | 18 | 0 | 57,244 | 59,004 | 206,514 | 39,302 |
| refiner | 6 | 0 | 29,901 | 57,060 | 28,530 | 4,925 |
