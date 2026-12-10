# Starship Dispatch

My capstone project: an idle crew-management game, and the AI agents that design, write and build it.

You captain Wayfarer, a worn utility ship fleeing the void storm. You send small crews to planets for fuel and ore, and the crew decide for themselves what to do when things go wrong, and remember it.

**Play it:** https://pavleku.itch.io/starship-dispatch (in the browser, or an Android test build).

**Gameplay video:** [a whole run in 2½ minutes](https://drive.google.com/file/d/1J-tOviwdZmaP9rGG2XAD3r3TqCKYz3Za/view?usp=sharing)

**How to play:** [`HOW-TO-PLAY.md`](HOW-TO-PLAY.md) (the goal, the screens, a turn step by step, the storm, the crew, ore and upgrades).

## What's here

| Folder | What it is |
|---|---|
| [`Starship Dispatch GDD/`](Starship%20Dispatch%20GDD/) | The game design document, the source of truth for everything else. The current master is `source/starship-dispatch-gdd-v1.5.md`; each version's PDFs are in `final-v1.*/` |
| [`Starship Dispatch/`](Starship%20Dispatch/) | **The game.** Kotlin Multiplatform and Compose Multiplatform: Android, and the web (Kotlin/Wasm). iOS is set up but not yet tested |
| [`Starship Dispatch Crew/`](Starship%20Dispatch%20Crew/) | A 3-agent content crew that wrote the crew's first quotes |
| [`Starship Dispatch Content/`](Starship%20Dispatch%20Content/) | A 5-agent content pipeline with a Critic and a Blind Reader: crew quotes, hazard text and sector events |
| [`Starship Dispatch Builder/`](Starship%20Dispatch%20Builder/) | A goal-oriented coding agent: it reads the GDD's feature checklist, scores what's missing, writes the top feature in Kotlin after approval, and runs the tests |
| [`Starship Dispatch Style Guide/`](Starship%20Dispatch%20Style%20Guide/) | **The content pipeline that feeds the game:** a Generator → Evaluator → Refiner loop that enforces the GDD's style rules on the game's text, then publishes it into the game after review |

Each folder has its own README, with how to run it and what it produced. Every agent run keeps its report, and every request and reply, in that project's `output/` or `runs/` folder.

## From agent output to the game

1. The style-guide loop writes the game's text as JSON (`Starship Dispatch Style Guide/output/`), checked by code, scored by an Evaluator agent, and validated against JSON schemas.
2. I read the run report. `run_style_guide.py --publish-to-game` lists every line that would change, and on my "y" copies the files into `Starship Dispatch/content/` and runs the game's content tests (the old files go back if they fail).
3. Gradle embeds `content/*.json` at build time, and the game's Kotlin loaders read them into the Mission Report and the Crew screen. Nothing is reformatted by hand.

**What it produced and what it cost:** [`PIPELINE-AUDIT.md`](PIPELINE-AUDIT.md) (one page: the content in the build, the manual steps left, and the cost of every run).

## Running things

- **The game:** see [`Starship Dispatch/README.md`](Starship%20Dispatch/README.md). JDK 21; `./gradlew :composeApp:wasmJsBrowserDistribution` builds the web game.
- **The agents:** Python 3, one folder each. Every one has an offline `--dry-run` that needs no API key and costs nothing. A real run needs `ANTHROPIC_API_KEY` and a spending cap.
