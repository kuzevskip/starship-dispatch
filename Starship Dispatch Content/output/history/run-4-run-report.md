# Content Pipeline Run Report

**Status:** complete · **Run:** 20261109-045412-772194 · **GDD:** v1.2 · **Model:** claude-sonnet-5-5 · **Time:** 176 s · **Cost:** $1.14

The game loader accepted all three files, and they were copied to `output/`.

## Output

| File | Lines | Approved in round 1 | Round 2 | Round 3 | Plain defaults (flagged) |
|---|---|---|---|---|---|
| `hazard-text.json` | 48 | 48 | 0 | 0 | 0 |
| `sector-events.json` | 22 | 22 | 0 | 0 | 0 |
| `crew-lines.json` | 28 + 1 fixed line from the GDD | 27 | 1 | 0 | 0 |

## What the checks caught

Every candidate goes through code checks first. The Blind Reader then reads it without its label, and the Critic checks it against the GDD. A candidate is used only if it passes all three.

| Job | Candidates written | Rejected by code | Misread by the Blind Reader | Failed by the Critic |
|---|---|---|---|---|
| Hazard text | 144 | 1 | 0 | 4 (contradicts_gdd 2, invented_fact 1, off_voice 1) |
| Event text | 66 | 2 | 0 | 5 (contradicts_gdd 3, invented_fact 2) |
| Crew lines | 87 | 0 | 1 | 12 (not_distinct 12) |

### Critic (21)

| Job | Item | Round | Check | GDD | Line | Reason |
|---|---|---|---|---|---|---|
| events | E1.A.result | 1 | invented_fact | 2.14 W8, 2.14 C4 | Wayfarer closed on the beacon and took the stranded pilot aboard. Kade came through the airlock and joined the crew. The storm's arrival moved sooner. | The airlock is a room the GDD never names (W8); drop it, for example 'Kade came aboard and joined the crew'. |
| events | E1.B.result | 1 | contradicts_gdd | 2.14 G6, A.10 | The crew cut into the wrecked rig and hauled its ore into the shuttle hold. The work ran long, and the storm's arrival moved sooner. | 'The work ran long' invents a cause for the storm moving sooner, which the GDD does not give; state the storm shift without explaining it. |
| events | E1.B.result | 1 | contradicts_gdd | 2.14 G6, A.10 | Wayfarer's crew stripped the rig of its ore, plate by plate. The salvage took time, and the storm's arrival moved sooner. | 'The salvage took time' gives a cause for the storm's arrival moving sooner, which the GDD does not state; remove the causal link. |
| events | E2.A.result | 1 | invented_fact | 2.14 C4, 2.14 C5, 2.14 W8 | The crew searched the dark corridors of the frigate and found Mira, a medic, alive aboard. She joined Wayfarer's crew. The storm's arrival moved sooner. | 'Found Mira... alive aboard' invents how she was found and her condition, and implies others' fate (C5); say only that Mira, a medic from the frigate, joined. |
| events | E4.A.result | 1 | contradicts_gdd | A.10, 2.14 W8 | The crew restarted the refinery, and fuel began to flow. A valve failed during the restart, and {crewmate} was injured. | 'A valve failed' invents a cause for the injury that the GDD does not give; say only that {crewmate} was injured in the restart. |
| hazards | collapsing_shaft.failed | 1 | contradicts_gdd | 2.9, A.3 | The shaft walls gave way mid-descent. {crewmate} was thrown against the supports and hurt, and the crew climbed out empty-handed. | "Empty-handed" is wrong because the crew keep cargo collected at earlier hazards; say they left with what they already had. |
| hazards | burrowing_predators.failed | 1 | contradicts_gdd | 2.9, A.3 | Creatures erupted from the soil. {crewmate} was clawed and hurt, and the crew retreated to the shuttle empty-handed. | "Empty-handed" ignores cargo from earlier hazards; say the crew returned with what they already had. |
| hazards | swarm_nest.setup | 1 | off_voice | 2.14 G4 | The crew find a hive of grey paste built into a crevice. Winged shapes crawl across it and a low buzzing carries over the ground. | "Grey" breaks the US-spelling rule; rewrite with "gray". |
| hazards | swarm_nest.failed | 1 | invented_fact | 2.14 W8, 2.9 | A sharp noise set the hive off. The cloud engulfed {crewmate}, who was hurt, and the crew retreated. | "A sharp noise set the hive off" invents a cause; describe the swarm erupting without naming a trigger. |
| crew | reyes.memory.CREWMATE_DIED_AFTER_MY_DECISION | 1 | not_distinct | 3.2, A.7 | We pushed, and {crewmate} didn't come back. Turning around. | It uses the same frame as Okafor's 'I pushed, and {crewmate} paid' and Mira's 'didn't come home'; change the opening and structure so it cannot be swapped with theirs. |
| crew | reyes.memory.CREWMATE_DIED_AFTER_MY_DECISION | 1 | not_distinct | 3.2, A.7 | Hold up. I remember {crewmate}. We're done here. | 'I remember {crewmate}' is the same sentence as Kade's and Mira's lines for this moment; give her a distinct, pilot-flavored frame. |
| crew | okafor.refusal | 1 | not_distinct | 2.3, 2.14 T3 | Not flying with {crewmate}. Pick someone else. | 'Not flying with {crewmate}. Pick someone else.' opens like Lin's 'Not with {crewmate}' and is swappable with Kade's 'Nope. Anyone but {crewmate}'; give it a more Okafor-specific frame. |
| crew | vasquez.memory.MY_DISOBEDIENCE_HURT_CREWMATE | 1 | not_distinct | 3.2, A.7 | I ignored the order and {crewmate} got hurt. Order wins. | 'I ignored the order and {crewmate} got hurt' shares its frame with Okafor's 'I broke the order once' and Kade's 'I skipped the orders'; rephrase it around his cost-benefit voice. |
| crew | vasquez.refusal | 1 | not_distinct | 2.3, 2.14 T3 | Put me anywhere but beside {crewmate}, Captain. | 'Put me anywhere but beside {crewmate}' mirrors Reyes's 'Put me with anyone else' and could belong to anyone; add his cargo or equipment angle. |
| crew | kade.memory.CREWMATE_DIED_AFTER_MY_DECISION | 1 | not_distinct | 3.2, A.7 | I pushed and {crewmate} is gone. Turning us around. | 'I pushed and {crewmate} is gone. Turning us around.' repeats Okafor's 'I pushed, and {crewmate} paid' and Reyes's 'We pushed, and...' frame; use flying vocabulary instead. |
| crew | kade.memory.MY_DISOBEDIENCE_HURT_CREWMATE | 1 | not_distinct | 3.2, A.7 | I skipped the orders and {crewmate} took the injury. | 'I skipped the orders and {crewmate}...' is the same 'I [verb] the order and' frame as Okafor's and Vasquez's lines; rework it in Kade's fast flying voice. |
| crew | mira.action.abort | 1 | not_distinct | A.5, 2.14 T3 | I'm turning us back, Captain. The crew comes first. | 'I'm turning us back, Captain.' repeats Reyes's 'Turning us back, Captain.' opening and frame; use a caring, medic-flavored phrasing. |
| crew | mira.memory.CREWMATE_DIED_AFTER_MY_DECISION | 1 | not_distinct | 3.2, A.7 | I won't risk a loss like {crewmate} again. Let's turn back. | 'I won't risk a loss like {crewmate} again' is nearly Reyes's 'I won't push us into another loss'; give it a medic-specific angle. |
| crew | mira.memory.CREWMATE_DIED_AFTER_MY_DECISION | 1 | not_distinct | 3.2, A.7 | {crewmate} didn't come home. I can't choose that way again. | '{crewmate} didn't come home' echoes Reyes's 'didn't come back' and Kade's 'didn't make it' as a frame; make it Mira-specific. |
| crew | mira.memory.CREWMATE_DIED_AFTER_MY_DECISION | 1 | not_distinct | 3.2, A.7 | I remember {crewmate}. Please, let's go back. | 'I remember {crewmate}.' is the same sentence as Kade's and Reyes's lines; use a different frame. |
| crew | mira.memory.CREWMATE_DIED_AFTER_MY_DECISION | 2 | not_distinct | 3.2, A.7 | {crewmate} died after we pushed. Please, Captain, I want everyone home. | It opens '{crewmate} died ...' in the same frame as Vasquez's approved line '{crewmate} died on a push I voted for', so the two could be swapped; reword with a different opening. |

### Blind Reader (1)

| Job | Item | Round | Line | Problem |
|---|---|---|---|---|
| crew | vasquez.memory.CREWMATE_DIED_AFTER_MY_DECISION | 1 | I ran the numbers on {crewmate}. Abort. | Read as 'Refusing to fly with a crewmate they distrust', but it should read as 'Voting to turn back because a crewmate died after their own earlier decision'. |

### Code checks (3)

| Job | Item | Round | Line | Problem |
|---|---|---|---|---|
| events | E1.A.result | 1 | Wayfarer matched course and docked alongside. Kade stepped aboard with a worn suit and a pilot's gloves, and the crew made room. The storm's arrival moved sooner. | Too long: 162 characters with a name filled in; the limit is 160 (2.14 G3). |
| events | E6.A.result | 1 | A hearing took place in the shuttle bay's lamplight. Both crew members came away on better terms, and the storm's arrival moved sooner. | Don't mention the Shuttle Bay: upgrades exist only once bought (2.14 W10). |
| hazards | territorial_beast.failed | 1 | A heavy blow from the beast threw {crewmate} to the ground. {crewmate} was hurt, and the crew fell back. | Must contain {crewmate} exactly once, where the game puts the name. |

## Flagged for a human

Nothing. Every line passed all checks.

## Voice sheets

| Speaker | Default tone | How they talk | Never says |
|---|---|---|---|
| reyes | warm | Steady, practical phrasing. Short sentences that acknowledge the Captain's order first, then name the crewmate she is watching. Pilot's eye: notices terrain and flight conditions before anything else. | I'll do it my way; Forget the order; Every one for themselves |
| okafor | blunt | Clipped, commanding fragments. Verbs first, little hedging. Soldier's rank-three confidence: names the threat and the next move, never the doubt. | Let's play it safe; Maybe we should wait; I'm not sure |
| lin | anxious | Quick, tight sentences that name the immediate risk first. Asks questions, hedges, counts what could go wrong. Medic's habit: checks on injuries and who is still standing. | Push on; Worth the risk; Nobody's getting hurt, relax |
| vasquez | wry | Dry, calculating understatement about cargo, yield and equipment. Weighs the payoff aloud in short offhand remarks. Engineer's ear: notices machinery, drills and structure. | Leave it, it's not worth it; Cargo doesn't matter; Who cares about the haul |
| kade | blunt | Fast, loose, impatient. Short bursts that talk about speed, angles and flying it. Rank-one eagerness: less commanding than Okafor, more restless, never solemn. | Let's turn back; Slow down; We should wait for orders |
| mira | warm | Calm, even, caring sentences that put the crew first. Practical care: asks who is hurt and what they need. Medic's gentleness, but defers to the Captain's order. | Leave them behind; I don't care who's hurt; Ignore the Captain |

## Retrieval

Each job read only these GDD sections (the Blind Reader gets what a player knows).

| Job | Sections | Words |
|---|---|---|
| crew | 1.1, 1.2, 1.3, 1.4, 2.14, 2.2, 2.3, 2.6, 2.8, 2.9, 3.2, 3.5, A.2, A.5, A.7 | 4406 |
| hazards | 1.1, 1.2, 1.3, 1.4, 2.14, 2.3, 2.5, 2.7, 2.9, 2.12, A.1, A.3 | 2878 |
| events | 1.1, 1.2, 1.3, 1.4, 2.14, 2.6, 2.10, 2.11, 2.12, A.3, A.4, A.10 | 3097 |
| blind | 1.1, 1.3 | 387 |

## Agents

| Agent | Calls | Failed attempts | Input | Cache write | Cache read | Output |
|---|---|---|---|---|---|---|
| voice-designer | 1 | 0 | 1,544 | 10,560 | 0 | 964 |
| report-writer | 2 | 0 | 18,895 | 14,496 | 0 | 13,863 |
| line-writer | 2 | 0 | 13,576 | 10,521 | 10,521 | 8,072 |
| critic | 4 | 0 | 52,527 | 25,382 | 10,592 | 42,768 |
| blind-reader | 4 | 0 | 34,114 | 1,069 | 3,207 | 8,670 |

## Decision log

- [crew] Voice sheets accepted on attempt 1.
- [events] Round 1: 22 items, 66 candidates. 22 items approved, 0 sent back.
- [hazards] Round 1: 48 items, 144 candidates. 48 items approved, 0 sent back.
- [crew] Round 1: 28 items, 84 candidates. 27 items approved, 1 sent back.
- [crew] Round 2: 1 items, 3 candidates. 1 items approved, 0 sent back.

## Open questions

Things an agent needed that the GDD doesn't define. None of them was invented; they are for the designer.

- **voice-designer** (crew): Should Kade and Mira have any voice cues from their rescue backstories (stranded miners' pilot, wrecked medical frigate)? *Why it matters:* 2.14 C4 gives only bare facts and W8 forbids inventing history, so their sheets avoid referencing it; a decision would let the Line Writer use those facts safely.
- **voice-designer** (crew): Is Wry or Anxious the intended default for Vasquez and Lin, or do designers want different tone assignments? *Why it matters:* The GDD defines the tones but assigns none to crew; these are inferred from trait and class, so confirmation would keep reports consistent.
- **report-writer** (hazards): Should beacon passed lines hint that the storm's arrival moved later, or stay silent on it? *Why it matters:* The GDD says passing delays the storm, but the lines are reused on every planet and G6 limits how storm timing is described; I left it out to avoid stating a mechanic.
- **report-writer** (hazards): Do crew wear sealed suits and carry hand-held counters as generic gear? *Why it matters:* The radiation and acid lines mention suits and counters; G5 allows suits, but counters are not named in the GDD and may need approval.
- **critic** (events): Are fixtures such as an airlock, cargo bay or shuttle hold acceptable sensory detail, or do they count as rooms W8 forbids? *Why it matters:* W8 bars rooms beyond those the GDD names, and the GDD names only the Shuttle Bay and Medbay, so the line between illustration and invention is unclear.
- **critic** (events): May result lines place the storm shift and an in-fiction reason side by side (for example, time spent salvaging)? *Why it matters:* A.10 gives no cause for the storm shifts, and the Critic rules say explaining an effect with a cause the GDD doesn't give is a contradiction.
- **critic** (hazards): Does G5's ban on anything only one class would do cover repair actions such as freeing a jammed drill bit in a passed line? *Why it matters:* The drill_failure passed lines describe repair work that could read as Engineer-specific; the answer decides whether they need rewording.
- **critic** (hazards): Should failed lines be allowed to say "the cargo was lost" or "without the cargo"? *Why it matters:* Only the hazard's share is lost, so the wording must not imply the whole load is gone.
- **critic** (crew): May a crew line state or assume which captain's order is active, for example 'You said bring it home'? *Why it matters:* Action quotes are chosen by action, not order, so a line naming an order could be shown under a different order and contradict the report.
- **critic** (crew): Is a memory quote's {crewmate} always the deceased or injured crewmate, and may a line refer to the speaker's own role in the event (leader or voter)? *Why it matters:* Lines like 'I pushed' or 'on my call' are false for a voter who was not leader, and for a non-Okafor speaker they depend on how the memory formed.
- **critic** (crew): For memory quotes, must the line state that the crewmate died, or is naming the crewmate enough? *Why it matters:* 3.2 says the quote must name what they remember, but does not say how explicit it must be about the death, so vague lines like 'that twice' are hard to judge consistently.
