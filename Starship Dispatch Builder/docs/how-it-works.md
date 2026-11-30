# How the Builder works

## The loop

Each pass starts from what the code is now, never from what the Builder thinks it did:

1. **Perceive** (`scan.py`). Reads the Gradle modules from `settings.gradle.kts`, every Kotlin file, the classes, objects, interfaces and composables each declares, and any `TODO()` stubs. Runs each module's tests with Gradle and reads the JUnit XML per test class, including failure messages.
   - **Logical and Gradle modules.** Appendix F names three logical modules (GDD 4.5): `shared`, `server` and `app`. Since the game was rebuilt on the KMP template, `shared` is the Gradle module `:core:domain`, and `app` is every other client module: `:composeApp`, `:androidApp`, `:core:data`, `:core:presentation`, `:core:designsystem` and `:feature:*`. `:demo` is a developer tool and isn't in the checklist. `logical_module()` holds this mapping.
   - **Test tasks** come from each module's build file: `desktopTest` for the KMP libraries (they all have a desktop JVM target), `testAndroidHostTest` for `:composeApp`, none for `:androidApp`. A logical module's tests run in one Gradle call with `--continue`, so one failing module doesn't hide the others' results.
2. **Find gaps** (`gaps.py`). Compares the code with GDD Appendix F (read by `checklist.py`, which also rejects an inconsistent checklist: duplicate IDs, unknown tiers or dependencies, cycles, citations of sections that don't exist). Each feature becomes:
   - **done**: its Code types exist with no `TODO()` left, and its Test class passes
   - **partial**: some of its types or its test exist, but it isn't done
   - **missing**: none of its types and no test exist
   - **blocked**: a dependency isn't done, or its module doesn't exist yet
   - **manual**: only the developer can confirm it (screens, notifications)
3. **Score** (`priority.py`). `priority_score()` is the sum of:

   | Part | Points |
   |---|---|
   | Tier (Appendix F) | Never cut 50 · Minimum 40 · Full 20 · Cut 5 → Cut 1: 15, 12, 9, 6, 3 |
   | Unfinished features that depend on it, directly or indirectly | +5 each |
   | Partly built | +10 (finishing beats starting) |
   | Each failed attempt in `BUILDER_STATE.md` | −15 |

   Dependency order is a gate, not a weight: blocked features aren't scored. Ties go to the lower feature ID. The weights are in one dictionary, `WEIGHTS`.
4. **Ask.** The blackboard shows the pick, its score breakdown and the estimated cost; the developer answers yes, skip or quit (GDD 4.2). `--yes` skips the question.
   - **A planned run** (`--max-features` above 1) asks once instead. It shows the top eligible features with each one's estimated cost and the total, and the developer approves the whole list, chooses one at a time, or quits. The Builder then builds only those features, in that order, even when building one unblocks a higher-scoring feature: that one waits for the next plan. It stops early if a planned feature fails, or raises a design question, because later code shouldn't build on an assumption the developer hasn't settled.
5. **Write** (`writer.py`). One structured-output call to Claude Opus 5.5 (effort high). The cached system block holds the GDD sections the feature cites, **the GDD sections cited by every feature it depends on, directly or through other features**, nearest first (F10's brief lacked F09's A.5; later F14's lacked it too, because it came through F13 → F10 → F09, and both asked what A.5 already settled), **the contract sections (all of Appendix B, read from the GDD), whatever the row cites**, the checklist rows of its dependencies and every Kotlin file in the module; the second block is the instructions (`prompts/builder.md`); the user message is the feature's row as JSON. The reply is whole files, a summary and design questions. Before writing, every path is checked: only `.kt` files under the `src/` folder of one of the feature's Gradle modules, nothing outside the game, and never another feature's test file (otherwise a failing test could be "fixed" by editing it).
6. **Verify.** Runs the module's tests. The feature counts only if its test passes, its types exist without stubs, and every test class that passed before still passes. If not, every file is put back exactly as it was, and the next attempt gets the compiler or test output. Two attempts per feature. **A failure carries over:** the state file keeps the last attempt's real error (with a note when the budget stopped the retry), and the feature's first attempt in a later run starts from it. A crash of Kotlin's incremental compiler (a stale build cache, not the model's code) makes the Builder build again without incremental compilation before it judges the attempt.
7. **Commit.** One Git commit per feature, titled with its ID and GDD sections, the model's summary and the score in the body. Then back to step 1.

**It stops when** every feature in the existing modules is done ("all requirements met"), nothing left can be built yet, it has built `--max-features` features, a planned run's plan is done or one of its features failed or raised a design question, the next call could take the run over `--budget`, the developer quits, or the API fails in a way retrying can't fix (bad key, no credit).

## What the developer sees

**The blackboard** (the terminal) shows, as it happens: what the scan found, the gap counts, every eligible feature ranked with its score breakdown, why the rest aren't eligible, the pick, the context sent (sections, files, size), the model's summary and files with line counts, its questions, the test verdict, the commit, and the cost so far.

**The run log** (`runs/<time>/`) keeps, for every attempt, the exact request (instructions, context and payload), the reply, saved before any file is written, and the verdict. The first real run (F08) predates this log; its files are reconstructed from the commit it started from and the commit it made, and say so.

**`BUILDER_STATE.md`** is the Builder's memory between runs, in Markdown the developer can edit: the ranked Next list, why the others are blocked, Built (with commits), Failed (with the last error), Questions for the developer, Decisions (pick, score, who approved) and Runs (cost, why it stopped). It is read back at the start of each run; deleting a Failed row resets that feature's penalty.

## Never inventing design

The GDD is the only source of design facts. The instructions tell the model to implement exactly what the cited sections say and, when something is undefined, to take it as a parameter and ask in `gdd_questions` rather than guess. The questions go to `BUILDER_STATE.md`; the developer answers them in the GDD. After the F08 run, 2 of its 5 questions were answered by a section it hadn't been given (B.2), so the checklist row was corrected, and 3 became GDD v1.3 decisions.

## Safety

- A dry run copies the game to `output/dry-run/game` and uses a fake API that writes obvious placeholders; it never touches the real game or Git.
- Files are written atomically, and a failed or interrupted attempt is undone file by file, including new folders.
- The budget check runs before every call, using the prompt size and 16k output tokens. One call can still cost more than its estimate (up to about $1.40 at the 64k output cap); the cap stops the next call, not a running one.
- The Builder refuses to start if the code doesn't build, so it never mistakes an existing failure for its own.

## Tests

69 offline tests (`python -m pytest`). They run on a fixed copy of the starter game in the current layout (`tests/fixtures/seed-game`: `:core:domain` only, with a desktop JVM target, so no Android SDK is needed), with the fake API and a fake test runner, plus one end-to-end test with real Gradle. They cover reading and validating the checklist, the contract sections and the dependencies' sections in every brief, planned runs (one approval, only the approved features, the stops on failure and on questions), perception, every gap status, the scores and ranking, path safety, undo, the state file, the run log, and the loop's paths: retry after a failing test, a regression in another test, an unsafe path, skip and quit, the budget stop, and a codebase that doesn't build.
