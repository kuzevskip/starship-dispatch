# Content Pipeline Run Report

**Status:** complete · **Run:** 20261109-042039-444004 · **GDD:** v1.1 · **Model:** claude-sonnet-5-5 · **Time:** 183 s · **Cost:** $1.10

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
| Hazard text | 144 | 3 | 0 | 2 (contradicts_gdd 2) |
| Event text | 66 | 2 | 0 | 4 (contradicts_gdd 1, invented_fact 3) |
| Crew lines | 96 | 1 | 1 | 4 (contradicts_gdd 3, invented_fact 1) |

### Critic (10)

| Job | Item | Round | Check | GDD | Line | Reason |
|---|---|---|---|---|---|---|
| events | E1.A.result | 1 | invented_fact | A.10, 2.14 W8 | The rescue was made. Kade joined the crew and was assigned a bunk. The storm's arrival came 2h sooner. | 'Assigned a bunk' adds a ship detail the GDD does not establish; drop it and state only the join and the 2h. |
| events | E2.B.result | 1 | invented_fact | 2.6, A.10 | Wayfarer's medics treated the injured from the frigate's stores. No one remained on the injury list. | 'Wayfarer's medics' presumes medics aboard, but Lin may be dead and Mira has not joined; remove the medic treatment and say the supplies healed the injured. |
| events | E3.B.result | 1 | contradicts_gdd | 2.10, A.10 | No change was ordered. Wayfarer crossed the sector edge and the current was left behind. | 'Crossed the sector edge' implies a jump, which costs fuel and is a separate action; keep the ship in place. |
| events | E6.intro | 1 | invented_fact | A.10, 2.14 W8 | Tension between {crewmateA} and {crewmateB} has reached the bridge. Neither has let it go. The Captain can hold a hearing or leave it be. | 'Reached the bridge' invents a ship location the GDD does not give; drop the location and keep the tension between the two crew. |
| crew | okafor.refusal | 1 | contradicts_gdd | 2.6, A.5 | Put me with {crewmate} and you'll get a short flight. | Implies a short flight, i.e. aborting, which Reckless Okafor can't do without a memory, and it ignores that Distrust crew can't fly together at all; rewrite as a plain refusal. |
| crew | lin.memory.CREWMATE_DIED_AFTER_MY_DECISION | 1 | contradicts_gdd | A.5, A.7 | I pushed and {crewmate} died. I can't, not again. | Lin is Cautious and can't vote Push deeper, so 'I pushed' contradicts the rules for how this memory forms; rewrite it without claiming she pushed. |
| crew | vasquez.action.push_deeper | 1 | invented_fact | 2.14 W8, 2.14 G4 | Shuttle can take it. Let's go deeper and get paid. | 'Get paid' implies a payment economy the GDD doesn't establish; reword around the haul or cargo. |
| crew | kade.action.proceed | 1 | contradicts_gdd | 2.6, A.2 | Carry on. I'll take the lead from here. | Kade claims the lead, but the player picks the leader and Kade is Rank 1; drop the leadership claim. |
| hazards | rich_deep_vein.passed | 1 | contradicts_gdd | 2.9, 2.5 | The crew cut into the vein, hauled out the share and returned to the shuttle. | Saying the crew returned to the shuttle contradicts 3–5★ planets where they go on to a second hazard; end at the share being collected. |
| hazards | derelict_cargo_pod.passed | 1 | contradicts_gdd | 2.9, 2.5 | The pod's latches gave way and the crew emptied it, then returned to the shuttle with the share. | 'Returned to the shuttle with the share' implies the mission ends, but a second hazard may follow; end at the share being collected. |

### Blind Reader (1)

| Job | Item | Round | Line | Problem |
|---|---|---|---|---|
| crew | kade.memory.MY_DISOBEDIENCE_HURT_CREWMATE | 1 | Not doing that again. {crewmate} was hurt over my call. | Read as 'Voting to turn back because a crewmate died after their own earlier decision', but it should read as 'Following the Captain's order because their earlier disobedience got a crewmate hurt'. |

### Code checks (6)

| Job | Item | Round | Line | Problem |
|---|---|---|---|---|
| events | E3.A.result | 1 | The crew committed to the ion current. It cost 40 fuel and gained 2h before the storm. | This choice makes the storm arrive later (A.10); the line suggests the opposite. |
| events | E5.intro | 1 | Wayfarer is hailed by a freighter on a long haul. Its crew offers a swap of cargo. Two terms are on the table, or the crew can pass. | Don't use counts such as 'two' or 'a dozen'; they invent facts (2.14 W8). |
| crew | mira.refusal | 1 | No. I won't fly with {crewmate}. | Same as another line (vasquez.refusal); every line must be different. |
| hazards | drill_failure.aborted | 1 | With the drill dead, the crew turned back and the shuttle headed home. | No deaths in hazard text: the game adds its own line when someone dies (2.2). |
| hazards | swarm_nest.setup | 1 | A dense nest hangs ahead, humming. Small bodies crawl over its surface and a dark cloud lifts from it. | No deaths in hazard text: the game adds its own line when someone dies (2.2). |
| hazards | derelict_cargo_pod.setup | 1 | An old cargo pod lies silent among the rocks, its hatch locked and its lights dead. | No deaths in hazard text: the game adds its own line when someone dies (2.2). |

## Flagged for a human

Nothing. Every line passed all checks.

## Voice sheets

| Speaker | Default tone | How they talk | Never says |
|---|---|---|---|
| reyes | warm | Steady, practical, mid-length sentences. Acknowledges the Captain's order first, then names a crewmate's needs. Speaks in terms of the shuttle and flight, calm under pressure. | I don't care what the Captain ordered; Every one of you fends for yourself; Not my problem |
| okafor | blunt | Short, clipped commands. Few words, no hedging. Names the objective and the next step. Confident, impatient with delay, speaks like a veteran who expects to be obeyed. | Maybe we should turn back; Let's be careful; I'm not sure about this |
| lin | anxious | Quick, clipped, worried. Notices the nearest danger and injuries first. Raises concerns as questions or warnings, uses medical shorthand, and rarely finishes a long thought. | Deeper, no problem; Injuries are acceptable; Let's push our luck |
| vasquez | wry | Dry, calculating, with deadpan asides about equipment, yield and logistics. Weighs the prize aloud, mid-length sentences, understated about risk, and quick to note what a load is worth. | Leave the cargo, it isn't worth it; Money means nothing to me; LOL, epic loot |
| kade | blunt | Fast, loose, impulsive. Short bursts, casual phrasing, reads the flight path and terrain first. More eager and less authoritative than a veteran, favors action over plans. | Let's wait and plan this out; Better safe than sorry; I defer to the veterans |
| mira | warm | Gentle, measured, plain. Checks on people before cargo, and phrases decisions as shared care. Offers calm clinical reassurance in full short sentences, never flowery or dramatic. | Leave them behind; Their injuries aren't my concern; We don't need anyone else |

## Retrieval

Each job read only these GDD sections (the Blind Reader gets what a player knows).

| Job | Sections | Words |
|---|---|---|
| crew | 1.1, 1.2, 1.3, 1.4, 2.14, 2.2, 2.6, 2.8, 2.9, 3.2, 3.5, A.2, A.5, A.7 | 4008 |
| hazards | 1.1, 1.2, 1.3, 1.4, 2.14, 2.3, 2.5, 2.7, 2.9, A.1, A.3 | 2688 |
| events | 1.1, 1.2, 1.3, 1.4, 2.14, 2.6, 2.10, 2.11, A.3, A.4, A.10 | 2907 |
| blind | 1.1, 1.3 | 387 |

## Agents

| Agent | Calls | Failed attempts | Input | Cache write | Cache read | Output |
|---|---|---|---|---|---|---|
| voice-designer | 1 | 0 | 1,544 | 9,611 | 0 | 989 |
| report-writer | 2 | 0 | 18,003 | 13,634 | 0 | 17,433 |
| line-writer | 1 | 0 | 10,760 | 9,572 | 0 | 5,663 |
| critic | 3 | 0 | 48,279 | 23,571 | 0 | 41,704 |
| blind-reader | 3 | 0 | 33,190 | 1,069 | 2,138 | 7,597 |

## Decision log

- [crew] Voice sheets accepted on attempt 1.
- [events] Round 1: 22 items, 66 candidates. 22 items approved, 0 sent back.
- [crew] Round 1: 32 items, 96 candidates. 32 items approved, 0 sent back.
- [hazards] Round 1: 48 items, 144 candidates. 48 items approved, 0 sent back.

## Open questions

Things an agent needed that the GDD doesn't define. None of them was invented; they are for the designer.

- **voice-designer** (crew): Should Reyes and Mira be given different default tones, or is it acceptable that both are warm, differing only in class and rank? *Why it matters:* Both are Loyal, and the tone list has only five options with haunted reserved for memory quotes, so distinctness must come from speech style rather than tone.
- **voice-designer** (crew): Do Lin and Mira, as the two Medics, have any shared medical terminology limits (how clinical may they sound)? *Why it matters:* Medical jargon could imply backstory or training not defined in the GDD, and the Line Writer needs to know how far to go.
- **line-writer** (crew): Section 2.3, which defines Distrust and refusal rules, was not retrieved. Does a refusal line have any required content or format beyond the situation text? *Why it matters:* Refusal lines may need to match what the game shows on Distrust, such as whether a reason is given.
- **line-writer** (crew): Are Reyes, Lin or Mira allowed to vote Abort on every order, and does Okafor's Reckless trait ever allow a plain Abort line besides memory quotes? *Why it matters:* Some action items are omitted by the item list, and memory quotes cover Abort for those speakers.
- **critic** (events): Are generic ship locations and furnishings (bridge, bunk, comm panel) allowed as sensory detail, or only the named facilities (Medbay, Shuttle Bay)? *Why it matters:* 2.14 W8 allows sensory detail only to illustrate existing hazards, so event text is ambiguous about incidental ship details.
- **critic** (events): May event lines refer to 'salvage teams' or 'boarding teams', or must the actors be 'the crew'? *Why it matters:* The crew is 4–6 people and W8 forbids new groups, so plural teams are borderline.
- **critic** (events): Should E2.B state that the supplies are used by the Medbay or by any medic? *Why it matters:* The effect only says all injured crew recover now; a medic or Medbay may not be available (Lin may be dead, Mira not yet joined).
- **critic** (crew): Can Cautious crew (Lin) ever form CREWMATE_DIED_AFTER_MY_DECISION, since they can't vote Push deeper and the memory is only recorded for the leader and those who voted Push deeper (except Okafor's backstory)? *Why it matters:* Lin's memory quote can't claim 'I pushed', and the content may be unreachable for her.
- **critic** (crew): Does MY_DISOBEDIENCE_HURT_CREWMATE apply when the leader aborts under 'Bring it home', given that an abort carries no risk of injury? *Why it matters:* It determines which situations the disobedience memory quotes can describe truthfully.
- **critic** (crew): Is a phrase like 'get paid' acceptable in crew lines, or is the GDD's cargo and fuel vocabulary the only allowed economy? *Why it matters:* Greedy Vasquez's voice relies on talk of value, and the GDD defines no payment system.
- **critic** (hazards): May hazard text say the crew 'returned to the shuttle' after a passed hazard, given that 3–5★ planets continue to a second hazard? *Why it matters:* Passed lines must work mid-mission; I failed the two that implied the mission ended, but the GDD does not state the rule directly.
- **critic** (hazards): Is a bare 'the storm' allowed in hazard text, or must it be 'void storm' (G4), especially for the acid storm and beacon lines? *Why it matters:* Bare 'storm' near the acid storm hazard can be confused with the void storm that drives the game's timer.
