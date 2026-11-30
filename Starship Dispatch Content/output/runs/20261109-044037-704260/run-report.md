# Content Pipeline Run Report

**Status:** complete · **Run:** 20261109-044037-704260 · **GDD:** v1.1 · **Model:** claude-sonnet-5-5 · **Time:** 146 s · **Cost:** $1.04

The game loader accepted all three files, and they were copied to `output/`.

## Output

| File | Lines | Approved in round 1 | Round 2 | Round 3 | Plain defaults (flagged) |
|---|---|---|---|---|---|
| `hazard-text.json` | 48 | 48 | 0 | 0 | 0 |
| `sector-events.json` | 22 | 22 | 0 | 0 | 0 |
| `crew-lines.json` | 28 + 1 fixed line from the GDD | 28 | 0 | 0 | 0 |

## What the checks caught

Every candidate goes through code checks first. The Blind Reader then reads it without its label, and the Critic checks it against the GDD. A candidate is used only if it passes all three.

| Job | Candidates written | Rejected by code | Misread by the Blind Reader | Failed by the Critic |
|---|---|---|---|---|
| Hazard text | 144 | 2 | 0 | 1 (invented_fact 1) |
| Event text | 66 | 0 | 0 | 4 (contradicts_gdd 1, invented_fact 3) |
| Crew lines | 84 | 0 | 0 | 17 (invented_fact 1, not_distinct 15, off_voice 1) |

### Critic (22)

| Job | Item | Round | Check | GDD | Line | Reason |
|---|---|---|---|---|---|---|
| events | E1.intro | 1 | contradicts_gdd | A.10, 2.11 | A distress beacon pulses on the scanner. Wayfarer's crew trace it to a mining rig, its crew stranded and signaling. Stopping would cost time. The rig's hull and equipment are still intact. | It says the rig's hull and equipment are still intact, but the event's choice B is a wrecked rig; describe it as wrecked and drop the intact claim. |
| events | E3.intro | 1 | invented_fact | A.10, 2.14 W8 | A stream of charged particles flows through the sector. Wayfarer's gauges flicker at its edge. The current offers a faster way through, at a cost in fuel. | It says the current offers a faster way through, but the choice only delays the storm 2h for 40 fuel; remove the speed claim. |
| events | E3.A.result | 1 | invented_fact | A.10, 2.14 W8 | The ship went in with the current and came out ahead of schedule. The drive had burned fuel, and the storm was delayed. | 'Came out ahead of schedule' invents a speed or schedule effect; the choice only costs fuel and delays the storm. |
| events | E6.intro | 1 | invented_fact | A.10, 2.14 W8 | {crewmateA} and {crewmateB} still carry an old grudge, and the mess hall goes quiet when they share it. A hearing could be held, or the matter left alone. | The mess hall is a ship location the GDD doesn't establish; remove it and show the strain another way. |
| hazards | derelict_cargo_pod.setup | 1 | invented_fact | 2.14 C5, 2.14 W8 | A battered cargo pod lies half buried, its hatch ajar and its markings scraped away. | 'Markings scraped away' implies a deliberate act or cause for the wreck, which the GDD leaves unknown; drop the implication and describe the pod plainly. |
| crew | reyes.action.proceed | 1 | off_voice | 2.14 T3 | No change, Captain. Staying the course. | It is labeled wry but contains no dry understatement; relabel it blunt or add actual wry understatement. |
| crew | okafor.memory.CREWMATE_DIED_AFTER_MY_DECISION | 1 | invented_fact | 2.14 W8, 2.14 C3 | {crewmate} fell on my call. We pull out. | 'fell on my call' invents how the crewmate died; the GDD gives no such cause, so say the crewmate died after he pushed. |
| crew | lin.refusal | 1 | not_distinct | 2.3 | Not with {crewmate}. The risk to the crew is too high. | It opens 'Not with {crewmate}' like Reyes's refusal and is interchangeable with it; use a different opening that is distinctly Lin. |
| crew | vasquez.memory.CREWMATE_DIED_AFTER_MY_DECISION | 1 | not_distinct | A.7, 3.2 | {crewmate} died on my push. No haul's worth that. | It opens '{crewmate} died on/after my push', the same frame as Reyes's and Mira's lines for this moment; reframe it around his cost-versus-haul view. |
| crew | vasquez.memory.CREWMATE_DIED_AFTER_MY_DECISION | 1 | not_distinct | A.7, 3.2 | Pushing cost us {crewmate}. We're done here. | 'Pushing cost us {crewmate}' shares its frame and opening with Reyes's 'Pushing killed {crewmate}'; they could be swapped. |
| crew | vasquez.memory.MY_DISOBEDIENCE_HURT_CREWMATE | 1 | not_distinct | A.7, A.5 | I ignored the order, {crewmate} got hurt. I follow it now. | 'I ignored the order, {crewmate} got hurt' is the same frame as Okafor's 'I ignored orders and {crewmate} paid'; use a more distinctly Greedy-engineer take. |
| crew | vasquez.memory.MY_DISOBEDIENCE_HURT_CREWMATE | 1 | not_distinct | A.7 | Captain's order, no freelancing. {crewmate} paid for mine. | 'Captain's order... {crewmate} paid for mine' echoes Okafor's 'Captain's word stands' and 'paid for it'; use a different frame. |
| crew | vasquez.refusal | 1 | not_distinct | 2.3 | Not aboard with {crewmate}, Captain. Swap one of us. | It is a generic 'Not ... with {crewmate}, Captain. Swap' line that matches Reyes's and Okafor's refusals and doesn't sound like Vasquez; give it his cost-minded voice. |
| crew | kade.memory.CREWMATE_DIED_AFTER_MY_DECISION | 1 | not_distinct | A.7, 3.2 | {crewmate} didn't make it after I pushed. Bail. Now. | '{crewmate} ... after I pushed' repeats the Reyes/Mira frame; use a speed-and-route framing instead. |
| crew | kade.memory.CREWMATE_DIED_AFTER_MY_DECISION | 1 | not_distinct | A.7, 3.2 | I floored it and {crewmate} died. Bring us about. | 'I [verb] and {crewmate} died' is the same sentence frame as Okafor's 'I gave the order and {crewmate} died'. |
| crew | kade.memory.MY_DISOBEDIENCE_HURT_CREWMATE | 1 | not_distinct | A.7 | I skipped the order, {crewmate} got hurt. Not skipping now. | 'I skipped the order, {crewmate} got hurt' repeats the Okafor/Vasquez frame; rework it. |
| crew | kade.refusal | 1 | not_distinct | 2.3 | Not flying with {crewmate}. Give me another crew. | 'Not flying with {crewmate}.' is the same opening as Okafor's refusal and could be swapped with it; give it Kade's restless energy. |
| crew | mira.action.push_deeper | 1 | not_distinct | A.5 | Deeper for the bigger haul. I'll watch everyone. | 'for the bigger haul' echoes Reyes's push line and leans on cargo, which doesn't suit Mira; reframe it around supporting the order. |
| crew | mira.memory.CREWMATE_DIED_AFTER_MY_DECISION | 1 | not_distinct | A.7, 3.2 | {crewmate} died after our push. Let's go home. | '{crewmate} died after our push' uses the same frame as Reyes's and Vasquez's lines; give her a caring, medic-flavored recall. |
| crew | mira.memory.CREWMATE_DIED_AFTER_MY_DECISION | 1 | not_distinct | A.7, 3.2 | I'm still thinking of {crewmate}. Please, let's turn back. | 'I'm still thinking of {crewmate}' is the same frame as Reyes's 'I keep thinking of {crewmate}' and could be swapped with it. |
| crew | mira.refusal | 1 | not_distinct | 2.3 | I can't fly with {crewmate}. Please pick someone else. | 'I can't fly with {crewmate}. Please pick someone else.' duplicates Lin's and Reyes's refusal frames; write something more distinctly caring. |
| crew | mira.refusal | 1 | not_distinct | 2.3 | I'm sorry, Captain. Not with {crewmate}. | 'Sorry, Captain. Not with {crewmate}.' repeats Reyes's apologetic and 'Not with' frame; it is interchangeable. |

### Blind Reader (0)

Nothing caught.

### Code checks (2)

| Job | Item | Round | Line | Problem |
|---|---|---|---|---|
| hazards | burrowing_predators.failed | 1 | The ground opened under {crewmate}, and the burrowers left {crewmate} injured before the crew drove them off. | Must contain {crewmate} exactly once, where the game puts the name. |
| hazards | storm_tracking_beacon.aborted | 1 | They passed it by and turned for home. | Same as another line (derelict_cargo_pod.aborted); every line must be different. |

## Flagged for a human

Nothing. Every line passed all checks.

## Voice sheets

| Speaker | Default tone | How they talk | Never says |
|---|---|---|---|
| reyes | blunt | Short, steady, pilot-minded phrases. Notices heading, drift and flight conditions first. Defers to the Captain's order and says so plainly, then names who she is covering. | I don't care what the Captain ordered; Every crewmate for themselves; Let's burn it all |
| okafor | blunt | Clipped, commanding fragments. Says go, not why. Notices the objective and what's left to take. Rarely hedges or asks. Sounds like a veteran soldier who treats caution as delay. | Maybe we should turn back; Let's play it safe; I'm not sure about this |
| lin | anxious | Quick, worried, clinical phrasing. Notices injuries, odds and what could go wrong first. Questions risks aloud. Trails into short second thoughts, yet plainly states her objection. | Push deeper, no problem; Injuries are no big deal; Let's go for the big haul |
| vasquez | wry | Dry, calculating, with engineer's eye for structures, wear and yield. Weighs worth against effort aloud. Understated quips about equipment or cost; keeps sentences compact. | Money means nothing to me; Leave the rich haul behind; Joking about injuries or death |
| kade | blunt | Fast, loose, impatient, pilot-flavored. Talks in speed and routes, with short punchy bursts and few full sentences. Younger-sounding energy, less authority than Okafor, more restlessness. | Let's slow down and think; I'll wait for orders; Better safe than sorry |
| mira | warm | Calm, practical, caring. Asks after people before cargo. Uses plain medical vocabulary and gentle, steady rhythm. Supports the Captain's call and offers concrete help, never speeches. | Leave them behind; Cargo matters more than people; Graphic descriptions of injuries |

## Retrieval

Each job read only these GDD sections (the Blind Reader gets what a player knows).

| Job | Sections | Words |
|---|---|---|
| crew | 1.1, 1.2, 1.3, 1.4, 2.14, 2.2, 2.3, 2.6, 2.8, 2.9, 3.2, 3.5, A.2, A.5, A.7 | 4299 |
| hazards | 1.1, 1.2, 1.3, 1.4, 2.14, 2.3, 2.5, 2.7, 2.9, A.1, A.3 | 2688 |
| events | 1.1, 1.2, 1.3, 1.4, 2.14, 2.6, 2.10, 2.11, A.3, A.4, A.10 | 2907 |
| blind | 1.1, 1.3 | 387 |

## Agents

| Agent | Calls | Failed attempts | Input | Cache write | Cache read | Output |
|---|---|---|---|---|---|---|
| voice-designer | 1 | 0 | 1,544 | 10,317 | 0 | 1,055 |
| report-writer | 2 | 0 | 18,115 | 13,634 | 0 | 15,198 |
| line-writer | 1 | 0 | 9,511 | 10,278 | 0 | 6,442 |
| critic | 3 | 0 | 45,501 | 24,277 | 0 | 37,472 |
| blind-reader | 3 | 0 | 31,323 | 1,069 | 2,138 | 7,206 |

## Decision log

- [crew] Voice sheets accepted on attempt 1.
- [events] Round 1: 22 items, 66 candidates. 22 items approved, 0 sent back.
- [hazards] Round 1: 48 items, 144 candidates. 48 items approved, 0 sent back.
- [crew] Round 1: 28 items, 84 candidates. 28 items approved, 0 sent back.

## Open questions

Things an agent needed that the GDD doesn't define. None of them was invented; they are for the designer.

- **voice-designer** (crew): Do Kade and Mira have any established personality or history beyond class, trait, rank and joining events (2.14 C4)? *Why it matters:* Without it, their voices rely only on class, trait and rank, and I can't add biography without breaking 2.14 W8.
- **voice-designer** (crew): Should Reyes and Mira use different defaultTone values from the five allowed tones when Loyal crew are given different orders? *Why it matters:* Loyal crew vote differently per order (A.5), so one default tone may not cover their range.
- **voice-designer** (crew): Is Kade's age or experience level meant to be implied by Rank 1? *Why it matters:* I avoided age references; the Line Writer may need guidance on whether Kade should sound inexperienced.
- **report-writer** (events): Should result lines for effects with numbers (E1.B +80 ore and 1h, E2.A 2h) show them, since the UI already lists effects? *Why it matters:* Candidates mostly avoid numbers, but a few repeat them. If the UI already shows effects, the repeats are redundant and risk mismatching the displayed values.
- **report-writer** (events): Is the recruit's pronoun usage allowed in result lines (Mira she/her)? *Why it matters:* E2.A.result uses 'She' for Mira per 2.14 C1; confirm that is acceptable alongside the rule against inventing biography.
- **line-writer** (crew): Does the GDD define whether a distrust refusal may state the reason for the distrust (overruled call, injury caused by a push)? *Why it matters:* Refusal lines stay generic because the cause of Distrust varies and the line cannot reference a specific past event without inventing facts (2.14 W8).
- **critic** (events): May event text give approximate or exact storm-time amounts in result lines, or must the numbers appear only in the separate effects? *Why it matters:* Some results state '2h' or '1h' and others say 'sooner', which makes the player-facing text inconsistent.
- **critic** (events): Can event text describe the physical means of a rescue or salvage, such as a shuttle ramp or shuttle crews? *Why it matters:* The GDD gives no mechanism for events, so I couldn't tell whether such detail counts as sensory illustration or as an invented mechanic.
- **critic** (events): Should E6 intro lines name a ship location or avoid locations entirely? *Why it matters:* No ship rooms are defined, so any room mention is unsupported.
- **critic** (hazards): Is the storm-tracking beacon's storm delay (half the planet's planned duration) meant to appear in the beacon passed line? *Why it matters:* The passed lines can't state the delay without risking a mismatch with the rule in 2.7, so it may need to be a separate required field.
