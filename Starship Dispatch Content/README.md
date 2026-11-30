# Starship Dispatch Content Pipeline

**Game:** Starship Dispatch, my capstone game: a mobile idle crew-management RPG. The player commands Wayfarer, a ship fleeing a void storm, and sends small crews to planets for fuel. The crew decide for themselves what to do when things go wrong.

**Pipeline:** five agents (Claude Sonnet 5.5) read the game's design document and write its fixed text.
- **The source:** before writing or judging anything, code loads the GDD sections each job needs (`gdd/`, v1.2), always including World and Tone (2.14).
- **The writers:** the Line Writer and the Report Writer draft three candidates per line.
- **The checks:** code checks, a **Blind Reader** and a **Critic** check every line. Only the best line that passes all three is kept, and the rest go back with their reasons.
- **The game check:** a stand-in for the game's content loader must accept the files before they're published.

See [how it works](docs/how-it-works.md) and the [results in detail](docs/results.md).

**About the game code:** the Kotlin Multiplatform app isn't built yet; that starts with the next assignment, the coding agent the GDD calls the Builder (4.2). Until then, `game/loader.py` and `play_stub.py` stand in for the app's content loader and its Dispatch, Mission Report and Event screens, as the feedback on my crew assignment suggested. The JSON Schemas in `game/schemas/` are the contract the Kotlin loader will follow, and it will be tested against these same files.

## Generated content

Three files the game's first playable build needs (GDD 3.5), in `output/`:

- **`crew-lines.json`: 29 crew quotes.** These are what each crew member says when they vote, when a strong memory changes their vote, and when they refuse to fly with someone. The game shows them whenever its AI layer is off.
- **`hazard-text.json`: 48 mission report lines.** For each of the 12 hazards, what the crew find, and what happened when they got past it, failed or turned back.
- **`sector-events.json`: 6 sector events.** Each has an introduction and a result line for each choice. The choices and effects are copied from the GDD by code.

Every line records the GDD sections it was checked against. `play_stub.py` plays all three through stub Dispatch, Mission Report and Event screens.

## Voice and tone

Yes, mostly. Asked for the same lines with no GDD, the model wrote generic science fiction: *"torn open by swarm drones… bleeding badly"* and *"violet ribbons… Do you ride the current or hold your course?"* It even got a rule wrong, saying riding the current saves fuel when it costs 40. The pipeline's lines stay in the game's world and follow World and Tone: a neutral report, plain injuries, and nothing invented. *"The nest burst into a roaring cloud. {crewmate} was swarmed and stung, and the crew ran for the shuttle."*

Each crew member sounds like their trait:
- **Okafor** (Reckless): *"On target. Continue. Try not to make it interesting."*
- **Vasquez** (Greedy): *"{crewmate} costs me more than the haul pays. Pass."*
- **Lin** (Cautious): *"Turn back. Now. This is how people get hurt."*

**Where it falls short:** three "got past it" lines send the crew back to the shuttle, though a second hazard may follow, and two "failed" lines say the cargo was lost when only that hazard's share is.

## What the checks caught

In the published run (run 4), the Critic failed **21 of 297 candidates**, and every one is in [`output/run-report.md`](output/run-report.md) with the GDD sections it cited. Across the four runs it caught:
- **Invented facts:** a "mess hall" the GDD doesn't have, how a crewmate died, and *"The work ran long"* given as the reason the storm moved sooner.
- **Rule errors:** Kade taking the lead, although the player picks the leader; Lin "pushing", which a Cautious crew member can't do; and the crew coming back "empty-handed" when they keep earlier cargo.
- **Lines that sounded alike:** in run 4, 12 crew lines too close to another crew member's.

Its own judgment varied, though: it passed the same Ion current line once and failed it once. So the rules that must always hold are code checks, such as no upgrade mentioned as if it's aboard (*"the shuttle bay's lamplight"*). The **Blind Reader** caught a line the other checks let through. For Vasquez's memory of a crewmate's death, the Critic passed *"I ran the numbers on {crewmate}. Abort."*, but the Blind Reader, which sees only the premise and the line, read it as refusing to fly with someone he distrusts: the line never says anyone died. The quote that shipped says it plainly: *"{crewmate} died on a push I voted for. The math changed."* The full case: [A case only the Blind Reader caught](docs/results.md#a-case-only-the-blind-reader-caught).

**The agents also found gaps in the GDD** and asked instead of guessing. Four of their questions became new rules in GDD v1.2, covering the Medbay, weapons, sensory detail and numbers. Another revealed that four memory quotes could never appear in play, so the pipeline now leaves them out.

## Running it

```bash
python3 -m venv .venv && .venv/bin/pip install -r requirements.txt
.venv/bin/python run_pipeline.py --dry-run     # offline, no API key or cost
.venv/bin/python -m pytest
.venv/bin/python play_stub.py --tutorial
```

With `ANTHROPIC_API_KEY` set, `run_pipeline.py` makes a real run (about 3 minutes, $1.05–1.20). A failed run never changes `output/`.

![Pipeline diagram](docs/pipeline-diagram.png)
