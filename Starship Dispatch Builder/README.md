# Starship Dispatch Builder

A goal-oriented coding agent for Starship Dispatch (the "Builder" in GDD 4.2). It reads the GDD's feature checklist (Appendix F, 38 features in GDD v1.5), scans the game's Kotlin codebase, decides what is missing and what to build first, writes it with Claude Opus 5.5, runs the tests, and commits the result. Then it scans again. How it works in detail: [docs/how-it-works.md](docs/how-it-works.md).

## What it built: F08 Memories

The crew's memory system (GDD A.7, 3.3, 2.6): the 7 memory types and their strength, when a strong memory applies, fading after the next sector, the 5-memory limit, and Okafor's backstory memory of Tomas.

- **Code:** `CrewMemory`, `MemoryType`, `MemoryStrength`, `CrewMemoryLog` and `Backstory` in [`CrewMemory.kt`](../Starship%20Dispatch/core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/model/CrewMemory.kt), with 18 tests in `CrewMemoryTest` from the Builder (20 after the manual fixes below).
- **Run:** one attempt, $0.29, commit `2d0fcb1`. The full request, reply and result are in [`runs/2026-11-15_F08-first-real-run/`](runs/2026-11-15_F08-first-real-run/).
- **It runs:** `./gradlew :shared:jvmTest` in `Starship Dispatch/` passes 28 tests (20 `CrewMemoryTest` after the fixes below, 8 `SafetyCheckTest`). `./gradlew :demo:run -q` plays GDD 2.2's tutorial cave-in, where Okafor's backstory memory applies.

## Why it chose F08

The starter game had two features done (F01 data models, F02 safety check). Of the other 33, 27 were blocked, because a feature they need wasn't built or their module (server, app) doesn't exist yet. `priority_score()` ranked the 6 that could be built:

| Feature | Score | Tier | Unfinished features waiting on it |
|---|---|---|---|
| **F08 Memories** | **145** | Never cut (+50) | 19 (+95) |
| F16 Ship time and the void storm | 100 | Never cut (+50) | 10 (+50) |
| F04 Planet table | 95 | Minimum (+40) | 11 (+55) |
| F06 Relationships | 80 | Minimum (+40) | 8 (+40) |
| F03 The 12 hazards | 55 | Minimum (+40) | 3 (+15) |
| F23 Content loader | 40 | Minimum (+40) | 0 |

F08 won on both counts: the GDD says the memory system is never cut (1.5), and more of the game depends on it than on anything else: allowed actions, the fallback votes, mission results, sector generation, the tutorial and the Crew Log all read memories. I approved the pick when the Builder asked (GDD 4.2: the developer approves each task).

## Manual changes before accepting it

The Builder's code compiled and its tests passed. A review by the Claude Code session against GDD B.2 (the Crew Agent's input, which carries memories) found that it didn't match the contract, and the Builder raised 5 design questions instead of guessing. Two manual commits followed:

1. **`d3831b7`, matching B.2:** the JSON field `strong_through_sector` became `strongThroughSector`; a backstory memory's sector is 0, as in B.2, not `null`; a test's invented hazard "Collapsing ruins" became GDD 2.7's "collapsing shaft"; and a new test checks the field names.
2. **`b01c2bd`, a design decision:** the Builder asked what happens when all 5 memories are strong and a minor one arrives. A.7 said to remove the oldest strong memory, which conflicts with 3.3 ("strong ones kept first"). I decided that the minor memory isn't kept (GDD v1.3, A.7), and the code changed to match.

**Why the B.2 mismatch happened:** F08's checklist row cited A.7, 3.3 and 2.6 but not B.2, so the model never saw the contract; the saved request shows exactly that. The row now cites B.1 and B.2 (`b473dca`). Two of the Builder's questions (the backstory's sector, the JSON field names) are answered by B.2; the other three became GDD v1.3 decisions. All five are recorded in [`BUILDER_STATE.md`](BUILDER_STATE.md).

## Since then: the game's new layout

After this assignment, the game was rebuilt on my KMP template (Android and iOS, `kmp-module-structure`). The F08 code above now lives in `:core:domain`, and the run's commands and paths (`:shared:jvmTest`, `shared/src/...`) describe the old single-module layout. The Builder was updated to match:
- **Modules:** it maps Appendix F's logical modules to the new Gradle modules: `shared` is `:core:domain`; `app` is the client modules.
- **Tests:** it runs each Gradle module's tests with the task its build file implies.
- **Paths:** it writes only under the `src/` folder of the feature's Gradle modules.
- **Composables:** it recognizes them as a screen feature's types.

On the current game it reports F01, F02, F08 and F36 (onboarding) as done.

## After the feedback

The instructor's two next steps are built:
- **Contract sections in every brief.** Every request now carries all of Appendix B (the JSON contracts), read from the GDD, whatever the feature's row cites. F08's B.2 mismatch came from a row that didn't cite it; that can't happen again. Each brief grows by about 4,400 characters, in the cached part of the request.
- **Several features in one live run.** With `--max-features` above 1, the run starts with a plan: the top eligible features, each one's estimated cost and the total, approved once. The Builder builds exactly those, in order, and stops early if one fails or raises a design question. A dry run on the current game plans F16, F04 and F09, builds F16, and stops on its (scripted) design question.

**The first live run with both changes** (2026-11-23, $0.43 of a $3 cap): I approved a plan of F16, F04 and F09. The Builder built **F16 Ship time and the void storm** on the first attempt (`ShipClock`, 22 tests, `6d3ed2a`), using Appendix B's field names (`stormShipHours`, `fuelNeededToJump`) although F16's row doesn't cite Appendix B. Then it stopped, because F16 raised 5 design questions. Two were answered by sections its row doesn't cite (2.9 and 2.12 for recovery times; 2.14 W3 and W9 for winning and capture). I decided the other three in GDD v1.5 A.9, and all three matched what the code already did. F04 and F09 wait for the next run.

**The third live run** (plan F04 and F09, $0.28 of a $2 cap) built **F04 Planet table** on the first attempt (`7a50d6a`, 11 tests), then stopped on 3 questions. One was a real inconsistency in the GDD: 2.5 said rewards per minute rise with danger, but 1★ and 2★ pay the same rate. The Builder checked only that rates never fall, and asked; I fixed the wording in GDD v1.5. The other two were answered by 2.14 W3 and Appendix F (F18).

**The fourth live run** ($0.53 of a $1 cap) built **F09 Allowed actions and fallback votes** on the first attempt (`4fe3de3`, `CrewRules`, 27 tests). It raised 5 questions about A.5's edge cases (two strong memories at once, ties in who is protected); I decided them in GDD v1.5 A.5, and every one matched what the code already did.

**The fifth live run** ($0.65 of a $1 cap) built **F10 Crew decider** on the first attempt (`9594aa3`, `CrewDecider` and `RulesCrewDecider`, 15 tests). Of its 5 questions, 4 were answered by the GDD. One of them, A.5, I had decided before the run, but F10's brief didn't include it: its row cites only 3.5. So every brief now also includes the GDD sections its direct dependencies cite. I decided the fifth question in GDD v1.5 3.5.

**The sixth live run** ($0.87 of a $1 cap) built **F11 JSON contracts** on the first attempt (`f980879`, 22 tests). Its tests copy the GDD's B.2–B.5 JSON verbatim and check both directions, encoding and decoding. One of its questions repeated one of F10's: I had answered it only in `BUILDER_STATE.md`, which the Builder doesn't read, so answers now go into the GDD. I decided the other questions in v1.5 (B.1, B.5, 4.6). The new `recalled` field was added to `MissionReport` by hand.

**The seventh live run** ($0.71 of a $1 cap) built **F06 Relationships** on the first attempt (`1e39bba`, 19 tests). It also classifies the Bonded state, which belongs to F07's row (on the cut list), without Bonded's effects. Of its 5 questions, one was answered by A.8; I decided the other four in GDD v1.5 A.4. One of them, removing a dead crew member's scores, was added to the code by hand.

**The eighth live run** ($0.65 of a $1 cap) **failed F05** (cargo and return time). The code was right, but the model's own test expected A.8's 3★ fuel example (134) for a 3★ ore planet (200). The retry didn't fit the cap. Every file was undone. Two fixes followed. The state file now keeps the attempt's real error: before, the budget message had replaced it. And a feature's first attempt in a later run starts from that error.

**The ninth live run** ($0.54) built **F12 Vote check** on the first attempt (`4eb629f`, 16 tests). F05 had dropped below it after its failure. I decided its 4 questions in GDD v1.5 (4.6, G3), and added two small fixes by hand: a blank quote fails, and the game's profanity list.

**The tenth live run** ($0.95 of $1.50) built **F05 Cargo and return time** on the second attempt (`a1fb21c`, 20 tests, all five A.8 examples). The first attempt carried the earlier run's error, but failed for a reason that wasn't the model's: Kotlin's incremental compiler crashed on a stale build cache. Now, when that happens, the Builder builds again without incremental compilation before judging the attempt.

**The eleventh live run** was a planned run of up to 3 features with a $3 cap. It built **F13 Hazard resolution** in one attempt ($0.86, `106b112`, 22 tests) and then stopped, as designed, on 5 design questions. Their answers are in GDD v1.5 (A.2, A.3, 2.8). One of them changed the code by hand: a memory-driven decision is now tagged *Acted against type* under any order.

**The twelfth live run** (planned, max 3, $3) built **F03 The 12 hazards** in one attempt ($0.52, `33f8c89`, 14 tests). It then stopped on 3 questions about the storm-tracking beacon. The answers are in GDD v1.5 (2.7, B.5), and I added two small pieces by hand: the report's `stormDelayMinutes` and `ShipClock.delayStorm`.

**The thirteenth live run** (planned, max 3, $3) built **F14 Mission resolution** in one attempt ($1.08, `0b9d485`). It stopped on 5 questions. One of them was already answered in A.5, which wasn't in F14's brief because it's cited by a dependency's dependency, so I fixed the code by hand. The other answers are in GDD v1.5 (2.9, 3.5), and one of them, the turn-back moment, changed the code by hand. Since then, a brief also includes the sections cited by indirect dependencies. That adds up to about 10,000 characters, for F15.

**The fourteenth live run** (planned, max 3, $3) built **F15 Results at return** in one attempt ($1.10, `48a3e54`, 13 tests). It stopped on 6 questions, all recorded in GDD v1.5 as implemented.

**The fifteenth live run** built **F17 Jump** in one attempt ($0.50, `214de21`) and stopped on 3 questions. The answers are in GDD v1.5 A.9. Two of them were added to the code by hand: no jump once the storm has reached the ship, and no jump during the tutorial.

**The sixteenth live run** built **F18 Sector generation** in one attempt ($0.92, `2afc59f`) and stopped on 8 questions. Two were already answered in the GDD, but in sections not cited by F18 (2.1's four planets, A.9's tutorial planets). The answers are in GDD v1.5 A.6. Two fixes were made by hand: always 4 planets, and no hazard twice in one batch.

**The seventeenth live run** built **F24 Win, loss and the Crew Log** in one attempt ($0.60, `f066a2e`) and stopped on 5 questions. The answers are in GDD v1.5 2.13. One changed the code by hand: a memory that formed strong stays a crew member's strongest after it fades.

**The eighteenth live run** built **F19 Deep Scan and Rest** in one attempt ($0.76, `0360d39`). It stopped on 3 questions, all recorded in GDD v1.5 A.9 as implemented.

**The nineteenth live run** built **F20 Recall** in one attempt ($1.06, `e540173`). It stopped on 5 questions, all recorded in GDD v1.5 A.9 as implemented.

**The twentieth live run** built **F21 Storm warning** in one attempt ($0.62, `d44aa36`). It stopped on 2 questions; the answers are in GDD v1.5 A.9.

**The twenty-first live run** built **F22 Tutorial** in one attempt ($0.87, `d38a1df`) and stopped on 8 questions. The answers are in GDD v1.5 2.2 and A.9. Four of them were set in the code by hand: mission 1's radiation spike, mission 2's "Your call", mission 2 after mission 1, and the tutorial planets leaving with the tutorial.

**Runs 22 and 23** each tried **F23 Content loader** first. It failed both times on one of its own tests (a type check, then an 81-character quote). After each failure, **F25 Sector events** and then **F26 Events E4–E6** were offered and approved at the prompt, and both were built. Both runs went past their $1.50 cap, at $1.67 and $1.61, because the Builder assumed 16,000 output tokens per call. It now assumes 40,000, calibrated on this week's real calls. Separately, adding F37 to Appendix F shifted five expected scores in the Builder's own tests; those are updated. F23 was then written by hand, after the real files' formats were recorded in GDD v1.5 4.9.

**Run 24** (2026-12-10, $0.56 of a $2.50 cap) built **F28 Upgrades** in one attempt (`764f0d0`, `Upgrades`, 11 tests), after I skipped F07, F27 and F29. Its code matched GDD 2.12. Of its 5 questions, 3 were answered by the GDD (the Medbay counts at the shuttle's return, A.3; one level only, Appendix E; nothing can be done once the run is over). I decided the other 2 in GDD v1.5 2.12: upgrades can be bought at any time after the tutorial, shuttles out or not, and the Medbay shortens only injuries from shuttles that return after it's bought. The game side (buying from the Bridge, the effects in the session) was written by hand.

**Run 25** (2026-12-10, $0.66) built **F07 Bonded state** in one attempt (`0c42cb6`, `Relationships.loyalProtects`, `BondedTest`). Its rules were already in the game, written by hand during F14: the +5% safety for a Bonded pair and a Loyal crew member protecting a Bonded crewmate. So the run added the named function and its tests, and the two places that had their own copy of the logic now call it. Its one question (a Loyal crew member whose death memory applies, with a Bonded crewmate aboard: who do they protect?) I decided in GDD v1.5 A.5: the memory wins, so they protect the lowest-ranked crewmate. That's what the code already did.

## Running it

Needs Python 3.12+ and JDK 21 for the game's Gradle build.

```bash
python3 -m venv .venv && .venv/bin/pip install -r requirements.txt

.venv/bin/python run_builder.py --dry-run --max-features 3   # offline: fake API, a temp copy of the game, no cost
.venv/bin/python run_builder.py                              # asks before each feature; needs ANTHROPIC_API_KEY
.venv/bin/python run_builder.py --max-features 3 --budget 3.00   # one approval for a plan of 3 features
.venv/bin/python -m pytest                                   # 69 offline tests
```
