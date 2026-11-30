# Style-guide loop: run report

**Status:** complete · **Run:** 20261122-230413 · **GDD:** v1.3 · **Model:** claude-sonnet-5-5 · **Time:** 115 s · **Cost:** $0.89

Pass mark: 85/100 with no major violation. Score = the Evaluator's four dimensions (0–25 each) − 20 per code-check violation.

## Summary

| Source | Lines | Passed first time | Fixed (pass 1 / 2 / 3) | Escalated | Mean score: first → final |
|---|---|---|---|---|---|
| crew-lines.json | 29 | 28 | 1 (0 / 1 / 0) | 0 | 93 → 94 |
| hazard-text.json | 48 | 38 | 8 (7 / 1 / 0) | 2 | 90 → 91 |
| sector-events.json | 22 | 12 | 10 (8 / 2 / 0) | 0 | 85 → 90 |

## What the loop caught and fixed

Each line that failed, every attempt in order. Edit size is the share of the first text that changed.

### `crew:kade.memory.CREWMATE_DIED_AFTER_MY_DECISION` (fixed in pass 2, edit size 0.67)

- **Shipped** (83/100, fail): “Not taking that angle again. {crewmate} didn't make it.”
  - Violations: A.7 (minor), 2.14 T3 (minor)
    - A.7 (minor, evaluator) “Not taking that angle again.”: 'That angle' implies a tactic or cause of the death that the GDD does not name, and it does not say the push was the player's own decision.
    - 2.14 T3 (minor, evaluator) “Not taking that angle again. {crewmate} didn't make it.”: The line is also used verbatim for Mira, so it is not distinct and loses the speaker's personal voice.
  - Reason: Haunted tone and the placeholder are right for a memory quote. 'That angle' hints at a tactic the GDD does not establish and weakens the link to a death after the speaker's own decision (A.7). The line is reused across speakers, so it is not distinct.
- **Pass 1** (83/100, fail): “I voted to push, and {crewmate} died. I'm done pushing blind, Captain.”
  - Refiner: Replaced 'that angle' with a plain statement that Kade voted to push and {crewmate} died, and gave it Kade's own voice (A.7, T3).
  - Violations: 2.14 T1 (minor), 2.14 T3 (minor), 4.9 (minor)
    - 2.14 T1 (minor, evaluator) “I'm done pushing blind”: Declaring they are done pushing blind is a firm personality statement that sits oddly with a Reckless trait and implies a permanent change, whereas memories fade.
    - 2.14 T3 (minor, evaluator) “I voted to push, and {crewmate} died.”: It names the vote and the death plainly but never names the hazard category the memory applies to, so it is thin as a haunted memory quote, and the 'blind' framing adds a judgment.
    - 4.9 (minor, evaluator) “I'm done pushing blind, Captain.”: It does not clearly state the changed vote (Abort), so the player may not know what Kade is choosing.
  - Reason: The line recalls the memory and uses the {crewmate} placeholder, and it fits Kade's voice. 'Done pushing blind' implies a permanent change and a judgment (T1, T3), and the line never says Kade is aborting, which weakens its fit. Make the vote change explicit and keep it situational.}
- **Pass 2** (94/100, pass): “{crewmate} died on a push I voted for. Abort, Captain. Turn us back.”
  - Refiner: Dropped 'done pushing blind' (permanent change, judgment; T1/T3), kept the recalled loss and guilt, and stated the Abort vote plainly (4.9).
  - Violations: 2.14 T3 (minor), 2.14 G3 (minor)
    - 2.14 T3 (minor, evaluator) “Abort, Captain. Turn us back.”: The haunted memory quote turns into a blunt vote order, so the remembered loss gets less weight than the command.
    - 2.14 G3 (minor, evaluator) “{crewmate} died on a push I voted for.”: This opening matches the frame of another line in the slot ('{crewmate} died on a push I voted for. The math changed.'), so the lines are not distinct.
  - Reason: The line names the memory correctly and keeps Kade's Reckless trait in view by using a push they voted for, and it uses no pronouns. Under 2.14 T3 it reads more as a blunt order than haunted, and it shares its opening frame with another line in the slot, which is a minor distinctness issue.

### `hazard:collapsing_shaft.passed` (fixed in pass 1, edit size 0.49)

- **Shipped** (71/100, fail): “The crew went down the groaning shaft and back up again before the walls closed in, and brought the cargo with them.”
  - Violations: 2.9, 2.14 W8 (minor)
    - 2.9 (major, evaluator) “went down the groaning shaft and back up again before the walls closed in, and brought the cargo with them”: Says the crew went back up and brought the cargo out, implying the mission has ended, though another hazard may follow.
    - 2.14 W8 (minor, evaluator) “back up again before the walls closed in”: Adds a descent-and-return tactic and walls closing in, which the GDD does not name.
  - Reason: The passed line sends the crew back up and out, which could contradict a following hazard (2.9, A.8). It also adds a descent/return tactic and closing walls (W8).
- **Pass 1** (87/100, pass): “The crew got past the groaning shaft as it shifted around them, and loaded this stretch's share of the cargo.”
  - Refiner: Removed the back-up-and-out return and the closing walls, so the trip is not ended and no tactic is added (2.9, W8).
  - Violations: 2.14 G1 (minor), 2.14 W8 (minor)
    - 2.14 G1 (minor, evaluator) “loaded this stretch's share of the cargo”: 'Share' is interface and mechanics wording in narration.
    - 2.14 W8 (minor, evaluator) “as it shifted around them”: The shaft shifting is acceptable, but the line is vague and does not say how the crew got past, so it is generic for the hazard.
  - Reason: The line is true to the GDD and the tone is right. 'This stretch's share' is mechanics wording in narration (G1), and the line has little detail specific to a collapsing shaft, which weakens fit.}

### `hazard:burrowing_predators.failed` (fixed in pass 2, edit size 0.43)

- **Shipped** (81/100, fail): “The earth gave way and something seized {crewmate}, who was hurt. The crew withdrew with only what they already had.”
  - Violations: 2.14 W8 (minor), 2.14 T2 (minor), 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “something seized {crewmate}”: Invents a mechanism (the predators seizing a crewmate) and 'something' is vague about the hazard.
    - 2.14 T2 (minor, evaluator) “something seized {crewmate}, who was hurt”: The injury is stated vaguely, with an ominous 'something' rather than plainly.
    - 2.14 W8 (minor, evaluator) “The earth gave way”: Collapse of the ground is a terrain event not named for burrowing predators.
  - Reason: Correctly states a hurt crewmate and that the crew left with what they already had. The line is vague and ominous ('something seized') rather than a concrete observation of burrowing predators, and it adds a collapse event (W8, T2).
- **Pass 1** (83/100, fail): “The predators broke through the surface and {crewmate} was hurt. The crew turned back with only what they already had.”
  - Refiner: Replaced 'something seized' and the ground giving way with burrowing creatures breaking the surface, and stated the injury plainly (W8, T2).
  - Violations: 2.14 W8 (minor), 2.14 G1 (minor)
    - 2.14 W8 (minor, evaluator) “The predators broke through the surface”: Predators breaking through the surface is consistent with burrowing, but the line is stripped to bare detail and shares its frame with the other failed lines.
    - 2.14 G1 (minor, evaluator) “with only what they already had”: This is fine as outcome wording, but it repeats the stock phrase used by other lines in the slot.
  - Reason: The line is accurate: it names the hurt crew member and says the crew kept what they already had, with no overreach. It is thin and generic for the hazard (fit), and it reuses a frame shared with other lines in the slot.}
- **Pass 2** (91/100, pass): “Soil heaved and furrowed under the crew. Something burrowing hit {crewmate}, who was hurt, and the shuttle left with the cargo already aboard.”
  - Refiner: Added sensory detail of the burrowing (soil heaving, furrows) and replaced the stock 'what they already had' phrase (W8, G1).
  - Violations: 2.14 G1 (minor), 2.14 W8 (minor)
    - 2.14 G1 (minor, evaluator) “Something burrowing hit {crewmate}”: 'Something burrowing' is vague, and the line never shows what the predators look or sound like, so little is pictured.
    - 2.14 W8 (minor, evaluator) “left with the cargo already aboard”: 'Cargo already aboard' wording is a flat, abstract mechanics phrase, and the 'hit' is not clearly an attack by predators.
  - Reason: The line is true to the GDD and states the injury plainly. It is weakly specific to burrowing predators (G1 minor), and its wording about what the predators did is vague and abstract.  Fit loses a few points for thin detail.

### `hazard:territorial_beast.failed` (fixed in pass 1, edit size 0.17)

- **Shipped** (84/100, fail): “The beast charged without warning. {crewmate} was knocked down and hurt, and the crew retreated to the shuttle.”
  - Violations: 2.14 W9 (minor), 2.14 G1 (minor)
    - 2.14 W9 (minor, evaluator) “knocked down and hurt”: The injury is stated plainly, but 'knocked down' adds a specific mechanism for the injury that the GDD doesn't specify.
    - 2.14 G1 (minor, evaluator) “without warning”: Implies the crew's expectations or awareness, a thought not supplied by the state.
  - Reason: The line fits the failed slot, names {crewmate} and keeps the shuttle return. However, 'without warning' implies the crew's perception (G1), and 'knocked down' adds an injury mechanism (W9). Neither is serious, but both are avoidable.
- **Pass 1** (85/100, pass): “The beast charged. {crewmate} was hurt, and the crew retreated to the shuttle.”
  - Refiner: Dropped 'without warning' and 'knocked down' so no perception or injury mechanism is added (G1, W9).
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “The beast charged. {crewmate} was hurt, and the crew retreated to the shuttle.”: The line is reduced to a bare outcome with little detail of the beast and does not say the crew came home with what they already had.
  - Reason: It is true to the GDD and plain in tone, but it is too bare to picture (fit). It also does not say that the cargo already collected was kept.}

### `hazard:fuel_vent_eruption.passed` (fixed in pass 1, edit size 0.73)

- **Shipped** (84/100, fail): “The crew waited out the first jets, crossed while the vents quieted and took the cargo before pressure built again.”
  - Violations: 2.14 W8 (minor), 2.14 G1 (minor), A.8 (minor)
    - 2.14 W8 (minor, evaluator) “waited out the first jets, crossed while the vents quieted”: Describes a timing tactic (waiting, crossing during a lull) the GDD doesn't name.
    - 2.14 G1 (minor, evaluator) “before pressure built again”: Invents a pressure mechanism and uses mechanics-flavored narration.
    - A.8 (minor, evaluator) “took the cargo”: Reads as if the whole planet's cargo was collected, though only this hazard's share is taken and another hazard may follow.
  - Reason: The line fits the slot and does not send the crew home. It adds an invented tactic (waiting out jets, a pressure cycle), which W8 and G1 disallow. Pressure is a mechanism the GDD never names.
- **Pass 1** (91/100, pass): “The vents roared and threw jets of hot vapor, and the crew got past them and loaded this stretch's share.”
  - Refiner: Removed the waiting/crossing tactic and the pressure cycle; now describes the vents themselves and only this hazard's share (W8, G1, A.8).
  - Violations: 2.14 G1 (minor)
    - 2.14 G1 (minor, evaluator) “loaded this stretch's share”: 'Share' is mechanics wording in narration.
  - Reason: The line is specific to vents, with jets of hot vapor, and true to the GDD. Replace 'this stretch's share' with a plain cargo statement (G1).}

### `hazard:rich_deep_vein.passed` (fixed in pass 1, edit size 0.22)

- **Shipped** (88/100, fail): “The crew cut into the glittering vein, loaded what they took and returned to the shuttle.”
  - Violations: A.8
    - A.8 (major, evaluator) “returned to the shuttle”: A passed line can't send the crew home, because another hazard may follow on the same planet.
  - Reason: The line has the crew return to the shuttle after passing, which contradicts A.8 since another hazard may follow. It is otherwise specific to the vein and cleanly written.
- **Pass 1** (89/100, pass): “The crew cut into the glittering vein and loaded what they took from it.”
  - Refiner: Removed 'returned to the shuttle' so the passed line doesn't end the trip (A.8).
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “glittering vein”: 'Glittering' is allowed sensory detail, but 'cut into' implies a drilling tactic that does not fit a hazard where proceeding just passes.
  - Reason: The line is vivid and distinct. It implies a method of work the GDD does not name, which is a minor W8 matter.}

### `hazard:rich_deep_vein.failed` (fixed in pass 1, edit size 0.50)

- **Shipped** (86/100, fail): “The crew went deeper along the seam and the rock gave way. {crewmate} was hurt in the fall, and the haul was lost.”
  - Violations: 2.9
    - 2.9 (major, evaluator) “the haul was lost”: Implies the whole haul was lost, but only this hazard's share is lost and the shuttle keeps what it already had.
  - Reason: The line says the haul was lost, which contradicts 2.9 and the slot job: only this hazard's share is lost. 'Went deeper' is also a mechanic implying a push, though a failure can follow any vote. The injury is stated plainly.
- **Pass 1** (86/100, pass): “The rock gave way along the seam. {crewmate} was hurt, and the crew left with what they already had.”
  - Refiner: Replaced 'the haul was lost' with the crew leaving with what they already had, and removed the 'went deeper' push wording (2.9).
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “The rock gave way along the seam.”: A rock seam giving way is a cause the GDD does not name for the vein, a mechanism rather than the hazard's own look.
  - Reason: The outcome is correct: the crew kept what they had and one was hurt. Rock giving way is an invented mechanism for an Opportunity hazard (W8) and blurs it with a Structural collapse.}

### `hazard:derelict_cargo_pod.failed` (escalated, edit size 0.00)

- **Shipped** (83/100, fail): “The pod shifted as the crew dug deeper into it. {crewmate} was caught by the falling plating and hurt, and the cargo was lost.”
  - Violations: 2.14 W8, 2.9, 2.14 G1 (minor)
    - 2.14 W8 (major, evaluator) “falling plating”: Falling plating and the pod shifting add objects and a mechanism the GDD doesn't name.
    - 2.9 (major, evaluator) “and the cargo was lost”: This implies the whole haul was lost; only this hazard's share is lost and earlier cargo is kept.
    - 2.14 G1 (minor, evaluator) “dug deeper into it”: This is mechanics wording echoing the push action, and it implies a tactic.
  - Reason: The cargo-lost wording contradicts 2.9, since only this share is lost and earlier cargo stays. The falling plating is an invented mechanism (W8), and the line reads as mechanics-speak (G1).
- **Pass 1** (82/100, fail): “The pod gave way. {crewmate} was hurt, and the crew left with what they already had.”
  - Refiner: Removed falling plating and 'dug deeper', and replaced 'the cargo was lost' with the crew keeping what they already had (W8, 2.9, G1).
  - Violations: 2.14 W8 (minor), 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “The pod gave way.”: 'Gave way' adds a mechanism for the pod that the GDD does not name and is vague about what happened.
    - 2.14 W8 (minor, evaluator) “The pod gave way. {crewmate} was hurt”: The line is bare and has no detail specific to a derelict pod.
  - Reason: The line is too bare and vague to picture (fit), and 'gave way' adds an unnamed mechanism (W8).}
- **Pass 2** (80/100, fail): “The pod's dented hull groaned as the crew worked at it. {crewmate} was hurt, and the share inside was lost.”
  - Refiner: Removed the unnamed 'gave way' mechanism and described only the pod's look and sound (W8).
  - Violations: 2.14 W8 (minor), 2.9, 2.14 G1 (minor)
    - 2.14 W8 (minor, evaluator) “The pod's dented hull groaned as the crew worked at it.”: The crew 'working at' the pod and a dented hull that groans add an unnamed tactic and a feature the GDD does not give.
    - 2.9 (major, evaluator) “and the share inside was lost”: A failed check ends the mission and the shuttle comes home, but the line never says the crew returned, so the player cannot tell the mission ended; the share also 'inside' the pod is a mechanic phrased as an object.
    - 2.14 G1 (minor, evaluator) “the share inside was lost”: 'Share' is interface vocabulary used in narration.
  - Reason: The line fails to tell the player the mission ended and the shuttle returned (2.9), and 'the share' is mechanics language in narration (G1). Fit is hurt and W8 is slightly breached by adding the crew's method. The injury itself is plain.
- **Pass 3** (78/100, fail): “The cargo pod sat dented and silent. {crewmate} was hurt, the pod's contents were lost, and the crew turned back to the shuttle.”
  - Refiner: Removed the crew's method and the groaning hull (W8), replaced 'share' with 'the pod's contents' (G1), and added the crew turning back to the shuttle so the mission end is clear (2.9).
  - Violations: 2.9 (minor), 2.14 W8 (minor), 2.14 G1 (minor), 2.14 G1 (minor)
    - 2.9 (minor, evaluator) “the pod's contents were lost, and the crew turned back to the shuttle”: Only this hazard's share is lost and the shuttle comes home with what it already had, but the line implies the contents were all lost and gives no sign of the cargo already aboard.
    - 2.14 W8 (minor, evaluator) “dented and silent”: Pod damage and silence are detail the GDD does not name for the pod, so they drift toward an invented object state.
    - 2.14 G1 (minor, evaluator) “the pod's contents were lost”: Describing 'contents' as lost speaks in mechanics, and the line never says how the crew failed.
    - 2.14 G1 (minor, evaluator) “The cargo pod sat dented and silent.”: The setup is a static scene with no event, so nothing shows how the crew was hurt, and a pod being 'silent' is a mood not an operational observation.
  - Reason: The line is nearly identical in frame to the beacon line (same slot), and the injury has no cause, so a reader cannot tell what went wrong at the pod (fit). 'Dented and silent' and 'contents were lost' are mild W8/G1/2.9 issues; it should say the share was lost, or that the shuttle left with what it already had, and describe a concrete event.

### `hazard:storm_tracking_beacon.setup` (fixed in pass 1, edit size 0.41)

- **Shipped** (83/100, fail): “A storm-tracking beacon stands on a ridge, its lamp blinking. Its antenna turns slowly, and a faint tone repeats from the casing.”
  - Violations: 2.14 W8 (minor), 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “stands on a ridge, its lamp blinking”: The ridge and the lamp are terrain and objects the GDD doesn't name.
    - 2.14 W8 (minor, evaluator) “Its antenna turns slowly, and a faint tone repeats from the casing.”: The antenna and casing are mechanisms the GDD doesn't name for the beacon.
  - Reason: The setup is evocative and in present tense, but the ridge, lamp, antenna and casing are invented details (W8). It also says nothing to show this is a storm-tracking beacon beyond its name.
- **Pass 1** (89/100, pass): “A storm-tracking beacon blinks in the dark. A faint tone repeats from it, steady and patient.”
  - Refiner: Removed the invented ridge, lamp, antenna and casing; kept only the beacon's blinking and tone (W8).
  - Violations: 2.14 G1 (minor)
    - 2.14 G1 (minor, evaluator) “steady and patient”: 'Patient' attributes intent or mood to the beacon.
  - Reason: The line is present tense and specific to the beacon. 'Patient' implies awareness, which brushes against W2 and G1, so drop it.}

### `hazard:storm_tracking_beacon.passed` (fixed in pass 1, edit size 0.39)

- **Shipped** (85/100, fail): “The beacon's dish kept turning as the crew worked at its base. They loaded the cargo and walked back.”
  - Violations: 2.14 W8 (minor), 2.14 G1
    - 2.14 W8 (minor, evaluator) “The beacon's dish kept turning as the crew worked at its base.”: The dish and working at its base are invented parts and tactics.
    - 2.14 G1 (major, evaluator) “walked back”: Sends the crew back, but another hazard may follow a passed one.
  - Reason: Walking back implies the mission is ending, which a passed line cannot do because another hazard may follow (A.8). The dish is an invented part (W8). It also says nothing of the beacon's storm-tracking nature.
- **Pass 1** (91/100, pass): “The beacon kept blinking and its tone kept repeating as the crew got past it and loaded the cargo.”
  - Refiner: Removed the dish and base tactic and the 'walked back' return, ending on the cargo being loaded (W8, G1).
  - Violations: 2.14 G1 (minor)
    - 2.14 G1 (minor, evaluator) “got past it and loaded the cargo”: The line says nothing of the beacon delaying the storm, and 'got past it' is generic.
  - Reason: The line is true and past tense, and it keeps the beacon in view. It is slightly generic about how the crew passed.}

### `hazard:storm_tracking_beacon.failed` (escalated, edit size 0.00)

- **Shipped** (84/100, fail): “The crew pushed on at the beacon and its mast came down. {crewmate} was struck and hurt, and the crew left with what they already had.”
  - Violations: 2.14 W8, 2.14 G1 (minor)
    - 2.14 W8 (major, evaluator) “its mast came down”: A mast collapsing is an invented object and mechanism of failure.
    - 2.14 G1 (minor, evaluator) “pushed on at the beacon”: Uses the push mechanic's wording in narration.
  - Reason: The falling mast adds a cause and a structure the GDD doesn't name (W8). Pushed on is mechanics talk in narration (G1). The injury and the crew leaving with what they already had are correct.
- **Pass 1** (70/100, fail): “The crew went deeper at the beacon and the ground gave way. {crewmate} was hurt, and the crew left with what they already had.”
  - Refiner: Removed the invented mast and the push-mechanic wording 'pushed on' in favor of a plain physical description (W8, G1).
  - Violations: 2.14 W8, A.7, 2.14 G1 (minor)
    - 2.14 W8 (major, evaluator) “the ground gave way”: Invents a ground collapse the beacon hazard does not have, which is a mechanism the GDD doesn't name and reads like a Structural hazard.
    - A.7 (major, evaluator) “The crew went deeper at the beacon”: Fixes the action as pushing deeper, but a failed outcome can follow Proceed or Push, so it may be false.
    - 2.14 G1 (minor, evaluator) “the crew left with what they already had”: Almost the same as other lines in the slot, so it can't be told apart from them, and it is generic.
  - Reason: The line says the ground gave way, which invents a terrain mechanism not tied to the storm-tracking beacon (W8) and makes it indistinguishable from the Structural hazards. It also asserts the crew pushed deeper, which isn't supplied. Make it beacon-specific and keep the action unstated.
- **Pass 2** (72/100, fail): “The beacon's pulse flared and its tracking signal spiked. {crewmate} was hurt, and the beacon's share was lost.”
  - Refiner: Removed the ground collapse and the stated push action, and made the line beacon-specific with pulse and signal detail (W8, A.7, G1).
  - Violations: 2.14 W8, 2.9, 2.14 G1 (minor)
    - 2.14 W8 (major, evaluator) “The beacon's pulse flared and its tracking signal spiked.”: A 'pulse' that 'flares' and a 'tracking signal spiking' invent a mechanism for the beacon, and the spike implies the injury was caused by it, which the GDD does not say.
    - 2.9 (major, evaluator) “and the beacon's share was lost”: A failed hazard ends the mission and the shuttle returns, but the line never says so.
    - 2.14 G1 (minor, evaluator) “the beacon's share was lost”: 'Share' is interface vocabulary in narration.
  - Reason: It invents a pulse and signal mechanism for the beacon (W8) and does not tell the player that the mission ended and the shuttle came home (2.9). 'Share' is mechanics language (G1). The injury is stated plainly.
- **Pass 3** (70/100, fail): “The beacon stood still on the ground. {crewmate} was hurt, the beacon's cargo was lost, and the crew turned back to the shuttle.”
  - Refiner: Removed the invented pulse and signal spike (W8), replaced 'share' with 'cargo' (G1), and added the crew turning back to the shuttle so the mission end is clear (2.9).
  - Violations: 2.14 W8, 2.14 G1 (minor), A.7, 2.9 (minor)
    - 2.14 W8 (major, evaluator) “The beacon stood still on the ground.”: Placing the beacon 'on the ground' adds a terrain/object detail the GDD does not name, and the beacon is a hazard rather than a thing that 'stands'.
    - 2.14 G1 (minor, evaluator) “the beacon's cargo was lost”: The beacon has no 'cargo' in the GDD; it delays the storm, and 'lost' speaks in mechanics for a share.
    - A.7 (major, evaluator) “{crewmate} was hurt”: The line gives no cause of the injury, so the player cannot tell what happened at the beacon.
    - 2.9 (minor, evaluator) “the crew turned back to the shuttle”: The line does not say the shuttle left with what it already had.
  - Reason: The beacon line is a near copy of the pod line (same slot), and the beacon 'standing still on the ground' invents a terrain detail (W8). The injury has no cause and 'the beacon's cargo' is invented; the beacon has no cargo in the GDD, so the line fails its slot.

### `event:E1.intro` (fixed in pass 1, edit size 0.31)

- **Shipped** (73/100, fail): “A distress beacon pulses on the long-range board. It leads to a mining rig adrift and dark, its work lamps out. Wayfarer can answer the call, strip the rig, or hold its course.”
  - Violations: 2.14 W6, 2.14 W8 (minor), 2.14 C5 (minor), 2.14 W1
    - 2.14 W6 (major, evaluator) “Wayfarer can answer the call”: Wayfarer is given no article, which reads as broken English.
    - 2.14 W8 (minor, evaluator) “its work lamps out”: Work lamps are an invented detail for the rig.
    - 2.14 C5 (minor, evaluator) “adrift and dark”: Adrift and dark describes the rig's state and implies a cause, while the choices call it a wreck with no cause given.
    - 2.14 W1 (major, evaluator) “a mining rig”: The GDD names stranded miners; a rig adrift with no people mentioned is a different premise, and the line never mentions miners.
  - Reason: The intro never mentions the stranded miners, which is the event's premise (W1, 2.11). Wayfarer without an article reads oddly (W6), and the lamps and adrift state add invented details (W8, C5).
- **Pass 1** (92/100, pass): “A distress beacon pulses on the long-range board. Stranded miners wait beside their wrecked rig. The ship can answer the call, salvage the rig, or hold its course.”
  - Refiner: Added the stranded miners, removed lamps and 'adrift and dark', and replaced bare 'Wayfarer' with 'the ship' (W1, W6, W8, C5).
  - Violations: none
  - Reason: Describes only the beacon, the miners and the wrecked rig, and the three options map to the choices. No causes are assigned, and it is present tense and within 240 characters.

### `event:E1.A.result` (fixed in pass 1, edit size 0.42)

- **Shipped** (71/100, fail): “The rescue went through. Kade, a pilot, boarded Wayfarer and took a place with the crew while the storm's arrival slipped sooner.”
  - Violations: 2.14 W1 (minor), 2.14 G6 (minor), 2.14 W1, 2.14 G1 (minor)
    - 2.14 W1 (minor, evaluator) “Kade, a pilot, boarded Wayfarer”: Missing article for the ship name reads awkwardly; the spec allows Wayfarer or the ship.
    - 2.14 G6 (minor, evaluator) “while the storm's arrival slipped sooner”: Slipped sooner is slightly off, since the arrival moves sooner, not slips.
    - 2.14 W1 (major, evaluator) “The rescue went through.”: The line does not say the miners were rescued; the other miners must not be mentioned again, but the text sets no clear outcome.
    - 2.14 G1 (minor, evaluator) “took a place with the crew”: Vague phrase.
  - Reason: Awkward ship-name usage (W6) and the vague opening weaken the result, though no numbers appear (G6). It should say plainly that Kade joined and that the storm's arrival moved sooner.
- **Pass 1** (93/100, pass): “The miners were taken aboard. Kade joined the crew, and the storm's arrival moved sooner.”
  - Refiner: Stated plainly that the rescue happened and Kade joined, used no ship name, and fixed the storm phrasing (W1, W6, G6).
  - Violations: none
  - Reason: Says what happened in words without numbers, and the storm timing is phrased as its arrival moving sooner (G6). Both effects are covered.

### `event:E1.B.result` (fixed in pass 1, edit size 0.17)

- **Shipped** (82/100, fail): “Crew in suits worked the rig's frame with cutters and drills, and ore came back aboard in loads. The storm's arrival moved sooner.”
  - Violations: 2.14 W8 (minor), 2.14 G6 (minor)
    - 2.14 W8 (minor, evaluator) “Crew in suits worked the rig's frame with cutters and drills”: Cutters and the frame are tools and parts the GDD doesn't name, though generic gear is allowed.
    - 2.14 G6 (minor, evaluator) “ore came back aboard in loads”: Loads is vague but gives no number, so it is fine; the concern is mild.
  - Reason: The line fits the choice and uses no numbers (G6). Cutters and the rig's frame go slightly beyond the GDD (W8), and it lacks a crew-voiced tone.
- **Pass 1** (85/100, pass): “Crew in suits worked the wrecked rig with tools and drills, and the ore came aboard. The storm's arrival moved sooner.”
  - Refiner: Dropped the cutters and the frame, and simplified the ore wording (W8).
  - Violations: 2.14 W8 (minor), 2.14 G1 (minor)
    - 2.14 W8 (minor, evaluator) “Crew in suits worked the wrecked rig with tools and drills”: The GDD doesn't say how the salvage was done, and drills are an added mechanism, though generic gear is allowed elsewhere.
    - 2.14 G1 (minor, evaluator) “and the ore came aboard”: A little vague, but it is acceptable as a result line.
  - Reason: The line conveys the choice and the storm moving sooner, with no numbers. The salvage method (suits, tools, drills) is a small W8 embellishment beyond the GDD.

### `event:E1.C.result` (fixed in pass 1, edit size 0.45)

- **Shipped** (77/100, fail): “The crew left the beacon unanswered. Wayfarer held its course, and the signal faded from the board.”
  - Violations: 2.14 W6 (minor), 2.14 W8 (minor), 2.14 C5
    - 2.14 W6 (minor, evaluator) “Wayfarer held its course”: Wayfarer is used as a bare name, which is allowed, but 'its' treats it as a ship while the sentence has no article; this is acceptable, so no issue here beyond the rest.
    - 2.14 W8 (minor, evaluator) “the signal faded from the board”: Adds a 'board' object and a signal fading, which the GDD does not name; a beacon exists but a board does not.
    - 2.14 C5 (major, evaluator) “left the beacon unanswered”: E1 states the fate of anyone not rescued stays unstated; 'faded' implies the signal ended, hinting at their fate, and no miners are mentioned.
  - Reason: The line implies an outcome for the stranded miners with the signal fading (C5), and adds a 'board' not in the GDD (W8). Reword to state only that the crew ignored the beacon and held course.  The result is otherwise plain and number-free.
- **Pass 1** (89/100, pass): “The crew ignored the beacon and moved on. The ship held its course.”
  - Refiner: Removed the fading signal and board and kept only that the crew ignored the beacon, with 'the ship' replacing the bare name (C5, W8, W6).
  - Violations: 2.14 G1 (minor)
    - 2.14 G1 (minor, evaluator) “The ship held its course.”: Slightly redundant with the first sentence and thin on detail.
  - Reason: A plain and correct result for Ignore. It is a little bare, and the second sentence repeats the first.

### `event:E2.A.result` (fixed in pass 1, edit size 0.38)

- **Shipped** (78/100, fail): “The search ran deep into the wreck. Mira, a medic from the frigate, came back with the crew and took a place aboard Wayfarer. The storm's arrival moved sooner.”
  - Violations: 2.14 W8 (minor), 2.14 C4
    - 2.14 W8 (minor, evaluator) “The search ran deep into the wreck.”: Invents the search's progress and the wreck's interior depth.
    - 2.14 C4 (major, evaluator) “Mira, a medic from the frigate, came back with the crew”: Implies Mira was found aboard and 'came back with the crew' invents an encounter; the GDD only says she is a medic from the wrecked frigate and joins.
  - Reason: The line invents the encounter, that Mira was found in the search and came back with the crew (W8, C4). Keep it to Mira joining and the storm's arrival moving sooner; the G6 storm phrasing is correct.
- **Pass 1** (89/100, pass): “The crew searched the wreck. Mira joined the crew, and the storm's arrival moved sooner.”
  - Refiner: Removed the invented search depth and the encounter details, stating only that Mira joined (W8, C4).
  - Violations: A.7 (minor)
    - A.7 (minor, evaluator) “The crew searched the wreck.”: Generic; it doesn't mention anything specific to the medical frigate.
  - Reason: Accurate and number-free, with the storm timing phrased per G6. It is a bit generic for the medical frigate slot.

### `event:E2.C.result` (fixed in pass 1, edit size 0.22)

- **Shipped** (83/100, fail): “The crew left the frigate where it lay. Wayfarer turned away, and the wreck dwindled on the scanner.”
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “the wreck dwindled on the scanner”: Adds a scanner display detail; scanning exists in the GDD but not this display behavior.
  - Reason: A plain ignore result that assigns no cause and no fate. The scanner detail is a small embellishment (W8).
- **Pass 1** (88/100, pass): “The crew left the frigate where it lay. The ship turned away, and the wreck fell behind.”
  - Refiner: Replaced the scanner detail with the wreck falling behind, and 'Wayfarer' with 'the ship' (W8).
  - Violations: 2.14 C5 (minor)
    - 2.14 C5 (minor, evaluator) “the wreck fell behind”: Close to implying the crew's fate is settled; it is mostly fine but treads on the unstated fate of the wreck.
  - Reason: Clear that the crew ignored the wreck. The phrasing avoids assigning a cause, and only the closing clause is slightly extra.

### `event:E3.B.result` (fixed in pass 2, edit size 0.27)

- **Shipped** (83/100, fail): “The helm held course and the ion current passed by. Wayfarer's drive stayed even.”
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “Wayfarer's drive stayed even.”: Adds drive behavior that the GDD does not establish.
  - Reason: The line shows the choice outcome clearly. The drive remark is an unneeded addition (W8).
- **Pass 1** (84/100, fail): “The helm held course and the ion current passed by.”
  - Refiner: Dropped the unestablished drive detail (W8).
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “The helm held course”: Names a helm, which is a station the GDD doesn't establish aboard.
  - Reason: The result is clear and has no numbers. The helm is a small invented station (W8); use the ship instead.
- **Pass 2** (88/100, pass): “The ship held course and the ion current passed by.”
  - Refiner: Replaced the invented 'helm' with 'the ship' (W8).
  - Violations: 2.11 (minor)
    - 2.11 (minor, evaluator) “the ion current passed by”: The result line gives the player little to picture, and 'passed by' implies the current moves past, which is new detail.
  - Reason: The line is correct, and it has no numbers (G6). It is bare and generic, so fit loses some points because allowed sensory detail about the ion current or the ship is missing.

### `event:E4.intro` (fixed in pass 2, edit size 0.32)

- **Shipped** (79/100, fail): “A derelict refinery drifts ahead, silent, with rust along its gantries and its control hatch ajar. The crew decide whether to bring it back to life, tear it down, or pass.”
  - Violations: 2.14 W8 (minor), 2.14 G2 (minor)
    - 2.14 W8 (minor, evaluator) “with rust along its gantries and its control hatch ajar”: Adds gantries and a control hatch, specific structures the GDD does not name, though a refinery may be described.
    - 2.14 G2 (minor, evaluator) “The crew decide whether to bring it back to life, tear it down, or pass.”: Recaps the choices in prose instead of letting the buttons carry them.
  - Reason: Atmosphere is good and present tense is right, but gantries and a control hatch are added structures (W8). The choice recap duplicates the buttons.
- **Pass 1** (80/100, fail): “A derelict refinery drifts ahead, worn and silent.”
  - Refiner: Removed the gantries, hatch and the choice recap, leaving a general description (W8, G2).
  - Violations: 2.11
    - 2.11 (major, evaluator) “A derelict refinery drifts ahead, worn and silent.”: It does not set up the choices (restart, strip or ignore), so the player isn't told what can be done.
  - Reason: The atmosphere is fine and invents no cause, but the intro stops at a description and doesn't prepare the three choices the slot needs (2.11). Compare the E1 intro, which names its options.
- **Pass 2** (88/100, pass): “A derelict refinery drifts ahead, silent, rust along its gantries. The crew can restart it, strip it for ore, or pass it by.”
  - Refiner: Shortened the setup and added a sentence naming restart, strip and ignore so the choices are prepared (2.11).
  - Violations: 2.14 W8 (minor), 2.14 G6 (minor)
    - 2.14 W8 (minor, evaluator) “rust along its gantries”: Gantries are an unnamed structure and add terrain-like detail; the refinery is only named, not described.
    - 2.14 G6 (minor, evaluator) “drifts ahead”: A refinery is human-built and could also be on a planet, so 'drifts' adds an unestablished location.
  - Reason: The intro is close to what the event names, with the three choices clearly set up, and it is plain in tone. The gantries and the drifting add details the GDD does not establish (W8 minor).

### `event:E4.A.result` (fixed in pass 1, edit size 0.27)

- **Shipped** (80/100, fail): “Pumps shuddered and caught, and the refinery ran. {crewmate} was hurt in the restart, and the crew carried fuel back to Wayfarer.”
  - Violations: 2.14 W8 (minor), 2.14 W9 (minor)
    - 2.14 W8 (minor, evaluator) “Pumps shuddered and caught, and the refinery ran.”: Adds pumps as a mechanism the GDD does not name.
    - 2.14 W9 (minor, evaluator) “{crewmate} was hurt in the restart”: E4's refinery injury is allowed, but 'hurt' does not state the injury plainly or that it lasts.
  - Reason: The restart result covers fuel and the injury and uses the placeholder correctly. Pumps are an invented mechanism (W8) and the injury wording could be plainer (T2).
- **Pass 1** (90/100, pass): “The refinery restarted. {crewmate} was injured in the restart, and the crew carried fuel back to the ship.”
  - Refiner: Removed the invented pumps, stated the injury plainly, and used 'the ship' (W8, W9, W6).
  - Violations: 2.14 G1 (minor)
    - 2.14 G1 (minor, evaluator) “The refinery restarted.”: Passive and slightly thin; the cause of the injury is left unstated, which is fine.
  - Reason: Matches E4's listed refinery injury and mentions the fuel and injury without numbers. It is correct and a little plain.

### `event:E4.B.result` (fixed in pass 1, edit size 0.41)

- **Shipped** (83/100, fail): “The crew stripped the refinery with cutters and drills, hauling ore back to Wayfarer in loads.”
  - Violations: 2.14 W6, 2.14 W8, 2.14 G1 (minor)
    - 2.14 W6 (major, evaluator) “back to Wayfarer in loads”: Gives the ship's name an article-free but unneeded form is fine, yet 'back to Wayfarer' sits oddly; the real problem is the invented tools and hauling method.
    - 2.14 W8 (major, evaluator) “with cutters and drills”: Names cutters, a tool the GDD doesn't establish, and adds a stripping method; this is invented tactics/mechanism, not hazard description.
    - 2.14 G1 (minor, evaluator) “in loads”: Adds an invented hauling detail beyond the supplied outcome.
  - Reason: The line invents stripping tools (cutters, drills) and a hauling method, breaking W8. Keep the outcome plain: the refinery was stripped and ore taken aboard, with only the refinery's own look as detail.\|
- **Pass 1** (90/100, pass): “The crew stripped the derelict refinery and brought the ore aboard the ship.”
  - Refiner: Removed the invented cutters, drills and hauling method (W8, G1) and replaced 'back to Wayfarer in loads' with plain 'aboard the ship' (W6).
  - Violations: 4.9 (minor)
    - 4.9 (minor, evaluator) “brought the ore aboard the ship”: The line is generic: it only restates the choice and gives no sense of what stripping the refinery looked or sounded like, though the slot allows sensory detail about the named refinery.
  - Reason: The line is true to the GDD and has no numbers, no invented facts and the right past tense, so world and form are clean. It is stripped to the bare outcome (4.9), so fit loses points: it names the choice and the result and nothing specific to this derelict refinery. Add allowed sensory detail about the refinery or the salvage work without assigning a cause. 

## Escalated to the developer

- **`hazard:derelict_cargo_pod.failed`**: After 3 refinement passes, the best version scores 83/100 (pass mark 85) and still breaks 2.14 W8, 2.9. Best version: “The pod shifted as the crew dug deeper into it. {crewmate} was caught by the falling plating and hurt, and the cargo was lost.”. Last reason: The cargo-lost wording contradicts 2.9, since only this share is lost and earlier cargo stays. The falling plating is an invented mechanism (W8), and the line reads as mechanics-speak (G1).
- **`hazard:storm_tracking_beacon.failed`**: After 3 refinement passes, the best version scores 84/100 (pass mark 85) and still breaks 2.14 W8. Best version: “The crew pushed on at the beacon and its mast came down. {crewmate} was struck and hurt, and the crew left with what they already had.”. Last reason: The falling mast adds a cause and a structure the GDD doesn't name (W8). Pushed on is mechanics talk in narration (G1). The injury and the crew leaving with what they already had are correct.

Escalated memory lines are left out of `memory-lines.json` (the game shows its plain line for that type, 4.9); escalated audit lines keep their shipped text.

## Evaluator claims code rejected

Code checks every violation the Evaluator reports: the quote must be in the line and the rule in the style guide. These were dropped and didn't count.

None.

## Passed first time

- `crew:reyes.action.push_deeper` (87): “You said bring it home, Captain. Taking us further in.”
- `crew:reyes.action.proceed` (95): “Holding course, Captain. Carrying on as ordered.”
- `crew:reyes.action.abort` (91): “Turning us back, Captain. This isn't worth the crew.”
- `crew:reyes.memory.CREWMATE_DIED_AFTER_MY_DECISION` (100): “I won't push us into another loss. Not after {crewmate}.”
- `crew:reyes.refusal` (91): “Captain, flying beside {crewmate} is more than I can do right now.”
- `crew:okafor.action.push_deeper` (100): “Push through. Keep moving.”
- `crew:okafor.action.proceed` (96): “On target. Continue. Try not to make it interesting.”
- `crew:okafor.memory.CREWMATE_DIED_AFTER_MY_DECISION` (100): “Turn us around. I won't lose anyone else the way I lost {crewmate}.”
- `crew:okafor.memory.MY_DISOBEDIENCE_HURT_CREWMATE` (96): “Captain's order stands. {crewmate} got hurt on my call.”
- `crew:okafor.refusal` (100): “{crewmate} stays off my shuttle.”
- `crew:okafor.backstory` (97): “Not again. Not like Tomas.”
- `crew:lin.action.proceed` (87): “Okay, carrying on. Is everyone still standing?”
- `crew:lin.action.abort` (97): “Turn back. Now. This is how people get hurt.”
- `crew:lin.refusal` (95): “I can't share a shuttle with {crewmate}. What if it goes wrong?”
- `crew:vasquez.action.push_deeper` (98): “Bigger haul if we lean in. Worth the extra minutes.”
- `crew:vasquez.action.proceed` (92): “Standard take. Nothing exciting, nothing broken.”
- `crew:vasquez.memory.CREWMATE_DIED_AFTER_MY_DECISION` (90): “{crewmate} died on a push I voted for. The math changed.”
- `crew:vasquez.memory.MY_DISOBEDIENCE_HURT_CREWMATE` (91): “Cheaper to follow orders than repeat what happened to {crewmate}.”
- `crew:vasquez.refusal` (96): “{crewmate} costs me more than the haul pays. Pass.”
- `crew:kade.action.push_deeper` (91): “Floor it! I can make that angle.”
- `crew:kade.action.proceed` (88): “Straight line, no tricks. Let's fly.”
- `crew:kade.memory.MY_DISOBEDIENCE_HURT_CREWMATE` (92): “Orders first. Last time I skipped them, {crewmate} paid.”
- `crew:kade.refusal` (95): “I'd rather go solo than sit beside {crewmate}.”
- `crew:mira.action.push_deeper` (88): “Understood, Captain. We go deeper, together.”
- `crew:mira.action.proceed` (96): “Carrying on, Captain. Tell me if anyone's hurt.”
- `crew:mira.action.abort` (89): “Let's go home. Nobody here needs to be hurt.”
- `crew:mira.memory.CREWMATE_DIED_AFTER_MY_DECISION` (89): “We pushed, and {crewmate} died. Captain, please, let's turn back.”
- `crew:mira.refusal` (94): “I'm sorry, Captain. Trust with {crewmate} is broken for now.”
- `hazard:cave_in.setup` (85): “Dust sifts from the tunnel ceiling and loose rock clatters down the walls. The passage ahead is half buried in fresh rubble.”
- `hazard:cave_in.passed` (94): “The crew crossed the rubble before the ceiling settled, and left the dust cloud behind with the cargo secured.”
- `hazard:cave_in.failed` (95): “The ceiling came down across the tunnel. {crewmate} was struck by falling rock and hurt, and the crew turned back to the shuttle.”
- `hazard:cave_in.aborted` (96): “The crew backed out of the dusty tunnel before the ceiling shifted again and returned to the shuttle.”
- `hazard:collapsing_shaft.setup` (88): “The vertical shaft groans. Timber supports bow inward, and the ladder rungs shake as grit streams down the walls.”
- `hazard:collapsing_shaft.failed` (96): “The supports snapped and the shaft sagged inward. {crewmate} was hurt in the fall, and the shuttle left with what it already had.”
- `hazard:collapsing_shaft.aborted` (95): “The crew stepped back from the bowing supports and climbed away from the shaft, and the shuttle turned for home.”
- `hazard:drill_failure.setup` (89): “The drill shudders, then grinds to a stop. A burning smell rises from the housing and the bit is jammed in the rock.”
- `hazard:drill_failure.passed` (89): “The crew freed the jammed bit, got the drill turning again and finished the cut. The cargo was loaded.”
- `hazard:drill_failure.failed` (85): “The drill tore loose from its mount. {crewmate} was struck by the flying housing and hurt, and the cut was abandoned.”
- `hazard:drill_failure.aborted` (89): “The crew left the stalled drill where it sat, packed up their tools and returned to the shuttle.”
- `hazard:burrowing_predators.setup` (96): “The ground ripples underfoot. Loose soil heaves in lines, and fresh mounds break the surface closer to the crew.”
- `hazard:burrowing_predators.passed` (87): “The crew kept to firm ground, moved while the furrows ran elsewhere and reached the cargo before the soil stirred again.”
- `hazard:burrowing_predators.aborted` (95): “The crew backed away from the rippling ground, kept to solid rock and returned to the shuttle.”
- `hazard:swarm_nest.setup` (96): “A papery mound clings to the rock ahead. A dark cloud hangs over it, and a steady drone fills the air.”
- `hazard:swarm_nest.passed` (92): “The crew passed the nest slowly and kept their distance. The swarm stayed on its mound, and the cargo was collected.”
- `hazard:swarm_nest.failed` (85): “The nest burst into a roaring cloud. {crewmate} was swarmed and stung, and the crew ran for the shuttle.”
- `hazard:swarm_nest.aborted` (95): “The crew eased back from the humming mound, left the nest untouched and returned to the shuttle.”
- `hazard:territorial_beast.setup` (96): “A huge animal stands in the path, scraping the ground. Its head is lowered, and a deep growl carries across the clearing.”
- `hazard:territorial_beast.passed` (85): “The beast tracked the crew but never charged. They crossed its ground at a steady pace and reached the cargo.”
- `hazard:territorial_beast.aborted` (93): “The crew backed away from the growling animal, gave up its ground and returned to the shuttle.”
- `hazard:radiation_spike.setup` (92): “The hand counters crackle and climb. A pale shimmer hangs over the ground, and the suit alarms begin to chirp.”
- `hazard:radiation_spike.passed` (90): “The crew timed their moves between surges, kept their suits sealed and gathered the cargo before the counters climbed again.”
- `hazard:radiation_spike.failed` (92): “A second surge hit hard. {crewmate} was caught in the open and hurt by the exposure, and the crew returned to the shuttle.”
- `hazard:radiation_spike.aborted` (95): “The crew turned back as the counters rattled, sealed their suits and returned to the shuttle.”
- `hazard:acid_storm.setup` (96): “Yellow clouds roll in low over the ground. Rain hisses where it lands, and pitted rock steams around the crew.”
- `hazard:acid_storm.passed` (92): “The crew crossed between the heaviest bands of rain, kept their suits covered and got the cargo aboard.”
- `hazard:acid_storm.failed` (95): “A sheet of acid rain broke over the crew. {crewmate} was burned and hurt, and the crew ran for the shuttle.”
- `hazard:acid_storm.aborted` (91): “The crew turned back from the hissing rain, covered up and returned to the shuttle.”
- `hazard:fuel_vent_eruption.setup` (95): “The ground trembles and the vents begin to whistle. Heat shimmers above the cracks as a sharp reek of fuel spreads.”
- `hazard:fuel_vent_eruption.failed` (94): “A vent erupted beside the crew. {crewmate} was caught in the blast of hot vapor and hurt, and the crew retreated.”
- `hazard:fuel_vent_eruption.aborted` (96): “The crew backed away from the hissing vents, left the cracks behind and returned to the shuttle.”
- `hazard:rich_deep_vein.setup` (95): “The tunnel opens onto a thick band of bright mineral running deeper into the rock. The seam glitters under the lamps.”
- `hazard:rich_deep_vein.aborted` (94): “The crew left the glittering seam untouched and walked back to the shuttle.”
- `hazard:derelict_cargo_pod.setup` (94): “A battered cargo pod lies half sunk in the ground. Its hatch hangs open at an angle and its markings are scraped and faded.”
- `hazard:derelict_cargo_pod.passed` (89): “The crew pried the pod open, hauled out its contents and carried them to the shuttle.”
- `hazard:derelict_cargo_pod.aborted` (88): “The crew left the pod as they found it and walked back to the shuttle.”
- `hazard:storm_tracking_beacon.aborted` (88): “The crew left the blinking beacon on its ridge and walked back to the shuttle.”
- `event:E2.intro` (85): “The wreck of a medical frigate drifts across the scanner, silent and unpowered. Its corridors show black through the torn hull. The crew can search it, salvage supplies, or move on.”
- `event:E2.B.result` (85): “The crew carried the frigate's medical supplies aboard and put them to use at once. Every injured crew member recovered.”
- `event:E3.intro` (86): “An ion current crosses Wayfarer's path, crackling against the hull and sending static across the instruments. The crew can ride it, or hold the present heading.”
- `event:E3.A.result` (86): “Static crawled across the instruments as Wayfarer took the current. It cost fuel, and the storm's arrival moved later.”
- `event:E4.C.result` (93): “The crew left the refinery untouched. Wayfarer moved on and the dark structure fell behind.”
- `event:E5.intro` (91): “A freighter passes close to Wayfarer, its hull patched and its drive loud, and signals an offer to trade. The crew can swap ore for fuel, fuel for ore, or decline.”
- `event:E5.A.result` (94): “The crew traded ore across to the freighter and took fuel in return. The freighter pulled away afterward.”
- `event:E5.B.result` (94): “The crew traded fuel across to the freighter and took ore in return. The freighter's drive roared as it departed.”
- `event:E5.C.result` (95): “The crew declined the trade. The freighter slid past and shrank from view.”
- `event:E6.intro` (87): “Bad feeling between {crewmateA} and {crewmateB} is affecting how the crew works. The crew can hold a hearing to address it, or let it go.”
- `event:E6.A.result` (95): “The hearing was held and both crew members were heard out. Their relations eased, and the storm's arrival moved sooner.”
- `event:E6.B.result` (94): “The crew let the grudge go. No hearing was held, and the ship went on as before.”

## Open questions

- **style guide**: May a crew quote name the Captain's order in force ("You said bring it home")? The order varies per mission, so a quote that names one only fits some missions. *Open since assignment 4. Not scored either way until the developer decides.*
- **evaluator**: Are timber supports, ladders and a drill's housing or bit allowed as part of the Structural hazards' own appearance, or are they added objects? *Several Structural lines rely on those parts, and the W8 ruling draws the line at objects the GDD doesn't name.*
- **evaluator**: Should a hazard 'failed' line state explicitly that earlier cargo is kept, or is that the interface's job? *Without it, the player can't tell only this hazard's share was lost (2.9).*
- **evaluator**: May the same crew quote text be shared by several speakers in the same slot? *Several quotes are duplicated across Kade and Mira, and the guide does not say whether that counts as a distinctness failure.*
- **evaluator**: Should the same crew quote text be allowed to appear in more than one crew member's pool, such as Lin's and Vasquez's refusals or proceed lines? *Several lines repeat across characters, so the Evaluator can't tell whether shared lines are acceptable or weaken character voice.*
- **evaluator**: Does 'the cargo' count as acceptable narration vocabulary, or should narration name fuel or ore? *Hazard lines are shown on both fuel and ore planets, so 'cargo' is generic, but the style guide doesn't say whether that is intended.*
- **evaluator**: May hazard text for an Opportunity hazard mention the crew's tactics (waiting, timing) when describing a passed outcome? *Several passed lines describe timing tactics, and W8 bars tactics the GDD doesn't name.*
- **evaluator**: Should a failed-outcome line explicitly say the shuttle returns, given 2.9 says it comes home with what it already had? *Failed lines vary between naming the return and not, and the guide doesn't say whether it is required.*
- **evaluator**: Should failed hazard lines say the crew 'ran' or 'retreated', or is 'ran' too frantic for the tense-not-frantic tone? *T1 requires tense but not frantic; 'ran for the shuttle' may cross that line, and the guide doesn't settle it.*
- **evaluator**: May an event refer to Wayfarer without an article, given W6 says use Wayfarer or the ship? *Writers use the bare name in ways that read as broken English.*
- **evaluator**: Can passed and aborted hazard lines mention the shuttle trip at all? *Another hazard may follow, so the line should avoid implying the trip ends.*
- **evaluator**: Should 'Wayfarer' appear in event lines without 'the ship' in the same slot variety? *Several lines use Wayfarer, and repetition may affect distinctness within a slot.*
- **evaluator**: May event text describe the ship's instruments, scanner or board, which the GDD never names? *Several lines lean on such details and W8 does not say whether they count as invented objects.*
- **evaluator**: Is a bare 'Wayfarer' acceptable as a subject, or should lines say 'the ship'? *W6 allows both, and the writer's choice affects consistency across all event lines.*
- **evaluator**: May an event result use ship stations such as the helm? *E3.B.result uses 'the helm', and W8 limits rooms aboard to those the GDD names.*
- **evaluator**: Should a hazard line for Opportunity hazards say the storm was delayed at the beacon? *2.7 says getting past the beacon delays the storm, but G6 limits how storm timing may be phrased in event results; hazard text is not covered.*
- **evaluator**: May hazard outcome lines mention the shuttle returning when 'failed' is the outcome, and what wording is preferred? *Several failed-outcome lines handle the return differently, and the style guide only says the shuttle comes home with what it already had.*
- **evaluator**: Is a refinery event located on a planet, in orbit, or elsewhere? *E4's intro must describe where the refinery is, and the GDD does not say.*
- **evaluator**: Does the storm-tracking beacon hold any cargo or share, or does it only delay the storm? *The failed line for the beacon needs to say what was lost, and the GDD only names the storm delay.*
- **evaluator**: May Opportunity hazard lines describe what the pod or beacon looks like, such as its condition? *The W8 developer ruling covers dust, rock, jets and the swarm, but not the pod or beacon.*

## Agents

| Agent | Calls | Failed attempts | Input | Cache write | Cache read | Output |
|---|---|---|---|---|---|---|
| evaluator | 15 | 0 | 84,264 | 59,644 | 164,021 | 33,987 |
| refiner | 5 | 0 | 28,019 | 43,275 | 28,850 | 3,222 |
