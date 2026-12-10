# Starship Dispatch (game)

The Kotlin Multiplatform app for Starship Dispatch, for Android, the web (Kotlin/Wasm) and iOS. The design is in `../Starship Dispatch GDD/` (GDD v1.5); each file cites the sections it implements.

The project is built on my own KMP template (a separate project) and uses its skills, which are in `.claude/skills/`. The layout follows `kmp-module-structure`.

## Status: initial app draft

This is the first draft of the app, not a playable game yet.
- **What works on screen:** the splash screen, the first-launch onboarding, and the game itself, run on the phone (GDD v1.5 4.5):
  - the **Bridge**: storm, fuel and ore as gauges, the tutorial missions, shuttles out with their trip, countdowns and Recall, Rest, Jump (with a star-streak animation), and a full-screen ending for a win or a loss;
  - **Scan**: the sector's planets and Deep Scan;
  - **Dispatch**: crew, leader, order, safety and Launch;
  - the **Mission Report**;
  - the **Crew** screen, showing the run's crew with portraits, and who is injured or out on a shuttle;
  - **Ship upgrades** (GDD 2.12, F28 by the Builder): the ore on the Bridge opens the Shuttle Bay, Fuel Refinery and Medbay, bought with ore;
  - **Settings** (from the Bridge): sound effects on or off, replay onboarding, abandon the run.
  - **Sound effects** (GDD v1.5 2.3): launch, shuttle home, the report's outcome, the storm alarm, the jump, the win and the loss. They are synthesized by `tools/generate_sounds.py` (`python3 tools/generate_sounds.py` rewrites `core/presentation/src/commonMain/composeResources/files/sfx/`). They play on Android (SoundPool) and the web (an `<audio>` element per sound); iOS and the desktop target are silent for now.

  A bottom bar switches between Bridge, Scan and Crew. The splash shows the game's name.
- **The rules built so far** are in `:core:domain`, tested but not yet on screen. Most of them were written by the Builder (my assignment 5 coding agent, a separate project) from GDD Appendix F, and each one was reviewed against the GDD:
  - the A.1 Safety Check (F02);
  - the 12 hazards and the storm-tracking beacon (F03);
  - the planet table (F04);
  - cargo and return time (F05);
  - hazard resolution: the leader's decision, safety check, protect and shield, injury and death (F13);
  - mission resolution: the whole mission worked out at launch and sealed, with return and turn-back times (F14);
  - results at return: cargo, injuries, deaths, memories, relationships and the mission report (F15);
  - relationships (F06);
  - crew memories (F08);
  - allowed actions and fallback votes (F09);
  - the Crew decider and its rules version (F10);
  - the JSON contracts (F11);
  - the vote check (F12);
  - ship time and the void storm (F16);
  - the jump (F17);
  - sector generation: 4 planets, the fuel guarantee and hazard selection (F18);
  - win, loss and the Crew Log (F24);
  - Deep Scan and Rest (F19);
  - recall (F20);
  - the storm warning (F21);
  - the tutorial's two scripted missions (F22);
  - sector events: the drawing rules and E3–E6 (F25, F26; their design questions are still open);
  - the content loader for crew quotes, hazard text and sector events (F23, written by hand);
  - the game session that runs a whole run on the phone and saves as JSON (F37, written by hand). Phase B of the plan; the screens come next.
  - the memory-line loader.
- **What's missing:** sector events and upgrades on screen, the Crew Agent and the server (F30–F33), and the "shuttle home" notification (F35). Sector events' design questions are still open. These come from GDD Appendix F.
- **Where it has run.** The Crew screen has run on an Android device. The web game has been played in headless Chromium at phone size: onboarding, the tutorial, Scan, Dispatch, two missions and their reports, and a reload that keeps the run. The jump, the end of a run and the Crew Log haven't been seen on screen yet (their rules are tested). **The iOS build hasn't been tested:** the iOS targets, the Xcode project and its launch screen are set up, but they haven't been built or run.

## Modules

| Module | What it holds |
|---|---|
| `:core:domain` | The game's rules and data models, in packages:<br>• `model`: crew, memories, hazards, planets<br>• `rules`: Safety Check, planet table, cargo and time, crew rules, ship clock<br>• `crew`: relationships, the Crew decider, the vote check<br>• `contract`: the Appendix B JSON<br>• `game`: the game session (`GameSession`, `RunState`)<br>• `content`: the memory-line loader<br>Pure Kotlin, with no UI and no I/O. It builds for Android, iOS and a desktop JVM target |
| `content/` | Fixed text from the content tools (GDD v1.5 4.9): `memory-lines.json`, the 14 memory lines from the style-guide loop's first real run, and the audited copies of the content pipeline's `crew-lines.json`, `hazard-text.json` and `sector-events.json` |
| `:core:data` | Data sources and the game repository. The content files are embedded at build time from `content/`. The current run is saved in DataStore as JSON, so shuttles stay out while the app is closed. `OfflineGameRepository` runs the game session on the phone (GDD v1.5 4.5): each action brings the run up to date, applies the action, saves it and publishes it. The onboarding flag is in DataStore too, with a file path per platform |
| `:core:presentation` | Shared UI helpers (`UiText`) and the sound effects player (`GameSoundPlayer`, one output per platform) |
| `:core:designsystem` | `StarshipTheme`: dark, worn-industrial Material 3 (steel greys, an amber accent for strong memories); `StarshipIcons`: the game's vector icons (classes, traits, rank, expand); `Starfield` and `drawShip` for the jump and the ending |
| `:feature:onboarding:presentation` | First-launch **onboarding** (GDD v1.5, 2.2): six pages that explain the goal and how to play, each over a line illustration drawn in code; Skip / Next / Take command, then the Bridge; shown once (Settings can replay it) |
| `:feature:bridge:presentation` | The **Bridge** (home) and the **Mission Report** (GDD 2.3, 2.10, 2.13) |
| `:feature:sector:presentation` | **Scan** and **Dispatch** (GDD 2.3, 2.8, A.1, A.9) |
| `:feature:settings:presentation` | **Settings** (GDD v1.5 2.3): replay onboarding, abandon the run (after "This ends the run.") |
| `:feature:crew:presentation` | The **Crew screen** (GDD v1.5, 2.3). Each crew member is on a card with a portrait drawn in code (`CrewPortrait` in `:core:designsystem`) and a status line while injured or out. Class and trait are icons, and tapping one, long-pressing it or hovering over it opens a pop-up saying what it means. Rank shows as 1–3 small ships. The memory lines sit in a section that opens and closes; its header counts the memories and marks strong ones. MVI ViewModel, Koin, navigation graph |
| `:composeApp` | The app (and the web game's entry point, `wasmJsMain`): the navigation host with the bottom bar, the splash with the game's name (at least 1.5 s), Koin setup, and the `ComposeApp` framework for iOS. `MainViewModel` picks the start screen (onboarding on first launch, otherwise the Bridge) |
| `:androidApp` | The thin Android shell: `MainActivity`, the manifest, the system **splash** (the title mark on steel grey, held until the start screen is known; the app's own splash then adds the name) and the launcher icon |
| `iosApp/` | The Xcode project, which embeds `ComposeApp`; the launch screen (`Info.plist`) and app icon use the same title mark |
| `:demo` | A console demo of the rules built so far. It's a developer tool, not a GDD feature, so it isn't in Appendix F |
| `build-logic/` | The convention plugins `kmp.library`, `cmp.library`, `cmp.feature`, `cmp.application`, `android.application` and `android.application.compose` |

## Running it

```bash
./gradlew :core:domain:desktopTest      # rules, contract and loader tests (443), plus checks of the four files in content/
./gradlew :demo:run -q                  # GDD 2.2's tutorial cave-in, with the rules built so far
./gradlew :androidApp:assembleDebug     # Android app
./gradlew :composeApp:wasmJsBrowserDistribution   # web game → composeApp/build/dist/wasmJs/productionExecutable/
./gradlew build                         # every test and lint check
./gradlew connectedAndroidDeviceTest    # commonTest on a running emulator or device (Android's own runtime)
```

**Debug builds and the web game run ship time 60× faster**, so a 10-minute mission takes 10 seconds and the tutorial's missions 1–3 seconds. Android release builds run in real time.

**The web game** (Kotlin/Wasm) is a folder of static files: serve it with any web server (`python3 -m http.server` in that folder works). It keeps the run in the browser's localStorage, so a reload keeps it. On a wide screen it's a phone-width column. It needs a browser with WebAssembly GC: current Chrome, Edge and Firefox, and Safari 18.2+ (not tried yet).

To run the iOS app, open `iosApp/` in Xcode. The iOS targets build only on a Mac. **Not tested yet:** these are the steps it's set up for, but the iOS build hasn't been run.

**Test names are camelCase, not backticks.** Every KMP module's `commonTest` also runs as Android device tests, and the dex format at minSdk 26 doesn't allow spaces in names. The device tests matter: Android's runtime differs from the JVM (its regex engine is ICU), and the first Crew-screen build crashed on Android with every JVM test passing.

Versions are in `gradle/libs.versions.toml`: Gradle 9.5.1, Kotlin 2.4.21, AGP 9.1.1, Compose Multiplatform 1.12.2, kotlinx.serialization 1.12.0, Koin 4.2.2, Navigation 2.10.0, coroutines 1.11.0, and AssertK 0.28.1 and Turbine 1.2.1 for tests. You need JDK 21.

## What's next

- Features come from GDD Appendix F.
- Rules shared by more than one feature go in `:core:domain`.
- Screens go in `:feature:<name>:presentation` modules (`cmp.feature`), wired into `:composeApp`'s navigation host and `initKoin`.
- The Crew screen leaves out relationships until F06 exists; every score starts at 0 (A.4), so there's nothing true to show yet. The portrait is a placeholder initial until there's art.
