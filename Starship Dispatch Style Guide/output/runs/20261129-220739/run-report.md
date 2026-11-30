# Style-guide loop: run report

**Status:** complete · **Run:** 20261129-220739 · **GDD:** v1.5 · **Model:** claude-sonnet-5-5 · **Time:** 84 s · **Cost:** $0.35

Pass mark: 85/100 with no major violation. Score = the Evaluator's four dimensions (0–25 each) − 20 per code-check violation.

## Summary

| Source | Lines | Passed first time | Fixed (pass 1 / 2 / 3) | Escalated | Mean score: first → final |
|---|---|---|---|---|---|
| hazard-text.json | 3 | 3 | 0 (0 / 0 / 0) | 0 | 90 → 90 |
| sector-events.json | 8 | 0 | 1 (0 / 1 / 0) | 7 | 66 → 75 |

## What the loop caught and fixed

Each line that failed, every attempt in order. Edit size is the share of the first text that changed.

### `event:E1.intro` (escalated, edit size 0.41)

- **Shipped** (64/100, fail): “A distress beacon pulses on the long-range board. Stranded miners wait beside their wrecked rig. The ship can answer the call, salvage the rig, or hold its course.”
  - Violations: 2.14 W6, 2.14 W8 (minor), 2.14 G2 (minor)
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
    - 2.14 W8 (minor, evaluator) “Stranded miners wait beside their wrecked rig.”: It invents a scene of the miners waiting beside the rig, which the GDD doesn't state.
    - 2.14 G2 (minor, evaluator) “The ship can answer the call, salvage the rig, or hold its course.”: It restates the choices, which the interface already shows, and 'long-range board' is an unnamed object.
  - Reason: The intro is in the right tense and tone but adds a scene detail and a 'long-range board' the GDD doesn't name (W8). It also duplicates the choice list.
- **Pass 1** (63/100, fail): “A distress beacon sounds in Sector 2. It signals from stranded miners and a wrecked rig. Wayfarer can rescue them, salvage the rig, or ignore the call.”
  - Refiner: Removed the invented 'wait beside' scene and the unnamed 'long-range board', and named Wayfarer without 'the' (W8, W6, G2).
  - Violations: 2.14 W8, 2.14 G2 (minor), 2.14 W1 (minor), 2.14 G1 (minor)
    - 2.14 W8 (major, code) “2”: No numbers: the line can't state amounts or counts the game doesn't supply (event results: the game shows the effects).
    - 2.14 G2 (minor, evaluator) “A distress beacon sounds in Sector 2.”: The event can be drawn in Sectors 2, 3 or 4, so fixing it to Sector 2 may be false.
    - 2.14 W1 (minor, evaluator) “stranded miners and a wrecked rig”: The beacon is stated to signal from the rig, which is fine, but 'Kade' is not hinted and the miners' number or status is not stated; this is OK. However 'It signals from' makes the beacon a source claim beyond the GDD.
    - 2.14 G1 (minor, evaluator) “Wayfarer can rescue them, salvage the rig, or ignore the call.”: Restating the choices duplicates the buttons shown below and adds little to the scene.
  - Reason: Mostly consistent with GDD facts and neutral in tone, but fixing the location to Sector 2 (G2/W8) risks being false in other sectors. The last sentence repeats the choice labels, so the intro adds little. Cut the sector number and use that space for beacon detail.
- **Pass 2** (67/100, fail): “A distress beacon pulses on the long-range board, reporting stranded miners. The signal is thin and steady, and every minute spent answering it is a minute the storm gains.”
  - Refiner: Removed the sector number and the choice recap, kept the beacon's pulse as sensory detail and used the storm's cost to set up the choices (G2, G1, W8).
  - Violations: 2.14 W6, 2.14 G6 (minor)
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
    - 2.14 G6 (minor, evaluator) “every minute spent answering it is a minute the storm gains”: Describes storm timing as the storm gaining, not the storm's arrival moving sooner, and implies a per-minute cost the GDD does not state (choice A costs 2h, C nothing).
  - Reason: The beacon and stranded miners are GDD-supported and the present tense fits. The closing clause on storm timing breaks G6's framing and overstates the cost; reword it as the storm's arrival moving sooner. 
- **Pass 3** (66/100, fail): “A distress beacon pulses on the long-range board, reporting stranded miners. The signal is thin and steady. Answering it will move the storm's arrival sooner.”
  - Refiner: Replaced the clause about the storm gaining each minute with a statement that answering moves the storm's arrival sooner (G6); Wayfarer was not named, so W6 is satisfied.
  - Violations: 2.14 W6, 2.14 G6 (minor), 2.14 G1 (minor)
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
    - 2.14 G6 (minor, evaluator) “Answering it will move the storm's arrival sooner.”: The intro is stating effects that the game already shows beside the choices, and it reads as an interface note rather than a report of the situation.
    - 2.14 G1 (minor, evaluator) “The signal is thin and steady.”: Little scene detail; the line barely sets up the event, and it does not name the miners' state beyond 'stranded'.
  - Reason: World is clean: no cause for the stranding and no invented people. The final sentence restates mechanics the game shows beside the choices (G6 spirit, G1), which weakens fit. Replace it with beacon detail.

### `event:E1.A.result` (escalated, edit size 0.20)

- **Shipped** (64/100, fail): “The miners were taken aboard. Kade joined the crew, and the storm's arrival moved sooner.”
  - Violations: 2.14 W6, 2.14 W1
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
    - 2.14 W1 (major, evaluator) “The miners were taken aboard.”: It says the miners came aboard, but only Kade joins and the other miners must not be mentioned after rescue; the fate of others stays unstated (C5).
  - Reason: Taking the miners aboard contradicts W1 and C5, which say not to mention the other miners after rescue and to leave the fate of the unrescued unstated. The storm timing wording follows G6.
- **Pass 1** (65/100, fail): “Kade joined the crew, and the storm's arrival moved sooner.”
  - Refiner: Removed the line saying the miners were taken aboard so only Kade is mentioned (W1, C5).
  - Violations: 2.14 W6, 2.14 G6 (minor)
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
    - 2.14 G6 (minor, evaluator) “the storm's arrival moved sooner”: This is acceptable timing wording, but the line is bare and says nothing about the rescue itself.
  - Reason: Correct on the facts and phrases storm timing as G6 requires, with no numbers. It is stripped to the bare outcome, so it gives the player little to picture; add a sensory touch about the rescue that invents nothing.
- **Pass 2** (67/100, fail): “The miners climbed aboard, worn and quiet. Kade joined the crew, and the storm's arrival moved sooner.”
  - Refiner: Added a short sensory detail of the miners coming aboard, with no cause or backstory, and kept G6 timing wording (G6, 4.9).
  - Violations: 2.14 W6, 2.14 W1, 2.14 W8 (minor)
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
    - 2.14 W1 (major, evaluator) “The miners climbed aboard, worn and quiet.”: Brings the other miners aboard, but only Kade joins; after rescue the other miners must not be mentioned and no passengers exist.
    - 2.14 W8 (minor, evaluator) “worn and quiet”: Invents a demeanor for the miners, which are people with no established state.
  - Reason: W1 is broken: the line has the other miners climb aboard, but only Kade joins and no passenger system exists. Remove the miners and state that Kade joined and the storm's arrival moved sooner (W1, W8). 
- **Pass 3** (71/100, fail): “Kade joined the crew, and the storm's arrival moved sooner.”
  - Refiner: Removed the miners boarding and their demeanor so only Kade's joining is stated (W1, W8); no ship name is used (W6).
  - Violations: 2.14 W6, 4.9 (minor)
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
    - 4.9 (minor, evaluator) “Kade joined the crew”: The result says nothing about the rescue itself, so it reads as a bare effect restatement.
  - Reason: Accurate and number-free, with storm timing correctly phrased as the arrival moving sooner (G6). It is a flat restatement of the effects; a little rescue detail would help fit. Don't mention the other miners' fate (W1, C5).

### `event:E1.C.result` (escalated, edit size 0.53)

- **Shipped** (68/100, fail): “The crew ignored the beacon and moved on. The ship held its course.”
  - Violations: 2.14 W6, 2.14 C5 (minor)
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
    - 2.14 C5 (minor, evaluator) “moved on”: It implies the crew left the miners, which is acceptable, but the fate of the miners must stay unstated and the line is thin.
  - Reason: The line fits the Ignore choice and has no numbers, and it doesn't state the miners' fate. It is plain and slightly redundant ('ignored' then 'held its course').
- **Pass 1** (68/100, fail): “The crew left the beacon unanswered. The storm's arrival stayed where it was.”
  - Refiner: Replaced 'moved on' and the ship-course wording with a neutral statement that implies nothing about the miners (C5, G6).
  - Violations: 2.14 W6, 2.14 G1 (minor)
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
    - 2.14 G1 (minor, evaluator) “The crew left the beacon unanswered.”: The first sentence fits, but 'The storm's arrival stayed where it was' states a non-event in mechanical terms.
  - Reason: Accurate for an Ignore choice and no invented facts. The second sentence reads like interface text (G1) and adds little. Using a bit of beacon sensory detail would strengthen it.
- **Pass 2** (74/100, fail): “The beacon's pulse faded behind the ship, and the crew held their course. Nothing changed.”
  - Refiner: Replaced the interface-like second sentence with the beacon fading, and said plainly that nothing changed (G1, 4.9).
  - Violations: 2.14 W6
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
  - Reason: The line states plainly that the crew ignored the beacon and nothing changed, in past tense with no numbers. It leaves the miners' fate unstated, as C5 requires. 
- **Pass 3** (66/100, fail): “The beacon's pulse faded behind the ship, and the crew held their course. Nothing changed.”
  - Refiner: Kept the line as is, since the only violation (W6) quotes no words and the ship is not named; no change needed.
  - Violations: 2.14 W6, 2.14 W8 (minor), 2.14 W8 (minor)
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
    - 2.14 W8 (minor, evaluator) “behind the ship”: Places the beacon's position relative to the ship, which the GDD does not establish, and it implies the pulse fading with distance.
    - 2.14 W8 (minor, evaluator) “and the crew held their course”: Invents a course and a crew tactic; the GDD has no course-holding mechanic.
  - Reason: The line invents a minor spatial detail and a course-holding action (W8). 'Nothing changed' is accurate to the effects. Also avoid implying the fate of the miners (C5, E1).

### `event:E2.A.result` (escalated, edit size 0.17)

- **Shipped** (72/100, fail): “The crew searched the wreck. Mira joined the crew, and the storm's arrival moved sooner.”
  - Violations: 2.14 W6, 4.9 (minor)
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
    - 4.9 (minor, evaluator) “The crew searched the wreck.”: It is flat and gives the player nothing to picture about the wreck.
  - Reason: Accurate to E2A, with no cause assigned and the storm timing in G6 form. It is somewhat bare, so fit loses a few points.
- **Pass 1** (70/100, fail): “The crew searched the wrecked medical frigate. Mira joined the crew, and the storm's arrival moved sooner.”
  - Refiner: Added the GDD-named medical frigate wreck, with no cause assigned, to give the line some specificity (4.9, C4).
  - Violations: 2.14 W6, 2.14 C5 (minor)
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
    - 2.14 C5 (minor, evaluator) “The crew searched the wrecked medical frigate.”: This is fine and assigns no cause, but the line gives no detail on what the search found beyond Mira joining.
  - Reason: Facts are right: Mira joins, the wreck has no cause assigned, and the storm timing follows G6. The line is a plain summary; one sensory detail of the wreck would improve fit.
- **Pass 2** (73/100, fail): “The crew searched the dark, silent wreck of the medical frigate. Mira joined the crew, and the storm's arrival moved sooner.”
  - Refiner: Added sensory detail of the wreck (dark, silent) with no cause assigned (C5, fit).
  - Violations: 2.14 W6, 2.14 W8 (minor)
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
    - 2.14 W8 (minor, evaluator) “dark, silent wreck”: Sensory detail (dark, silent) is plausible for a wreck but is not established; mild embellishment.
  - Reason: The line does the slot's job: the search happened, Mira joined, and the storm's arrival moved sooner. 'Dark, silent' is a small unsupported embellishment under W8; otherwise it is clean and assigns no cause to the wreck. 
- **Pass 3** (67/100, fail): “The crew searched the wrecked medical frigate. Mira joined the crew, and the storm's arrival moved sooner.”
  - Refiner: Removed the unsupported 'dark, silent' detail so the wreck is described only as the wrecked medical frigate (W8).
  - Violations: 2.14 W6, 2.14 C4 (minor)
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
    - 2.14 C4 (minor, evaluator) “wrecked medical frigate”: It is allowed that the frigate was wrecked, but the line leaves the wreck's cause out, which is fine; the minor issue is that 'searched' is only just supported as a mechanism.
  - Reason: Largely faithful: it names no cause for the wreck (C4) and uses the 'storm's arrival moved sooner' phrasing (G6). It does not explain how Mira, a medic from the wreck, joined, but that is acceptable. Fit is solid, though plain.

### `event:E2.C.result` (escalated, edit size 0.54)

- **Shipped** (67/100, fail): “The crew left the frigate where it lay. The ship turned away, and the wreck fell behind.”
  - Violations: 2.14 W6, 2.14 W8 (minor)
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
    - 2.14 W8 (minor, evaluator) “the wreck fell behind”: It adds movement (the ship turning away, the wreck falling behind) that the GDD doesn't state.
  - Reason: Ignore fits the slot, but the turning-away and falling-behind imagery is minor invention (W8). It avoids assigning any cause to the wreck.
- **Pass 1** (67/100, fail): “The crew left the wrecked frigate alone.”
  - Refiner: Removed the invented turning-away and falling-behind movement (W8).
  - Violations: 2.14 W6, 4.9 (minor)
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
    - 4.9 (minor, evaluator) “The crew left the wrecked frigate alone.”: It is bare and does not say that nothing changed, which is the point of Ignore.
  - Reason: Accurate and free of invention, but stripped to the bare action, so it gives the player little to picture (fit). Add a brief detail about the wreck and the sense of moving on.
- **Pass 2** (72/100, fail): “The crew left the wrecked frigate dark and silent behind them. Nothing was gained or lost.”
  - Refiner: Added wreck sensory detail and stated that nothing changed, which is the point of Ignore (4.9).
  - Violations: 2.14 W6, 2.14 W8 (minor)
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
    - 2.14 W8 (minor, evaluator) “dark and silent”: Asserts the wreck's state (dark, silent), which the GDD doesn't give.
  - Reason: The line shows the crew leaving the wreck and nothing changing, which is true to the Ignore effect. The state of the wreck is a mild embellishment (W8), and the repeated 'dark and silent' makes the line too close to E2.A. 
- **Pass 3** (70/100, fail): “The crew left the wrecked frigate behind them. Nothing was gained or lost.”
  - Refiner: Removed 'dark and silent' as an unsupported wreck description (W8), which also separates the line from E2.A.
  - Violations: 2.14 W6, 2.14 W8 (minor)
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
    - 2.14 W8 (minor, evaluator) “left the wrecked frigate behind them”: Adds a spatial action (leaving the wreck behind) that the GDD does not establish, though it is mild.
  - Reason: The line is true to the Ignore effect and leaves the wreck's cause out (C4, C5). The 'behind them' staging is slight invention (W8). 'Nothing was gained or lost' makes the outcome clear.

### `event:E3.B.result` (fixed in pass 2, edit size 0.44)

- **Shipped** (67/100, fail): “The ship held course and the ion current passed by.”
  - Violations: 2.14 W6, 2.14 W8 (minor)
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
    - 2.14 W8 (minor, evaluator) “the ion current passed by”: It states the current passed by, a behavior the GDD doesn't establish.
  - Reason: The result matches Stay on course, with no numbers and in past tense. The current 'passing by' is a small invented detail (W8).
- **Pass 1** (84/100, fail): “Wayfarer stayed on course and left the ion current alone.”
  - Refiner: Removed 'the ion current passed by' and named Wayfarer without 'the' (W8, W6).
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “left the ion current alone”: The ion current's sensory detail is missing, and 'alone' is slightly odd for a current.
  - Reason: The line fits the Stay on course choice and invents nothing. It is thin; one sensory detail of the current would improve fit without adding facts.
- **Pass 2** (88/100, pass): “Wayfarer stayed on course, and the ion current streamed past, crackling against the hull.”
  - Refiner: Replaced 'left the ion current alone' with the current passing by, adding sensory detail and no mechanism (W8).
  - Violations: 2.14 W8 (minor)
    - 2.14 W8 (minor, evaluator) “crackling against the hull”: Adds a physical interaction between the current and the hull that the GDD does not state, and it implies contact when the crew stayed on course.
  - Reason: The line shows the crew declining the current with no effect, and it uses the ship's name Wayfarer correctly (W6). The hull-contact detail is a small invention under W8 and leans toward implying the ship was affected. 

### `event:E4.A.result` (escalated, edit size 0.46)

- **Shipped** (60/100, fail): “The refinery restarted. {crewmate} was injured in the restart, and the crew carried fuel back to the ship.”
  - Violations: 2.14 W6, 2.14 W8, 2.14 G1 (minor)
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
    - 2.14 W8 (major, evaluator) “was injured in the restart”: It ties the injury to the restart itself as a cause or mechanism, which the GDD doesn't state; it only says a random crew member is injured.
    - 2.14 G1 (minor, evaluator) “{crewmate}”: The placeholder isn't in the event placeholder list (events use {crewmateA}/{crewmateB}), so the filled name may not be supplied.
  - Reason: The E4 refinery injury is allowed under W9, but the line assigns a cause ('in the restart'), which breaks W8. The event placeholder is also questionable under 4.9.
- **Pass 1** (50/100, fail): “The refinery restarted. A crew member was injured, and the crew carried fuel back to Wayfarer.”
  - Refiner: Removed the causal 'in the restart' and the {crewmate} placeholder, leaving a plain injury (W8, G1).
  - Violations: 2.14 G1, 2.14 W8, 2.14 W8 (minor), 2.14 G2 (minor)
    - 2.14 G1 (major, code): Must contain {crewmate} exactly once: the game fills it in.
    - 2.14 W8 (major, evaluator) “the crew carried fuel back to Wayfarer”: Invents how the fuel was obtained (carried back), a mechanism not in the GDD.
    - 2.14 W8 (minor, evaluator) “A crew member was injured”: The required {crewmate} placeholder is not used, so the injured person is not named.
    - 2.14 G2 (minor, evaluator) “The refinery restarted.”: Not a violation of fact, but it is flat and does not tie the injury to the restart, which the GDD does list as an effect.
  - Reason: The line omits the required {crewmate} placeholder (4.9) and invents the carrying of fuel to the ship (W8). Name {crewmate} as the injured crew member and say plainly that fuel was gained.
- **Pass 2** (64/100, fail): “The refinery roared back to life and fuel came through. {crewmate} was injured in the restart.”
  - Refiner: Added {crewmate} exactly once, removed the invented carrying of fuel, and tied the injury to the restart with no cause named (G1, W8).
  - Violations: 2.14 W6, 2.14 W8 (minor), 2.14 W8
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
    - 2.14 W8 (minor, evaluator) “roared back to life”: Mechanical sound detail for the refinery is plausible but not established.
    - 2.14 W8 (major, evaluator) “was injured in the restart”: Names a cause (the restart) for the injury beyond what the GDD says; E4 states only that a random crew member is injured.
  - Reason: The outcome matches E4 A (fuel gained, a crew member injured), uses {crewmate}, and has no numbers. The line should not tie the injury to the restart mechanism beyond the choice itself (W8), so say plainly that {crewmate} was injured. 
- **Pass 3** (73/100, fail): “The refinery restarted and fuel came through. {crewmate} was injured.”
  - Refiner: Removed the 'roared back to life' sound detail and the injury's cause 'in the restart' (W8); {crewmate} stays once.
  - Violations: 2.14 W6, 2.14 W8 (minor)
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
    - 2.14 W8 (minor, evaluator) “The refinery restarted and fuel came through.”: 'Came through' is vague about how fuel was obtained and adds a loose mechanism not in the GDD; the restart is a supplied choice, so this is minor.
  - Reason: Correct use of {crewmate} for the random injury, which is the allowed E4 refinery injury (W9). It plainly states the injury (T2) and avoids numbers (G6). The fuel clause is slightly vague but acceptable.

### `event:E4.B.result` (escalated, edit size 0.34)

- **Shipped** (69/100, fail): “The crew stripped the derelict refinery and brought the ore aboard the ship.”
  - Violations: 2.14 W6, 4.9 (minor)
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
    - 4.9 (minor, evaluator) “stripped the derelict refinery and brought the ore aboard the ship”: The line only restates the choice label and effect in bare terms; it gives the player nothing specific to picture about the refinery or the stripping work.
  - Reason: The line is true to E4 choice B, in past tense with no numbers (G6) and a neutral report voice (G1). It is stripped to its bare outcome, so it reads as a restatement of the label 'Strip it' and the effect; add allowed sensory detail about the refinery or the work (W8, 4.9) to give fit more specificity.
- **Pass 1** (79/100, fail): “The crew stripped the worn derelict refinery down to its ore and carried it back to Wayfarer.”
  - Refiner: Added a bit of industrial detail ('worn') and named Wayfarer without 'the' (4.9, W6).
  - Violations: 2.14 W8 (minor), 2.14 W8
    - 2.14 W8 (minor, evaluator) “worn derelict refinery”: 'worn' is acceptable under W7, but 'derelict' repeats the event title and the line adds a mechanism.
    - 2.14 W8 (major, evaluator) “down to its ore and carried it back to Wayfarer”: Invents that the refinery held ore and how it was moved, which the GDD doesn't state.
  - Reason: The line invents that the refinery was stripped 'down to its ore' and carried to the ship (W8). Keep the outcome to stripping the refinery and gaining ore.
- **Pass 2** (69/100, fail): “The crew stripped the worn refinery, and the ore came away in heavy pieces.”
  - Refiner: Removed the 'down to its ore' contents claim and the transport to Wayfarer, kept one adjective, and added neutral sensory detail (W8).
  - Violations: 2.14 W6, 2.14 W8 (minor)
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
    - 2.14 W8 (minor, evaluator) “the ore came away in heavy pieces”: Invents a physical detail about how the ore was recovered that the GDD doesn't give.
  - Reason: The line states plainly what happened: the crew stripped the refinery and got ore, in past tense without numbers. The detail about heavy pieces is a mild invention under W8. 
- **Pass 3** (75/100, fail): “The crew stripped the derelict refinery and came away with ore.”
  - Refiner: Removed the invented 'heavy pieces' detail and the 'worn' description, keeping only the stripping and the ore (W8).
  - Violations: 2.14 W6
    - 2.14 W6 (major, code): The line named the ship Wayfarer before it was refined; keep the name (W6 allows 'Wayfarer', only 'the Wayfarer' is ruled out).
  - Reason: Faithful to Strip it: ore gained, no numbers (G6), no invented cause for the refinery being derelict (C5). It is plain and a bit generic; one more concrete detail about the refinery would help fit slightly, but nothing breaks a rule.

## Escalated to the developer

- **`event:E1.intro`**: After 3 refinement passes, the best version scores 67/100 (pass mark 85) and still breaks 2.14 W6. Best version: “A distress beacon pulses on the long-range board, reporting stranded miners. The signal is thin and steady, and every minute spent answering it is a minute the storm gains.”. Last reason: The beacon and stranded miners are GDD-supported and the present tense fits. The closing clause on storm timing breaks G6's framing and overstates the cost; reword it as the storm's arrival moving sooner. 
- **`event:E1.A.result`**: After 3 refinement passes, the best version scores 71/100 (pass mark 85) and still breaks 2.14 W6. Best version: “Kade joined the crew, and the storm's arrival moved sooner.”. Last reason: Accurate and number-free, with storm timing correctly phrased as the arrival moving sooner (G6). It is a flat restatement of the effects; a little rescue detail would help fit. Don't mention the other miners' fate (W1, C5).
- **`event:E1.C.result`**: After 3 refinement passes, the best version scores 74/100 (pass mark 85) and still breaks 2.14 W6. Best version: “The beacon's pulse faded behind the ship, and the crew held their course. Nothing changed.”. Last reason: The line states plainly that the crew ignored the beacon and nothing changed, in past tense with no numbers. It leaves the miners' fate unstated, as C5 requires. 
- **`event:E2.A.result`**: After 3 refinement passes, the best version scores 73/100 (pass mark 85) and still breaks 2.14 W6. Best version: “The crew searched the dark, silent wreck of the medical frigate. Mira joined the crew, and the storm's arrival moved sooner.”. Last reason: The line does the slot's job: the search happened, Mira joined, and the storm's arrival moved sooner. 'Dark, silent' is a small unsupported embellishment under W8; otherwise it is clean and assigns no cause to the wreck. 
- **`event:E2.C.result`**: After 3 refinement passes, the best version scores 72/100 (pass mark 85) and still breaks 2.14 W6. Best version: “The crew left the wrecked frigate dark and silent behind them. Nothing was gained or lost.”. Last reason: The line shows the crew leaving the wreck and nothing changing, which is true to the Ignore effect. The state of the wreck is a mild embellishment (W8), and the repeated 'dark and silent' makes the line too close to E2.A. 
- **`event:E4.A.result`**: After 3 refinement passes, the best version scores 73/100 (pass mark 85) and still breaks 2.14 W6. Best version: “The refinery restarted and fuel came through. {crewmate} was injured.”. Last reason: Correct use of {crewmate} for the random injury, which is the allowed E4 refinery injury (W9). It plainly states the injury (T2) and avoids numbers (G6). The fuel clause is slightly vague but acceptable.
- **`event:E4.B.result`**: After 3 refinement passes, the best version scores 79/100 (pass mark 85) and still breaks 2.14 W8. Best version: “The crew stripped the worn derelict refinery down to its ore and carried it back to Wayfarer.”. Last reason: The line invents that the refinery was stripped 'down to its ore' and carried to the ship (W8). Keep the outcome to stripping the refinery and gaining ore.

Escalated memory lines are left out of `memory-lines.json` (the game shows its plain line for that type, 4.9); escalated audit lines keep their shipped text.

## Evaluator claims code rejected

Code checks every violation the Evaluator reports: the quote must be in the line and the rule in the style guide. These were dropped and didn't count.

None.

## Passed first time

- `hazard:rich_deep_vein.failed` (90): “The deep vein went wrong. {crewmate} was hurt, and the crew left with what they already had.”
- `hazard:derelict_cargo_pod.failed` (90): “The cargo pod went wrong. {crewmate} was hurt, and the crew left with what they already had.”
- `hazard:storm_tracking_beacon.failed` (90): “The beacon went wrong. {crewmate} was hurt, and the crew left with what they already had.”

## Open questions

- **style guide**: May a crew quote name the Captain's order in force ("You said bring it home")? The order varies per mission, so a quote that names one only fits some missions. *Open since assignment 4. Not scored either way until the developer decides.*
- **evaluator**: Which placeholder fills the randomly injured crew member in E4A, given 4.9 lists only {crewmateA} and {crewmateB} for events? *The line can't name the injured person correctly without a defined placeholder.*
- **evaluator**: May Opportunity failed lines add allowed sensory detail about the hazard (vein, pod, beacon) when W8 forbids any cause? *It sets how far the three Opportunity failures can be differentiated without invention.*
- **evaluator**: Should an event intro be allowed to name the sector where it fires, given events can be drawn in Sector 2, 3 or 4? *Fixed text that names a sector may be false in other draws.*
- **evaluator**: May event result lines for choices with a gain, such as fuel or ore, say how the goods came aboard? *Transport details like 'carried back' are mechanisms that W8 may or may not allow.*
- **evaluator**: Is a sector event result allowed to assign sensory or mechanical detail to a wreck or refinery (dark, silent, roaring), or only to the hazards, ship and shuttles named in W8? *W8 permits sensory detail for hazards, events, the ship and shuttles, but this is ambiguous for derelict structures, and several lines here depend on the answer.*
- **evaluator**: May an event intro restate the storm-timing effect of a choice, or must effects appear only beside the choices? *E1's intro mentions the storm's arrival sooner, which duplicates the effect display. The guide only restricts numbers in result lines.*

## Agents

| Agent | Calls | Failed attempts | Input | Cache write | Cache read | Output |
|---|---|---|---|---|---|---|
| evaluator | 5 | 0 | 19,861 | 38,898 | 58,347 | 9,232 |
| refiner | 3 | 0 | 17,075 | 18,963 | 37,926 | 2,323 |
