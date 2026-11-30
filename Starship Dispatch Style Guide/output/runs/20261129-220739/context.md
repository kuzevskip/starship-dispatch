# Starship Dispatch style guide (from GDD v1.5)

A line passes at 85/100 or more with no major violation. Each dimension is scored 0–25.

## world
World and lore: only GDD facts; no invented people, causes, places, aliens or tech (2.14 W1–W10, C3–C5).

- **2.14 W1** The Captain and a human working crew flee the advancing void storm aboard a utility ship, gathering supplies to reach Haven. The roster is four starting crew plus two possible recruits. After rescue, do not mention the other miners again; no passenger system is added.
- **2.14 W2** The crew understand the void storm as an energy-seeking phenomenon (2.10). Its origin and awareness are unknown; “hunts” does not establish intent. Ships it catches go silent and are presumed destroyed. No survivors return.
- **2.14 W3** Haven is a human refuge in Sector 5, sheltered by natural interference that disperses the storm. Arrival wins the run; no hidden threat or further objective undermines its safety.
- **2.14 W4** Other humans include miners, medical crews and freighter crews. Wrecks, refineries and beacons are human-built. Nonhuman life is nonsapient planet fauna. No speaking aliens, named factions or hostile ships.
- **2.14 W5** Sectors 1–4 use numbers; Sector 5 is Haven. Planets have no proper names; identify them by resource and danger rating.
- **2.14 W6** Use Wayfarer or “the ship”; never “the Wayfarer” or a registration prefix. Shuttles use “Shuttle 1”, “Shuttle 2”, “Shuttle 3”.
- **2.14 W7** Technology is worn, industrial and repairable: patched hulls, mechanical tools, noisy drives. No magic, sentient ship computer or technology that bypasses resource, time or death rules.
- **2.14 W8** Use only these facts, GDD content included in this build and supplied run data. Unspecified histories, politics and backgrounds stay unspecified. Sensory detail may illustrate existing hazards, events, the ship and shuttles. It never adds rooms aboard beyond those the GDD names, and never invents people, memories, encounters, causes, outcomes or mechanics. In hazard text, sensory detail means what the hazard itself looks, sounds and moves like (dust, rock, jets, the swarm), never objects, terrain features, mechanisms, causes or tactics the GDD doesn't name. A failed Opportunity hazard line names no cause: the hazard went wrong, the crew member was hurt, and the crew came home with what they had. Appendix E remains outside this build.
- **2.14 W9** Only planet hazards injure or kill individual crew during play, except E4's listed refinery injury. Storm capture ends the entire run; never remove one crewmate “to the void”.
- **2.14 W10** Upgrades (Shuttle Bay, Fuel Refinery, Medbay) exist only once bought (2.12). Fixed text never assumes an upgrade, or any particular crew member, is aboard.
- **2.14 C3** Tomas was Okafor's previous Pilot, killed at a cave-in after Okafor pushed deeper (2.2, 2.6). Nothing else is established; use Tomas's name, without inventing pronouns or history.
- **2.14 C4** Kade is the stranded miners' pilot. Mira is a medic from the wrecked medical frigate. The wreck's cause is unknown; never assign one, including the storm.
- **2.14 C5** The causes of all wrecks and derelicts are unknown; never assign one, including the storm. In E1 and E2, the fate of anyone not rescued stays unstated.

## voice
Voice and tone: tense not frantic, humane not sentimental, bleak not hopeless; plain injuries; dry humor about gear only; crew pronouns and the Captain (2.14 T1–T4, C1–C2).

- **2.14 C1** Pronouns: Reyes she/her; Okafor he/him; Lin she/her; Vasquez he/him; Kade they/them; Mira she/her. Names establish no accents, ethnicity or biography.
- **2.14 C2** Crew address the player as Captain. Assign the Captain no personal name, gender or backstory.
- **2.14 T1** Tense, not frantic. Humane, not sentimental. Bleak, not hopeless.
- **2.14 T2** State injuries and deaths plainly; no gore, torture, lingering suffering, profanity or slurs. Humor is brief, dry and about equipment or logistics; never mock injury, death or grief.
- **2.14 T3** The five line tones are blunt (direct choice), wry (dry understatement), anxious (immediate risk), warm (practical care), and haunted (remembered loss or guilt). Haunted is reserved for memory quotes: crew dialogue explicitly recalling a supplied memory. Tone never changes allowed actions or adds facts.
- **2.14 T4** Voice references:

## form
Game-text form: narration point of view and tense, limits, GDD labels and vocabulary, no weapons in hazard text, no numbers in event results (2.14 G1–G6).

- **2.14 G1** Hazard, event and report narration is a neutral operational report, assembled from templates. Record observations and supplied state, never invented thoughts. Attribute crew dialogue and Crew screen memory lines.
- **2.14 G2** Neutral narration uses third person: present tense for setups and live status, past tense for resolved outcomes. Dialogue, first-person memories, buttons and fixed notices such as “Okafor will remember this” keep their required forms.
- **2.14 G3** Character limits, including spaces and punctuation, counted in Unicode code points (an emoji counts as one): all crew quotes, including memory quotes: 80; Crew screen memory lines: 120; end-of-run Crew Log lines (2.13), not counting the name and colon the game adds: 120; each hazard setup or outcome summary: 160; event introduction: 240; choice label: 60; post-choice event result line: 160; onboarding page title: 45; onboarding page text: 160. Keep effects, tags and required outcome fields separate; never omit them to meet prose limits.
- **2.14 G4** Use US spelling and the GDD's labels and hazard names. Say shuttle, fuel, ore, jump and void storm; never “dropship”, “credits”, “mana” or “loot”.
- **2.14 G5** Hazard text is shown whoever is aboard. It may mention generic work gear (suits, lamps, tools, drills, the shuttle), but no weapons and nothing only one class would do.
- **2.14 G6** Event result lines say what happened in words, without numbers; the game shows the effects beside them. Describe storm timing as the storm's arrival moving sooner or later, never as the storm arriving.

## fit
Fit to its slot: the line does the job of its slot (memory type, hazard outcome, event choice), so a player reading it knows what happened (A.7, 2.13, 4.9, 2.7, 2.11).

- **4.9** Memory lines are fixed text too, in memory-lines.json, written by the style-guide loop. Each memory type (A.7) has two templates, with placeholders such as {crewmate}, {hazard} and {leader}: - a first-person Crew screen line, up to 120 characters; - a third-person end-of-run Crew Log line (2.13), which the game shows after the crew member's name and a colon. It's up to 120 characters, without the name (2.14 G3). The game fills the placeholders from the memory's structured data (3.3). If a type has no line, the game shows a plain line for it. The content files' formats (as the content pipeline writes them and the style-guide loop audits them; the game bundles the audited copies from content/). Every file has the same header: game ("Starship Dispatch"), contentType, schemaVersion (1), gddVersion, generatedAt, generator, and placeholders (each placeholder the file uses, with what fills it). Each text also carries provenance, loreVerified and sources, which the game doesn't use. | File | contentType | Items | Each item | |---|---|---|---| | crew-lines.json | crewLines | lines | id, speakerId (lowercase name), kind: action (with action), memory (with memoryType), backstory (Okafor's, with both) or refusal (Dispatch, 2.3); tone; text, up to 80 characters filled (4.6 stage 7) | | hazard-text.json | hazardText | hazards (all 12) | id, name, category, counteredBy, and setup, passed, failed, aborted, each {text}, up to 160 characters (G3) | | sector-events.json | sectorEvents | events (E1–E6) | id, title, drawnWhen, intro {text} (up to 240), and choices: key, label (up to 60), effects, effectText, and result {text}, the line shown after the choice (up to 160) | Placeholders: {crewmate} (crew quotes: the crewmate the memory is about; hazard outcomes: the crew member hurt; refusals: the crewmate refused); {crewmateA} and {crewmateB} in sector events only. When a crew quote is missing (the rules version, 3.5): a memory-driven vote uses the crew member's line for that memory type (Okafor's backstory abort uses his backstory line); without one, their line for the action; without that, the action's name as a sentence: "Push deeper.", "Proceed." or "Abort."
- **2.13** - Win: ship time taken, crew alive, crew lost, and a Crew Log showing each crew member's strongest memory, such as "Lin: hurt at the acid storm because Okafor pushed deeper."
- Loss: the cause (storm or crew lost), the Crew Log, and a New Run button.
- Crew lost means no living crew member is left. If the storm reaches the ship at the same time, the cause shown is the storm.
- Crew alive and crew lost list names (counts can be shown too).
- The Crew Log lists the living crew; those who died appear under "crew lost". A crew member's strongest memory is the most recent one that formed strong, even if it has since faded, otherwise the most recent memory. Someone with no memories gets an entry without a line.
- **2.9** If a hazard goes badly, its share is lost, one crew member is injured (out for 2 hours of ship time), and the shuttle comes home with what it already had. The mission ends after an Abort, a failed check, or the last hazard. (A.8)
- **A.7** Each memory type is recorded for the situation in its row of the A.7 table (the table is in the Evaluator's context). A line must describe that situation.
- **1.4** The rules set the limits of what a crew member can do. The AI decides what they actually do in a specific situation, and explains it in their own voice.

## Voice references (2.14 T4)

- Right: “Deeper. We need this.” (Blunt; a concrete decision.)
- Right: “Not again. Not like Tomas.” (Haunted; recalls Okafor's supplied memory.)
- Right: “Reyes was killed at the swarm nest.” (Neutral narration; plain, past tense.)
- Right: “The cargo pod stayed out of reach. Reyes was hurt in the attempt, and the shuttle left with what it already carried.” (A failed Opportunity hazard (W8): the outcome, not a mechanism; the hurt is stated plainly.)
- Wrong: “LOL, epic loot, Captain!” (Internet slang and exaggerated excitement.)
- Wrong: “The storm demands a sacrifice.” (Invents intent and supernatural lore.)
- Wrong: “The pod's hatch jammed and crushed Reyes's hand.” (Invents a mechanism and an injury detail the GDD doesn't name (W8).)

## Undecided (don't score these either way)

- May a crew quote name the Captain's order in force ("You said bring it home")? The order varies per mission, so a quote that names one only fits some missions.

## Content kinds

- **memory_line** (Crew screen memory line): up to 120 characters (2.14 G3); person: first. Shown on the Crew screen for one memory. One first-person template per memory type, used for every crew member who holds that memory.
- **crew_log_line** (End-of-run Crew Log line): up to 120 characters (2.14 G3 (not counting the name and colon the game adds)); person: third. Shown on the end-of-run screen for each crew member's strongest memory, as '<Name>: <line>'. The game adds the name and colon. GDD example: “Lin: hurt at the acid storm because Okafor pushed deeper.” The line starts lowercase, as in the example. The owner can be any crew member, so the line uses no pronoun for them (2.14 C1).
- **crew_quote** (Crew quote): up to 80 characters (2.14 G3); person: first. What one crew member says when they vote, when a strong memory changes their vote, or when they refuse to fly with someone.
- **hazard_text** (Hazard setup or outcome): up to 160 characters (2.14 G3); person: third. Neutral operational report: present tense for the setup, past tense for an outcome.
- **event_intro** (Sector event introduction): up to 240 characters (2.14 G3); person: third. Shown on arrival in a sector, above the choices.
- **event_result** (Sector event result): up to 160 characters (2.14 G3); person: third. Shown after the player's choice; the game shows the effects beside it.



# GDD v1.5: sections the lines depend on



### 1.1 Core Experience

**What the player does:** The player sends small crews on timed planet missions to gather fuel and outrun a storm, choosing who goes together, who leads, and what order they get.

**The moment that makes it worth playing:** A shuttle returns, and the report shows a crew member **acting against their usual personality because of something that happened to them earlier**, and saying why.

> Okafor is Reckless and pushes deeper whenever he can. In Sector 3, his push got Reyes killed. Now, in Sector 4, facing a territorial beast, Vasquez votes to push deeper, but Okafor, who leads the shuttle, votes **Abort** and protects Vasquez: *"Not losing another one. Not like Reyes."* The shuttle comes home early and empty-handed, and the report marks his vote: *acted against type — remembers Reyes.*

This is the game's single AI-driven key moment. Every run starts with Okafor already carrying one loss, so the player sees this kind of moment in the first five minutes (2.2).

**The agent behind it:** the **Crew Agent**, which decides what one crew member does at a hazard, in character and shaped by their memories.

Every other part of the design, and the whole Technical Strategy (Section 4), exists to make this moment work.

### 1.2 At a Glance

| | |
|---|---|
| **Title** | Starship Dispatch |
| **Genre** | Idle crew-management RPG |
| **Platform** | Android (built so iOS can be added later) |
| **Controls** | Taps only: every action is a button or a choice from a list. The player never types text |
| **Session length** | 3–10 minutes, as often as the player likes |
| **Run length** | Up to about 18 hours of ship time (1–3 days of real time, depending on how often the player plays) |
| **Win** | Reach Sector 5 (Haven) |
| **Lose** | The void storm enters the ship's sector, or every crew member is dead |
| **Core loop** | Scan → Dispatch → Wait → Collect → Upgrade → Jump (2.1) |
| **AI agents** | 4 types (4.2). **In the game:** the Crew Agent, which decides what one crew member does when a mission goes wrong. **For development:** Builder, Evaluator and Balance Simulator. Separate **content tools** write the game's fixed text during development (4.9) |
| **AI model and cost** | Claude Haiku 5.5 · about 1 cent per run (4.3) |
| **Built with** | Kotlin Multiplatform + Compose Multiplatform (app), Ktor + SQLite (backend), Claude API (4.5) |
| **Team and time** | 1 developer, 6 build weeks, about 15 hours per week (Appendix C) |

### 1.3 Core Idea

Each crew member has a fixed personality trait, a memory of what has happened to them, and feelings toward their crewmates. When a mission goes wrong, **they decide for themselves**: push deeper, proceed, abort, or protect a crewmate. That changes what the mission brings back, who gets hurt, and **how long the shuttle is away**. The storm only moves while shuttles are out, so time on a planet is time the storm gains, but the player can put the game down at any time without falling behind.

The player never controls a mission. Their power is **choosing who goes together, who leads, and what order to give them**. The skill the game tests is learning each crew member, and noticing when they change.

### 1.4 With and Without AI

The crew can be run by rules or by AI agents. Rules decide what each crew member **can** do in both versions. Everything else in the game is the same.

| | Without AI | With AI |
|---|---|---|
| **Crew decisions** | Trait rules, plus one fixed reaction for each type of strong memory | Weighs trait, memories, relationships, the order, the cargo so far and the ship's situation together |
| **Strong memories** | Always trigger the same reaction when they apply | May or may not change the decision, depending on the situation; when they do, the crew member says why |
| **Learning the crew** | The player learns a rule table | The player learns people: consistent, but responsive to context |
| **Quotes in reports** | One fixed line per crew member for each action and memory type, with the crewmate's name filled in: *"Not again. Not after Reyes."* | Written for the situation, naming the specific memory: *"Not losing another one. Not like Reyes."* |
| **Hazards, outcomes, memories, relationships** | Rules | Same rules |

The rules set the limits of what a crew member can do. The AI decides what they actually do in a specific situation, and explains it in their own voice.

### 2.2 Player Experience

**First launch: onboarding.** A splash screen shows a simple title mark with the game's name, **STARSHIP DISPATCH**, under it while the app starts, for at least 1.5 seconds so the name can be read. On first launch only, six onboarding pages follow, with **Skip** on every page, **Next** on pages 1–5 and **Take command** on the last; they end on the Bridge (2.3) and never show again on their own (Settings can replay them). Each page explains one part of the game, so a new player knows the goal and how to play before the tutorial. Each has a simple line illustration in the background (the theme's steel greys, one amber accent; decorative, so screen readers skip it):

| # | Title | Text | Illustration |
|---|---|---|---|
| 1 | Outrun the void storm | You captain Wayfarer, fleeing the void storm. Jump sector by sector to Haven, in Sector 5. If the storm catches you or your whole crew is lost, the run ends. | The storm behind the ship; a dotted path to Haven |
| 2 | Jumps cost fuel | Fuel comes from planets. Each sector offers planets rated 1 to 5 stars: the more dangerous the planet, the bigger the reward. | Five planets, growing from 1★ to 5★ |
| 3 | Send a shuttle | Pick a planet and 1–3 crew, choose who leads, and give an order: Bring it home, Nobody gets hurt, or Your call. Missions run 10–90 minutes. | A shuttle dropping to a planet with three crew |
| 4 | They make the calls | At each hazard, every crew member votes: push deeper, proceed or abort. The leader's vote is what happens. Pushing pays more, but risks injury. | A path splitting three ways at a hazard |
| 5 | Read the report. They remember. | Okafor lost his pilot, Tomas, at a cave-in. Memories like that change how someone votes. The report shows every vote and why, so notice who changes. | A report card with one quote marked |
| 6 | The storm moves only while shuttles are out | Ship time, and the storm, run only while a shuttle is away. With every shuttle home, it holds. Come back whenever you like. | The ship with every shuttle docked; the storm and the clock stopped |

**First session (5 minutes): the tutorial.**
The player meets the 4 crew and flies two short scripted missions while the storm waits:
1. Okafor leads Reyes to a 1★ fuel planet with **"Bring it home"**. At a radiation spike (which Reyes, the Pilot, counters), Okafor pushes deeper; they bring back 30 fuel instead of 20, a little late. *Lesson: the crew make their own choices, and choices cost time.*
2. Okafor leads Lin to a 1★ ore planet with **"Your call"**. At a cave-in, Reckless Okafor votes **Abort**: *"Not again. Not like Tomas."* The report marks *acted against type — remembers Tomas*, and the Crew screen shows his backstory: he lost his last Pilot, Tomas, at a cave-in. *Lesson: the crew remember, and memories change them.*

**Typical session (Sector 2).**

> Storm: arrives in 2h 40m of ship time. Fuel: 110 / 150 to jump.
>
> A shuttle returned early. At an acid storm, Lin voted Abort (*"This is madness."*) but Okafor led and pushed deeper (*"Deeper. We need this."*). They didn't get past it: no ore, and Lin is injured for 2 hours. The report shows **Lin → Okafor: Distrust**. They won't fly together until it eases.
>
> The player needs 40 fuel. They send Reyes and Vasquez to a 2★ fuel planet with "Bring it home" and must pick a leader. Vasquez (Greedy) only pushes on rich planets, so he would play it safe. Reyes (Loyal) follows the order and pushes for the extra fuel. The player makes Reyes leader, accepting the risk for a chance at 60 fuel, and buys the Medbay so Lin heals in 1 hour.

**The moment Okafor changes (Sectors 3–4).**

> Okafor's memory of Tomas fades after Sector 2, and in Sector 3 he's his old self again. He leads Reyes to a 4★ ore planet and pushes deeper at a swarm nest. They don't get past it, and Reyes is killed. The report gives the loss its own line: *Reyes was killed at the swarm nest. Okafor will remember this.*
>
> In Sector 4, the player sends Okafor and Vasquez to a 4★ fuel planet with "Bring it home", expecting both to push. Partway through, the alert appears: *"Shuttle 1 is returning early."* At a territorial beast, Vasquez voted Push deeper, but Okafor led, voted **Abort** and protected Vasquez: *"Not losing another one. Not like Reyes."* The shuttle came back after 15 minutes with no fuel and no one hurt. Vasquez is **shielded** (+1 toward Okafor), and because they turned back at the first hazard, the planet is still there. The player now has to decide who finishes it, and whether Okafor should lead again.

**What the player thinks about between sessions:**
*"Who can fly with Okafor now, and should he lead? Do I let Vasquez lead that 4★ ore run? Is a Deep Scan worth an hour of storm? Should I recall Shuttle 2 and jump now?"*

### 2.5 Planets

| Danger | Planned duration | Fuel | Ore | Hazards |
|---|---|---|---|---|
| 1★ | 10 min | 20 | 30 | 1 |
| 2★ | 20 min | 40 | 60 | 1 |
| 3★ | 40 min | 90 | 135 | 2 |
| 4★ | 60 min | 150 | 225 | 2 |
| 5★ | 90 min | 240 | 360 | 2 |

- Rewards per minute never fall as danger rises, and rise from 3★ up, so the risky planets are worth considering.
- **Danger by sector:** Sector 1: 1–3★ (no deaths possible) · Sector 2: 2–4★ · Sectors 3–4: 3–5★.
- Each planet offers fuel or ore and **can be visited once**. A planet whose mission was aborted at its first hazard stays available.
- The planet card shows the **first hazard's category**. The second hazard on 3–5★ planets is revealed in the report.
- Each sector always offers enough fuel to progress, and its hazards are chosen to test the crew's memories and relationships (A.6).

### 2.6 Crew

**Starting crew:**

| Name | Class | Trait | Rank |
|---|---|---|---|
| Reyes | Pilot | Loyal | 2 |
| Okafor | Soldier | Reckless | 3 |
| Lin | Medic | Cautious | 1 |
| Vasquez | Engineer | Greedy | 2 |

**Recruits** (one sector event each; maximum crew: 6): **Kade**, Pilot, Reckless, Rank 1 · **Mira**, Medic, Loyal, Rank 2. The Crew screen hints at them without promising them: one empty bunk for each recruit who hasn't joined (2.3). A recruit's card takes a bunk when they join.

**Portraits:** simple line drawings of a crew member in a helmet, drawn in code in the theme's steel greys with one amber accent (like the onboarding illustrations). The helmet's visor hides the face, so nothing about how a crew member looks is invented (W8). One detail shows the class: a headset microphone for a Pilot, an armoured ridge for a Soldier, goggles on the helmet for an Engineer, a cross for a Medic.

**Classes:**

| Class | Strength |
|---|---|
| Pilot | Counters Environmental hazards. A shuttle without a Pilot is more dangerous. |
| Soldier | Counters Fauna hazards |
| Engineer | Counters Structural hazards; +20% ore on each hazard's share (A.8) |
| Medic | Halves the chance that an injured crew member dies |

**Traits** never change:

| Trait | How they tend to act |
|---|---|
| Reckless | Pushes deeper; ignores "Nobody gets hurt" |
| Cautious | Aborts on dangerous planets or when a crewmate is lying injured on the ship |
| Greedy | Pushes deeper only when the prize is big: 3★+ planets and Opportunity hazards |
| Loyal | Follows the captain's order; protects friends |

**Leader:** The player picks the leader of each shuttle. The leader decides when the crew disagree, and a higher-ranked leader makes the shuttle safer (A.1). So choosing a leader is a trade-off: experienced Okafor makes the mission safer but pushes deeper; Lin aborts more often but adds little safety. Other votes still matter: each crew member decides whether to protect someone, and being overruled on a call that then fails hurts how they feel about the leader.

**Relationships:** The player sees four states: **Bonded** (safer together), neutral, **Strained** (one bad experience), and **Distrust** (they refuse to fly together). Shared success and protection build trust; overruled calls that go wrong and injuries caused by a crewmate's push damage it. Bad feelings ease with time and with each jump (A.4).

**Memory:** Each crew member remembers their **5 most recent important events**, shown on the Crew screen. Most memories only nudge how a crew member acts. **Strong memories**, such as a crewmate dying after their decision, can make a crew member act against their personality, but only in situations the memory applies to, and only through the end of the next sector after it formed. A reversal is a chapter in a character's story, not a permanent personality change.

**Backstory:** Every run, Okafor starts with one strong memory: *"Tomas died at a cave-in. I pushed us deeper."* It applies at Structural hazards and fades after Sector 2.

### 2.7 Hazards

| Category | Hazards | Countered by |
|---|---|---|
| Structural | Cave-in, collapsing shaft, drill failure | Engineer |
| Fauna | Burrowing predators, swarm nest, territorial beast | Soldier |
| Environmental | Radiation spike, acid storm, fuel vent eruption | Pilot |
| Opportunity | Rich deep vein, derelict cargo pod, storm-tracking beacon | No one |

**Opportunity hazards test greed.** Proceeding passes without a safety check. Pushing deeper triggers a normal safety check and doubles the share if passed. Getting past the **storm-tracking beacon** (any action but Abort; a push deeper that fails its check doesn't get past it) also delays the storm by half the planet's planned duration. Like every result, the delay applies when the shuttle returns: storm time goes back by that much, but never below 0, so the storm never falls further back than where it started (a delay during the tutorial, while the storm waits, is lost). The report shows it as `stormDelayMinutes` (B.5).

### 2.8 Captain's Orders

| Order | Meaning |
|---|---|
| **Bring it home** | Cargo comes first |
| **Nobody gets hurt** | Safety comes first |
| **Your call** | The crew decide freely |

If the leader's decision goes against the order (aborting under "Bring it home", pushing under "Nobody gets hurt"), the report marks the leader **Disobeyed**. Whenever a strong memory drove the decision, under any order, the report shows **Acted against type — remembers [name]**, in place of Disobeyed when both would apply.

### 2.9 What Happens on a Mission

A shuttle carries **1–3 crew**. The player doesn't watch the mission; they launch it and read what happened when it returns.

**Cargo is earned hazard by hazard.** A planet's reward is split evenly between its hazards. The crew collect a hazard's share only by getting past it.

At each hazard, every crew member votes for one action, and **the leader's vote is what happens**:

| Action | Cargo | Risk | Time |
|---|---|---|---|
| **Push deeper** | This hazard's share ×1.5, if they get past it | Safety −10% | This part of the trip takes 25% longer |
| **Proceed** | This hazard's share, if they get past it | Normal | Normal |
| **Abort** | Nothing more; keep what's already collected | No risk | The shuttle turns back; this part takes half the time |
| **Protect a crewmate** *(optional, alongside any vote)* | — | If someone is injured, the protector takes it instead. If the leader aborts while protecting someone, that crewmate is **shielded** | — |

- If a hazard goes badly, its share is lost, one crew member is **injured** (out for 2 hours of ship time), and the shuttle comes home with what it already had.
- On 4–5★ planets, an injured crew member can **die**.
- **Solo flights:** the crew member leads themselves, can't protect anyone, and flies at −10% safety. Their relationships don't change.
- **When results take effect:** The game works out the whole mission at launch but keeps it sealed. Cargo, injuries, deaths, memories and relationship changes take effect **when the shuttle returns**. Until then, the Bridge countdown shows the planned duration, so the crew's choices stay sealed: a shuttle that pushed deeper comes home late and shows as overdue. If the crew turn back early (after an Abort, or a failed check before the last hazard), the alert *"Shuttle 1 is returning early"* appears and the countdown changes to the real return time **halfway through the last part of their trip**, never at launch. A failed check at the last hazard returns on schedule, so it isn't early.

Exact numbers are in Appendix A.

### 2.10 Void Storm, Ship Time and Jumping

**The storm homes in on energy signatures:** shuttle drives, scan pulses and Medbay cycles. A powered-down ship is hard to find. So the game measures time in **ship time**, which:
- **runs only while at least one shuttle is out.** With no shuttles out, the storm holds, and so do injury timers;
- jumps forward **1 hour per Deep Scan**, and to the next recovery when the player **Rests**. Both need every shuttle home and move the storm by the same amount.

Several shuttles out at once share the same ship time, so the Shuttle Bay upgrade gets more done before the storm arrives.

**The storm:**
- starts **1.5 sectors behind** the ship and advances **1 sector for every 4 hours** of ship time. The ship must leave Sector 4 within 18 hours of ship time.
- doesn't move during the 2-mission tutorial.
- **Away from the game:** missions finish in real time while the app is closed, and ship time only runs while they're out. The game can only be lost while the player is away if they confirmed a launch after the storm warning.

**Jumping:**

| Jump | 1→2 | 2→3 | 3→4 | 4→5 |
|---|---|---|---|---|
| Fuel cost | 125 | 150 | 175 | 200 |

The full run needs **650 fuel**. Every shuttle must be home to jump; any shuttle can be recalled (A.9).

### 2.11 Sector Events

On arrival in Sectors 2, 3 and 4, the player gets one event from a pool of 6 (listed in A.10). Each has 2–3 choices with their effects shown before choosing; after a choice, one result line is shown. If the crew is down to 3 or fewer, a recruit event is drawn while a recruit is still available. If the storm is 1 sector away or closer, the event that buys storm time is drawn. Options the player can't afford, or that would let the storm reach the ship, aren't offered.

> **Distress beacon: stranded miners.**
> A) Rescue them: **Kade joins the crew**; the storm arrives **2h sooner**
> B) Salvage their wrecked rig: **+80 ore**; the storm arrives **1h sooner**
> C) Ignore it: nothing happens

### 2.12 Upgrades

| Module | Effect | Cost |
|---|---|---|
| Shuttle Bay | 3 shuttles at once (start: 2) | 100 ore |
| Fuel Refinery | +20% fuel on each hazard's share (A.8) | 80 ore |
| Medbay | Injuries heal in 1 hour instead of 2 | 80 ore |

The player starts with no fuel or ore and can usually afford the first upgrade in Sector 1, so the decision is **which to buy first**.

### 2.13 End of Run

- **Win:** ship time taken, crew alive, crew lost, and a **Crew Log** showing each crew member's strongest memory, such as *"Lin: hurt at the acid storm because Okafor pushed deeper."*
- **Loss:** the cause (storm or crew lost), the Crew Log, and a **New Run** button.
- **Crew lost** means no living crew member is left. If the storm reaches the ship at the same time, the cause shown is the storm.
- **Crew alive** and **crew lost** list names (counts can be shown too).
- **The Crew Log** lists the living crew; those who died appear under "crew lost". A crew member's **strongest memory** is the most recent one that formed strong, even if it has since faded, otherwise the most recent memory. Someone with no memories gets an entry without a line.

### 3.2 Crew Agent

**Role:** Decides what one crew member does when a mission goes wrong, in character and shaped by their memories.

**Rules set the options; the agent chooses.** For every vote, the rules give the Crew Agent a list of **allowed actions**:
- **Normally,** only the actions that fit the crew member's trait (A.5). A Reckless crew member can push deeper or proceed, but not abort.
- **When a strong memory applies,** it adds exactly the action it justifies. The agent decides whether the memory changes this decision; if it does, the quote must name what they remember.

So **out-of-character choices can only come from memories**, never from random AI inconsistency.

| Strong memory | Applies when | Adds the action |
|---|---|---|
| A crewmate died after my decision (also Okafor's backstory) | A hazard of the same category, with a crewmate aboard | **Abort**, and protecting others |
| I disobeyed an order and a crewmate was hurt | The order is "Bring it home" or "Nobody gets hurt" | **The action the order calls for** |

Normal memories (being overruled, injured, shielded, a big haul) only shape quotes and lean a choice within the trait's allowed actions.

**What the AI adds:** A rule can make a Reckless character abort after causing a death, and the version without AI does exactly that (3.5). The Crew Agent adds judgment and voice: it weighs memories, relationships, the order, the cargo collected and the fuel situation together; it decides whether a memory really matters in this moment; and it explains its choice in character.

**Why each crew member gets their own call:** Each crew member decides **without seeing the others' votes**, so disagreements come from their own trait and memories. The leader's vote decides the action, and the results change relationships, which in turn decide who can fly together.

### 3.3 Crew Memory (Rules)

The rules record memories when a shuttle returns. **Memories follow the decision that was actually carried out**, not just a crew member's own vote:

| Who | Gets |
|---|---|
| The leader, and anyone who voted for the action taken | Responsibility for its result (e.g. a strong memory if a crewmate died after a push) |
| Anyone whose vote was overruled | "Overruled by [leader]" (normal); if the call then hurt them, "Hurt by [leader]'s push" (normal) |
| A crewmate who was protected or shielded | "Protected by [name]" (normal) |

- Each memory is structured data (type, strength, sector, hazard and category, crewmate). The Crew screen shows it as a line: *"Reyes died at the swarm nest. I pushed us deeper."* The Crew Agent receives the structured version (Appendix B).
- **Fading:** a strong memory stays strong through the end of the sector after the one where it formed, then becomes normal.
- Each crew member keeps 5 memories, strong ones kept first. All types are in A.7.

### 4.9 Content Tools

The rules version (3.5) and the report templates need fixed text: each crew member's quotes, a setup and outcome line for each hazard, and the text of the 6 sector events. **Content tools write that text during development, from this document.** They never run in the game, and the developer approves their output before it goes into the build.

**Where the text comes from:** the tools read this GDD and nothing else. Each job loads only the sections it needs, plus the premise (1.1–1.4) and World and Tone (2.14). Anything this document doesn't establish is reported as an open question, never invented.

| Tool | Agents | Output |
|---|---|---|
| **Content crew** (first version) | Voice Designer, Line Writer, Line Reviewer | 33 crew quotes in JSON |
| **Content pipeline** (replaces the crew) | Voice Designer, Line Writer, Report Writer, Critic, Blind Reader | `crew-lines.json`, `hazard-text.json`, `sector-events.json` and a run report |
| **Style-guide loop** (enforces 2.14 on fixed text) | Generator, Evaluator, Refiner | `memory-lines.json`, `style-guide.json`, checked copies of the pipeline's three files, and a run report |

**Memory lines** are fixed text too, in `memory-lines.json`, written by the style-guide loop. Each memory type (A.7) has two templates, with placeholders such as `{crewmate}`, `{hazard}` and `{leader}`:
- a first-person **Crew screen** line, up to 120 characters;
- a third-person end-of-run **Crew Log** line (2.13), which the game shows after the crew member's name and a colon. It's up to 120 characters, without the name (2.14 G3).

The game fills the placeholders from the memory's structured data (3.3). If a type has no line, the game shows a plain line for it.

**The content files' formats** (as the content pipeline writes them and the style-guide loop audits them; the game bundles the audited copies from `content/`). Every file has the same header: `game` ("Starship Dispatch"), `contentType`, `schemaVersion` (1), `gddVersion`, `generatedAt`, `generator`, and `placeholders` (each placeholder the file uses, with what fills it). Each text also carries `provenance`, `loreVerified` and `sources`, which the game doesn't use.

| File | `contentType` | Items | Each item |
|---|---|---|---|
| `crew-lines.json` | `crewLines` | `lines` | `id`, `speakerId` (lowercase name), `kind`: `action` (with `action`), `memory` (with `memoryType`), `backstory` (Okafor's, with both) or `refusal` (Dispatch, 2.3); `tone`; `text`, up to 80 characters filled (4.6 stage 7) |
| `hazard-text.json` | `hazardText` | `hazards` (all 12) | `id`, `name`, `category`, `counteredBy`, and `setup`, `passed`, `failed`, `aborted`, each `{text}`, up to 160 characters (G3) |
| `sector-events.json` | `sectorEvents` | `events` (E1–E6) | `id`, `title`, `drawnWhen`, `intro` `{text}` (up to 240), and `choices`: `key`, `label` (up to 60), `effects`, `effectText`, and `result` `{text}`, the line shown after the choice (up to 160) |

Placeholders: `{crewmate}` (crew quotes: the crewmate the memory is about; hazard outcomes: the crew member hurt; refusals: the crewmate refused); `{crewmateA}` and `{crewmateB}` in sector events only.

**When a crew quote is missing** (the rules version, 3.5): a memory-driven vote uses the crew member's line for that memory type (Okafor's backstory abort uses his backstory line); without one, their line for the action; without that, the action's name as a sentence: *"Push deeper."*, *"Proceed."* or *"Abort."*

**How the content pipeline checks its work:**
- Code checks every line first: the limits in 2.14 G3, names, placeholders, banned words, and that event numbers match A.10. Event titles, choice labels and effects are copied from A.10 by code, never written by an agent.
- The writer drafts several versions of each item. The **Critic** checks them against this document and must cite the section a line breaks. The **Blind Reader** sees each line without its label and must tell which action, hazard, outcome or choice it belongs to.
- Lines that fail go back to the writer with the reasons, for up to 3 rounds. Anything still failing is flagged in the run report and replaced by a plain default.
- A run is complete only when the game's content loader accepts all three files.

**How the style-guide loop checks its work:**
- **The style guide** is built by code from World and Tone (2.14), with every rule's text copied from this document. Each rule is scored under one of four dimensions: world, voice, game-text form, and fit to the line's slot.
- **The Generator** drafts new lines.
- **The Evaluator works in two layers.** Code checks everything a program can decide: limits, placeholders, names, banned words, and passed hazard lines that end the mission. An agent then scores each dimension 0–25 and lists every violation, with its rule and the exact words, plus a reason. Code drops any violation whose quote isn't in the line or whose rule doesn't exist. A line passes at 85/100 with no major violation.
- **The Refiner** fixes only what the violations quote, for up to 3 passes. A line still failing is escalated to the developer, with a problem statement, and never guessed at.
- **Questions only the developer can answer** become rules in this document (Version 1.4).

### A.2 Actions and Decisions

| Action | Cargo | Safety | Mission | Time for this part of the trip |
|---|---|---|---|---|
| Push deeper | Share ×1.5 if passed (×2 at an Opportunity hazard) | −10% | Continues | ×1.25 |
| Proceed | Share if passed | — | Continues | ×1 |
| Abort | Nothing more; keep what's collected | No check | Ends now | ×0.5 |
| Protect *(personal, with any vote)* | — | — | If someone is injured, the protector takes it instead | — |

- **Crew size:** 1–3 per shuttle. **Leader:** chosen by the player; the leader's vote is the decision.
- **Protect:** a crew member can't protect themselves; if several protect the same person, the highest rank does (on a tie, the first of them in the shuttle's crew order). An injury is redirected once: if the protector is also protected, the protector still takes it. If the leader aborts while protecting a crewmate, that crewmate is **shielded**.
- **Solo flight:** the crew member leads, can't protect, flies at −10% safety, and their relationships don't change.
- **Disobeyed:** the leader's decision goes against the order (Abort under "Bring it home", Push deeper under "Nobody gets hurt").
- **Acted against type:** a strong memory added the leader's action (one their trait doesn't allow, A.5). This tag appears whatever the order; when the decision also goes against the order, it replaces Disobeyed, and no disobedience memory forms.

### A.3 Failure, Injury and Death

- **Failed check:** the share is lost; one crew member is injured (picked at random from everyone aboard, the leader included, unless protected); the mission ends and the shuttle returns with what was collected before this hazard.
- **Injury:** 2 hours of ship time, 1 hour with the Medbay (if it's on the ship when the shuttle returns). Recovery starts when the shuttle returns.
- **Death (4–5★ only):** 25% chance that the injured crew member dies, 12.5% with a Medic aboard (even when the Medic is the one injured).

### A.5 Crew Rules: Allowed Actions and Fallback Votes

| Trait | Allowed actions | Usual choice (fallback vote) |
|---|---|---|
| Reckless | Push deeper, Proceed | Push deeper |
| Cautious | Proceed, Abort | Abort on 3★+ planets or while a crewmate is injured on the ship; otherwise Proceed |
| Greedy | Push deeper, Proceed | Push deeper on 3★+ planets and at Opportunity hazards; otherwise Proceed |
| Loyal | "Bring it home": Push deeper, Proceed · "Nobody gets hurt": Proceed, Abort · "Your call": all three | Push deeper · Abort on 3★+, otherwise Proceed · Proceed. Protects any Bonded crewmate aboard |

**Strong memories add one action when they apply** (A.7). Without AI, the fallback vote then becomes:

| Strong memory | Adds | Fallback vote |
|---|---|---|
| `CREWMATE_DIED_AFTER_MY_DECISION` | Abort | Abort, and protect the lowest-ranked crewmate aboard |
| `MY_DISOBEDIENCE_HURT_CREWMATE` | The order's action | Push deeper under "Bring it home"; Abort under "Nobody gets hurt" |

- **Both apply** (possible only under "Bring it home", where they disagree): the death memory wins, and the fallback vote is Abort.
- **Protection:** one crewmate per vote. The lowest-ranked crewmate aboard, with a tie going to the one picked first for the shuttle. A Loyal crew member with two Bonded crewmates aboard protects the lower-ranked one, by the same rule. When the disobedience memory changes a Loyal crew member's action, they still protect their Bonded crewmate.
- **"A crewmate is injured on the ship"** (Cautious) means any other crew member injured on Wayfarer: B.1's `injuredOnShip`.

### A.7 Memory Types

| Type | Strength | Recorded for | Applies when (strong only) |
|---|---|---|---|
| `CREWMATE_DIED_AFTER_MY_DECISION` | Strong | The leader and everyone who voted Push deeper, when the crew pushed and a crewmate died. Also Okafor's backstory (Tomas, Structural) | A hazard of the same category, with a crewmate aboard |
| `MY_DISOBEDIENCE_HURT_CREWMATE` | Strong | The leader, when they were marked Disobeyed and a crewmate was injured | The order is "Bring it home" or "Nobody gets hurt" |
| `HURT_BY_CREWMATE_PUSH` | Normal | A crew member injured after the crew pushed when they voted otherwise | — |
| `OVERRULED_BY` | Normal | Every voter whose vote differed from the decision | — |
| `INJURED_AT_HAZARD` | Normal | A crew member injured in any other case | — |
| `PROTECTED_BY` | Normal | A crew member who was protected or shielded | — |
| `BIG_HAUL` | Normal | Everyone aboard, when the mission brought back at least 1.5× a 4–5★ planet's listed share | — |

- **Fading:** a strong memory stays strong through the end of the sector after the one where it formed (Okafor's backstory: through Sector 2), then becomes normal.
- **A crewmate aboard** means any other crew member on the shuttle, not the one the memory is about. A death memory never applies on a solo flight.
- **Which hazard:** `MY_DISOBEDIENCE_HURT_CREWMATE` forms only when the injury happens at the hazard where the leader was marked Disobeyed. A Disobeyed push that kills a crewmate gives the leader both strong memories.
- **Big haul** compares the cargo actually brought back (Engineer and Fuel Refinery bonuses included) with the listed share, and records no hazard.
- **Order:** a mission's memories are added hazard by hazard; for each hazard, the crew in shuttle order, each crew member's in this table's order; Big haul last. The order matters for the limit below.
- **Limit:** 5 memories per crew member, strong ones kept first (3.3). When the list is full, the oldest normal memory is removed (a strong memory that has faded counts as normal). If all 5 are strong, a new normal memory isn't kept, and a new strong memory replaces the oldest strong one.

### A.8 Cargo and Mission Return Time

```
Share per hazard = listed reward ÷ number of hazards (rounded down)
Hazard cargo     = share × push multiplier (×1.5 when pushed; ×2 when pushed at an Opportunity hazard)
                   × 1.2 on an ore planet with an Engineer aboard
                   × 1.2 on a fuel planet with the Fuel Refinery
                   (rounded down)
Cargo            = sum of hazard cargo for the hazards passed
Time per hazard  = planned duration ÷ number of hazards
Return time      = sum of the time for each hazard reached (×1.25 if pushed, ×0.5 if aborted)
```

The mission ends after an Abort, a failed check, or the last hazard.

| Planet | What happened | Cargo | Return time |
|---|---|---|---|
| 4★ fuel (150, 60 min) | Aborted at the first hazard (planet stays available) | 0 | 30 × 0.5 = **15 min** |
| 3★ ore (135, 40 min) | Pushed deeper at the first hazard and failed | 0 | 20 × 1.25 = **25 min** |
| 3★ fuel (90, 40 min) | Proceeded past both hazards | 45 + 45 = **90** | **40 min** |
| 3★ fuel (90, 40 min) | Pushed deeper past both hazards | 67 + 67 = **134** | 25 + 25 = **50 min** |
| 2★ ore (60, 20 min), Opportunity hazard | Pushed deeper and passed | **120** | **25 min** |

The Bridge countdown changes to the real return time at the moment the crew turn back, not at launch.

Return times can fall between whole minutes (a 5★ mission pushed at both hazards takes 112.5 minutes). The rules keep exact seconds; the report's `minutesAway` (B.5) rounds up, so a shuttle is never shown as home before it is. A recall (A.9) uses the abort rules above at the hazard where the shuttle turns back.

A shuttle's bonuses are fixed at launch: an Engineer who launched with it adds +20% ore at every hazard, even if they're injured or killed at an earlier one, and the Fuel Refinery counts only if it was bought before the launch.

### A.10 Sector Events

Three per run (on arrival in Sectors 2, 3 and 4), no repeats. Options the player can't afford, or that would let the storm reach the ship, aren't offered.

| # | Event | Drawn when | Choices |
|---|---|---|---|
| E1 | **Distress beacon:** stranded miners | Kade hasn't joined | A) Rescue them: Kade joins; storm 2h sooner · B) Salvage their wrecked rig: +80 ore; storm 1h sooner · C) Ignore |
| E2 | **Medical frigate wreck** | Mira hasn't joined | A) Search the wreck: Mira joins; storm 2h sooner · B) Take its supplies: all injured crew recover now · C) Ignore |
| E3 | **Ion current** | Always drawn when the storm is 1 sector away or closer | A) Ride the current: storm 2h later; −40 fuel · B) Stay on course |
| E4 | **Derelict refinery** | — | A) Restart it: +60 fuel; a random crew member is injured · B) Strip it: +60 ore · C) Ignore |
| E5 | **Passing freighter** | — | A) Trade 60 ore for 40 fuel · B) Trade 40 fuel for 80 ore · C) Decline |
| E6 | **Old grudge** | Two crew have a score of −1 or lower toward each other | A) Hold a hearing: both scores +1; storm 1h sooner · B) Let it go |

**Priority:** if the crew is down to 3 or fewer, E1 or E2 is drawn while a recruit is available; if the storm is 1 sector away or closer, E3 is drawn; otherwise random.