# Style-guide loop: run report

**Status:** complete · **Run:** 20261122-231314 · **GDD:** v1.3 · **Model:** claude-sonnet-5-5 · **Time:** 28 s · **Cost:** $0.14

Pass mark: 85/100 with no major violation. Score = the Evaluator's four dimensions (0–25 each) − 20 per code-check violation.

## Summary

| Source | Lines | Passed first time | Fixed (pass 1 / 2 / 3) | Escalated | Mean score: first → final |
|---|---|---|---|---|---|
| hazard-text.json | 5 | 0 | 5 (5 / 0 / 0) | 0 | 75 → 94 |

## What the loop caught and fixed

Each line that failed, every attempt in order. Edit size is the share of the first text that changed.

### `hazard:acid_storm.passed` (fixed in pass 1, edit size 0.78)

- **Shipped** (69/100, fail): “The crew crossed between the heaviest bands of rain, kept their suits covered and got the cargo aboard.”
  - Violations: 2.9, 2.14 W8 (minor), 2.14 G5 (minor)
    - 2.9 (major, code) “aboard”: After 'passed', another hazard may follow (A.8), so the line can't send the crew or the cargo back to the shuttle.
    - 2.14 W8 (minor, evaluator) “crossed between the heaviest bands of rain”: The GDD names only an acid storm; 'bands of rain' adds terrain-like structure and a route (a tactic) that the GDD does not name.
    - 2.14 G5 (minor, evaluator) “kept their suits covered”: Suits are allowed generic gear, but 'kept their suits covered' implies a specific tactic the GDD does not establish.
  - Reason: The line is plain and past tense, with no weapons or numbers, and it is specific to the acid storm. But W8 is strained by the 'heaviest bands' route and the 'suits covered' tactic, which are invented tactics. Fix by keeping the acid-storm sensory detail and dropping the tactics, and keep it open-ended so another hazard can follow ('got the cargo aboard' leans toward finishing).
- **Pass 1** (98/100, pass): “Acid rain hissed against the crew's suits and lamps, and the crew got past the storm.”
  - Refiner: Dropped the 'heaviest bands' route, the 'suits covered' tactic and 'got the cargo aboard', keeping only acid-storm sensory detail and ending open for a possible next hazard (W8, G5, 2.9).
  - Violations: none
  - Reason: The line describes what the acid storm does (rain hissing on suits and lamps) using generic work gear (G5), with no invented objects or causes. It is past tense, neutral, and ends without sending the crew home, so another hazard can follow.

### `hazard:rich_deep_vein.failed` (fixed in pass 1, edit size 0.16)

- **Shipped** (90/100, fail): “The rock gave way along the seam. {crewmate} was hurt, and the crew left with what they already had.”
  - Violations: 2.14 W8
    - 2.14 W8 (major, evaluator) “The rock gave way along the seam.”: This names a cause (rock giving way along a seam) for a failed Opportunity hazard; the developer ruling says such lines name no cause.
  - Reason: W8 and the developer ruling forbid a named cause for a failed Opportunity hazard, and 'The rock gave way along the seam' is one, with an added seam feature. Placeholder, tense and the 'left with what they already had' outcome are right, and the line is distinct from the others in the slot. Remove the cause and keep the vein detail neutral.
- **Pass 1** (95/100, pass): “The deep vein went wrong. {crewmate} was hurt, and the crew left with what they already had.”
  - Refiner: Removed the named cause ('rock gave way along the seam') so the failed Opportunity line names no cause (W8 developer ruling).
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “The deep vein went wrong.”: The line gives the player nothing to picture about the vein; the developer ruling allows describing what the hazard itself looks or sounds like.
  - Reason: The line follows the W8 ruling for Opportunity failures: the hazard went wrong, {crewmate} was hurt, and the crew left with what they had. It names no cause and does not claim the whole haul was lost. It is minimal and shares its frame with the pod and beacon lines, so there is little sensory detail.

### `hazard:derelict_cargo_pod.passed` (fixed in pass 1, edit size 0.52)

- **Shipped** (72/100, fail): “The crew pried the pod open, hauled out its contents and carried them to the shuttle.”
  - Violations: 2.9, 2.14 W8 (minor), A.8 (minor)
    - 2.9 (major, code) “shuttle”: After 'passed', another hazard may follow (A.8), so the line can't send the crew or the cargo back to the shuttle.
    - 2.14 W8 (minor, evaluator) “pried the pod open, hauled out its contents”: 'Pried open' adds a mechanism and tactic the GDD does not name for the pod.
    - A.8 (minor, evaluator) “carried them to the shuttle”: Ending with the cargo carried to the shuttle suggests the mission is finished, but another hazard may follow on the same planet.
  - Reason: Past tense, neutral narration, no numbers or invented people. But 'pried open' is an invented method (W8), and carrying the contents to the shuttle implies the crew went back, which conflicts with a passed line when another hazard may follow (A.8). Keep the detail on the pod and end open.
- **Pass 1** (89/100, pass): “The crew worked at the battered, sealed pod and got past it.”
  - Refiner: Removed the pry method, the hauling and the carry to the shuttle; the line now ends on getting past the pod, with another hazard possibly following (W8, 2.9, A.8).
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “battered, sealed pod”: "Sealed" is a state the GDD does not establish for the derelict cargo pod, and the crew working at it implies a tactic the GDD doesn't name.
  - Reason: The line is a plain past-tense report and does not send the crew home. "Sealed" is a small invented detail about the pod (W8), and "worked at" hints at a tactic.

### `hazard:derelict_cargo_pod.failed` (fixed in pass 1, edit size 0.53)

- **Shipped** (70/100, fail): “The pod shifted as the crew dug deeper into it. {crewmate} was caught by the falling plating and hurt, and the cargo was lost.”
  - Violations: 2.14 W8, 2.9, 2.14 W8 (minor)
    - 2.14 W8 (major, evaluator) “caught by the falling plating”: Falling plating is an invented cause for a failed Opportunity hazard, and the developer ruling says none may be named.
    - 2.9 (major, evaluator) “and the cargo was lost”: A failed hazard loses only its own share, and the shuttle comes home with what it already had; 'the cargo was lost' reads as the whole haul.
    - 2.14 W8 (minor, evaluator) “The pod shifted as the crew dug deeper into it.”: Digging into the pod and the pod shifting add an action and a mechanism the GDD does not name.
  - Reason: The failure names a cause (falling plating), which breaks W8 and the Opportunity ruling, and says 'the cargo was lost' where 2.9 says only this hazard's share is lost and the crew return with what they had. The placeholder and past tense are right. Rewrite with no cause and with the correct return phrasing.
- **Pass 1** (95/100, pass): “The cargo pod went wrong. {crewmate} was hurt, and the crew left with what they already had.”
  - Refiner: Removed the falling plating, the digging and the shifting pod, and replaced 'the cargo was lost' with the 'left with what they already had' phrasing (W8, 2.9).
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “The cargo pod went wrong.”: The line gives no sense of what the pod looks like, so the player has little to picture.
  - Reason: The line follows the W8 ruling on failed Opportunity lines: it names no cause, says {crewmate} was hurt, and says the crew kept what they had. It is correct but bare, and it repeats the frame of the other two Opportunity failed lines.

### `hazard:storm_tracking_beacon.failed` (fixed in pass 1, edit size 0.25)

- **Shipped** (75/100, fail): “The crew pushed on at the beacon and its mast came down. {crewmate} was struck and hurt, and the crew left with what they already had.”
  - Violations: 2.14 W8, 2.14 G1 (minor)
    - 2.14 W8 (major, evaluator) “its mast came down. {crewmate} was struck”: A falling mast is an invented object and cause for a failed Opportunity hazard, which must name no cause.
    - 2.14 G1 (minor, evaluator) “The crew pushed on at the beacon”: 'Pushed on' uses the game mechanic as narration and states the crew's choice, which this report line doesn't supply.
  - Reason: The mast is invented, and 'struck' names a mechanism of injury, both breaking W8 and the developer ruling for failed Opportunity lines. The outcome phrasing 'left with what they already had' is correct, and placeholder and tense are fine. Remove the mast and the cause.
- **Pass 1** (95/100, pass): “The beacon went wrong. {crewmate} was hurt, and the crew left with what they already had.”
  - Refiner: Removed the mast, the striking and the 'pushed on' vote wording, so the line names no cause (W8 developer ruling, G1).
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “The beacon went wrong.”: The line gives no detail of the storm-tracking beacon, so the player has little to picture.
  - Reason: The line follows the W8 ruling on failed Opportunity lines: it names no cause, {crewmate} was hurt, and the crew kept what they had. It is correct but bare, and it shares its frame with the vein and pod lines.

## Escalated to the developer

None.

## Evaluator claims code rejected

Code checks every violation the Evaluator reports: the quote must be in the line and the rule in the style guide. These were dropped and didn't count.

None.

## Passed first time

None.

## Open questions

- **style guide**: May a crew quote name the Captain's order in force ("You said bring it home")? The order varies per mission, so a quote that names one only fits some missions. *Open since assignment 4. Not scored either way until the developer decides.*
- **evaluator**: May a passed hazard line say the cargo was 'got aboard' or 'carried to the shuttle' mid-mission? *Another hazard may follow, so cargo-handling phrasing could imply the mission has ended; the GDD doesn't say how cargo moves within a mission.*

## Agents

| Agent | Calls | Failed attempts | Input | Cache write | Cache read | Output |
|---|---|---|---|---|---|---|
| evaluator | 2 | 0 | 6,156 | 15,097 | 15,097 | 3,227 |
| refiner | 1 | 0 | 4,092 | 14,611 | 0 | 604 |
