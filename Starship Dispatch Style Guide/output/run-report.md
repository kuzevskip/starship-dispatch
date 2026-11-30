# Style-guide loop: run report

**Status:** complete · **Run:** 20261129-221941 · **GDD:** v1.5 · **Model:** claude-sonnet-5-5 · **Time:** 55 s · **Cost:** $0.28

Pass mark: 85/100 with no major violation. Score = the Evaluator's four dimensions (0–25 each) − 20 per code-check violation.

## Summary

| Source | Lines | Passed first time | Fixed (pass 1 / 2 / 3) | Escalated | Mean score: first → final |
|---|---|---|---|---|---|
| hazard-text.json | 3 | 0 | 3 (2 / 1 / 0) | 0 | 68 → 91 |
| sector-events.json | 8 | 2 | 6 (6 / 0 / 0) | 0 | 75 → 93 |

## What the loop caught and fixed

Each line that failed, every attempt in order. Edit size is the share of the first text that changed.

### `hazard:rich_deep_vein.failed` (fixed in pass 2, edit size 0.32)

- **Shipped** (68/100, fail): “The deep vein went wrong. {crewmate} was hurt, and the crew left with what they already had.”
  - Violations: 2.14 W8, 2.14 W8 (minor), 4.9 (minor)
    - 2.14 W8 (major, code) “went wrong”: A failed Opportunity line says in its own words that the attempt failed; it never uses 'went wrong'.
    - 2.14 W8 (minor, evaluator) “The deep vein went wrong.”: The line is almost entirely generic and gives no sensory detail of the vein itself, so the player has nothing to picture.
    - 4.9 (minor, evaluator) “The deep vein went wrong. {crewmate} was hurt”: The frame is identical to the cargo pod and beacon lines, so the three Opportunity lines are not distinct.
  - Reason: True to W8: no cause is named, the hurt is stated plainly, and it does not say the whole haul was lost. But it is a bare template shared with the pod and beacon lines, so fit loses points under 4.9 and W8 for missing allowed sensory detail.
- **Pass 1** (84/100, fail): “The vein glittered in the lamplight, but the cut failed. {crewmate} was hurt, and the crew left with what they already had.”
  - Refiner: Replaced 'went wrong' with 'the cut failed' and added the vein's glitter as sensory detail, making the line distinct (W8, 4.9).
  - Violations: 2.14 W8 (minor), 2.14 W8 (minor), 4.9 (minor)
    - 2.14 W8 (minor, evaluator) “the cut failed”: "the cut" implies a cutting tactic or mechanism the GDD does not name for the rich deep vein.
    - 2.14 W8 (minor, evaluator) “in the lamplight”: Lamplight is a lamp detail not tied to the hazard's own look or sound, but generic gear is allowed, so this only weakens the line.
    - 4.9 (minor, evaluator) “The vein glittered in the lamplight, but the cut failed.”: The frame closely echoes the pod and beacon lines in the slot ("...left with what they already had"), so it is not distinct from them.
  - Reason: Gives no invented cause for the failure and states the injury plainly, so it largely follows W8 for Opportunity failures. "The cut failed" suggests a cutting mechanism and the ending frame is shared with the beacon line. Tighten to the hazard's own look and vary the wording (W8, fit)..
- **Pass 2** (88/100, pass): “The vein's bright ore stayed out of reach. {crewmate} was hurt, and the crew came home with the cargo already aboard.”
  - Refiner: Removed "in the lamplight" and "the cut failed", described the vein's own glittering ore instead, and varied the closing clause away from the pod and beacon lines (W8, 4.9).
  - Violations: 2.14 W8 (minor), 2.14 G1 (minor), 2.9 (minor)
    - 2.14 W8 (minor, evaluator) “The vein's bright ore stayed out of reach.”: "Bright ore" adds a visual detail of the ore that the GDD does not name, though it is mild sensory detail about the hazard itself.
    - 2.14 G1 (minor, evaluator) “stayed out of reach”: The phrase closely copies the T4 reference frame for the cargo pod failure and repeats the "out of reach" frame in two other lines in this slot (cargo pod, beacon).
    - 2.9 (minor, evaluator) “the crew came home with the cargo already aboard”: "Came home" is correct, but the line reads close to the shuttle outcome wording of other lines and loses the sense that the mission ends here; this is acceptable but generic.
  - Reason: The line avoids inventing a cause and states the injury plainly with the right outcome (2.9, W8), which suits an Opportunity failure. It scores lower on fit because the opening frame ("out of reach") duplicates the cargo pod and beacon lines and the T4 reference, and the "bright ore" detail is thin. Give the rich vein its own opening image, such as how the vein looks or its rock, without naming a cause.

### `hazard:derelict_cargo_pod.failed` (fixed in pass 1, edit size 0.26)

- **Shipped** (68/100, fail): “The cargo pod went wrong. {crewmate} was hurt, and the crew left with what they already had.”
  - Violations: 2.14 W8, 2.14 W8 (minor), 4.9 (minor)
    - 2.14 W8 (major, code) “went wrong”: A failed Opportunity line says in its own words that the attempt failed; it never uses 'went wrong'.
    - 2.14 W8 (minor, evaluator) “The cargo pod went wrong.”: No sensory detail of the pod is given, so the line is a stripped template with nothing to picture.
    - 4.9 (minor, evaluator) “The cargo pod went wrong. {crewmate} was hurt”: The frame is identical to the vein and beacon lines, so the slot is not distinct.
  - Reason: The outcome is correct and invents no cause (W8), and the shuttle leaving with what it already had matches 2.9. But the line is generic and duplicates the frame of its sibling Opportunity lines, which weakens fit.
- **Pass 1** (94/100, pass): “The cargo pod stayed out of reach. {crewmate} was hurt in the attempt, and the shuttle left with what it already carried.”
  - Refiner: Replaced 'went wrong' with 'stayed out of reach' and 'in the attempt', stating the outcome without a cause and making the line distinct (W8, 4.9).
  - Violations: 4.9 (minor)
    - 4.9 (minor, evaluator) “The cargo pod stayed out of reach. {crewmate} was hurt in the attempt, and the shuttle left with what it already carried.”: The line is a verbatim copy of the T4 voice reference, so it adds no distinct wording or sensory detail for this hazard.
  - Reason: Factually clean: no cause, plain injury, past tense, matches the W8 Opportunity failure pattern. It is a direct copy of the T4 reference and gives the player nothing specific to picture, so it loses fit points (slot distinctness).

### `hazard:storm_tracking_beacon.failed` (fixed in pass 1, edit size 0.12)

- **Shipped** (68/100, fail): “The beacon went wrong. {crewmate} was hurt, and the crew left with what they already had.”
  - Violations: 2.14 W8, 2.14 W8 (minor), 4.9 (minor)
    - 2.14 W8 (major, code) “went wrong”: A failed Opportunity line says in its own words that the attempt failed; it never uses 'went wrong'.
    - 2.14 W8 (minor, evaluator) “The beacon went wrong.”: The line gives nothing specific to the beacon for the player to picture.
    - 4.9 (minor, evaluator) “The beacon went wrong. {crewmate} was hurt”: The frame is identical to the vein and pod lines, so the slot is not distinct.
  - Reason: There is no invented cause and the outcome is stated plainly, which meets W8. It is still a bare shared template, so fit loses points under 4.9 and W8 for missing allowed detail.
- **Pass 1** (90/100, pass): “The beacon pulsed on, out of reach. {crewmate} was hurt, and the crew left with what they already had.”
  - Refiner: Replaced 'went wrong' with the beacon's pulse as sensory detail, naming no cause and making the line distinct (W8, 4.9).
  - Violations: 4.9 (minor)
    - 4.9 (minor, evaluator) “The beacon pulsed on, out of reach.”: The frame ("out of reach... left with what they already had") duplicates the pod and vein lines, so lines in the slot are not distinct and little beacon-specific detail appears.
  - Reason: No invented cause, injury stated plainly, past tense, and the beacon pulsing is an allowed sensory detail. It reuses the same sentence frame as the other Opportunity failures, so it is weakly distinct (fit).

### `event:E1.intro` (fixed in pass 1, edit size 0.39)

- **Shipped** (64/100, fail): “A distress beacon pulses on the long-range board. Stranded miners wait beside their wrecked rig. The ship can answer the call, salvage the rig, or hold its course.”
  - Violations: 2.14 W6, 2.14 W1 (minor), 2.14 W8 (minor)
    - 2.14 W6 (major, code) “The ship”: This line said Wayfarer before it was refined: write 'Wayfarer' in place of 'The ship' (W6 allows 'Wayfarer'; only 'the Wayfarer' is ruled out).
    - 2.14 W1 (minor, evaluator) “Stranded miners wait beside their wrecked rig.”: The line adds a scene detail, miners waiting beside the rig, that goes beyond what the GDD establishes.
    - 2.14 W8 (minor, evaluator) “The ship can answer the call, salvage the rig, or hold its course.”: The line previews the choices in prose, repeating the buttons the interface already shows.
  - Reason: The intro is mostly lore-safe, but the miners waiting beside the rig slightly invents a scene (W1/W8). The choice recap duplicates the UI, so fit is weaker than it could be.
- **Pass 1** (86/100, pass): “A distress beacon pulses on the long-range board. Miners are stranded, their rig wrecked. Wayfarer is close enough to answer, and the signal repeats, thin and steady.”
  - Refiner: Replaced 'The ship' with 'Wayfarer' (W6), removed the miners waiting scene (W1), and swapped the choice recap for the beacon's steady signal (W8).
  - Violations: 2.14 W8 (minor), 2.14 W6 (minor)
    - 2.14 W8 (minor, evaluator) “Wayfarer is close enough to answer”: States a proximity fact the GDD does not establish.
    - 2.14 W6 (minor, evaluator) “Wayfarer is close enough”: Allowed usage, but "long-range board" invents a ship console not named in the GDD.
  - Reason: Intro sets up the beacon and stranded miners with present tense and no cause assigned to the wreck. It adds a "long-range board" and proximity claim the GDD does not support (W8), and it never signals that choices cost storm time, which is left to effects.

### `event:E1.C.result` (fixed in pass 1, edit size 0.28)

- **Shipped** (72/100, fail): “The crew ignored the beacon and moved on. The ship held its course.”
  - Violations: 2.14 W6, 2.14 C5 (minor)
    - 2.14 W6 (major, code) “The ship”: This line said Wayfarer before it was refined: write 'Wayfarer' in place of 'The ship' (W6 allows 'Wayfarer'; only 'the Wayfarer' is ruled out).
    - 2.14 C5 (minor, evaluator) “The crew ignored the beacon and moved on.”: Moving on leaves the miners' fate unstated, which is allowed, but the line is generic and has little to picture.
  - Reason: The line is true to the choice and invents nothing. 'The ship held its course' is slightly redundant, so fit loses a little under C5/G1.
- **Pass 1** (96/100, pass): “The crew ignored the beacon and moved on. Wayfarer held its course, and the signal faded behind it.”
  - Refiner: Replaced 'The ship' with 'Wayfarer' (W6) and added the fading signal as sensory detail without implying the miners' fate (C5).
  - Violations: 2.14 G1 (minor)
    - 2.14 G1 (minor, evaluator) “the signal faded behind it”: Fine as sensory detail, but "held its course" is a trivial restatement and adds little for the choice.
  - Reason: Clear past-tense result for Ignore, no numbers, no invented facts, and the fate of the miners stays unstated (C5). Slightly bland but passes.

### `event:E2.C.result` (fixed in pass 1, edit size 0.08)

- **Shipped** (76/100, fail): “The crew left the frigate where it lay. The ship turned away, and the wreck fell behind.”
  - Violations: 2.14 W6
    - 2.14 W6 (major, code) “The ship”: This line said Wayfarer before it was refined: write 'Wayfarer' in place of 'The ship' (W6 allows 'Wayfarer'; only 'the Wayfarer' is ruled out).
  - Reason: The line is lore-safe, assigns no cause to the wreck, and tells the player the crew ignored it. The detail about the wreck falling behind is allowed sensory detail.
- **Pass 1** (96/100, pass): “The crew left the frigate where it lay. Wayfarer turned away, and the wreck fell behind.”
  - Refiner: Replaced 'The ship' with 'Wayfarer' (W6).
  - Violations: none
  - Reason: Past tense, no numbers, and the wreck's cause and the fate of anyone aboard stay unstated (C4/C5). It clearly shows the crew ignored the frigate. Mildly generic but compliant.

### `event:E3.B.result` (fixed in pass 1, edit size 0.35)

- **Shipped** (73/100, fail): “The ship held course and the ion current passed by.”
  - Violations: 2.14 W6, 2.14 W8 (minor)
    - 2.14 W6 (major, code) “The ship”: This line said Wayfarer before it was refined: write 'Wayfarer' in place of 'The ship' (W6 allows 'Wayfarer'; only 'the Wayfarer' is ruled out).
    - 2.14 W8 (minor, evaluator) “the ion current passed by”: The current is said to pass by, which adds a small mechanic-ish event beyond 'no effect' but is harmless sensory detail.
  - Reason: The line correctly conveys the no-effect choice with no numbers. It is brief and could carry slightly more sensory detail about the ion current.
- **Pass 1** (95/100, pass): “Wayfarer held course, and the ion current glowed and drifted past.”
  - Refiner: Replaced 'The ship' with 'Wayfarer' (W6) and added a brief look of the current (W8).
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “glowed and drifted past”: The ion current's look is not established in the GDD; "glowed" is mild sensory invention.
  - Reason: Correctly conveys Stay on course with no numbers and past tense. The glow/drift detail is mild embellishment of the named current and borders on allowed sensory detail.

### `event:E4.A.result` (fixed in pass 1, edit size 0.38)

- **Shipped** (59/100, fail): “The refinery restarted. {crewmate} was injured in the restart, and the crew carried fuel back to the ship.”
  - Violations: 2.14 W6, 2.14 W8, 2.14 W8 (minor)
    - 2.14 W6 (major, code) “the ship”: This line said Wayfarer before it was refined: write 'Wayfarer' in place of 'the ship' (W6 allows 'Wayfarer'; only 'the Wayfarer' is ruled out).
    - 2.14 W8 (major, evaluator) “was injured in the restart”: This names a cause for the injury, the restart; the GDD only says a random crew member is injured.
    - 2.14 W8 (minor, evaluator) “the crew carried fuel back to the ship”: This adds a carrying action and tactic the GDD does not name.
  - Reason: The injury is attributed to a mechanism (W8), which is invented beyond the GDD's plain 'a random crew member is injured' (E4). The carrying detail adds an unsupported action; the line should state the injury and fuel gain plainly.
- **Pass 1** (88/100, pass): “The old refinery coughed back to life. {crewmate} was injured, and the crew took on fuel.”
  - Refiner: Removed the injury's cause ('in the restart') and the carrying action, and dropped 'the ship' (W8, W6).
  - Violations: 2.14 W8 (minor), 2.14 G6 (minor)
    - 2.14 W8 (minor, evaluator) “coughed back to life”: Personifies the refinery with a sound detail that is fine, but implies it was dead and restarted, which is consistent; low-risk embellishment.
    - 2.14 G6 (minor, evaluator) “the crew took on fuel”: Does not say the amount, which is correct, but the injury is stated without noting it was a random crew member; acceptable.
  - Reason: Describes the restart, the injury of {crewmate} and the fuel gain without numbers, as G6 requires. E4's refinery injury is a permitted exception (W9). Only a minor flourish.

### `event:E4.B.result` (fixed in pass 1, edit size 0.28)

- **Shipped** (69/100, fail): “The crew stripped the derelict refinery and brought the ore aboard the ship.”
  - Violations: 2.14 W6, 4.9 (minor)
    - 2.14 W6 (major, code) “the ship”: This line said Wayfarer before it was refined: write 'Wayfarer' in place of 'the ship' (W6 allows 'Wayfarer'; only 'the Wayfarer' is ruled out).
    - 4.9 (minor, evaluator) “stripped the derelict refinery and brought the ore aboard the ship”: The line only restates the choice label and effect; it gives the player nothing to picture about the refinery and reads as a stripped-down outcome.
  - Reason: The line is accurate to E4 B: past tense, no numbers, no invented cause, people or parts, and the ore matches the effect (G6, W8). It is bare, though, and almost repeats the label "Strip it" and the effect text, so fit loses points under 4.9. Add allowed detail about the human-built derelict, such as its worn industrial look, without inventing mechanisms. 
- **Pass 1** (94/100, pass): “The crew stripped the worn derelict refinery down to bare frames and took the ore aboard Wayfarer.”
  - Refiner: Replaced 'the ship' with 'Wayfarer' (W6) and added the worn look of the refinery as allowed detail (4.9).
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “down to bare frames”: Invents a physical detail about the refinery's structure not in the GDD.
  - Reason: Past tense, no numbers, and ore gain is clear for Strip it. "Bare frames" is a small invented structural detail (W8), and "worn" is acceptable as gear description.

## Escalated to the developer

None.

## Evaluator claims code rejected

Code checks every violation the Evaluator reports: the quote must be in the line and the rule in the style guide. These were dropped and didn't count.

None.

## Passed first time

- `event:E1.A.result` (94): “The miners were taken aboard. Kade joined the crew, and the storm's arrival moved sooner.”
- `event:E2.A.result` (94): “The crew searched the wreck. Mira joined the crew, and the storm's arrival moved sooner.”

## Open questions

- **style guide**: May a crew quote name the Captain's order in force ("You said bring it home")? The order varies per mission, so a quote that names one only fits some missions. *Open since assignment 4. Not scored either way until the developer decides.*
- **evaluator**: May an event result line name the miners' or a wreck's fate, such as 'left behind', when the crew ignores a beacon? *C5 says the fate of the unrescued stays unstated in E1 and E2, but how far 'left behind' phrasing may go is unclear.*
- **evaluator**: For E4 A, may the injury be tied to the refinery restart in prose? *W9 allows E4's refinery injury, but W8 forbids naming causes; it is unclear whether 'in the restart' counts as a cause.*
- **evaluator**: May hazard text for Opportunity failures describe the action attempted (e.g. "the cut") if it names no cause? *W8 forbids tactics the GDD doesn't name, but the Opportunity failure rule only bans causes; the boundary decides whether lines like "the cut failed" are minor or major.*
- **evaluator**: May event intros mention ship systems such as a long-range board or console? *W8 bars rooms and mechanisms the GDD doesn't name, but event intros may describe the ship, so the line between allowed ship detail and invented equipment is unclear.*

## Agents

| Agent | Calls | Failed attempts | Input | Cache write | Cache read | Output |
|---|---|---|---|---|---|---|
| evaluator | 4 | 0 | 16,020 | 38,898 | 38,898 | 6,393 |
| refiner | 2 | 0 | 9,597 | 18,963 | 18,963 | 1,175 |


## Developer edit after the run

- `event:E1.A.result`: the Evaluator passed the shipped line (94) “The miners were taken aboard. Kade joined the crew, and the storm's arrival moved sooner.” It breaks 2.14 W1: after the rescue the other miners aren't mentioned again, and there are no passengers. Run 20261129-220739's Evaluator caught it as a major W1 violation; this run's didn't. The developer cut the first sentence by hand, leaving the version that run reached itself: “Kade joined the crew, and the storm's arrival moved sooner.” Changed in `output/audit/sector-events.json` and the game's `content/`.
