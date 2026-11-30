# How the Starship Dispatch content pipeline works

The design behind `README.md`: retrieval, the agents, the consistency loop, the game loader and failure handling.


![Pipeline diagram](pipeline-diagram.png)

<details>
<summary>Mermaid source (pipeline-diagram.mmd)</summary>

```mermaid
flowchart TD
    GDD[("GDD v1.2<br/>the only source")]
    GDD --> RET["<b>Retrieval</b> (code)<br/>each job's sections<br/>+ 1.1–1.4 premise + 2.14 World and Tone"]
    GDD --> FACTS["<b>Facts</b> (code)<br/>crew, hazards, events, limits,<br/>banned phrases, fixed lines"]
    FACTS --> ITEMS["<b>Items</b> (code)<br/>28 crew lines · 48 hazard lines · 22 event lines"]
    RET --> VD["<b>Voice Designer</b><br/>one voice sheet per crew member"]
    VD --> VC{{"Code checks"}}
    VC -- "rejected: errors back<br/>(max 3 tries)" --> VD

    subgraph LOOP["Consistency loop, per job"]
        W["<b>Writer</b><br/>Line Writer (crew) · Report Writer (hazards, events)<br/>3 candidates per item · max 3 rounds"]
        CC{{"<b>Code checks</b><br/>length · names · placeholders · numbers<br/>banned words · storm direction"}}
        BR["<b>Blind Reader</b><br/>reads each line without its label<br/>and guesses what it means"]
        CR["<b>Critic</b><br/>checks each line against the GDD<br/>cites sections · scores quality"]
        KEEP{"Keep the best line<br/>that passed all three"}
        W --> CC
        CC -- "every candidate rejected:<br/>errors back (max 3 tries)" --> W
        CC --> BR
        CC --> CR
        BR --> KEEP
        CR --> KEEP
        KEEP -- "none passed: every reason<br/>goes back to the writer" --> W
    end

    VC -- "voice sheets" --> W
    ITEMS --> W
    RET --> W
    KEEP -- "still none after 3 rounds" --> DEF["Plain default<br/>flagged for a human"]
    KEEP --> ASM["<b>Assemble</b> 3 game files<br/>titles, labels, effects copied from A.10"]
    DEF --> ASM
    ASM --> LOAD{{"<b>Game content loader</b><br/>JSON Schemas · every line present<br/>effects match the rules"}}
    LOAD -- "accepted" --> OUT[("output/<br/>crew-lines.json<br/>hazard-text.json<br/>sector-events.json<br/>run-report.md")]
    LOAD -- "rejected" --> KEEPOLD["output/ unchanged<br/>report in output/runs/"]
    OUT --> STUB["<b>play_stub.py</b><br/>Dispatch · Mission Report · Sector Event"]
```

</details>

## 1. The GDD is the only source (retrieval)

Before any agent writes or judges a line, code loads the GDD sections that job needs into the agent's prompt. Every job also gets the premise (1.1–1.4) and **World and Tone (2.14)**: the world, the crew's pronouns, tone rules, the narrator's voice and the character limits.

| Job | GDD sections loaded | Words (of 14,756) |
|---|---|---|
| Crew lines | 1.1–1.4, 2.14, 2.2, 2.3, 2.6, 2.8, 2.9, 3.2, 3.5, A.2, A.5, A.7 | 4,406 |
| Hazard text | 1.1–1.4, 2.14, 2.3, 2.5, 2.7, 2.9, 2.12, A.1, A.3 | 2,878 |
| Event text | 1.1–1.4, 2.14, 2.6, 2.10, 2.11, 2.12, A.3, A.4, A.10 | 3,097 |
| Blind Reader | 1.1, 1.3 only (what a player knows) | 387 |

The whole GDD would fit in one prompt, so retrieval here is about focus and cost, not space. I used a fixed map from job to sections rather than a vector database: at this size it is exact, repeatable and testable, and it needs no embedding service. The retrieved text sits first in each prompt and is marked for caching. In practice the cache is reused only by calls with the same agent settings and reply schema (re-asks, later rounds, and the Blind Reader across jobs), not from the writer to the Critic, so in run 2 it saved little.

Code also reads the GDD's tables directly (`pipeline/gdd.py`): the crew roster, traits and the actions each one allows under each order, the 12 hazards, the 6 events and their effects, the character limits in 2.14 G3, and the phrases 2.14 rules out. From A.2 and A.7 it works out which strong memories each trait can ever form. The "crewmate died after my decision" memory needs a trait that can vote Push deeper. The disobedience memory needs a disobedient action that can hurt someone, and only a push under "Nobody gets hurt" can. So Lin has no memory quotes, and Reyes and Mira have one each. Nothing is copied by hand. If the GDD changes, the lines to write and the rules they're checked against change with it, and a table the code can't read stops the run with a message saying which one.

## 2. The agents

Five agents, plain Python with the official Anthropic SDK, on Claude Sonnet 5.5. Each agent is a Claude Code subagent file in `.claude/agents/`; the pipeline uses its body as the system prompt and its `effort` setting.

| Agent | Owns | Reads | Output (JSON, structured output) | Must never | Done when |
|---|---|---|---|---|---|
| **Voice Designer** | How each crew member talks | Crew sections, roster, tones | One sheet per crew member: `defaultTone`, `speechStyle` (≤ 30 words), `neverSays` (2–4) | Write dialogue; give anyone a past, accent or ethnicity | 6 sheets pass the code checks |
| **Line Writer** | Crew lines | Crew sections, voice sheets, rejected attempts | 3 candidates per line, each with `tone` and `text` | Name a crew member (only `{crewmate}`); mention fuel or ore; invent a past | Every line has a candidate that passes all checks, or 3 rounds are used |
| **Report Writer** | Hazard and event narration | Hazard or event sections, rejected attempts | 3 candidates per line, each with `text` | Invent causes, places or outcomes; state numbers not in the effects | Same as the Line Writer |
| **Critic** | Whether each line is true to the GDD and sounds like the game | The same sections as the writer, voice sheets, lines already approved | For every candidate: `verdict`, `failedCheck`, `gddRefs` (sections it checked against), `quality` 1–5, one-sentence `reason` | Rewrite a line; fail a line on taste; cite a section that doesn't exist | Every candidate has a valid review |
| **Blind Reader** | Whether each line is clear to a player | The premise only, plus each line with no label | For every line, which option it means (action, hazard, outcome, event or choice) | See the item a line belongs to | Every line has an answer from its options |

All agents share one rule: **never invent design facts.** Anything they need that the GDD doesn't define goes into `openQuestions` and is listed in the run report for me to decide.

## 3. The consistency loop

Each job (crew lines, hazard text, event text) runs this loop; the three jobs run in parallel.

1. **Write.** The writer drafts 3 candidates for each line ("generate several, keep the best").
2. **Code checks** (`pipeline/checks.py`) reject anything a rule can decide: length with the longest name filled in (2.14 G3), crew names, placeholders, quotation marks, numbers and counts the GDD doesn't give, phrases 2.14 rules out ("the Wayfarer", "to the void", "loot"...), profanity, fuel or ore in lines used on both kinds of planet, deaths in hazard text, another hazard's name, and event lines that get the storm's direction wrong. Three more apply only because GDD v1.2 has the item that sets them, and each error cites it: no upgrade named as if aboard (W10), no weapons in hazard text (G5), and no numbers or "the storm arrived" in event results (G6). Two crew members' lines may not share four words in a row. If every candidate for a line fails, the writer gets the errors back at once (up to 3 tries).
3. **Judge, in parallel.**
   - The **Blind Reader** sees each line without its label and picks what it means: which action a crew member votes for, which hazard a setup describes, whether the crew got past, got hurt or turned back, which event or choice it is. Code compares its answer with the truth. This is the "one more check" from the feedback on my crew assignment: it catches lines the Critic passes because it knows what they're meant to say.
   - The **Critic** checks each line against the GDD in a fixed order (`contradicts_gdd`, `invented_fact`, `wrong_item`, `off_voice`, `not_distinct`), and must cite the sections it used. Code rejects a review that cites a section that doesn't exist, and asks again.
4. **Keep the best.** For each line, the candidate with the highest Critic quality among those that passed all three checks goes into the game file, with the Critic's citations as its `sources`.
5. **Revise.** Lines with no winner go back to the writer with every reason: the code errors, what the Blind Reader thought it meant, and the Critic's check, sections and reason. At most 3 rounds; after that the line gets a plain default built from GDD names, marked `default-template` and listed in the report for me to replace.

Then code assembles the three files. Event titles, choice labels and effects are copied from A.10 by code, never written by an agent, so the numbers can't drift.

## 4. Proven against a stand-in for the game's loader

The game will never read the GDD; it reads these files. The Kotlin app isn't built yet, so `game/loader.py` stands in for its content loader, written the way the app's will be. It must accept all three files before `output/` changes:

- each file matches its JSON Schema in `game/schemas/`, the contract the Kotlin app will use;
- every line the game can ask for exists: each crew member's line for every action their trait allows, a memory quote for every strong memory they can form, a refusal, all 4 texts for all 12 hazards, every event and choice. And no line exists that the game could never show, such as an abort line for a Reckless crew member or a memory Cautious Lin can't form;
- event titles, labels and effects match the game's rules data (`game/rules_data.py`, which a test checks against the GDD);
- placeholders are ones the game can fill, required ones are present, and every line fits its limit with a name filled in.

`play_stub.py` then plays the content through stub Dispatch, Mission Report and Sector Event screens, using the GDD's fallback votes (A.5), safety check (A.1), injuries and deaths (A.3) and Okafor's backstory memory (2.2):

```bash
.venv/bin/python play_stub.py --tutorial      # Okafor leads Lin at a cave-in (GDD 2.2)
.venv/bin/python play_stub.py --seed 11       # a random mission and event
```

## 5. When things go wrong

- **Transient API errors** (rate limits, network, overload), a reply cut off by `max_tokens`, or a refusal: the step is retried. The stop reason is checked before any reply is parsed, and refusals fall back to another model on the server.
- **Fatal errors** (bad key, no credit, unknown model): every job stops at once, and nothing in `output/` changes. The report goes to `output/runs/<run id>/run-report.md`.
- **No API key:** the run stops before doing anything and says how to set one, or how to use `--dry-run`.
- **A malformed agent reply** (missing items, bad citation, an answer that isn't an option): code says what's wrong and asks again for just the missing parts.
- **The game loader rejects the files:** they stay in `output/runs/<run id>/` and `output/` keeps the last good set.

Every run keeps its working files in `output/runs/<run id>/`: the retrieved sections, the voice sheets, the three files and the report.


## Project layout

```
gdd/starship-dispatch-gdd-v1.2.md   the only source
.claude/agents/                     the 5 agent definitions
pipeline/
  gdd.py          reads the GDD: sections, World and Tone items, tables
  retrieval.py    which sections each job reads
  contracts.py    the lines to write, and the agents' reply schemas
  checks.py       code checks and safe file writing
  loop.py         the consistency loop
  pipeline.py     runs the jobs, assembles and publishes the files
  agents.py       API calls, caching, retries, token counts
  report.py       run-report.md
  defaults.py     plain fallback lines
  fake_client.py  the offline API for --dry-run and the tests
game/
  loader.py       a stand-in for the game's content loader
  rules_data.py   the game's rules data (checked against the GDD by a test)
  schemas/        JSON Schemas for the three files
output/           the three game files and run-report.md (run 4),
                  runs/ (each run's working files), history/ (runs 1–4 and the baseline comparison)
run_pipeline.py   run the pipeline
play_stub.py      stub game screens
compare_baseline.py
tests/            68 tests, all offline
```
