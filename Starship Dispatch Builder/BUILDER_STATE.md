# Builder State

- **GDD:** v1.5 (starship-dispatch-gdd-v1.5.md)
- **Game:** ../Starship Dispatch
- **Model:** claude-opus-5-5
- **Last run:** real
- **Prompts and replies of the last run:** runs/2026-12-10_002930

This file is the Builder's memory. It is read at the start of every run; you can edit it (for example, delete a Failed row to retry a feature at full priority).

## Next

Ranked from the latest scan. Only eligible features are listed.

| Rank | Feature | Score | Why |
|---|---|---|---|
| 1 | F27 Sector 5 and the 4→5 jump | 19 | tier Cut 3 +9 · partly built +10 |
| 2 | F29 Recruits Kade and Mira, with events E1–E2, and the Crew screen's empty bunks | 13 | tier Cut 1 +3 · partly built +10 |

## Blocked

- F30 Backend: Ktor server and SQLite run state: module 'server' doesn't exist yet
- F31 Crew Agent client: Claude Haiku 5.5, structured output, stop reason checked, retries within the 30-second deadline: waiting for F30; module 'server' doesn't exist yet
- F32 Agent call logging (agent_calls): waiting for F31; module 'server' doesn't exist yet
- F33 AI switch and per-decision fallback, with the "Comms static" icon: waiting for F31; module 'server' doesn't exist yet
- F34 Screens: Bridge, Scan, Dispatch, Mission Report, Crew: needs the developer's check
- F35 "Shuttle home" notification: needs the developer's check

## Built

| Feature | Commit | Date | Files |
|---|---|---|---|
| F08 | 2d0fcb1 | 2026-11-15 22:46 | `shared/src/commonMain/kotlin/com/starshipdispatch/shared/model/CrewMemory.kt`, `shared/src/commonTest/kotlin/com/starshipdispatch/shared/model/CrewMemoryTest.kt` |
| F16 | 6d3ed2a | 2026-11-23 00:57 | `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/ShipClock.kt`, `core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/ShipClockTest.kt` |
| F04 | 7a50d6a | 2026-11-23 01:08 | `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/PlanetTable.kt`, `core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/PlanetTableTest.kt` |
| F09 | 4fe3de3 | 2026-11-23 01:19 | `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/CrewRules.kt`, `core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/CrewRulesTest.kt` |
| F10 | 9594aa3 | 2026-11-23 01:27 | `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/CrewDecider.kt`, `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/CrewDecisionRequest.kt`, `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/RulesCrewDecider.kt`, `core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/RulesCrewDeciderTest.kt` |
| F11 | f980879 | 2026-11-23 01:38 | `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/contract/ContractJson.kt`, `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/contract/LaunchRequest.kt`, `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/contract/CrewAgentInput.kt`, `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/contract/CrewVoteDto.kt`, `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/contract/MissionReport.kt`, `core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/contract/ContractsTest.kt` |
| F06 | 1e39bba | 2026-11-23 01:46 | `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/Relationships.kt`, `core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/RelationshipsTest.kt` |
| F12 | 4eb629f | 2026-11-23 02:03 | `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/CrewVoteCheck.kt`, `core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/CrewVoteCheckTest.kt` |
| F05 | a1fb21c | 2026-11-23 02:12 | `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/CargoAndTime.kt`, `core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/CargoAndTimeTest.kt` |
| F13 | 106b112 | 2026-11-24 23:11 | `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/HazardResolver.kt`, `core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/HazardResolverTest.kt` |
| F03 | 33f8c89 | 2026-11-24 23:15 | `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/Hazards.kt`, `core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/HazardsTest.kt` |
| F14 | 0b9d485 | 2026-11-24 23:23 | `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/MissionResolver.kt`, `core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/MissionResolverTest.kt` |
| F15 | 48a3e54 | 2026-11-24 23:57 | `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/MissionReturn.kt`, `core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/MissionReturnTest.kt` |
| F17 | 214de21 | 2026-11-25 00:00 | `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/Jump.kt`, `core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/JumpTest.kt` |
| F18 | 2afc59f | 2026-11-25 00:07 | `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/SectorGenerator.kt`, `core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/SectorGeneratorTest.kt` |
| F24 | f066a2e | 2026-11-25 00:16 | `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/RunEnd.kt`, `core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/RunEndTest.kt` |
| F19 | 0360d39 | 2026-11-25 00:24 | `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/DeepScan.kt`, `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/Rest.kt`, `core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/DeepScanAndRestTest.kt` |
| F20 | e540173 | 2026-11-25 00:32 | `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/Recall.kt`, `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/MissionResolver.kt`, `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/MissionReturn.kt`, `core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/RecallTest.kt` |
| F21 | d44aa36 | 2026-11-25 00:39 | `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/StormWarning.kt`, `core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/StormWarningTest.kt` |
| F22 | d38a1df | 2026-11-25 00:49 | `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/Tutorial.kt`, `core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/TutorialTest.kt` |
| F25 | 1d96111 | 2026-11-25 01:12 | `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/model/Recruits.kt`, `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/SectorEvents.kt`, `core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/SectorEventsTest.kt` |
| F26 | 8c3b9af | 2026-11-25 01:24 | `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/events/SectorEventsE4E6.kt`, `core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/events/EventsE4E6Test.kt` |
| F28 | 764f0d0 | 2026-12-09 23:10 | `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/Upgrades.kt`, `core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/UpgradesTest.kt` |
| F07 | 0c42cb6 | 2026-12-10 00:31 | `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/Relationships.kt`, `core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/BondedTest.kt` |

## Failed

| Feature | Attempts | Last error |
|---|---|---|
| F23 | 2 | The feature isn't done: ContentLoaderTest: 1 of 20 tests fail Failed tests: ContentLoaderTest.filledQuoteOverTheLimitUsesThePlainDefault: java.lang.AssertionError: Expected success, was TextTooLong(item=Okafor/ABORT/CREWMATE_DIED_AFTER_MY_DECISION, length=81, limit=80) (The retry wasn't made: budget: the next call could cost about $0.59 and $0.57 of $1.50 is left) |

## Questions

Design questions the GDD doesn't answer yet. The developer decides; the Builder never does.

| Feature | Date | Question |
|---|---|---|
| F08 | 2026-11-15 22:46 | **Answered by B.2:** sector 0 (fixed in d3831b7). A.7/2.6: Okafor's backstory forms before the run. Which sector should its structured 'sector' field hold? It is stored as null for now, with strong-through fixed at Sector 2. |
| F08 | 2026-11-15 22:46 | **Decided (GDD v1.3 A.7):** any other crew member aboard, as built. A.7 'with a crewmate aboard': does this mean any other crew member on the shuttle, or a particular one? It is implemented as any other crew member aboard. |
| F08 | 2026-11-15 22:46 | **Decided (GDD v1.3 A.7):** the new normal memory isn't kept; changed by hand in b01c2bd. A.7 Limit: when all 5 memories are strong and the new memory is normal, should the oldest strong memory still be removed, or should the new normal memory be dropped? It is implemented literally: the oldest strong memory is removed. |
| F08 | 2026-11-15 22:46 | **Answered by B.2:** type, strength, appliesNow, sector, hazard, category, crewmate, strongThroughSector; the field name was fixed in d3831b7, the rest of the shape is F11's job. 3.3 / Appendix B: what are the JSON field names for a memory in the Crew Agent input? Placeholders are used: type, sector, hazard, crewmate, strong_through_sector. Is strength sent as its own field? |
| F08 | 2026-11-15 22:46 | **Decided (GDD v1.3 4.9):** first-person templates written by the content pipeline (memory-lines.json, planned), not by the Builder. 3.3: the Crew screen line text is given only by examples ('Reyes died at the swarm nest. I pushed us deeper.', 'Overruled by [leader]', 'Hurt by [leader]'s push', 'Protected by [name]'). What are the exact templates for every type, including INJURED_AT_HAZARD and BIG_HAUL? |
| F16 | 2026-11-23 00:57 | **Decided (GDD v1.5 A.9):** yes, one-for-one; the code already does this. 2.10/A.9: Is ship time in minutes one-for-one with real time while a shuttle is out (a 60-minute mission = 1 ship hour)? Implemented that way. |
| F16 | 2026-11-23 00:57 | **Decided (GDD v1.5 A.9):** ship time runs, only the storm holds; the code already does this. A.9: During the tutorial the storm doesn't move, but does ship time (and so injury timers) still run? Implemented: ship time runs, only the storm holds. |
| F16 | 2026-11-23 00:57 | **Decided (GDD v1.5 A.9):** only after; the code already does this. 2.10/A.9: Is the ship caught when the storm arrives at exactly its arrival time (e.g. exactly 18 hours in Sector 4), or only after it? Implemented: caught only after, to match A.9's 'later than the storm's arrival' launch warning. |
| F16 | 2026-11-23 00:57 | **Answered by 2.9 and 2.12:** 2 hours, 1 with the Medbay; the parameter stays, since the injury rules set it. A.9: Rest advances 'to the next recovery', but the recovery durations aren't in 2.10/A.9; ShipClock takes the time to the next recovery as a parameter. |
| F16 | 2026-11-23 00:57 | **Answered by 2.14 W3 and W9:** arrival wins the run; storm capture ends it. 2.10: Does reaching Sector 5 end the run (so the storm no longer matters there), and does the storm reaching the ship end the run immediately? |
| F04 | 2026-11-23 01:08 | **Decided (GDD v1.5 2.5):** the wording changes to "never fall as danger rises, and rise from 3★ up"; the numbers and the code stay. 2.5: 'Rewards per minute rise with danger', but 1★ and 2★ give the same rate (fuel 2/min, ore 3/min). Is the equal rate intended, or should the 2★ row change? The test currently checks that the rate never falls and that 5★ beats 1★. |
| F04 | 2026-11-23 01:08 | **Answered by 2.14 W3:** Sector 5 is Haven and arrival wins the run, so it has no planets; `null` is right. 2.5 / A.6: no danger range is given for Sector 5 (the jump table in 2.10 reaches Sector 5). Does Sector 5 offer planets, and if so at what danger? PlanetTable.dangerRange(5) currently returns null. |
| F04 | 2026-11-23 01:08 | **Answered by Appendix F:** F18 (sector generation) owns it. A.6: the fuel guarantee (at least 2 fuel planets among the first 4 with combined listed fuel ≥ 1.5× the next jump cost) is not implemented here because it belongs to planet generation. Which feature owns it? |
| F09 | 2026-11-23 01:19 | **Decided (GDD v1.5 A.5):** the death memory wins (Abort); the code already does this. A.5: If both strong memories apply under "Bring it home" (CREWMATE_DIED says Abort, MY_DISOBEDIENCE_HURT_CREWMATE says Push deeper), which fallback vote wins? The code currently lets the crewmate-death memory win. |
| F09 | 2026-11-23 01:19 | **Decided (GDD v1.5 A.5):** the one picked first for the shuttle; the code already does this. A.5: "Protect the lowest-ranked crewmate aboard": when two crewmates aboard share the lowest rank, who is protected? The code currently picks the first one in the aboard list. |
| F09 | 2026-11-23 01:19 | **Decided (GDD v1.5 A.5):** the lower-ranked one; the caller passes it in, so the code is unchanged. A.5: "Protects any Bonded crewmate aboard": when a Loyal crew member has two Bonded crewmates aboard, who goes in the single `protect` field (B.3)? The code currently takes the chosen Bonded crewmate as a parameter. |
| F09 | 2026-11-23 01:19 | **Decided (GDD v1.5 A.5):** yes, they still protect; the code already does this. A.5: When MY_DISOBEDIENCE_HURT_CREWMATE changes a Loyal crew member's fallback action, do they still protect their Bonded crewmate? The code currently keeps the trait's protection, since the memory table names no protect target for this memory. |
| F09 | 2026-11-23 01:19 | **Answered (GDD v1.5 A.5, from v1.3's definition of "a crewmate"):** any other injured crew member, B.1 `injuredOnShip`; the code already does this. A.5: Does "while a crewmate is injured on the ship" (Cautious) count any injured crew member on Wayfarer (B.1 `injuredOnShip` non-empty), or only ones this crew member has a relationship with? The code currently takes it as a boolean meaning any injured crew member. |
| F10 | 2026-11-23 01:27 | **Decided (GDD v1.5 3.5):** the most recent one; the code already does this. 3.5/4.9: The fallback quotes are 'one for each crew member's actions and memory types'. When two strong memories of the same type apply at once (e.g. two dead crewmates at Structural hazards), which memory's quote is used? The code quotes the most recent one. |
| F10 | 2026-11-23 01:27 | **Answered by 4.9:** its plain default, which the content provides (recorded in v1.5 3.5). 3.5/4.9: What does the rules version say when the content has no quote for a crew member's action or memory type (e.g. the content loop escalated it)? Should `reason` be empty, or use a generic line? |
| F10 | 2026-11-23 01:27 | **Answered by A.8:** a mission ends after an abort or a failed check, so every earlier hazard was passed; the decision is its result, and cargo is in `missionSoFar.cargo`. B.1: `missionSoFar.earlierHazards` holds 'earlier hazards and their results', but B.2 only shows an empty list. What does a result contain: only the decision (as in B.5), or also the check outcome, injuries and cargo gained? The code currently carries the hazard and the decision. |
| F10 | 2026-11-23 01:27 | **Answered by GDD v1.5 A.5:** the lower-ranked one (decided before this run, but F10's brief didn't include A.5). A.4/A.5: Who decides the Bonded crewmate a Loyal crew member protects in the fallback vote when two Bonded crewmates are aboard? The request takes it as an input (`bondedCrewmate`). |
| F10 | 2026-11-23 01:27 | **Answered by 2.3:** injured crew can't be picked for a shuttle, so the deciding crew member is never on the list. 3.5: Should a crew member injured on the ship who is the deciding crew member themself count toward `injuredOnShip` (the Cautious trigger 'a crewmate injured on the ship')? The code treats any name in `injuredOnShip` as a trigger. |
| F11 | 2026-11-23 01:38 | **Answered, now in GDD v1.5 B.1:** name, category and the decision (every earlier hazard was passed, A.8); F10's answer had been recorded only here, which the Builder doesn't read. B.1/B.2: what does each entry of `missionSoFar.earlierHazards` contain ("earlier hazards and their results")? B.2 only shows an empty list; this build sends name, category and decision. |
| F11 | 2026-11-23 01:38 | **Decided (GDD v1.5 B.5):** the full report is written with F15, results at return. B.5 is abbreviated: which other fields does each report hazard carry (category, safety result, injuries, deaths, cargo share), and what is the shape of a `newStrongMemories` entry? This build uses crew, structured memory and an optional memory line. |
| F11 | 2026-11-23 01:38 | **Answered by 2.3 and F15's row:** exactly those three; injuries and deaths aren't tags. B.5: what is the full list of report tag values? This build defines DISOBEYED, ACTED_AGAINST_TYPE and SHIELDED (from 2.8 and A.2); are there others (e.g. protected, injured, died)? |
| F11 | 2026-11-23 01:38 | **Decided (GDD v1.5 4.6):** crew IDs are lowercase names; planet IDs are generated by sector generation (F18). 4.6 stage 1: what are `planetId`, `crewIds` and `leaderId` (crew names, or generated IDs)? This build treats them as opaque strings. |
| F11 | 2026-11-23 01:38 | **Decided (GDD v1.5 B.5):** not listed; `recalled: true` (added to MissionReport by hand). 4.6 Recall: how does a recalled mission appear in B.5 — is the recall hazard listed with decision `abort` and no votes, or not listed at all? |
| F06 | 2026-11-23 01:46 | **Decided (GDD v1.5 A.4):** on the run's ship clock; the code already does this. A.4: Is "every 3 hours of ship time" counted on the run's ship clock (every 3-hour mark eases all negative scores, as implemented), or separately for each score from when it became negative? |
| F06 | 2026-11-23 01:46 | **Decided (GDD v1.5 A.4):** added up, then limited; the report shows the change applied (built with F15). A.4: Are a mission's changes to one pair added up before the −3/+3 limit is applied (as implemented), or applied one by one? When a change is cut by the limit, should the report's relationshipChanges (B.5) show the event's change or the change actually applied? |
| F06 | 2026-11-23 01:46 | **Decided (GDD v1.5 A.4):** a failed safety check; the mission rules pass it in. A.4: What counts as the leader's call having "failed" for the Overruled row: a failed safety check, an injury, a death, or an Abort that lost cargo? The mission rules must supply this; it is taken as input here. |
| F06 | 2026-11-23 01:46 | **Decided (GDD v1.5 A.4):** removed (`withoutCrewMember`, added by hand); a recruit starts at 0 (A.4). A.4: Do the scores of a crew member who dies stay in the table? Does a recruit joining mid-run start at 0 toward everyone (as the missing-entry default implies)? |
| F06 | 2026-11-23 01:46 | **Answered by A.8:** no; a failed check or an abort ends the mission, so each happens at most once. A.4: Can a crew member be shielded or protected more than once per mission? Only the Overruled row says "at most once per mission". Protections and shields are currently counted each time. |
| F05 | 2026-11-23 01:56 | **Decided (GDD v1.5 A.8):** the rules keep exact seconds; B.5's `minutesAway` rounds up. A.8: return times can fall between whole minutes (a 5★ mission pushed at both hazards takes 2 × 45 × 1.25 = 112.5 min; a 1★ pushed hazard takes 12.5 min), but B.5's `minutesAway` is an integer. How should it be rounded (down, up, nearest)? The code keeps exact seconds for now. |
| F05 | 2026-11-23 01:56 | **Answered by 2.12** (now cited by F05's row): an upgrade, bought once; a Boolean input is right. A.8: the Fuel Refinery (×1.2 fuel) isn't defined in the sections cited for F05 (how it's obtained, whether it can be lost). The code takes it as a Boolean parameter. |
| F05 | 2026-11-23 01:56 | **Answered by A.9:** a recall turns back as if the crew aborted at their next hazard, so A.8's abort rules apply. A.8/A.9: what cargo and return time does a recalled mission get when the shuttle turns back between hazards? A.8 covers only missions that end after an Abort, a failed check, or the last hazard. The calculator rejects a mission that ends on a passed hazard before the last one. |
| F12 | 2026-11-23 02:03 | **Decided (GDD v1.5 4.6):** the content checks' list, whole words, any case (`WordListProfanityFilter.forGame()`, added by hand). 4.6 stage 7: the profanity filter's word list (or service) isn't defined. Which words are filtered, and should matching be whole-word and case-insensitive (as implemented) or substring? |
| F12 | 2026-11-23 02:03 | **Decided (GDD v1.5 2.14 G3):** Unicode code points; the code already does this. 4.6 stage 7: 'quote ≤ 80 characters' doesn't say how characters are counted. The code counts Unicode code points (an emoji is 1); should it count UTF-16 units or grapheme clusters instead? |
| F12 | 2026-11-23 02:03 | **Decided (GDD v1.5 4.6):** a failed attempt (`BlankQuote`, added by hand). 4.6 stage 7: is an empty or blank quote (`reason`) acceptable, or a failed attempt? The code currently lets it through. |
| F12 | 2026-11-23 02:03 | **Decided (GDD v1.5 4.6):** `CrewDecision`; 4.6 now says so, no code change. 4.6 stage 7: the output is called `CrewVote`, but no such type is defined; the check returns the existing CrewDecision (3.5). Should CrewVote be a separate type (e.g. carrying the crew member's name or a fallback flag)? |
| F05 | 2026-11-23 02:12 | **Decided (GDD v1.5 A.8):** at launch; the caller passes the launch-time value. 2.12/A.8: does the Fuel Refinery's +20% apply to a shuttle that launched before the Refinery was bought (bonus judged at launch or at return)? The code takes it as a Boolean parameter. |
| F05 | 2026-11-23 02:12 | **Decided (GDD v1.5 A.8):** yes, everyone who launched counts; the code already does this. 2.6/A.8: does the Engineer's +20% ore apply if the Engineer is injured or killed at an earlier hazard of the same mission? The code counts the crew passed in (everyone aboard). |
| F05 | 2026-11-23 02:12 | **Decided (GDD v1.5 A.8):** yes, everyone who launched counts; the code already does this. A.8 / 2.6: if the Engineer is killed or injured at hazard 1, does the +20% ore still apply to hazard 2's share, or only while the Engineer is still able to act? The code applies it whenever an Engineer launched with the shuttle. |
| F05 | 2026-11-23 02:12 | **Decided (GDD v1.5 A.8):** at launch; the caller passes the launch-time value. A.8 / 2.12: is the Fuel Refinery bonus decided at launch or at return (if the Refinery is bought while a shuttle is out)? The code takes it as a parameter, so the caller decides. |
| F13 | 2026-11-24 23:11 | **Decided (GDD v1.5 A.2):** the first in crew order, as implemented. A.2: when several crew members of the same highest rank protect the same person, who protects? (Implemented: the first of them in the shuttle's crew order.) |
| F13 | 2026-11-24 23:11 | **Decided (GDD v1.5 A.2):** one redirect only, as implemented. A.2: if a protector is themselves protected by someone else, does the injury pass on a second time? (Implemented: only one redirect; the direct protector takes it.) |
| F13 | 2026-11-24 23:11 | **Decided (GDD v1.5 A.3):** yes, everyone aboard, the leader included. A.3: is the injured crew member picked uniformly from everyone aboard, the leader included? (Implemented: uniform over the whole crew, then redirected to the protector.) |
| F13 | 2026-11-24 23:11 | **Decided (GDD v1.5 A.3):** yes. A.3: when the Medic is the injured crew member, does their presence still halve their own chance of death? (Implemented: yes, any Medic aboard halves it.) |
| F13 | 2026-11-24 23:11 | **Decided (GDD v1.5 A.2, 2.8):** yes, tagged whatever the order; `leaderTag` changed by hand, with a test. A.2/2.8: is a memory-driven decision that doesn't go against the order (e.g. Okafor aborting under "Your call") also tagged Acted against type? (Implemented: the tag is only produced in place of Disobeyed, as A.2 states.) |
| F03 | 2026-11-24 23:15 | **Decided (GDD v1.5 2.7):** at return, storm time minus the delay, never below 0. 2.7/A.9: How is the storm-tracking beacon's delay applied to the storm clock: subtracted from the storm's elapsed time when the hazard is passed or when the shuttle returns, and can it push the storm further back than its 1.5-sector starting distance (or below zero storm time, e.g. during the tutorial when the storm hasn't moved)? |
| F03 | 2026-11-24 23:15 | **Decided (GDD v1.5 2.7):** no, as implemented. 2.7: 'Getting past the storm-tracking beacon (any action but Abort)': does a push deeper that fails its safety check still delay the storm? The code assumes it doesn't (the crew didn't get past it). |
| F03 | 2026-11-24 23:15 | **Decided (GDD v1.5 B.5):** yes, `stormDelayMinutes` (added to `MissionReport` by hand). 2.7/B.5: Should the mission report show the storm delay from the beacon (e.g. a field with the minutes gained)? B.5 has no field for it. |
| F14 | 2026-11-24 23:23 | **Decided (GDD v1.5 2.9):** halfway through the last part of the trip; changed by hand. 2.9/A.8/4.6: When exactly do the crew 'turn back' (the moment the Bridge countdown changes)? A.8 says 'not at launch', but 4.6 says each hazard is decided at the end of its part of the trip, which for an aborted part (half time) is the return itself. The code uses the start of the part where the mission ended (the moment the crew reach that hazard), which is 0 (launch) for a turn-back at the first hazard. Which moment is intended? |
| F14 | 2026-11-24 23:23 | **Decided (GDD v1.5 2.9):** no, as implemented. 2.9/A.8: Does a failed check at the last hazard count as turning back early (a turn-back time and `returnedEarly: true`)? The return time is the same as passing it; the code treats it as not early, while a failed check before the last hazard is early. |
| F14 | 2026-11-24 23:23 | **Decided (GDD v1.5 2.9):** the planned duration; pushes stay sealed. 2.9/A.8: What does the Bridge countdown show before the turn-back (planned duration, or the time with pushes already decided)? The sealed result keeps each part's start and end seconds so either can be built. |
| F14 | 2026-11-24 23:23 | **Already in A.5:** the lower-ranked one (tie: picked first); fixed by hand (A.5 wasn't in F14's brief). A.5/A.4: A Loyal crew member with two Bonded crewmates aboard protects which one in the rules version? The code passes the first in shuttle crew order. |
| F14 | 2026-11-24 23:23 | **Decided (GDD v1.5 3.5):** a per-vote fallback flag, built with F33. 4.6 stages 5-7: CrewDecider returns only a CrewDecision, so a mission can't record which votes came from the fallback rules (needed for `usedFallback` and the 'Comms static' icon). Should the decider report a fallback flag per vote? |
| F15 | 2026-11-24 23:57 | **Decided (GDD v1.5 A.7, A.3, B.5):** as implemented. A.7: does MY_DISOBEDIENCE_HURT_CREWMATE require the injury at the same hazard where the leader was marked Disobeyed, or any injury later on the mission (e.g. pushed at hazard 1 under "Nobody gets hurt", then a failed proceed at hazard 2)? Implemented: same hazard only. |
| F15 | 2026-11-24 23:57 | **Decided (GDD v1.5 A.7, A.3, B.5):** as implemented. 3.3/A.7: an overruled crew member hurt by the push gets both OVERRULED_BY and HURT_BY_CREWMATE_PUSH (implemented). In what order are a mission's memories added, which matters for the 5-memory limit? Implemented: hazard by hazard, crew in shuttle order, types in A.7 table order, BIG_HAUL last. |
| F15 | 2026-11-24 23:57 | **Decided (GDD v1.5 A.7, A.3, B.5):** as implemented. A.7 BIG_HAUL: is the 1.5x listed share compared with the cargo including the Engineer and Fuel Refinery bonuses (implemented), and which hazard does the memory record (implemented: none)? |
| F15 | 2026-11-24 23:57 | **Decided (GDD v1.5 A.7, A.3, B.5):** as implemented. A.7: when a Disobeyed push injures a crewmate who then dies, does the leader get both strong memories (implemented) or only the death memory? |
| F15 | 2026-11-24 23:57 | **Decided (GDD v1.5 A.7, A.3, B.5):** as implemented. A.3: is the Medbay checked at the shuttle's return (implemented) or at launch? |
| F15 | 2026-11-24 23:57 | **Decided (GDD v1.5 A.7, A.3, B.5):** as implemented. A.4/B.5: when a crew member dies, are relationship changes toward or from them left out of the report? Implemented: yes, because their scores leave the table. |
| F17 | 2026-11-25 00:00 | **Decided (GDD v1.5 A.9):** no, the run is lost; `StormReachedShip` added by hand. 2.10/A.9: Once the storm has reached the ship (ship time past its arrival), is a jump still allowed, or is the run already lost? `Jump` currently doesn't check this. |
| F17 | 2026-11-25 00:00 | **Decided (GDD v1.5 A.9):** the game session applies the jump and `Relationships.afterJump()` together; Jump stays about the ship. A.9/A.4: Should a jump also apply the relationship easing (`Relationships.afterJump`), or does that belong to a separate feature? F17 cites only 2.10 and A.9, so `Jump` leaves relationships alone. |
| F17 | 2026-11-25 00:00 | **Decided (GDD v1.5 A.9):** yes; check added by hand. A.9: Is jumping locked during the tutorial? A.9's lock list (Deep Scan, Rest, Recall, upgrades) doesn't include jumping, so `Jump` doesn't lock it. |
| F18 | 2026-11-25 00:07 | **Already in 2.1/2.4:** 4; `generateSector` now always makes 4 (by hand). A.6/2.5: how many planets does a sector offer at the start? The generator takes the count as a parameter and requires at least 4. |
| F18 | 2026-11-25 00:07 | **Decided (GDD v1.5 A.6):** uniformly, as implemented. A.6/2.5: how are a planet's danger and resource chosen within the sector's range? The generator draws both uniformly at random. |
| F18 | 2026-11-25 00:07 | **Decided (GDD v1.5 A.6):** as implemented; A.6 notes Sector 1's 3+ fuel planets. A.6 fuel guarantee: in Sector 1, two fuel planets can give at most 90+90 = 180 < 187.5, so a third fuel planet is always needed. When the random draw falls short, the generator turns ore planets among the first 4 into fuel planets first, then raises the lowest-danger fuel planet's danger. Is that the intended way to meet the guarantee? |
| F18 | 2026-11-25 00:07 | **Decided (GDD v1.5 A.6):** rule order, as implemented. A.6 hazards: when the rules conflict (a Deep Scan's few hazard slots, or a required category whose hazards have all appeared in this cycle), is the numbered order a priority (rule 1 over 2 over 3), as implemented? |
| F18 | 2026-11-25 00:07 | **Decided (GDD v1.5 A.6):** nothing, as implemented. A.6 rule 3: a Medic counters no hazard category. Should an injured Medic, or one in a Distrust pair, ask for nothing (as implemented), or for something else? |
| F18 | 2026-11-25 00:07 | **Decided (GDD v1.5 A.6):** never twice in one batch; fixed by hand. A.6 rule 1: when all 12 hazards have appeared partway through choosing a batch, the new cycle can repeat a hazard, possibly on the same planet. Should a planet's two hazards always differ? |
| F18 | 2026-11-25 00:07 | **Decided (GDD v1.5 A.6):** at random, as implemented. A.6 rule 2: when there are fewer hazard slots than required categories, which crew member's memories should win? The generator picks at random. |
| F18 | 2026-11-25 00:07 | **Already in A.9:** the tutorial planets are outside Sector 1's four. A.6: does Sector 1's generation include or replace the 2 tutorial missions (A.9)? The generator doesn't treat them specially. |
| F24 | 2026-11-25 00:16 | **Decided (GDD v1.5 2.13):** a memory that formed strong ranks first even after fading; changed by hand. 2.13: Which memory is a crew member's 'strongest'? Implemented: a memory strong in the current sector beats a normal one (a faded strong memory counts as normal, as in A.7 Limit), and among equals the most recent wins. Should a faded strong memory (e.g. Okafor's Tomas) rank above normal memories, or should memory type order matter? |
| F24 | 2026-11-25 00:16 | **Decided (GDD v1.5 2.13):** as implemented. 2.13: What exactly is the 'crew lost' loss? Implemented as no living crew member left. Is the run also lost earlier, e.g. when the remaining crew can't fly a mission or fuel can no longer be gathered? |
| F24 | 2026-11-25 00:16 | **Decided (GDD v1.5 2.13):** as implemented. 2.13: Does the Crew Log include crew members who died (their memories are dropped at death by F15), and what does it show for a crew member with no memories? Implemented: living crew only, with an entry without a memory or line. |
| F24 | 2026-11-25 00:16 | **Decided (GDD v1.5 2.13):** as implemented. 2.13: Are 'crew alive' and 'crew lost' shown as names or counts, and do recruits who never joined count? Implemented: names of living crew and of those who died, with counts available. |
| F24 | 2026-11-25 00:16 | **Decided (GDD v1.5 2.13):** storm, as implemented. 2.13/2.10: If the storm reaches the ship and the last crew member dies at the same time, which cause is shown? Implemented: storm first. |
| F19 | 2026-11-25 00:24 | **Decided (GDD v1.5 A.9):** yes, as implemented. A.4 / A.9: does the instant ship time from Deep Scan and Rest count toward the 'every 3 hours of ship time' relationship easing? Implemented as yes, since it is ship time. |
| F19 | 2026-11-25 00:24 | **Decided (GDD v1.5 A.9):** yes, as implemented. 2.10 / A.9: do injury timers run down during a Deep Scan's instant hour (and can a Deep Scan heal someone)? Implemented as yes, since injury timers follow ship time. |
| F19 | 2026-11-25 00:24 | **Decided (GDD v1.5 A.9):** yes, as implemented. A.9: when two injured crew members recover at the same moment, does one Rest recover both? Implemented as yes (Rest ends at that moment). |
| F20 | 2026-11-25 00:32 | **Decided (GDD v1.5 A.9):** as implemented (the storm case: the game session allows no action once the run is lost). A.9: when a recall happens at exactly the moment a hazard's part of the trip ends, has that hazard been decided? Implemented: yes, it counts as decided. |
| F20 | 2026-11-25 00:32 | **Decided (GDD v1.5 A.9):** as implemented (the storm case: the game session allows no action once the run is lost). A.9/A.8: sometimes the abort-rule return time falls before the recall moment, for example late in a part, or during a pushed part (a recall at minute 22 of a pushed 25-minute part gives an abort return at minute 10). When does the shuttle return then? Implemented: at the recall moment. |
| F20 | 2026-11-25 00:32 | **Decided (GDD v1.5 A.9):** as implemented (the storm case: the game session allows no action once the run is lost). A.9/2.9: can a shuttle be recalled after its crew have already turned back on their own, after the turn-back moment of an Abort or of a failed check before the last hazard? Implemented: no (RecallError.AlreadyReturning). |
| F20 | 2026-11-25 00:32 | **Decided (GDD v1.5 A.9):** as implemented (the storm case: the game session allows no action once the run is lost). B.5: should a recalled mission's report have returnedEarly = true? Implemented: true, since the shuttle turns back before going through every hazard. |
| F20 | 2026-11-25 00:32 | **Decided (GDD v1.5 A.9):** as implemented (the storm case: the game session allows no action once the run is lost). A.9: is Recall still available after the storm has reached the ship (the run is lost)? Not handled by Recall. |
| F21 | 2026-11-25 00:39 | **Decided (GDD v1.5 A.9):** no, only the two tutorial missions; F22 builds it. A.9: can the player launch non-tutorial missions before both tutorial missions are collected, and if a shuttle is still out when the tutorial completes, does its launch need the storm warning for the part of its trip after the storm starts moving? (Implemented: no warning for any launch made before the tutorial is complete.) |
| F21 | 2026-11-25 00:39 | **Decided (GDD v1.5 A.9):** no, as implemented. A.9: should the launch warning count a storm-tracking beacon on the planet (which would delay the storm at return), or always use the arrival as it stands at launch? (Implemented: the arrival at launch, ignoring any possible beacon delay.) |
| F22 | 2026-11-25 00:49 | **Decided (GDD v1.5 2.2):** a radiation spike; set by hand. 2.2/A.9: the first tutorial mission's hazard isn't named. It must be Fauna or Environmental: an Opportunity push would bring 40 fuel, not 30, and a Structural one would trigger Okafor's Tomas memory. It is currently a parameter; which hazard is it? |
| F22 | 2026-11-25 00:49 | **Decided (GDD v1.5 2.2):** "Your call"; set by hand. 2.2: no Captain's Order is given for the second tutorial mission (Okafor and Lin at the cave-in). It is currently a parameter; which order is used? |
| F22 | 2026-11-25 00:49 | **Decided (GDD v1.5 A.9):** yes, as implemented. 2.2: the tutorial gives only Okafor's cave-in quote. Reyes's and Lin's votes and quotes, and Okafor's mission-1 quote, are not given; they currently come from the rules version (A.5) and the fallback quotes. Is that intended? |
| F22 | 2026-11-25 00:49 | **Decided (GDD v1.5 A.9):** yes, as implemented. A.9 vs 2.5: tutorial missions take 2 minutes, while a 1★ planet's planned duration is 10 minutes. The A.8 multipliers were applied to 2 minutes: 2.5 minutes for the push, 1 minute for the abort. Is that right? |
| F22 | 2026-11-25 00:49 | **Decided (GDD v1.5 A.9):** it leaves with the tutorial; set by hand. 2.5/A.8: the second tutorial mission aborts at its first hazard, so by rule its planet stays available. Should the tutorial ore planet stay on offer after the tutorial, or leave with the tutorial? |
| F22 | 2026-11-25 00:49 | **Decided (GDD v1.5 A.9):** yes, as implemented. 2.2/A.5: under the fallback rules, Okafor's death-memory abort protects Lin. Lin is then shielded and gets PROTECTED_BY and OVERRULED_BY memories, plus a +1 relationship score toward Okafor. Is that intended for the tutorial? |
| F22 | 2026-11-25 00:49 | **Decided (GDD v1.5 A.9):** yes; `FirstMissionNotCollected` added by hand. A.9: must the second tutorial mission wait until the first is collected, or can both be launched at once with the two shuttles? Okafor flies both, so they can't be simultaneous in practice; no order is enforced now. |
| F22 | 2026-11-25 00:49 | **Decided (GDD v1.5 A.9):** keep it, as implemented. A.9: the tutorial's fixed outcomes still report the A.1 safety chance for the push (87%), although the pass is scripted. Should the report omit it? |
| F23 | 2026-11-25 01:08 | **Decided (GDD v1.5 4.9):** answered from the real files; F23 written by hand. 4.9: the JSON schemas of crew-lines.json, hazard-text.json and sector-events.json aren't defined (field names, header, contentType values). The loader assumes the memory-lines.json header (game, contentType 'crewLines'/'hazardText'/'sectorEvents', schemaVersion 1) and items {crew, action, memoryType?, text}, {hazard, slot, text} and {number, title, text, choices[{label, text, effect}]}. Is that the pipeline's format? |
| F23 | 2026-11-25 01:08 | **Decided (GDD v1.5 4.9):** answered from the real files; F23 written by hand. 4.9 / 2.14 G3: what are the character limits for hazard setup/outcome lines and sector event text? They are parameters (unchecked by default); crew quotes use the 80-character limit from 4.6 stage 7. |
| F23 | 2026-11-25 01:08 | **Decided (GDD v1.5 4.9):** answered from the real files; F23 written by hand. 4.9: what are the 'plain default' texts that replace a missing crew quote, hazard line or event text? The loader returns null and the caller supplies the default. |
| F23 | 2026-11-25 01:08 | **Decided (GDD v1.5 4.9):** answered from the real files; F23 written by hand. 4.9: is a hazard's outcome line one line per hazard or one per result (passed, failed, aborted)? The loader assumes setup plus one line per result. |
| F23 | 2026-11-25 01:08 | **Decided (GDD v1.5 4.9):** answered from the real files; F23 written by hand. 4.9: may hazard lines or event text use placeholders (for example the injured crew member's name in a failed outcome)? The loader currently rejects any placeholder there. |
| F23 | 2026-11-25 01:08 | **Decided (GDD v1.5 4.9):** answered from the real files; F23 written by hand. 3.5: may a memory-driven quote omit the remembered crewmate/hazard, or must it name the crewmate? The loader allows {crewmate} and {hazard} at most once each and requires neither. |
| F23 | 2026-11-25 01:08 | **Decided (GDD v1.5 4.9):** answered from the real files; F23 written by hand. 3.5: when a strong memory drives the vote but that crew member has no quote for the memory type, should the quote fall back to their plain action quote before the plain default? |
| F23 | 2026-11-25 01:08 | **Decided (GDD v1.5 4.9):** answered from the real files; F23 written by hand. 4.9 / A.10: must sector-events.json contain all 6 events, and how should the loader verify the copied titles, choice labels and effects against A.10 (A.10 isn't in this feature's sections)? |
| F23 | 2026-11-25 01:08 | **Decided (GDD v1.5 4.9):** answered from the real files; F23 written by hand. 4.9: should crew quotes exist only for actions a crew member's trait can actually take (A.5), or is any action accepted? |
| F25 | 2026-11-25 01:12 | **Open (user: answer before events go on screen).** A.10 E3: the "Drawn when" column says E3 is "always drawn when the storm is 1 sector away or closer". Can E3 also be drawn at random when the storm is farther away? The code currently treats it as eligible for random draws. |
| F25 | 2026-11-25 01:12 | **Open (user: answer before events go on screen).** A.10 E6: does "two crew have a score of −1 or lower toward each other" need both scores of the pair at −1 or lower, or is either score enough? The code currently uses either score, matching how Strained is defined in A.4. |
| F25 | 2026-11-25 01:12 | **Open (user: answer before events go on screen).** A.10 E3 A "storm 2h later": is this delay capped like the beacon's (2.7: storm time never goes below 0, so the storm never falls further back than where it started)? The code only reports +120 storm minutes and leaves applying it to the ship clock open. |
| F25 | 2026-11-25 01:12 | **Open (user: answer before events go on screen).** 2.11: the GDD doesn't give the text of the result line shown after each choice (for example after E3 A or B). Where does that text come from? |
| F25 | 2026-11-25 01:12 | **Open (user: answer before events go on screen).** 2.11/A.10: is "the storm is 1 sector away" measured as 4 hours of ship time until arrival (2.10: 1 sector per 4 hours)? The code uses at most 240 ship minutes left, checked on arrival after the jump. |
| F23 | 2026-11-25 01:19 | **Decided (GDD v1.5 4.9):** answered from the real files; F23 written by hand. 4.9: the JSON shapes of crew-lines.json, hazard-text.json and sector-events.json aren't defined. The loader assumes the same header as memory-lines.json (game, contentType 'crewLines'/'hazardText'/'sectorEvents', schemaVersion 1, gddVersion, generatedAt, generator). Lines are {crew, action, memoryType?, text}, {hazard, slot: setup/passed/failed/aborted, text} and {id, text}. Is this the content pipeline's format? |
| F23 | 2026-11-25 01:19 | **Decided (GDD v1.5 4.9):** answered from the real files; F23 written by hand. 3.5/4.9: what is a crew quote's 'plain default'? The loader uses the A.2 action name ('Push deeper', 'Proceed', 'Abort') and takes the default as a parameter. |
| F23 | 2026-11-25 01:19 | **Decided (GDD v1.5 4.9):** answered from the real files; F23 written by hand. 3.5: when a strong memory drives the vote and there is no quote for that memory type, should the crew member's trait quote for the action be used before the plain default? The loader currently goes straight to the plain default. |
| F23 | 2026-11-25 01:19 | **Decided (GDD v1.5 4.9):** answered from the real files; F23 written by hand. 2.14 G3: what are the length limits for hazard setup/outcome lines and sector event text? Only the 80-character crew quote limit (4.6) is enforced. Hazard and event text is checked only for blanks, placeholders and banned words. |
| F23 | 2026-11-25 01:19 | **Decided (GDD v1.5 4.9):** answered from the real files; F23 written by hand. 4.9: may hazard text or sector event text use placeholders (such as {crewmate} or {leader}), and which ones? The loader currently rejects any placeholder in them. |
| F23 | 2026-11-25 01:19 | **Decided (GDD v1.5 4.9):** answered from the real files; F23 written by hand. 4.9/A.10: how are sector events identified in sector-events.json (E1..E6 strings or numbers)? Must all 6 be present? The loader accepts the IDs E1..E6 (overridable) and doesn't require every event. |
| F26 | 2026-11-25 01:24 | **Open (user: answer before events go on screen).** A.10 E4: who can 'a random crew member' be: any living crew member, or only those not already injured? If an injured crew member is picked, does the timer restart at 120 minutes or keep the longer of the two? (The caller passes the candidate list for now.) |
| F26 | 2026-11-25 01:24 | **Open (user: answer before events go on screen).** A.10 E4: does the refinery injury last as long as a hazard injury (A.3: 120 ship minutes, 60 with the Medbay), and can it ever kill? (Implemented with A.3's durations and no death.) |
| F26 | 2026-11-25 01:24 | **Open (user: answer before events go on screen).** A.10 E6: does 'two crew have a score of −1 or lower toward each other' mean both scores are −1 or lower, or either one? (The hearing only requires that either score be −1 or lower.) |
| F26 | 2026-11-25 01:24 | **Open (user: answer before events go on screen).** A.10 E6: if several pairs have a grudge, which pair does the hearing apply to? (The caller passes the pair.) |
| F26 | 2026-11-25 01:24 | **Open (user: answer before events go on screen).** A.10: what result line does each choice show after it is made (2.11)? No text is defined for E4–E6. |
| F28 | 2026-12-09 23:10 | 2.12: Can an upgrade be bought while shuttles are out, and if the Shuttle Bay is bought with 2 shuttles out, can a third launch at once? |
| F28 | 2026-12-09 23:10 | 2.12 / A.3: Does buying the Medbay shorten injuries already healing (e.g. halve the remaining time), or only injuries that occur after the purchase? |
| F28 | 2026-12-09 23:10 | 2.12 / A.3 / B.5: Is the Medbay judged at the shuttle's launch (like the Fuel Refinery, A.8) or at its return, when `recoversInShipMinutes` is set? |
| F28 | 2026-12-09 23:10 | 2.12: Is each module a one-time purchase (no repeat or higher levels)? The code assumes once only. |
| F28 | 2026-12-09 23:10 | A.9: Are upgrades available once the storm has reached the ship? A.9's list of blocked actions doesn't mention upgrades. |
| F07 | 2026-12-10 00:31 | A.5: when a Loyal crew member's CREWMATE_DIED_AFTER_MY_DECISION memory applies, A.5 says to protect the lowest-ranked crewmate aboard. Does that replace protecting their Bonded crewmate, or should they still protect the Bonded one? The current code protects the lowest-ranked crewmate. |

## Decisions

| Date | Picked | Score | Why | Approved |
|---|---|---|---|---|
| 2026-11-15 22:44 | F08 | 145 | tier Never cut +50 · holds up 19 +95 | developer |
| 2026-11-23 00:55 | Plan: F16, F04, F09 |  | one approval for the whole run | approved |
| 2026-11-23 00:55 | F16 | 100 | tier Never cut +50 · holds up 10 +50 | developer, run plan |
| 2026-11-23 01:07 | Plan: F04, F09 |  | one approval for the whole run | approved |
| 2026-11-23 01:07 | F04 | 95 | tier Minimum +40 · holds up 11 +55 | developer, run plan |
| 2026-11-23 01:17 | F09 | 95 | tier Never cut +50 · holds up 9 +45 | developer |
| 2026-11-23 01:24 | F10 | 90 | tier Never cut +50 · holds up 8 +40 | developer |
| 2026-11-23 01:34 | F11 | 85 | tier Never cut +50 · holds up 7 +35 | developer |
| 2026-11-23 01:43 | F06 | 80 | tier Minimum +40 · holds up 8 +40 | developer |
| 2026-11-23 01:54 | F05 | 75 | tier Minimum +40 · holds up 7 +35 | developer |
| 2026-11-23 02:02 | F12 | 65 | tier Never cut +50 · holds up 3 +15 | developer |
| 2026-11-23 02:09 | F05 | 60 | tier Minimum +40 · holds up 7 +35 · failed 1× -15 | developer |
| 2026-11-24 23:08 | Plan: F13, F03, F17 |  | one approval for the whole run | approved |
| 2026-11-24 23:08 | F13 | 60 | tier Minimum +40 · holds up 4 +20 | developer, run plan |
| 2026-11-24 23:14 | Plan: F03, F14, F17 |  | one approval for the whole run | approved |
| 2026-11-24 23:14 | F03 | 55 | tier Minimum +40 · holds up 3 +15 | developer, run plan |
| 2026-11-24 23:18 | Plan: F14, F17, F18 |  | one approval for the whole run | approved |
| 2026-11-24 23:18 | F14 | 55 | tier Minimum +40 · holds up 3 +15 | developer, run plan |
| 2026-11-24 23:52 | Plan: F15, F17, F18 |  | one approval for the whole run | approved |
| 2026-11-24 23:52 | F15 | 50 | tier Never cut +50 | developer, run plan |
| 2026-11-24 23:59 | Plan: F17, F18, F20 |  | one approval for the whole run | approved |
| 2026-11-24 23:59 | F17 | 50 | tier Minimum +40 · holds up 2 +10 | developer, run plan |
| 2026-11-25 00:03 | Plan: F18, F24, F20 |  | one approval for the whole run | approved |
| 2026-11-25 00:03 | F18 | 50 | tier Minimum +40 · holds up 2 +10 | developer, run plan |
| 2026-11-25 00:14 | Plan: F24, F19, F20 |  | one approval for the whole run | approved |
| 2026-11-25 00:14 | F24 | 50 | tier Never cut +50 | developer, run plan |
| 2026-11-25 00:22 | Plan: F19, F20, F21 |  | one approval for the whole run | approved |
| 2026-11-25 00:22 | F19 | 40 | tier Minimum +40 | developer, run plan |
| 2026-11-25 00:27 | Plan: F20, F21, F22 |  | one approval for the whole run | approved |
| 2026-11-25 00:27 | F20 | 40 | tier Minimum +40 | developer, run plan |
| 2026-11-25 00:38 | Plan: F21, F22, F23 |  | one approval for the whole run | approved |
| 2026-11-25 00:38 | F21 | 40 | tier Minimum +40 | developer, run plan |
| 2026-11-25 00:46 | Plan: F22, F23 |  | one approval for the whole run | approved |
| 2026-11-25 00:46 | F22 | 40 | tier Minimum +40 | developer, run plan |
| 2026-11-25 01:04 | F23 | 40 | tier Minimum +40 | developer |
| 2026-11-25 01:09 | F25 | 30 | tier Full +20 · holds up 2 +10 | developer |
| 2026-11-25 01:14 | F23 | 25 | tier Minimum +40 · failed 1× -15 | developer |
| 2026-11-25 01:22 | F26 | 25 | tier Cut 5 +15 · partly built +10 | developer |
| 2026-12-09 23:04 | F07 | 22 | tier Cut 4 +12 · partly built +10 | skipped by developer |
| 2026-12-09 23:04 | F27 | 19 | tier Cut 3 +9 · partly built +10 | skipped by developer |
| 2026-12-09 23:05 | F29 | 13 | tier Cut 1 +3 · partly built +10 | skipped by developer |
| 2026-12-09 23:05 | F28 | 6 | tier Cut 2 +6 | developer |
| 2026-12-09 23:09 | F07 | 22 | tier Cut 4 +12 · partly built +10 | skipped by developer |
| 2026-12-09 23:09 | F27 | 19 | tier Cut 3 +9 · partly built +10 | skipped by developer |
| 2026-12-09 23:09 | F29 | 13 | tier Cut 1 +3 · partly built +10 | skipped by developer |
| 2026-12-09 23:09 | F28 | 6 | tier Cut 2 +6 | developer |
| 2026-12-10 00:29 | F07 | 22 | tier Cut 4 +12 · partly built +10 | developer |

## Runs

| Date | Mode | Built | Failed | Cost | Stopped because |
|---|---|---|---|---|---|
| 2026-11-15 22:46 | real | F08 | — | $0.29 | built 1 feature(s), the limit for this run (--max-features) |
| 2026-11-23 00:57 | real | F16 | — | $0.43 | F16 raised 5 design question(s); answer them in the GDD before more code builds on it (state file) |
| 2026-11-23 01:08 | real | F04 | — | $0.28 | F04 raised 3 design question(s); answer them in the GDD before more code builds on it (state file) |
| 2026-11-23 01:19 | real | F09 | — | $0.53 | built 1 feature(s), the limit for this run (--max-features) |
| 2026-11-23 01:27 | real | F10 | — | $0.65 | built 1 feature(s), the limit for this run (--max-features) |
| 2026-11-23 01:38 | real | F11 | — | $0.87 | built 1 feature(s), the limit for this run (--max-features) |
| 2026-11-23 01:46 | real | F06 | — | $0.71 | built 1 feature(s), the limit for this run (--max-features) |
| 2026-11-23 01:56 | real | — | F05 | $0.65 | budget: the next call could cost about $0.53 and $0.35 of $1.00 is left |
| 2026-11-23 02:03 | real | F12 | — | $0.54 | built 1 feature(s), the limit for this run (--max-features) |
| 2026-11-23 02:12 | real | F05 | — | $0.95 | built 1 feature(s), the limit for this run (--max-features) |
| 2026-11-24 23:11 | real | F13 | — | $0.86 | F13 raised 5 design question(s); answer them in the GDD before more code builds on it (state file) |
| 2026-11-24 23:15 | real | F03 | — | $0.52 | F03 raised 3 design question(s); answer them in the GDD before more code builds on it (state file) |
| 2026-11-24 23:23 | real | F14 | — | $1.08 | F14 raised 5 design question(s); answer them in the GDD before more code builds on it (state file) |
| 2026-11-24 23:57 | real | F15 | — | $1.10 | F15 raised 6 design question(s); answer them in the GDD before more code builds on it (state file) |
| 2026-11-25 00:00 | real | F17 | — | $0.50 | F17 raised 3 design question(s); answer them in the GDD before more code builds on it (state file) |
| 2026-11-25 00:07 | real | F18 | — | $0.92 | F18 raised 8 design question(s); answer them in the GDD before more code builds on it (state file) |
| 2026-11-25 00:16 | real | F24 | — | $0.60 | F24 raised 5 design question(s); answer them in the GDD before more code builds on it (state file) |
| 2026-11-25 00:24 | real | F19 | — | $0.76 | F19 raised 3 design question(s); answer them in the GDD before more code builds on it (state file) |
| 2026-11-25 00:32 | real | F20 | — | $1.06 | F20 raised 5 design question(s); answer them in the GDD before more code builds on it (state file) |
| 2026-11-25 00:39 | real | F21 | — | $0.62 | F21 raised 2 design question(s); answer them in the GDD before more code builds on it (state file) |
| 2026-11-25 00:49 | real | F22 | — | $0.87 | F22 raised 8 design question(s); answer them in the GDD before more code builds on it (state file) |
| 2026-11-25 01:12 | real | F25 | F23 | $1.67 | built 1 feature(s), the limit for this run (--max-features) |
| 2026-11-25 01:24 | real | F26 | F23 | $1.61 | built 1 feature(s), the limit for this run (--max-features) |
| 2026-12-09 23:05 | real | — | — | $0.00 | API error that retrying can't fix: The API key was rejected: Error code: 401 - {'type': 'error', 'error': {'type': 'authentication_error', 'message': 'invalid x-api-key'}, 'request_id': 'req_011ChsPFNpsR5dJAjnDtrgx5'} |
| 2026-12-09 23:10 | real | F28 | — | $0.56 | nothing left to try this run (the rest was skipped, failed, or is waiting for those) |
| 2026-12-10 00:31 | real | F07 | — | $0.66 | built 1 feature(s), the limit for this run (--max-features) |
