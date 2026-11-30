# Style-guide loop: run report

**Status:** complete · **Run:** 20261123-002557 · **GDD:** v1.4 · **Model:** claude-sonnet-5-5 · **Time:** 13 s · **Cost:** $0.10

Pass mark: 85/100 with no major violation. Score = the Evaluator's four dimensions (0–25 each) − 20 per code-check violation.

## Summary

| Source | Lines | Passed first time | Fixed (pass 1 / 2 / 3) | Escalated | Mean score: first → final |
|---|---|---|---|---|---|
| crew-lines.json | 1 | 0 | 1 (1 / 0 / 0) | 0 | 71 → 89 |

## What the loop caught and fixed

Each line that failed, every attempt in order. Edit size is the share of the first text that changed.

### `crew:kade.memory.CREWMATE_DIED_AFTER_MY_DECISION` (fixed in pass 1, edit size 0.64)

- **Shipped** (71/100, fail): “{crewmate} died on a push I voted for. Abort, Captain. Turn us back.”
  - Violations: 1.4, 1.4 (minor), 2.14 T3 (minor)
    - 1.4 (major, code) “{crewmate} died on a”: Shares '{crewmate} died on a' with Vasquez's line for the same slot (“{crewmate} died on a push I voted for. The math changed.”). Give Kade their own words.
    - 1.4 (minor, evaluator) “{crewmate} died on a push I voted for.”: This opening repeats the frame and wording of another line in the slot ('{crewmate} died on a push I voted for. The math changed.'), so the two lines are not distinct.
    - 2.14 T3 (minor, evaluator) “Abort, Captain. Turn us back.”: The line is tagged haunted, but the second half is a blunt command. The remembered guilt is stated flatly, and the quote leans toward the blunt tone.
  - Reason: The line is accurate to the GDD. It recalls a death after Kade's own push vote (A.7), uses the Captain correctly, and stays within 80 characters. It loses fit points because its first sentence copies a sibling line's frame, and the blunt command at the end dilutes the haunted tone (2.14 T3). Rework the opening so it is distinct, and keep the guilt as the main note..
- **Pass 1** (89/100, pass): “I voted to push, and {crewmate} paid for it. I'm not doing that twice.”
  - Refiner: Replaced the shared '{crewmate} died on a push I voted for' opening with Kade's own wording and dropped the blunt 'Abort, Captain. Turn us back.' command so guilt carries the haunted tone (1.4, 2.14 T3).
  - Violations: A.7 (minor), 3.2 (minor)
    - A.7 (minor, evaluator) “{crewmate} paid for it”: "Paid for it" does not state that the crewmate died, so the memory type (a crewmate died after the push) is less clear to the player than it should be.
    - 3.2 (minor, evaluator) “I'm not doing that twice.”: It only implies a changed vote (Abort) and does not clearly show the memory changing the decision, and it shares the "won't do it again" frame with other lines in the slot.
  - Reason: The line is a haunted memory quote with correct they/them neutrality and no invented facts. It is vague about the death ("paid for it") and about the resulting action ("not doing that twice"), which weakens fit under A.7 and 3.2, and its frame overlaps the other lines in the slot. State the death plainly and make the changed vote concrete.</br>

## Escalated to the developer

None.

## Evaluator claims code rejected

Code checks every violation the Evaluator reports: the quote must be in the line and the rule in the style guide. These were dropped and didn't count.

None.

## Passed first time

None.

## Open questions

- **style guide**: May a crew quote name the Captain's order in force ("You said bring it home")? The order varies per mission, so a quote that names one only fits some missions. *Open since assignment 4. Not scored either way until the developer decides.*

## Agents

| Agent | Calls | Failed attempts | Input | Cache write | Cache read | Output |
|---|---|---|---|---|---|---|
| evaluator | 2 | 0 | 4,185 | 15,593 | 15,593 | 949 |
| refiner | 1 | 0 | 1,589 | 15,107 | 0 | 172 |
