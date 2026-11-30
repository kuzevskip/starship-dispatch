# Style-guide loop: run report

**Status:** complete · **Run:** 20261130-001210 · **GDD:** v1.5 · **Model:** claude-sonnet-5-5 · **Time:** 40 s · **Cost:** $0.24

Pass mark: 85/100 with no major violation. Score = the Evaluator's four dimensions (0–25 each) − 20 per code-check violation.

## Summary

| Source | Lines | Passed first time | Fixed (pass 1 / 2 / 3) | Escalated | Mean score: first → final |
|---|---|---|---|---|---|
| hazard-text.json | 3 | 0 | 3 (3 / 0 / 0) | 0 | 71 → 93 |
| sector-events.json | 8 | 6 | 2 (2 / 0 / 0) | 0 | 86 → 88 |

## What the loop caught and fixed

Each line that failed, every attempt in order. Edit size is the share of the first text that changed.

### `hazard:rich_deep_vein.failed` (fixed in pass 1, edit size 0.58)

- **Shipped** (69/100, fail): “The crew went deeper along the seam and the rock gave way. {crewmate} was hurt in the fall, and the haul was lost.”
  - Violations: 2.14 W8, 2.9, 2.14 W8 (minor), 2.14 G1 (minor)
    - 2.14 W8 (major, evaluator) “the rock gave way. {crewmate} was hurt in the fall”: A failed Opportunity line must name no cause; a rock collapse and a fall are invented causes and mechanisms.
    - 2.9 (major, evaluator) “and the haul was lost”: Only this hazard's share is lost and the shuttle returns with what it already had, so the whole haul was not lost.
    - 2.14 W8 (minor, evaluator) “along the seam”: A seam is a terrain feature the GDD does not name.
    - 2.14 G1 (minor, evaluator) “went deeper”: This is mechanics language rather than a report of what happened.
  - Reason: The line invents a collapse and a fall as the cause of the injury, which breaks W8 for failed Opportunity lines. It also says the haul was lost, but only this hazard's share is lost (2.9). It also resembles the other lines' collapse frames, but the main faults are W8 and 2.9.
- **Pass 1** (88/100, pass): “The vein stayed out of reach. {crewmate} was hurt, and the shuttle left with what it already carried.”
  - Refiner: Removed the invented collapse, fall and seam (W8) and the push wording (G1), and replaced 'the haul was lost' with the shuttle leaving with what it already carried (2.9).
  - Violations: 2.14 W8 (minor), 2.14 G1 (minor)
    - 2.14 W8 (minor, evaluator) “The vein stayed out of reach.”: Sensory detail about the vein itself (what it looks or sounds like) is missing, so the line is nearly a bare outcome.
    - 2.14 G1 (minor, evaluator) “{crewmate} was hurt, and the shuttle left”: The line copies the frame of the cargo pod and beacon lines almost word for word, and it also omits 'in the attempt'.
  - Reason: The line invents no cause and states the hurt plainly, so it is safe under W8. But it is a generic template with only the noun swapped, so it is not specific to the rich deep vein and repeats the frame of the other two Opportunity lines (minor fit/G1). Add vein-specific sensory detail and vary the wording.}],

### `hazard:derelict_cargo_pod.failed` (fixed in pass 1, edit size 0.52)

- **Shipped** (69/100, fail): “The pod shifted as the crew dug deeper into it. {crewmate} was caught by the falling plating and hurt, and the cargo was lost.”
  - Violations: 2.14 W8, 2.9, 2.14 G1 (minor)
    - 2.14 W8 (major, evaluator) “The pod shifted as the crew dug deeper into it. {crewmate} was caught by the falling plating”: The pod shifting and falling plating are invented causes and mechanisms for a failed Opportunity hazard.
    - 2.9 (major, evaluator) “and the cargo was lost”: Only this hazard's share is lost; the shuttle keeps what it already had.
    - 2.14 G1 (minor, evaluator) “dug deeper into it”: This is push mechanics language, and digging into a pod is an invented tactic.
  - Reason: The line names a cause (shifting pod, falling plating), which W8 forbids for failed Opportunity lines. It also says the cargo was lost, contradicting 2.9. It should follow the T4 pattern: the pod stayed out of reach, {crewmate} was hurt, and the shuttle left with what it already carried.
- **Pass 1** (96/100, pass): “The cargo pod stayed out of reach. {crewmate} was hurt in the attempt, and the shuttle left with what it already carried.”
  - Refiner: Removed the shifting pod, falling plating and digging (W8, G1) and replaced 'the cargo was lost' with the shuttle leaving with what it already carried (2.9).
  - Violations: 4.9 (minor)
    - 4.9 (minor, evaluator) “The cargo pod stayed out of reach.”: The line is word for word the T4 voice reference line, and it also repeats the frame of the vein and beacon lines.
  - Reason: The line is true to W8: no cause, plain hurt, and the crew come home with what they had. It copies the T4 reference exactly, and it shares a frame with the other Opportunity lines, which is a minor fit problem. Vary it with allowed detail about the pod.

### `hazard:storm_tracking_beacon.failed` (fixed in pass 1, edit size 0.31)

- **Shipped** (75/100, fail): “The crew pushed on at the beacon and its mast came down. {crewmate} was struck and hurt, and the crew left with what they already had.”
  - Violations: 2.14 W8, 2.14 G1 (minor)
    - 2.14 W8 (major, evaluator) “its mast came down. {crewmate} was struck”: A falling mast is an invented cause and object for a failed Opportunity hazard.
    - 2.14 G1 (minor, evaluator) “pushed on at the beacon”: This refers to the vote mechanic rather than reporting what happened.
  - Reason: The mast coming down is an invented cause (W8). The ending about what the crew already had is correct per 2.9, but the cause must go.
- **Pass 1** (96/100, pass): “The beacon stayed out of reach. {crewmate} was hurt in the attempt, and the crew left with what they already had.”
  - Refiner: Removed the invented falling mast (W8) and the push wording (G1), and described the attempt on the beacon plainly.
  - Violations: 4.9 (minor)
    - 4.9 (minor, evaluator) “The beacon stayed out of reach.”: The line reuses the same frame as the vein and cargo pod lines, so it is not distinct to the beacon.
  - Reason: The line follows W8, naming no cause, stating the hurt plainly, and having the crew leave with what they had. It is a swap-the-noun template shared with the other two Opportunity lines, so fit takes a minor deduction. Add something specific to the beacon.

### `event:E1.C.result` (fixed in pass 1, edit size 0.26)

- **Shipped** (83/100, fail): “The crew left the beacon unanswered. Wayfarer held its course, and the signal faded from the board.”
  - Violations: 2.14 C5 (minor)
    - 2.14 C5 (minor, evaluator) “the signal faded from the board”: This implies an outcome for the beacon that the GDD does not state, and the miners' fate must stay unstated.
  - Reason: The signal fading suggests a consequence for the beacon that the GDD does not support, brushing against C5's rule that the fate of those not rescued stays unstated. Otherwise the line is plain and in the right tense.
- **Pass 1** (90/100, pass): “The crew left the beacon unanswered, and Wayfarer held its course.”
  - Refiner: Removed the fading signal, which implies an unstated outcome for the beacon (C5).
  - Violations: 2.14 W8 (minor), 2.14 C5 (minor)
    - 2.14 W8 (minor, evaluator) “and Wayfarer held its course”: It adds an outcome ('held its course') the GDD does not establish for Ignore, which is just 'nothing happens'.
    - 2.14 C5 (minor, evaluator) “left the beacon unanswered”: It leaves out the stranded miners, and the fate of anyone not rescued must stay unstated, so the line should neither imply nor evade it.
  - Reason: The line is mostly safe and fits the Ignore slot, since nothing changes. 'held its course' adds a small invented outcome (W8), and the line should stay neutral about the miners' fate (C5). Trim to the bare fact that the crew moved on.

### `event:E4.A.result` (fixed in pass 1, edit size 0.43)

- **Shipped** (74/100, fail): “Pumps shuddered and caught, and the refinery ran. {crewmate} was hurt in the restart, and the crew carried fuel back to Wayfarer.”
  - Violations: 2.14 W8, 2.14 W8 (minor)
    - 2.14 W8 (major, evaluator) “Pumps shuddered and caught, and the refinery ran. {crewmate} was hurt in the restart”: Pumps and an injury 'in the restart' invent a mechanism and a cause; the GDD only says a random crew member is injured.
    - 2.14 W8 (minor, evaluator) “the crew carried fuel back to Wayfarer”: This invents a mechanism for how the fuel arrived.
  - Reason: The line invents pumps and ties the injury to the restart mechanism, which W8 forbids. E4's refinery injury is permitted, but its cause should be stated plainly without invented parts.
- **Pass 1** (85/100, pass): “The refinery restarted. {crewmate} was hurt, and the crew came away with fuel.”
  - Refiner: Removed the invented pumps, the injury cause and the carrying mechanism, keeping only the restart, the injury and the fuel gained (W8).
  - Violations: 2.14 W9 (minor), 2.14 G6 (minor)
    - 2.14 W9 (minor, evaluator) “{crewmate} was hurt”: E4's refinery injury is allowed, but the placeholder is not in the supplied event placeholders, which are {crewmateA} and {crewmateB} only.
    - 2.14 G6 (minor, evaluator) “came away with fuel”: The line is vague about what happened, but it does match the effect with no numbers.
  - Reason: The line states the hurt plainly and uses no numbers, and the refinery injury is explicitly allowed. But {crewmate} is not an approved placeholder for sector events, and the line is a thin summary with no sensory detail about the refinery (fit).

## Escalated to the developer

None.

## Evaluator claims code rejected

Code checks every violation the Evaluator reports: the quote must be in the line and the rule in the style guide. These were dropped and didn't count.

None.

## Passed first time

- `event:E1.intro` (87): “A distress beacon pulses on the long-range board. It leads to a mining rig adrift and dark, its work lamps out. Wayfarer can answer the call, strip the rig, or hold its course.”
- `event:E1.A.result` (86): “The rescue went through. Kade, a pilot, boarded Wayfarer and took a place with the crew while the storm's arrival slipped sooner.”
- `event:E2.A.result` (89): “The search ran deep into the wreck. Mira, a medic from the frigate, came back with the crew and took a place aboard Wayfarer. The storm's arrival moved sooner.”
- `event:E2.C.result` (92): “The crew left the frigate where it lay. Wayfarer turned away, and the wreck dwindled on the scanner.”
- `event:E3.B.result` (86): “The helm held course and the ion current passed by. Wayfarer's drive stayed even.”
- `event:E4.B.result` (88): “The crew stripped the refinery with cutters and drills, hauling ore back to Wayfarer in loads.”

## Open questions

- **style guide**: May a crew quote name the Captain's order in force ("You said bring it home")? The order varies per mission, so a quote that names one only fits some missions. *Open since assignment 4. Not scored either way until the developer decides.*
- **evaluator**: Is 'drills' and other generic work gear allowed in sector event results, or only in hazard text (G5)? *G5 covers hazard text; it is unclear whether event results may name tools when describing salvage.*
- **evaluator**: Should the failed Opportunity hazard line be allowed to describe the attempt (for example, 'the crew reached for the pod') without naming a cause? *Without guidance on how much attempt detail is allowed, writers either strip the lines bare or invent causes.*
- **evaluator**: Which placeholder should E4's random injured crew member use in event results, given that {crewmateA} and {crewmateB} are the only event placeholders? *A randomly injured member has no fixed identity, so the writer cannot tell whether to name a crew member or use a generic phrase.*
- **evaluator**: May an Ignore result for E1 or E2 acknowledge the miners or wreck at all? *C5 says the fate of anyone not rescued stays unstated, so it is unclear how much a result line may say about them.*

## Agents

| Agent | Calls | Failed attempts | Input | Cache write | Cache read | Output |
|---|---|---|---|---|---|---|
| evaluator | 3 | 0 | 12,644 | 38,898 | 19,449 | 5,315 |
| refiner | 1 | 0 | 5,244 | 18,963 | 0 | 569 |


## Developer edit after the run

- `event:E4.B.result`: the Evaluator passed the shipped line (88) “The crew stripped the refinery with cutters and drills, hauling ore back to Wayfarer in loads.” Cutters and drills are tools the GDD doesn't name, and the hauling is an invented mechanism (2.14 W8); runs 5 and 6 failed the same kind of detail. The developer replaced it by hand: “The crew stripped the refinery and brought its ore aboard Wayfarer.” Changed in `output/audit/sector-events.json` before publishing.
- Not edited, but weak: the three failed Opportunity lines now share one frame (“… stayed out of reach. {crewmate} was hurt …”), and the cargo pod line is the T4 reference word for word.
