# Content Pipeline Run Report

**Status:** complete · **Run:** 20261109-042733-889634 · **GDD:** v1.1 · **Model:** claude-sonnet-5-5 · **Time:** 196 s · **Cost:** $1.16

The game loader accepted all three files, and they were copied to `output/`.

## Output

| File | Lines | Approved in round 1 | Round 2 | Round 3 | Plain defaults (flagged) |
|---|---|---|---|---|---|
| `hazard-text.json` | 48 | 48 | 0 | 0 | 0 |
| `sector-events.json` | 22 | 22 | 0 | 0 | 0 |
| `crew-lines.json` | 32 + 1 fixed line from the GDD | 32 | 0 | 0 | 0 |

## What the checks caught

Every candidate goes through code checks first. The Blind Reader then reads it without its label, and the Critic checks it against the GDD. A candidate is used only if it passes all three.

| Job | Candidates written | Rejected by code | Misread by the Blind Reader | Failed by the Critic |
|---|---|---|---|---|
| Hazard text | 144 | 2 | 0 | 3 (off_voice 2, wrong_item 1) |
| Event text | 69 | 7 | 0 | 5 (contradicts_gdd 2, invented_fact 2, off_voice 1) |
| Crew lines | 96 | 0 | 1 | 25 (invented_fact 1, not_distinct 21, off_voice 3) |

### Critic (33)

| Job | Item | Round | Check | GDD | Line | Reason |
|---|---|---|---|---|---|---|
| events | E1.intro | 1 | contradicts_gdd | 2.10, 2.11 | Wayfarer picks up a steady distress beacon. Its source is a stranded mining rig with a dim hull and a failing signal. Dispatch is possible, but the storm keeps moving. | 'the storm keeps moving' contradicts 2.10, where the storm holds while no shuttle is out and the event is shown with every shuttle home; remove that clause. |
| events | E1.A.result | 1 | invented_fact | 2.14 W8, 2.14 C4 | The rescue went through. Kade came aboard with a worn flight bag and took a place on the roster. The storm's arrival time dropped by 2 hours. | The 'worn flight bag' is an invented object and detail about Kade (W8); drop it. |
| events | E3.intro | 1 | contradicts_gdd | A.10, 2.11 | An ion current runs across the sector, a bright band of charged particles on the scanners. Wayfarer's drives could ride it for speed at a cost in fuel, or the ship can hold its heading. | It says the drives ride the current 'for speed', a cause the GDD doesn't give, since the effect is 2h more storm time for 40 fuel; remove the speed claim. |
| events | E4.A.result | 1 | invented_fact | A.10, 2.14 W8 | The refinery's pumps ran again and filled the tanks with 60 fuel. {crewmate} was hurt at the controls and returned to the ship injured. | 'hurt at the controls' gives the injury a specific cause the GDD doesn't establish, and 'hurt' plus 'injured' is redundant; state only that {crewmate} was injured. |
| events | E5.intro | 1 | off_voice | 2.14 C2, 2.14 W8 | A passing freighter signals that it has cargo to exchange. The captain on the line wants either ore or fuel. The crew can deal or decline. | 'The captain on the line' collides with the player-only title Captain and adds an unestablished figure; say 'the freighter' or 'its crew'. |
| hazards | cave_in.aborted | 1 | off_voice | 2.14 G1, 2.9 | The crew judged the roof too loose to enter and headed back. | 'Judged the roof too loose' states the crew's invented thinking, which the neutral operational report voice forbids; describe only what they did. |
| hazards | drill_failure.aborted | 1 | off_voice | 2.14 G1, 2.9 | The crew judged the drill past fixing and returned to the shuttle. | 'Judged the drill past fixing' invents the crew's reasoning; describe the action only. |
| hazards | rich_deep_vein.passed | 1 | wrong_item | 2.9 | The vein yielded cleanly, and the crew returned to the shuttle. | 'Returned to the shuttle' implies the mission ends, but passing a hazard does not end it (a second hazard may follow); drop the return. |
| crew | reyes.action.push_deeper | 1 | off_voice | 2.6, A.5 | Pilot's call: further in. The haul is bigger. | 'Pilot's call' and 'haul is bigger' read as self-directed and greedy; Loyal Reyes confirms the Captain's order, so reframe around the order. |
| crew | reyes.memory.CREWMATE_DIED_AFTER_MY_DECISION | 1 | not_distinct | 3.2, A.7 | We pushed, and {crewmate} paid for it. Turn us around. | Opens 'We pushed' just like Mira's line for this moment; use a different frame. |
| crew | reyes.memory.CREWMATE_DIED_AFTER_MY_DECISION | 1 | not_distinct | 3.2, A.7 | Not another one like {crewmate}. Bring the shuttle around. | 'Not another one like {crewmate}' is the same frame as Lin's line for this moment; use a different one. |
| crew | reyes.memory.MY_DISOBEDIENCE_HURT_CREWMATE | 1 | not_distinct | 3.2, A.7 | I broke orders and {crewmate} got hurt. Order stands now. | 'I [broke/flew off/ignored] orders and {crewmate} got hurt' is the same frame as Kade's and Vasquez's lines; reword. |
| crew | reyes.refusal | 1 | not_distinct | 2.3, 2.6 | Not with {crewmate}, Captain. I don't trust that call. | 'Not with {crewmate}' opens Vasquez's refusal the same way, so the two could be swapped. |
| crew | reyes.refusal | 1 | not_distinct | 2.3 | {crewmate} and I can't share a cockpit. Pick someone else. | '{crewmate} and I' is the frame used by Okafor, Vasquez and Lin refusals; use a different structure. |
| crew | okafor.action.proceed | 1 | off_voice | 2.6, A.5 | No heroics. Carry on. | 'No heroics' cuts against Reckless Okafor and echoes Reyes's line; reword. |
| crew | okafor.memory.CREWMATE_DIED_AFTER_MY_DECISION | 1 | not_distinct | 3.2, A.7 | I pushed, and {crewmate} died. We turn back. | 'I pushed, and {crewmate} died' is the same frame as Vasquez's line; reword. |
| crew | okafor.memory.MY_DISOBEDIENCE_HURT_CREWMATE | 1 | not_distinct | 3.2, A.7 | Orders first. {crewmate} took the hit for my disobedience. | 'Orders first.' opens Lin's line for the same moment too; use a different frame. |
| crew | okafor.memory.MY_DISOBEDIENCE_HURT_CREWMATE | 1 | not_distinct | 3.2, A.7 | {crewmate} got hurt on my say-so. We follow the order. | '{crewmate} got hurt on my...' is the same frame as the Vasquez, Mira and Lin lines; reword. |
| crew | okafor.refusal | 1 | not_distinct | 2.3 | {crewmate} and I are done. Different shuttle. | '{crewmate} and I...' frame is shared with other refusals; reword. |
| crew | okafor.refusal | 1 | off_voice | 2.14 T3 | I won't take {crewmate} along. Trust is gone. | Tagged wry, but the line is flat and blunt, so the tone label is wrong; relabel or reword. |
| crew | lin.memory.CREWMATE_DIED_AFTER_MY_DECISION | 1 | not_distinct | 3.2, A.7 | Not another one like {crewmate}. Turn back. Please. | 'Not another one like {crewmate}' duplicates Reyes's frame; reword. |
| crew | lin.memory.MY_DISOBEDIENCE_HURT_CREWMATE | 1 | not_distinct | 3.2, A.7 | {crewmate} got injured because I wouldn't listen. Orders stand. | '{crewmate} got injured because...' shares its frame with the Okafor, Vasquez and Mira lines; reword. |
| crew | lin.memory.MY_DISOBEDIENCE_HURT_CREWMATE | 1 | not_distinct | 3.2, A.7 | Order first, Captain. I hurt {crewmate} last time. | 'Order first, Captain' repeats Okafor's 'Orders first' opening; reword. |
| crew | lin.refusal | 1 | not_distinct | 2.3 | {crewmate} and me on one shuttle? No. Can't. | '{crewmate} and me...' is the shared frame of several refusals; reword. |
| crew | vasquez.memory.CREWMATE_DIED_AFTER_MY_DECISION | 1 | not_distinct | 3.2, A.7 | I pushed for the haul and {crewmate} died. No more. | 'I pushed ... and {crewmate} died' is Okafor's frame; reword. |
| crew | vasquez.memory.MY_DISOBEDIENCE_HURT_CREWMATE | 1 | not_distinct | 3.2, A.7 | Ignored the order once and {crewmate} got hurt. Sticking to it now. | Same 'ignored orders and {crewmate} got hurt' frame as Reyes's and Kade's lines; reword. |
| crew | vasquez.memory.MY_DISOBEDIENCE_HURT_CREWMATE | 1 | not_distinct | 3.2, A.7 | {crewmate} was hurt on my bad call. Orders it is. | '{crewmate} was hurt on my...' matches the frames of Okafor's, Mira's and Lin's lines; reword. |
| crew | vasquez.refusal | 1 | not_distinct | 2.3 | {crewmate} and I don't mix. Find another pairing. | '{crewmate} and I...' is the same frame as other refusals; reword. |
| crew | vasquez.refusal | 1 | not_distinct | 2.3 | Not with {crewmate}. Bad trust, bad odds. | 'Not with {crewmate}' opens Reyes's refusal too; reword. |
| crew | kade.memory.MY_DISOBEDIENCE_HURT_CREWMATE | 1 | not_distinct | 3.2, A.7 | I flew off orders and {crewmate} got hurt. Sticking to them now. | 'I flew off orders and {crewmate} got hurt' is the same frame as Reyes's and Vasquez's lines; reword. |
| crew | mira.action.abort | 1 | invented_fact | 2.9, 2.14 W8 | Please, let's stop. Nobody else gets hurt on my watch. | 'Nobody else gets hurt' implies a prior injury that the vote situation doesn't establish; remove 'else'. |
| crew | mira.memory.CREWMATE_DIED_AFTER_MY_DECISION | 1 | not_distinct | 3.2, A.7 | We pushed and lost {crewmate}. I'll turn us back. | 'We pushed...' opening duplicates Reyes's frame; reword. |
| crew | mira.memory.MY_DISOBEDIENCE_HURT_CREWMATE | 1 | not_distinct | 3.2, A.7 | {crewmate} was hurt when I set the order aside. I'll follow it. | '{crewmate} was hurt...' shares its frame with Vasquez's, Okafor's and Lin's lines; reword. |

### Blind Reader (1)

| Job | Item | Round | Line | Problem |
|---|---|---|---|---|
| crew | mira.memory.MY_DISOBEDIENCE_HURT_CREWMATE | 1 | I should have listened. {crewmate} bore it for me. | Read as 'Voting to turn back because a crewmate died after their own earlier decision', but it should read as 'Following the Captain's order because their earlier disobedience got a crewmate hurt'. |

### Code checks (9)

| Job | Item | Round | Line | Problem |
|---|---|---|---|---|
| events | E2.A.result | 1 | The boarding party went deck by deck through the frigate. They found Mira and brought her back to Wayfarer. Mira joined the crew, and the storm moved 2 hours closer. | Too long: 165 characters with a name filled in; the limit is 160 (2.14 G3). |
| events | E3.A.result | 1 | The ship entered the current and held there until it ended. It cost 40 fuel and gained 2 hours before the storm. | This choice makes the storm arrive later (A.10); the line suggests the opposite. |
| events | E5.A.result | 1 | Cargo changed hands between the two ships. Wayfarer gave up 60 ore and received 40 fuel. | Don't use counts such as 'two' or 'a dozen'; they invent facts (2.14 W8). |
| events | E6.A.result | 1 | The hearing was held, and both sides were heard out. Relations between the two crew members improved, and the storm moved 1 hour closer. | Don't use counts such as 'two' or 'a dozen'; they invent facts (2.14 W8). |
| events | E6.A.result | 1 | The two crew members spoke their piece before the Captain. The air between them cleared somewhat. The storm now arrives 1 hour sooner. | Don't use counts such as 'two' or 'a dozen'; they invent facts (2.14 W8). |
| events | E6.A.result | 1 | The Captain heard both accounts through to the end. The two returned to duty on better terms, and the storm's arrival moved up by 1 hour. | Don't use counts such as 'two' or 'a dozen'; they invent facts (2.14 W8). |
| events | E6.B.result | 1 | The Captain let the matter drop. The two crew members went back to their stations, and nothing changed. | Don't use counts such as 'two' or 'a dozen'; they invent facts (2.14 W8). |
| hazards | swarm_nest.setup | 1 | A low drone fills the air as winged bodies ring a hive-like nest. | No deaths in hazard text: the game adds its own line when someone dies (2.2). |
| hazards | radiation_spike.failed | 1 | A second pulse caught {crewmate} in the open, and {crewmate} was injured. The share was lost. | Must contain {crewmate} exactly once, where the game puts the name. |

## Flagged for a human

Nothing. Every line passed all checks.

## Voice sheets

| Speaker | Default tone | How they talk | Never says |
|---|---|---|---|
| reyes | blunt | Short, steady, pilot's economy. Notices heading, drift and the Captain's order first. Confirms the order, then acts. Names crewmates directly when covering for them. | I don't care what the Captain ordered; Everyone for themselves; Long speeches or rambling explanations |
| okafor | blunt | Clipped, commanding, soldier's cadence. Favors short imperatives and 'we' statements. Sizes up the threat first, then names the push. Rarely hedges or explains. | Let's turn back to be safe; Maybe we should wait; Hedging, apologies or lengthy justifications |
| lin | anxious | Quick, clipped worry. Notices injury and odds first. Uses questions and flat warnings, often leaving sentences unfinished. Medical, practical wording; never boastful. | Push deeper, we can take it; Worth the risk; Boasting about odds or loot |
| vasquez | wry | Dry, transactional, engineer's eye. Notices what the haul is worth and what the structure will bear. Understated asides about equipment and logistics; weighs the payoff aloud. | Money isn't everything; Forget the cargo; Mocking injury, death or grief |
| kade | wry | Loose, quick, pilot's banter. Eager, with offhand jokes about the shuttle and flight. Notices speed and routes first. Longer rhythm than Okafor, never commanding. | Let's play it safe; Orders from Captain Okafor; Internet slang like LOL |
| mira | warm | Gentle, practical, caring. Checks on people before cargo, then defers to the Captain's order. Medical terms kept plain. Calm, even sentences; offers help rather than commands. | Leave them behind; I don't take orders; Dismissing a crewmate's injury |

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
| voice-designer | 1 | 0 | 1,544 | 10,317 | 0 | 1,078 |
| report-writer | 3 | 0 | 20,129 | 13,634 | 6,965 | 11,947 |
| line-writer | 1 | 0 | 10,888 | 10,278 | 0 | 9,617 |
| critic | 3 | 0 | 48,353 | 24,277 | 0 | 47,887 |
| blind-reader | 3 | 0 | 33,162 | 1,069 | 2,138 | 7,600 |

## Decision log

- [crew] Voice sheets accepted on attempt 1.
- [events] Round 1: 22 items, 69 candidates. 22 items approved, 0 sent back.
- [hazards] Round 1: 48 items, 144 candidates. 48 items approved, 0 sent back.
- [crew] Round 1: 32 items, 96 candidates. 32 items approved, 0 sent back.

## Open questions

Things an agent needed that the GDD doesn't define. None of them was invented; they are for the designer.

- **voice-designer** (crew): Should Kade have any distinguishing speech habit beyond class and rank, such as formality level or humor? *Why it matters:* Kade and Okafor are both Reckless. Without more definition, the contrast rests on class and rank, and Kade's wry tone is my own choice.
- **voice-designer** (crew): Is the default tone for Reyes and Mira meant to differ from blunt and warm, or are those acceptable defaults for Loyal crew? *Why it matters:* The GDD assigns no tone per trait. Reyes (blunt) and Mira (warm) are my choices to separate the two Loyal crew.
- **voice-designer** (crew): Do any crew address each other by nicknames, ranks or titles? *Why it matters:* Lines naming crewmates need a consistent form of address, and the GDD only sets that crew address the player as Captain (2.14 C2).
- **report-writer** (events): Should result lines for events with a numeric effect (such as E1 and E6 storm timing) repeat the numbers, or leave them to the effects text shown alongside? *Why it matters:* Repeating the numbers is permitted but duplicates what the UI already shows. Dropping them would shorten the lines and avoid any mismatch if the values are rebalanced.
- **report-writer** (events): Is it acceptable for result lines to refer to the Captain acting (for example, holding a hearing)? *Why it matters:* 2.14 C2 says crew address the player as Captain but gives the Captain no personal traits. Narrating the Captain's actions in E6 may go beyond that.
- **report-writer** (events): The item lists no requiredPlaceholders, but the top-level placeholders define {crewmateA} and {crewmateB} for sector events. Should E6 result lines name the two crew members with those placeholders? *Why it matters:* Naming them would make the result line more specific, but using placeholders the item does not list would break the rules. These candidates avoid naming anyone, and use 'both crew members' or 'each side' instead.
- **report-writer** (events): Is it acceptable for the result line to say that the hearing 'cost' time or that the storm 'will now reach the ship 1 hour sooner'? Or should it only restate the effect in plain past tense? *Why it matters:* Result lines must be past tense and must not explain why an effect happens beyond what the GDD says. The GDD gives no reason a hearing costs time, so a looser phrase could be read as inventing a mechanic.
- **line-writer** (crew): Should memory quotes for MY_DISOBEDIENCE_HURT_CREWMATE be written to work under both 'Bring it home' (push) and 'Nobody gets hurt' (abort)? *Why it matters:* The fixed line is the same for both orders, so I kept the lines order-neutral (follow the order) rather than naming push or abort; the player may find the vote ambiguous without the label.
- **line-writer** (crew): Is Kade's Reckless trait allowed to produce a CREWMATE_DIED_AFTER_MY_DECISION memory quote that is not about a specific lost crewmate's name? *Why it matters:* Lines use only the {crewmate} placeholder; if more detail (such as who the crewmate was to the speaker) is wanted, the GDD does not define it.
- **critic** (events): Is the Medbay always present, or is it an upgrade the player may not own, when E2 option B says all injured crew recover now? *Why it matters:* E2.B lines that carry supplies 'to the Medbay' would be false if the player hasn't built it.
- **critic** (events): Should sector-event text acknowledge ship-time rules, given that the event is shown while every shuttle is home and the storm is holding? *Why it matters:* Lines that say the storm is moving during the event contradict 2.10, and writers need to know how far event text may refer to storm movement.
- **critic** (hazards): May hazard text mention crew equipment or weapons (shots, warning shots, smoke), given that the GDD names no weapons or gear? *Why it matters:* Pass lines are shared across all crews and may be used when no Soldier is aboard, so implied armed crew could contradict a crew with no Soldier.
- **critic** (hazards): Should 'failed' lines avoid 'empty-handed' wording when the crew already collected an earlier hazard's share? *Why it matters:* On 3–5★ planets the shuttle returns with the first hazard's cargo, so 'empty-handed' could read as a contradiction.
- **critic** (crew): Is a crew member's Loyal memory quote for the disobedience memory expected to name the crewmate's injury explicitly? *Why it matters:* It decides how strictly to judge whether a memory quote 'names what they remember' (3.2) when it only implies the event.
- **critic** (crew): Should sharing an opening or frame across different crew members' action lines (not just memory and refusal lines) also fail as not_distinct? *Why it matters:* Several action lines, such as 'No heroics', overlap across speakers, and the GDD only defines the distinctness rule for shared moments.
