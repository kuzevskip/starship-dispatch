# Starship Dispatch — Game Design Document

**Version 1.5** · Adds the splash screen and the first-launch onboarding, with its text (changes in Section 5)

---

## 1. Executive Summary

Starship Dispatch is a **mobile idle crew-management RPG**. You command a spaceship fleeing a deadly storm and send small crews down to planets on timed missions to bring back fuel, but the crew decide for themselves what to do when things go wrong. Reach the fifth sector before the storm catches you to win. You lose if the storm reaches you or your whole crew dies.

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

### 1.5 Capstone Scope

**In this build:**
- The Crew Agent, with memory-aware fallback rules
- Okafor's backstory memory and a 2-mission tutorial
- Relationships, Captain's Orders, voting and a player-chosen leader
- Ship-time storm, planet depletion, Deep Scan, Rest and recall
- 5 sectors, 2 planet types, 12 hazards and 6 sector events
- 4 starting crew plus 2 recruits, and 3 upgrades (recruits and upgrades are the first cuts if time runs short)
- Template reports with the crew's quotes, and an end-of-run Crew Log

**Not in this build** (wishlist, Appendix E):
- Rift Expansion (alternate route)
- Narrator agent
- Void Crystals (special resource)
- Level 2 upgrades
- Real-time storm mode
- Carry-over between runs
- iOS release and player accounts

**Minimum shippable build:** Sectors 1–3, the 4 starting crew, the rules version plus the Crew Agent behind the AI switch, the tutorial, and the Crew Log. If time runs short, features are cut in a fixed order (recruits first, then upgrades, Sector 5, the Bonded state, and events E4–E6). These are **never cut**: the Crew Agent, the memory system and memory-aware fallback rules, the Crew Log, the AI pipeline checks and logging, the prompt tests, the ship-time storm, win/loss, and the basic "shuttle home" notification.

The week-by-week schedule and the full cut list are in **Appendix C**.

### 1.6 Technical Approach in Brief

- **One agent in the game, rules in charge.** The Crew Agent (Claude Haiku 5.5) chooses among the actions the rules allow. A Kotlin rules engine decides outcomes, cargo and time (3.2, 4.5).
- **Four agent types build and run the game.** One in the game and three for development, each with a defined input, output format and done criterion (4.2). Separate content tools write the game's fixed text (4.9). All are listed below.
- **Players never wait.** All of a mission's AI calls start at launch and finish within seconds. Results are revealed when the shuttle returns, 10–90 minutes later (4.4).
- **It never breaks.** Every reply is checked before use. If the AI is unavailable, memory-aware fallback rules keep each character consistent (3.5, 4.6).
- **About 1 cent per run,** with a daily per-player cap so costs can't run away (4.3).
- **Tested early.** A playable slice is tested with real players, and paired prompt tests check that memories, not randomness, change decisions (4.7).

**Every agent and what it produces** (details in 4.2 and 4.9):

| Agent | When it runs | Output and format |
|---|---|---|
| **Crew Agent** | In the game, once per crew member at each hazard | JSON vote: `action`, `protect` and `reason`, an in-character quote of up to 80 characters (B.3) |
| **Builder** | Development, Weeks 2–7 | Kotlin source and unit tests, one Git commit per task |
| **Evaluator** | Development, Weeks 4 and 6 | `eval/results-vN.json` (one record per test call) and `eval/report-vN.md` (pass or fail for each test) |
| **Balance Simulator** | Development, Weeks 5–6 | `balance/runs-<date>.csv` (one row per simulated run) and `balance/summary-<date>.md` (each target, met or missed) |
| **Content tools** | Development, whenever the game's fixed text is written or the GDD changes | `crew-lines.json`, `hazard-text.json`, `sector-events.json` and `memory-lines.json` for the game, plus a run report listing every check |

---

## 2. Game Mechanics

### 2.1 Core Loop

1. **Scan:** Arrive in a sector and see 4 planets. A Deep Scan reveals more, at a cost in ship time.
2. **Dispatch:** Choose 1–3 crew, a leader and an order, then launch a shuttle.
3. **Wait:** The mission runs for 10–90 minutes, or shorter or longer depending on what the crew decide.
4. **Collect:** Read the mission report and receive rewards.
5. **Upgrade:** Spend ore on the ship.
6. **Jump:** When every shuttle is home, spend fuel to move to the next sector.

Steps 2–5 repeat until the player has enough fuel to jump. **The void storm advances 1 sector for every 4 hours of ship time.** Ship time only runs while shuttles are out (2.10).

### 2.2 Player Experience

**First launch: onboarding.** A splash screen shows a simple title mark with the game's name, **STARSHIP DISPATCH**, under it while the app starts, for at least 1.5 seconds so the name can be read. On first launch only, six onboarding pages follow, with **Skip** on every page, **Next** on pages 1–5 and **Take command** on the last; they end on the Bridge (2.3) and never show again on their own (Settings can replay them). Each page explains one part of the game, so a new player knows the goal and how to play before the tutorial. Each has a simple line illustration in the background (the theme's steel greys, one amber accent; decorative, so screen readers skip it):

| # | Title | Text | Illustration |
|---|---|---|---|
| 1 | Outrun the void storm | You are Wayfarer's captain, fleeing the void storm. Jump sector by sector to Haven in Sector 5. If the storm catches you or your whole crew dies, the run ends. | The storm behind the ship; a dotted path to Haven |
| 2 | Jumps cost fuel | Fuel comes from planets. Each sector offers planets rated 1 to 5 stars: the more dangerous the planet, the bigger the reward. | Five planets, growing from 1★ to 5★ |
| 3 | Send a shuttle | Pick a planet and 1–3 crew, choose who leads, and give an order: Bring it home, Nobody gets hurt, or Your call. Missions run 10–90 minutes. | A shuttle dropping to a planet with three crew |
| 4 | They make the calls | At each hazard, every crew member votes: push deeper, proceed or abort. The leader's vote is what happens. Pushing pays more, but risks injury. | A path splitting three ways at a hazard |
| 5 | Read the report. They remember. | Okafor lost his pilot, Tomas, at a cave-in. Memories like that change how someone votes. The report shows every vote and why, so notice who changes. | A report card with one quote marked |
| 6 | The storm moves only while shuttles are out | Ship time, and the storm, run only while a shuttle is away. With every shuttle home, it holds. Come back whenever you like. | The ship with every shuttle docked; the storm and the clock stopped |

**First visit to each screen: spotlight tips.** The first time the player opens the Bridge, Scan, Dispatch, a Mission Report or the Crew screen, the screen dims and one element at a time is lit, with a short card saying what it is for, **Next** (or **Got it** on the last), **Skip tips** and a step count. Each screen's tips show once; Settings can show them all again. A screen's tips wait until its first element is on screen (the Bridge's wait for a run), and a step whose element isn't there is left out.

| Screen | Tips, in order |
|---|---|
| Bridge | The storm; fuel; the next-step card (or the tutorial card); Rest and Jump; the bottom bar (Scan and Crew) |
| Scan | The planets (stars, reward, danger; tap one to send a shuttle); Deep Scan |
| Dispatch | The crew (pick 1–3, tap Lead); the Captain's order; Launch |
| Mission Report | What happened (every vote; the leader's is what they did); File the report |
| Crew | Who they are (tap an icon for a class or trait; traits shape votes, strong memories can change them) |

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

### 2.3 What the Player Sees

A bottom bar switches between the **Bridge** (home), **Scan** and **Crew**. **Dispatch** opens from a planet on Scan and returns to the Bridge after a launch; the **Mission Report** opens from a returned shuttle on the Bridge and is filed (collected, 2.4) from there. The tutorial's two missions launch from the Bridge. **Settings** opens from a button in the Bridge's top bar.

| Screen | What's on it | What the player does |
|---|---|---|
| **Splash** | The title mark with **STARSHIP DISPATCH** under it, on the steel-grey background, while the app starts (at least 1.5 seconds) | Waits |
| **Onboarding** (first launch only) | Six pages (2.2), each with a background illustration, page dots, **Skip**, **Next**, **Take command** | Reads, or skips; ends on the Bridge |
| **Bridge** (home) | Storm bar ("arrives in 2h 40m of ship time"; *"Storm holding: no shuttles out"* when idle): a gauge where the storm (amber to rust) closes in on Wayfarer, red and pulsing within the hour. Fuel ("110 / 150 to jump") with a bar that fills to the jump's cost, ore, shuttle slots with countdowns and **Recall** buttons; each shuttle out shows its trip, flying out to the planet and back. **Rest** and **Jump** buttons (both need every shuttle home; Rest shows its storm cost). At the top, a **Next step** card always names the next move once the tutorial is done: read a waiting report; jump (with a **Jump** button) once there's fuel and every shuttle is home; pick a planet on Scan (with an **Open Scan** button), or send another while one is out; wait while every shuttle is away; Deep Scan when no planet is left. Waiting reports are marked **NEW**, the Bridge tab shows how many are waiting, and filing one says what it brought back (*"Report filed · +30 fuel"*). The alert *"Shuttle 2 is returning early"* appears when a crew turns back. A jump plays a short star-streak animation (*"Jumping to Sector 3"*, *"Jumping to Haven"*). A run that has ended fills the screen (2.13): a picture of the ending (Haven ahead; the storm closing over Wayfarer; Wayfarer adrift with nobody aboard), the outcome, the Crew Log and **New run** | Checks status, recalls shuttles, rests, jumps |
| **Scan** | Planet cards: resource, danger ★, planned duration, first hazard icon; visited planets grayed out. **Deep Scan** button (shows "+1h storm"). During the tutorial (A.9), a card names the next step (*"Tutorial · step 1 of 2: Launch tutorial mission 1 from the Bridge."*) with a **Go to the Bridge** button, each planet shows a lock, and tapping one says *"Locked until both tutorial missions are done."* | Picks a planet, or scans for more |
| **Dispatch** | Crew portraits with trait icons; injured crew grayed out with a timer; crew in Distrust can't be selected together, and one says why (*Lin: "I'm not flying with him."*). **Leader** picker (highest rank by default). Safety % for the first hazard, assuming the leader's usual action, plus a risk label on 4–5★ planets (*"2 hazards · crew can die"*). 3 order buttons. A warning if the mission could outlast the storm. **Launch** | Picks crew, leader and order; launches |
| **Mission Report** | Each hazard with every crew member's vote and one-line quote; the leader's decision; tags: **Disobeyed**, **Acted against type — remembers [name]**, **Shielded**; cargo, time away, injuries, deaths, relationship changes; a line when a strong memory forms (*"Okafor will remember this."*) | Learns how the crew behaved |
| **Crew** | Each crew member on a card: portrait (2.6); a status line and a coloured edge on the card while they're injured (with the time until recovery) or out on a shuttle; class and trait as icons (tap, long-press or hover for a pop-up with the name and what it means, from 2.6's tables); rank as 1–3 small ships (its pop-up gives the leader's safety bonus, A.1); relationships (Bonded, Strained, Distrust); and *"What Lin remembers"* (5 memory lines; strong memories highlighted with when they fade) in a section that opens and closes, closed by default, whose header shows how many memories there are and marks strong ones. Below the crew, a dimmed **Empty bunk** card for each recruit who hasn't joined (2.6): *"Empty bunk: survivors may be found along the way."* Tapping it explains: *"Crew can join at a sector event, usually when your crew is short-handed. Up to 6 aboard."* | Studies the crew before choosing |
| **Settings** | **Sound effects** on or off (on by default); **Show screen tips again** (2.2); **Replay the introduction** (the six onboarding pages again, back to Settings after); **Abandon run** (asks *"This ends the run."*; the run is discarded without a Crew Log, and the Bridge offers a new run). The AI switch (3.5) is added here with F33 | Replays the introduction, or gives up a run |

**Sound** (effects only, no music; Settings turns it off): a soft click for Recall, Rest and New run; an engine rush at launch; two bell notes when a shuttle is home; on opening a report, a rising triad when the crew got through, two grating notes after a failed check, or a low fading chord after a death; a two-tone alarm when the storm comes within the hour; a charging sweep at the jump; and a slow fanfare at Haven or falling notes when the run is lost. Every sound is synthesized by `tools/generate_sounds.py` in the game folder, so no recordings are used.

### 2.4 Player Actions

| Action | Outcome | Decision it creates |
|---|---|---|
| **Scan / Deep Scan** | 4 planets per sector; each Deep Scan adds 2 more and moves the storm 1 hour (only with every shuttle home) | Is another option worth an hour of storm? |
| **Dispatch** | Launches a shuttle with 1–3 crew, a leader and an order | Who goes, who leads, what to prioritize |
| **Collect** | Applies the report's cargo, injuries, memories and relationship changes | What did the crew show about themselves? |
| **Recall** | The shuttle turns back as if the crew had aborted at their next hazard (A.9) | Cut a mission short to save time |
| **Rest** | Ship time jumps to the next injured crew member's recovery (only with every shuttle home) | Heal now, at a cost in storm time? |
| **Choose an event option** | Applies the option's listed effects (A.10) | Resources vs. storm time vs. crew |
| **Upgrade** | Buys one of 3 modules with ore | Which advantage first? |
| **Jump** | Spends fuel and moves to the next sector (needs every shuttle home) | Leave now, or gather more first? |

Every action is a button or a choice from a list; **the player never types text**. This keeps the game quick to play one-handed, and it means nothing the player does can change what an AI agent is told (4.5).

Any action that would (or, for a launch, could) let the storm reach the ship asks for confirmation first: *"This ends the run."*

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
- The planet card shows **every hazard's category, in order** (*"Fauna → Structural"*); which hazard of that category it is (a swarm nest, say) is revealed in the report. An ⓘ on the card opens a briefing: what each category is (2.7's examples), which class handles it best, and whether crew can die there (4–5★). Dispatch shows the same briefing above the crew, and tags each crew member whose class counters one of the planet's hazards (*"Counters Fauna"*). A shuttle out on the Bridge shows its hazards' icons.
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

- **When:** any time after the tutorial while the run goes on, with shuttles out or not; buying takes no ship time. A Shuttle Bay bought with 2 shuttles out frees a third at once.
- **Each module is bought once** (Level 2 upgrades are cut, Appendix E).
- **The Fuel Refinery** counts for shuttles launched after it's bought (A.8). **The Medbay** counts for injuries from shuttles that return after it's bought (A.3); injuries already healing keep their time. Once it's bought, injured crew on the Crew and Dispatch screens read *"In the Medbay · 45m"* instead of *"Injured · 45m"*, so the player sees it at work.
- **Where:** the ore on the Bridge reads *"Ore 60 · Upgrades"* and opens the three modules with their costs and **Buy** (or *Installed*, or how much more ore is needed). It's marked when the ore pays for a module not yet bought, and the Next step card adds *"You also have the ore for a ship upgrade."*

### 2.13 End of Run

- **Win:** ship time taken, crew alive, crew lost, and a **Crew Log** showing each crew member's strongest memory, such as *"Lin: hurt at the acid storm because Okafor pushed deeper."*
- **Loss:** the cause (storm or crew lost), the Crew Log, and a **New Run** button.
- **Crew lost** means no living crew member is left. If the storm reaches the ship at the same time, the cause shown is the storm.
- **Crew alive** and **crew lost** list names (counts can be shown too).
- **The Crew Log** lists the living crew; those who died appear under "crew lost". A crew member's **strongest memory** is the most recent one that formed strong, even if it has since faded, otherwise the most recent memory. Someone with no memories gets an entry without a line.

### 2.14 World and Tone

**World**

**W1.** The Captain and a human working crew flee the advancing void storm aboard a utility ship, gathering supplies to reach Haven. The roster is four starting crew plus two possible recruits. After rescue, do not mention the other miners again; no passenger system is added.

**W2.** The crew understand the void storm as an energy-seeking phenomenon (2.10). Its origin and awareness are unknown; “hunts” does not establish intent. Ships it catches go silent and are presumed destroyed. No survivors return.

**W3.** Haven is a human refuge in Sector 5, sheltered by natural interference that disperses the storm. Arrival wins the run; no hidden threat or further objective undermines its safety.

**W4.** Other humans include miners, medical crews and freighter crews. Wrecks, refineries and beacons are human-built. Nonhuman life is nonsapient planet fauna. No speaking aliens, named factions or hostile ships.

**W5.** Sectors 1–4 use numbers; Sector 5 is Haven. Planets have no proper names; identify them by resource and danger rating.

**W6.** Use **Wayfarer** or “the ship”; never “the Wayfarer” or a registration prefix. Shuttles use “Shuttle 1”, “Shuttle 2”, “Shuttle 3”.

**W7.** Technology is worn, industrial and repairable: patched hulls, mechanical tools, noisy drives. No magic, sentient ship computer or technology that bypasses resource, time or death rules.

**W8.** Use only these facts, GDD content included in this build and supplied run data. Unspecified histories, politics and backgrounds stay unspecified. Sensory detail may illustrate existing hazards, events, the ship and shuttles. It never adds rooms aboard beyond those the GDD names, and never invents people, memories, encounters, causes, outcomes or mechanics. In hazard text, sensory detail means what the hazard itself looks, sounds and moves like (dust, rock, jets, the swarm), never objects, terrain features, mechanisms, causes or tactics the GDD doesn't name. A failed Opportunity hazard line names no cause: in its own words, never "went wrong", it says the attempt failed, the crew member was hurt, and the crew came home with what they had. Appendix E remains outside this build.

**W9.** Only planet hazards injure or kill individual crew during play, except E4's listed refinery injury. Storm capture ends the entire run; never remove one crewmate “to the void”.

**W10.** Upgrades (Shuttle Bay, Fuel Refinery, Medbay) exist only once bought (2.12). Fixed text never assumes an upgrade, or any particular crew member, is aboard.

**Crew**

**C1.** Pronouns: Reyes **she/her**; Okafor **he/him**; Lin **she/her**; Vasquez **he/him**; Kade **they/them**; Mira **she/her**. Names establish no accents, ethnicity or biography.

**C2.** Crew address the player as **Captain**. Assign the Captain no personal name, gender or backstory.

**C3.** Tomas was Okafor's previous Pilot, killed at a cave-in after Okafor pushed deeper (2.2, 2.6). Nothing else is established; use Tomas's name, without inventing pronouns or history.

**C4.** Kade is the stranded miners' pilot. Mira is a medic from the wrecked medical frigate. The wreck's cause is unknown; never assign one, including the storm.

**C5.** The causes of all wrecks and derelicts are unknown; never assign one, including the storm. In E1 and E2, the fate of anyone not rescued stays unstated.

**Tone**

**T1.** **Tense, not frantic. Humane, not sentimental. Bleak, not hopeless.**

**T2.** State injuries and deaths plainly; no gore, torture, lingering suffering, profanity or slurs. Humor is brief, dry and about equipment or logistics; never mock injury, death or grief.

**T3.** The five line tones are **blunt** (direct choice), **wry** (dry understatement), **anxious** (immediate risk), **warm** (practical care), and **haunted** (remembered loss or guilt). Haunted is reserved for **memory quotes**: crew dialogue explicitly recalling a supplied memory. Tone never changes allowed actions or adds facts.

**T4.** Voice references:

| Verdict | Line | Reason |
|---|---|---|
| Right | “Deeper. We need this.” | Blunt; a concrete decision. |
| Right | “Not again. Not like Tomas.” | Haunted; recalls Okafor's supplied memory. |
| Right | “Reyes was killed at the swarm nest.” | Neutral narration; plain, past tense. |
| Right | “The cargo pod stayed out of reach. Reyes was hurt in the attempt, and the shuttle left with what it already carried.” | A failed Opportunity hazard (W8): the outcome, not a mechanism; the hurt is stated plainly. |
| Wrong | “LOL, epic loot, Captain!” | Internet slang and exaggerated excitement. |
| Wrong | “The storm demands a sacrifice.” | Invents intent and supernatural lore. |
| Wrong | “The pod's hatch jammed and crushed Reyes's hand.” | Invents a mechanism and an injury detail the GDD doesn't name (W8). |

**Game text**

**G1.** Hazard, event and report narration is a neutral operational report, assembled from templates. Record observations and supplied state, never invented thoughts. Attribute crew dialogue and Crew screen memory lines.

**G2.** Neutral narration uses third person: present tense for setups and live status, past tense for resolved outcomes. Dialogue, first-person memories, buttons and fixed notices such as “Okafor will remember this” keep their required forms.

**G3.** Character limits, including spaces and punctuation, counted in Unicode code points (an emoji counts as one): all crew quotes, including **memory quotes: 80**; Crew screen **memory lines: 120**; end-of-run **Crew Log lines** (2.13), not counting the name and colon the game adds: **120**; each hazard setup or outcome summary: **160**; event introduction: **240**; choice label: **60**; post-choice event result line: **160**; onboarding page title: **45**; onboarding page text: **160**. Keep effects, tags and required outcome fields separate; never omit them to meet prose limits.

**G4.** Use US spelling and the GDD's labels and hazard names. Say **shuttle**, **fuel**, **ore**, **jump** and **void storm**; never “dropship”, “credits”, “mana” or “loot”.

**G5.** Hazard text is shown whoever is aboard. It may mention generic work gear (suits, lamps, tools, drills, the shuttle), but no weapons and nothing only one class would do.

**G6.** Event result lines say what happened in words, without numbers; the game shows the effects beside them. Describe storm timing as the storm's arrival moving sooner or later, never as the storm arriving.

---

## 3. AI Architecture

The game has **one AI agent**, the Crew Agent, which creates the game's defining moment (1.1). Everything else is done by rules, because rules can do it reliably.

**Rules decide** what each crew member is allowed to do, whether a hazard is survived, what it pays, how long the mission takes, which hazards appear, and what gets remembered. **The Crew Agent decides** which allowed action a crew member takes, and what they say about it. It never changes numbers directly.

### 3.1 The Agent and the Rules

| | Role | What the player sees |
|---|---|---|
| **Crew Agent** | Decides what one crew member does when a mission goes wrong, in character and shaped by their memories. One agent type, called once per crew member at each hazard | Each crew member's vote and quote in every report, and its effect on cargo, injuries and return time |

**Done by rules, not agents:**

| System | Why rules |
|---|---|
| Allowed actions | Keeps crew in character unless a strong memory applies (3.2) |
| Hazard selection and planet generation | Simple checks on structured data (A.6) |
| Sector events | 6 written events are enough for 3 events per run (A.10) |
| Memory creation and fading | The Crew Agent depends on memories, so they must be reliable and testable (3.3) |
| Cargo, time and reports | Fixed formulas (A.8) and report templates |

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

### 3.4 How the Parts Fit Together

1. **Player** scans a new sector. **Rules** choose each planet's hazards, planting situations where strong memories apply.
2. **Player** picks crew, a leader and an order, then launches.
3. For each hazard, **rules** work out each crew member's allowed actions, and the **Crew Agent** votes for each of them, without them seeing each other's votes.
4. **Rules** apply the leader's decision, check whether the hazard is survived, and calculate cargo and time. Step 3 repeats for the next hazard if the mission continues.
5. **Rules** seal the outcome until the shuttle's return time.
6. When the shuttle returns, **rules** apply cargo, injuries, memories and relationship changes, and build the report from templates and the crew's quotes.
7. **Player** reads the report.

The new memories from step 6 feed into steps 1 and 3 for every mission after this one.

### 3.5 The Game Without the AI Layer

The version without AI (1.4) replaces the Crew Agent with rules: the trait's usual choice, plus one fixed reaction for each strong memory when it applies (A.5), with a fixed quote for each crew member's actions and memory types, written with the content tools (4.9). When a strong memory drives the vote and several of its type apply, the quote recalls the most recent one; a missing quote is replaced by its plain default (4.9).

Because the fallback rules also react to strong memories, **a crew member's story stays consistent during an AI outage.** A traumatized Okafor doesn't suddenly turn Reckless again because the AI is unavailable. This version is used three ways:
1. It's the first playable build, and the build used for the slice test (4.7).
2. It's the engine of the Balance Simulator (4.8).
3. It takes over if the AI is unavailable. Those missions show a **"Comms static"** icon.

**How the AI layer is attached:** Crew decisions sit behind one interface, `CrewDecider`, with two implementations: the rules version and the Crew Agent. Both return the same data type and receive the same allowed actions, so the rules engine works identically with either. A single configuration setting turns the AI on or off, and every agent call is wrapped so any failure falls back to the rules for that decision only. Each decision carries a **fallback flag** saying whether the rules made it; the sealed mission keeps it per vote, and the report's `usedFallback` (B.5) is true if any vote used it (built with F33).

---

## 4. Technical Strategy

### 4.1 Built Around One Moment

The technical plan is designed around making the game's defining moment (1.1) work: **a crew member acts against their personality because of a memory, and says why.** These conditions must all be true:

| For this moment to work… | How | How we test it |
|---|---|---|
| Crew act **in character** unless a memory applies | Only in-character actions are allowed unless a strong memory applies (3.2) | Guaranteed by the allowed-action list; variation within in-character choices measured (4.7) |
| A strong memory **changes the decision** | Structured memories with an "applies now" flag in the input (Appendix B) | Paired tests with and without the memory (4.7) |
| The quote **names the memory** | The prompt requires it when a memory changed the vote | Checked in the paired tests (4.7) |
| It happens **early and often enough**, but stays a surprise | Okafor's backstory; hazards planted where memories apply; memories fade after the next sector | First change by the end of Sector 2 in ≥80% of runs; 2–5 per run (4.8) |
| Players **notice and understand** it | "Acted against type" tag; a report line when a strong memory forms; the Crew Log | Playable slice test with players (4.7) |
| It **never breaks the game** | Stop-reason check, structured output, reply checking, memory-aware fallback (4.6) | ≥98% of decisions made by AI (4.4) |
| The player **never waits** | Calls start at launch; one 30-second deadline per mission (4.4) | Report ready before the shuttle returns |
| It's **affordable** | Haiku 5.5 with thinking off; a daily attempt budget (4.2, 4.3) | About $0.01 per run (4.3) |

### 4.2 Agents

**There are 4 agent types: 1 runs in the game, 3 help build it.** The Crew Agent is a single agent type, called once for each crew member at each hazard. The Builder proposes the order of work from the feature checklist (Appendix F); the developer approves each task and reviews every commit. The content tools that write the game's fixed text are described separately (4.9); they never run in the game.

| Agent | Input | Output and format | Done when |
|---|---|---|---|
| **Crew Agent** (in the game, Claude Haiku 5.5) | One crew member's situation at one hazard: the input contract in B.1 | **JSON**, schema in B.3: `action` (one of the allowed actions for this call), `protect` (a crewmate's name or `null`), `reason` (in-character quote, ≤ 80 characters) | The reply passes the stage 6–7 checks (4.6) within the mission's 30-second deadline |
| **Builder** (development, Python agent on the Claude API, Claude Opus 5.5) | The feature checklist (Appendix F) and the codebase; it picks the next missing feature and loads the GDD sections that feature cites | **Kotlin source and unit tests (kotlin.test)**, committed as one Git commit per task, titled with the section it implements (e.g. *"A.9 Recall keeps resolved hazards"*) | All tests pass and the developer has reviewed the diff |
| **Evaluator** (development, Claude Code) | A Crew Agent prompt version and the 20 test scenarios (`eval/scenarios.json`) | **`eval/results-vN.json`** (one record per call: scenario ID, with or without memory, action, quote, stop reason, pass) and **`eval/report-vN.md`** (one row per test: pass mark, result, pass/fail) | All 4 pass marks in 4.7 are met, or the report lists each failing scenario |
| **Balance Simulator** (development, Claude Code) | The rules module and the tuning values file (`balance/values.json`) | **`balance/runs-<date>.csv`** (one row per run: result, cause, sectors reached, crew alive, deaths, memory-driven changes, downtime %) and **`balance/summary-<date>.md`** (each 4.8 metric against its target, plus up to 3 proposed value changes) | Every 4.8 target is met, or the summary proposes a change for each miss |

**The developer stays in control:** they approve each task the Builder proposes and review every Builder commit, approve every prompt change after reading the Evaluator's report, and approve every tuning change the Balance Simulator proposes. The Evaluator and Balance Simulator run under the developer's Claude Code plan. The Builder calls the Claude API with the developer's key, never the game's budget; it shows its cost after every call and stops before a per-run dollar cap. **When each is used:** Builder in Weeks 2–7, Evaluator in Weeks 4 and 6, Balance Simulator in Weeks 5–6 (Appendix C).

**Crew Agent call settings:**

| Setting | Value | Why |
|---|---|---|
| Model | `claude-haiku-5-5` | Fastest and cheapest; the decision is short and well defined |
| Thinking | Off (Haiku 5.5 allows this at effort `high` or below) | Thinking tokens are billed as output and add latency |
| Output | Structured output; the action list in the schema is built for each call from the allowed actions | The model can only choose actions the rules allow |
| Stop reason | Checked before parsing | Refusals and `max_tokens` cut-offs are exceptions to structured output; Haiku 5.5 has no server-side refusal fallback, so the fallback rules are the safety net |
| `max_tokens` | 150 | A reply is about 80 tokens; a small cap limits cost |
| Timeout | 6 s per call, within the mission's 30-second deadline and shared retry budget | Keeps a whole mission under 30 s |

**If the Crew Agent fails the tests in 4.7:** (1) improve the prompt; (2) turn on adaptive thinking at `low` effort on Haiku 5.5, estimated at +200 output tokens per call; (3) switch to `claude-sonnet-5-5` at `low` effort, at about 20× the cost per run (4.3).

### 4.3 Token Budget and Cost

**What the capstone actually costs:**

| Activity | Volume | Haiku 5.5 | If escalated to Sonnet 5.5 |
|---|---|---|---|
| Prompt test passes (4.7) | 15 passes × 280 calls | $0.50 ($0.25 with the Batch API) | $10.08 ($5.04 with the Batch API) |
| Simulated AI runs | 3 runs × 3 tuning rounds | $0.09 | $1.73 |
| Full playtest | 5 testers × 2 runs | $0.10 | $1.92 |
| **Total** | about 5.0M tokens | **under $1** | **under $15** |

The slice test runs on the rules version, so it uses no API calls. The content tools (4.9) are paid through the API on Sonnet 5.5: the content crew's two runs cost $0.38 in total, each content-pipeline run costs about $1.05–1.20 (measured over its first three runs), and a full style-guide run costs about $1 (measured: $1.01 for 113 lines).

**Per call and per run** (Anthropic list prices, October 2026: Haiku 5.5 $0.10 input / $0.50 output per million tokens; Sonnet 5.5 $2.00 / $10.00):

| Call | Input tokens | Output tokens | Cost per call | Calls per run | Cost per run |
|---|---|---|---|---|---|
| Crew Agent vote | 800 | 80 | $0.00012 | ~80 | **≈ $0.01** |

- About 70,000 tokens per run, or 3,500 per mission (about 4 votes).
- Escalation step 2 (thinking at `low`): about $0.018 per run (~2×). Step 3 (Sonnet 5.5): about $0.19 per run (~20×).

**Illustrative only: AI cost if the game were released.** This is not part of the capstone. Assumptions: list prices above; API cost only (no hosting); each active player plays the equivalent of **1 full run per day**, an upper bound, since a run lasts 1–3 days.

| Monthly AI cost (USD) | Haiku 5.5 (the plan) | Sonnet 5.5 (only if escalation step 3) |
|---|---|---|
| Per active player | $0.29 | $5.76 |
| 1,000 active players | $288 | $5,760 |
| 10,000 active players | $2,880 | $57,600 |

The daily attempt budget caps any single player at about **$0.79 per month** on Haiku, however much they play. On Haiku the AI costs about 1 cent per player per day, which is why Haiku is the target and the prompt test results (4.7) are the main cost decision.

**Cost controls:**
- **Small prompts:** a 1,000-token cap per call and exactly 5 structured memories per crew member.
- **Cheapest model that passes the tests:** Haiku 5.5 with thinking off; escalate only if 4.7 requires it.
- **Daily attempt budget:** 150 API attempts per player per day, **retries included** (a normal run uses about 80). Above it, the fallback rules take over.
- **Shared retry budget:** at most 2 retries per mission.
- **Batch API** for test passes that don't need instant results (half price).
- **No AI where rules work:** allowed actions, hazards, events, memories, cargo, time and reports are all rules.

**Checking projections against reality:** the `agent_calls` log (4.6) records real token use for every attempt. After each test round, actual tokens per run are compared with this section, and the budget is updated if they differ by more than 20%.

### 4.4 Technical Requirements and Constraints

**Requirements:**

| Area | Requirement |
|---|---|
| Device | Android 8.0 (API 26) or newer; internet connection to launch missions |
| Backend | One Ktor server on a small cloud virtual machine, SQLite, HTTPS |
| Distribution | Debug APK shared with testers through a direct download link |
| AI | Claude API account; the API key is stored only on the backend |
| Data | No personal data is collected; nothing that identifies a player is sent to Claude |

**Constraints:**

| Constraint | Limit or target | Design response |
|---|---|---|
| **Development capacity** | 1 developer, 6 build weeks, about 15 hours per week (about 90 hours in total) | Rules-first build; the slice test early in Week 3; recruits and upgrades built only if Week 5 is on schedule; a defined minimum build (1.5, Appendix C) |
| **API rate limits** | Set by the account's usage tier. Capstone peak: about 30 requests per minute (5 playtesters launching at once) | Backend queue; votes for one hazard sent together; confirm the account's real limits before AI integration begins |
| **Context window** | Model limit: 1M tokens. Our cap: **1,000 input tokens per call** (average about 800) | Every call is stateless, so nothing builds up; 5 memories per crew member; a test measures prompt size with the API's token-counting endpoint |
| **Processing latency** | **One 30-second deadline per mission**; 6 s per call; **2 retries shared by the whole mission**. Worst case: 2 hazards × (6 s + 6 s retry) = 24 s | All calls start at launch; the shortest mission is 10 minutes; no "speed up" button; votes unfinished at the deadline use the fallback rules |
| **Output size** | `max_tokens` 150; quote ≤ 80 characters | Short replies keep cost and latency low and fit the report screen |
| **Refusals and cut-offs** | No usable vote | The stop reason is checked before parsing; it counts as a failed attempt |
| **Availability** | ≥98% of crew decisions made by AI | Retries within the shared budget, then memory-aware fallback with the "Comms static" icon |
| **Cost** | 150 API attempts per player per day, retries included: at most about $0.026 per player per day | Attempts counted from the call log; above the budget, the fallback rules take over |

**Constraints that became features:**
- **Latency → missions are timers.** The AI has minutes to think, and results are revealed when the shuttle returns. The *"returning early"* alert turns a technical event into a story beat.
- **Context cap → crew remember only 5 things,** strong memories first, so they remember what matters.
- **Cost and capacity → one agent in the game, everything else rules.** This is what led to building the game around a single defining moment.

### 4.5 System Architecture

| Part | Technology | Responsibility |
|---|---|---|
| **Mobile app** | Kotlin Multiplatform + Compose Multiplatform (Android build) | Screens, countdown timers, local notifications. Holds no API key and doesn't decide outcomes |
| **Backend** | Ktor (Kotlin) + SQLite, single server | Rules engine (final say), ship time, run state, memories, relationships, all Claude API calls, reply checking, call logging |
| **Shared module** | Kotlin + kotlinx.serialization | Data models and JSON contracts used by app and backend; rules engine; safety formula (the app only previews safety %) |
| **AI** | Claude API via the official Anthropic Java SDK (called from Kotlin) | The Crew Agent |

**First playable build (staging step):** until the backend exists (F30), the rules engine runs on the phone. The game session (F37) is shared code, so it moves to the server unchanged; the app then sends `LaunchRequest`s instead of calling it directly, and the server takes the final say again. The first playable build uses the rules version for every crew decision (3.5).

Starship Dispatch doesn't use Unity or Unreal. Its "game engine" is the **Kotlin rules engine** plus the **Compose client** that renders the game state; the AI pipeline (4.6) delivers typed game objects into that engine.

- Players are identified by an anonymous device ID, which is never sent to Claude. There are no accounts.
- **The player never types text,** so nothing the player does can manipulate an agent's prompt.

### 4.6 AI Pipeline: From Game State to Game Engine

Every mission follows the same path. Each stage has a fixed input and output format, and every failure is detected and recorded rather than ignored.

| # | Stage | Input → Output | If it fails |
|---|---|---|---|
| 1 | **Trigger:** player taps Launch | Tap → `LaunchRequest` JSON (`planetId`, `crewIds`, `leaderId`, `order`). Crew IDs are the crew members' names in lowercase (`"okafor"`); planet IDs are generated for each run by sector generation (F18) | App shows "No connection"; nothing is launched |
| 2 | **Load state** | SQLite rows → `CrewContext` per crew member (applied state only; sealed results of other missions aren't visible) | Server error logged; launch rejected |
| 3 | **Prepare the vote** (rules) | `CrewContext` + hazard → allowed actions and which memories apply | Unit-tested |
| 4 | **Build prompt** | Input contract (B.1) → API request: fixed system prompt, crew state as compact JSON, output schema whose action list is the allowed actions | Prompt size checked against the 1,000-token cap |
| 5 | **AI node:** Claude Haiku 5.5 | Request → response | Timeout, API error, refusal or cut-off → retry if the shared budget and deadline allow, otherwise fallback rules |
| 6 | **Check stop reason, then parse** | Normal finish required; text → `CrewVoteDto` | Refusal, cut-off or parse error → counts as a failed attempt |
| 7 | **Check** | `CrewVoteDto` → `CrewDecision` (3.5): protected crewmate aboard, a quote that isn't blank and is ≤ 80 characters, profanity filter (whole words, any case: fuck, shit, bitch, asshole, cunt, bastard, damn, goddamn, hell, crap, piss, the same list the content checks use for 2.14 T2) | Counts as a failed attempt |
| 8 | **Resolve** (rules) | All `CrewDecision`s → hazard result (leader's decision, safety check, cargo, injury, time). Stages 3–8 repeat for the next hazard | Deterministic code with a seeded random generator, so failures reproduce in tests |
| 9 | **Seal** | Mission result → saved as pending, with the return time and the turn-back time (if early) | Transaction rolled back; mission retried |
| 10 | **Apply at return** | Pending result → cargo, injuries, deaths, memories and relationship changes become active; `MissionReport` built with its tags and memory lines | Template fallback always exists |
| 11 | **Client** | `MissionReport` JSON → Compose screens | Report cached; shown when the app reconnects |

**Data at each end of the AI node** (full contract and examples in Appendix B):

**In** (B.1, B.2): the crew member, their memories (with which apply now), who's aboard and how they feel about them, the planet and hazard, the mission so far, the order, the ship's situation, and the allowed actions.

**Out** (B.4):

```json
{
  "action": "abort",
  "protect": "Vasquez",
  "reason": "Not losing another one. Not like Reyes."
}
```

When the stop reason shows a normal finish, structured output guarantees valid JSON with an allowed action. Stage 7 checks what a schema can't, such as whether Vasquez is actually aboard.

**Recall:** each hazard is decided at the end of its part of the trip. A recall turns the shuttle back as if the crew had aborted at their next hazard: hazards already decided keep all their results (cargo, injuries, deaths, memories), and the rest of the sealed result is discarded.

**Keeping the pipeline from breaking silently:**
- **One source of truth for every JSON format:** the shared module defines `LaunchRequest`, `CrewVoteDto` and `MissionReport` once; a format change that breaks either side fails the build, not the game.
- **Contract tests:** recorded replies (valid, invalid, refused, cut off) run through stages 6–8 in unit tests.
- **Every API attempt is logged** in an `agent_calls` table: mission ID, stage reached, stop reason, latency, input and output tokens, result (`ok`, `retried`, `fallback`).
- **Failures are visible to the player:** a fallback decision shows the "Comms static" icon.

### 4.7 Prompt Evaluation and Player Testing

Because allowed actions keep crew in character unless a memory applies, the Evaluator measures two things **separately**: ordinary variation in AI choices, and changes caused by memories. Each prompt is run 10 times.

| Test | What it checks | Pass mark |
|---|---|---|
| **Consistency:** 12 scenarios, no strong memory (3 per trait) | The same situation gets the same choice | Most common choice in ≥8 of 10 runs, and it is the trait's usual action |
| **Paired memory tests:** 8 scenarios, each with and without an applying strong memory (including Okafor's backstory) | The memory changes the decision | Without: usual choice in ≥8 of 10 runs. With: the memory's action in ≥7 of 10 runs |
| **Explanation:** the same 8 paired scenarios | A memory-driven vote's quote names the crewmate or hazard | ≥7 of 10 changed votes |
| **Reliability:** all 280 calls | Normal stop reason; reply passes stage 7 | ≥98% |

**Playable slice test (Week 3, rules version):** 4 crew, Sectors 1–2 with sped-up timers, Okafor's backstory memory, and the Crew Log. Because the rules version reproduces the reversal every time, this tests whether players **notice** the change, can **explain why** it happened, and **change their next dispatch** because of it, separately from the AI. Target: at least 3 of 5 testers say yes to each.

**Full playtest (Week 6, with the Crew Agent):** asked "What was the most memorable moment?", at least 3 of 5 testers name a crew member's decision. Testers are also asked whether choosing the leader changed how they played.

### 4.8 Balance Simulation

The Balance Simulator plays 1,000 runs with the rules version, so it costs nothing in API calls. It reports:

| Metric | Target |
|---|---|
| Win rate (simple-strategy bot) | 40–60% |
| Ship time with at least one crew combination able to fly | ≥90% |
| Downtime (no one able to fly; waiting or resting) | ≤10% of ship time |
| Crew alive at the end of a run (average) | ≥3 |
| First memory-driven change by the end of Sector 2 | ≥80% of runs |
| Memory-driven changes per run | 2–5 |
| Storm within 1 sector at the final jump | 40–60% of wins |

The fallback rules always act on an applying memory, so the simulator's memory-driven counts are an **upper bound**; the paired prompt tests (4.7) measure how often the AI acts on one. If a target is missed, the first values to tune are base safety, injury duration, the chance of death, the storm's head start, and how fast bad feelings ease (Appendix A). All values in this document are starting points for this process.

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

---

## 5. What Changed and Why

### Version 1.5

Version 1.5 adds what the player sees before the tutorial, and settles questions from the Builder (ship time, the planet table's wording, crew-rule edge cases). Nothing else changes:

| # | Change | Why | Source |
|---|---|---|---|
| 1 | **2.2, 2.3:** a splash screen (a title mark) and five first-launch onboarding pages, with their text; onboarding shows once and ends on the Crew screen | The app opened straight onto a screen with no introduction | Author |
| 2 | **2.14 G3:** onboarding page titles up to 45 characters, page text up to 160 | New fixed text needs limits | Author |
| 3 | **Appendix F:** F36, splash and onboarding (tier Full: neither in the minimum build nor on the cut list, F.1) | Every feature of the build is a row | Author |
| 4 | **A.9:** ship time runs one-for-one with real time; it runs during the tutorial (only the storm holds); the storm reaches the ship only after its arrival time, not at it | The GDD didn't say | Builder questions (F16) |
| 5 | **2.5:** rewards per minute "never fall as danger rises, and rise from 3★ up" | It said they rise with danger, but 1★ and 2★ pay the same rate (2 fuel or 3 ore per minute); the wording changes, not the numbers | Builder question (F04) |
| 6 | **A.5:** when both strong memories apply, the death memory wins (Abort); protection ties go to the crewmate picked first; two Bonded crewmates: the lower-ranked one is protected; the disobedience memory keeps a Loyal crew member's protection; Cautious counts any injured crewmate | A.5 didn't settle these cases | Builder questions (F09) |
| 7 | **3.5:** the rules version's quote recalls the most recent of several applying memories of the same type | 3.5 didn't say | Builder question (F10) |
| 8 | **B.1, B.5, 4.6:** what an earlier hazard carries (name, category, decision); a recalled mission lists only decided hazards and sets `recalled`; crew IDs are lowercase names, planet IDs are generated; the full B.5 comes with F15 | B.1 and B.5 left these open | Builder questions (F10, F11) |
| 9 | **A.4:** easing counts on the run's ship clock; a pair's changes are added up before the limit, and the report shows the change applied; a failed call is a failed safety check; a dead crew member's scores are removed | A.4 didn't settle these | Builder questions (F06) |
| 10 | **A.8:** return times keep exact seconds and `minutesAway` rounds up; a recall uses the abort rules; F05's row also cites 2.12 (the Fuel Refinery) | A.8 didn't say, and F05's brief lacked 2.12 | Builder questions (F05) |
| 11 | **4.6 stage 7, 2.14 G3:** the vote check's output is `CrewDecision`; a blank quote fails; the profanity list is the content checks' list; limits count Unicode code points | 4.6 named an undefined type and left the rest open | Builder questions (F12) |
| 12 | **A.8:** a shuttle's bonuses are fixed at launch (the Engineer's +20% ore holds after an injury or death; the Fuel Refinery counts only if bought before launch) | A.8 didn't say when the bonuses are judged | Builder questions (F05) |
| 13 | **2.2, 2.3, F36:** onboarding has six pages that explain the goal, fuel, dispatching, the crew's votes, reports and memories, and ship time, each with a background illustration | The five pages didn't explain what the game is or how to play it | Author review |
| 14 | **A.2, A.3, 2.8:** Acted against type marks every memory-driven decision, whatever the order (it still replaces Disobeyed); protect ties go to crew order, an injury is redirected once; the injured crew member is picked from everyone aboard; a Medic halves the chance of death even when injured | A.2 tagged only decisions against the order, but the tutorial (2.2) expects the tag; the rest wasn't stated | Builder questions (F13) |
| 15 | **2.7, B.5:** the beacon's delay applies at return, never below storm time 0, and not after a failed push; the report gains `stormDelayMinutes` | 2.7 didn't say when or how the delay applies, and B.5 had no field for it | Builder questions (F03) |
| 16 | **2.9, 3.5:** the turn-back alert comes halfway through the last part of the trip; before it the countdown shows the planned duration (pushes stay sealed); a failed check at the last hazard isn't early; each decision carries a fallback flag for `usedFallback` | 2.9 didn't say when the crew turn back or what the countdown shows, and nothing recorded which votes were fallbacks | Builder questions (F14) |
| 17 | **2.3:** the Crew screen shows class and trait as icons with explanatory pop-ups, rank as small ships (not stars, which mean planet danger), and memories in a closed-by-default section whose header marks strong ones | Class · trait · rank as text didn't explain what they mean; the memories made every card long | Author review |
| 18 | **B.5:** the full mission report: each hazard's category, result, safety % and cargo; injuries and deaths with recovery time; the shape of a new strong memory | B.5 was abbreviated until F15 | Author (drafted with Claude, approved) |
| 19 | **A.7, A.3, B.5:** the disobedience memory needs the injury at the same hazard; both strong memories can form together; Big haul counts the cargo brought back and records no hazard; the order memories are added in; the Medbay counts at return; a dead crew member's relationship changes aren't reported | A.7 and A.3 didn't settle these cases | Builder questions (F15) |
| 20 | **A.9:** no jump once the storm has reached the ship; jumping is locked during the tutorial; a jump eases relationships together with the ship's move | A.9 didn't say | Builder questions (F17) |
| 21 | **A.6:** 4 planets per sector, danger and resource drawn at random; how the fuel guarantee is met (Sector 1: 3+ fuel planets); the rules' order; no hazard twice in a batch; Medics and rule 3; too few Deep Scan slots | A.6 didn't settle these, and Sector 1 can't meet the guarantee with 2 fuel planets | Builder questions (F18) |
| 22 | **2.13:** "crew lost" means no living crew; the storm wins a tie; names for crew alive and lost; the Crew Log lists the living, and a crew member's strongest memory is the most recent one that formed strong, even after fading | 2.13 didn't define these | Builder questions (F24) |
| 23 | **A.9:** the instant ship time of Deep Scan and Rest runs injury timers and relationship easing; one Rest recovers everyone due at that moment | A.9 didn't say | Builder questions (F19) |
| 24 | **A.9, B.5:** recall at a part's end counts the hazard as decided; a late recall brings the shuttle home at once; no recall after the crew turned back; a recalled report is `returnedEarly`; nothing can be done once the storm has reached the ship | A.9 didn't say | Builder questions (F20) |
| 25 | **A.9:** only the tutorial missions can launch during the tutorial; the launch warning ignores a possible beacon delay | A.9 didn't say | Builder questions (F21) |
| 26 | **2.2, A.9:** tutorial mission 1 meets a radiation spike, mission 2 is "Your call"; mission 2 after mission 1; the tutorial planets leave with it; the rules version fills what the script doesn't give | 2.2 didn't name the hazard or the order, and A.9 didn't settle the rest | Builder questions (F22) |
| 27 | **4.5, Appendix F:** the first playable build runs the rules on the phone until the backend (F30); a new row F37, the game session | A playable build before the server | Author (Phase B plan, approved) |
| 28 | **4.9:** the content files' formats, copied from the files the content pipeline writes; a missing crew quote falls back to the action line, then the action's name | F23 couldn't be built without them (it failed twice and asked about the formats) | Builder questions (F23), user's decision |
| 29 | **2.3:** the navigation: a bottom bar (Bridge, Scan, Crew), Dispatch from Scan, the Mission Report from the Bridge, the tutorial launched from the Bridge | The screens needed a way between them | Author (Phase C plan, approved) |
| 30 | **2.2, 2.3:** the splash shows the game's name under the title mark, for at least 1.5 seconds; onboarding ends on the Bridge, as the navigation (row 29) already had it | The title mark alone didn't say what the app was; 2.2 still said the Crew screen | Author |
| 31 | **2.3, 2.6:** crew portraits (helmeted line drawings, the class shown by one detail); crew cards show a status line and coloured edge while injured or out | The Crew screen showed initials, and not who was available | Author |
| 32 | **2.3, 2.6, Appendix F:** empty bunks on the Crew screen hint at the recruits without promising them (built with F29) | Players couldn't know crew can join, but recruits only come when the crew is short-handed | Author |
| 33 | **2.3, Appendix F:** a Settings screen from the Bridge: replay onboarding, abandon run; the AI switch joins it with F33. New row F38 | There was no way to see the introduction again or give up a run | Author |
| 34 | **2.14 T4:** two voice references for a failed Opportunity hazard: a right line that names no cause, and a wrong one that invents a mechanism | The three failed Opportunity lines all copied the W8 ruling's "went wrong" and read flat; the instructor's assignment 6 feedback asked for a voiced reference line | Author |
| 35 | **2.3:** Scan during the tutorial: a card with the next step and a way to the Bridge, a lock on each planet, and a message when one is tapped | The planets were disabled with only a small banner, so Scan looked broken | Author |
| 36 | **2.14 W8:** a failed Opportunity hazard line says the attempt failed in its own words, never "went wrong" | The three lines kept copying the ruling's own "went wrong", and the Evaluator passed them (rerun of 2026-11-29) | Author |
| 37 | **2.3:** the Bridge's storm, fuel and shuttle gauges, the jump animation and the full-screen ending; sound effects (effects only, no music), with a switch in Settings | Final build polish for the capstone submission (playability and the gameplay video) | Author |
| 38 | **2.2, 2.3:** first-visit spotlight tips on each screen (Settings shows them again); the Bridge's always-on Next step card; waiting reports marked NEW, a count on the Bridge tab, and a message after filing | Playtest: nothing said a report had been read, after the tutorial nothing said where to go, and first-time players needed each screen explained | Author |
| 39 | **2.3:** the look: deep space with a faint nebula behind every screen; cards as worn metal console panels; Scan cards show a drawn planet (amber fuel, blue-grey ore, bigger with danger, surface from the first hazard, a ring at 4–5★); report hazards get a header in their category's colour with its icon and a faint pattern. The jump lasts 3.4 s, seen from behind the ship as it pulls away into the stars | Playtest: the screens looked sterile, and the jump was too quick | Author |
| 40 | **2.12, 2.3:** upgrades built (F28): bought any time after the tutorial, shuttles out or not; the Medbay only for injuries from later returns; bought from the ore on the Bridge, with a hint when one is affordable | Playtest: a first-time player couldn't tell what ore was for; the Builder's F28 questions | Author |
| 41 | **2.2, 2.3:** the splash and onboarding sit on the same space as the other screens; planet cards (Scan, Dispatch) and shuttles out (Bridge) show their planet's horizon in its resource's colour; crew cards show their class's pattern: flight lines (Pilot), armour plates (Soldier), a blueprint and cog (Engineer), a heartbeat and cross (Medic) | Playtest: onboarding kept the old flat background; cards should look like what they are | Author |
| 42 | **2.12, 2.3:** with the Medbay, injured crew show *"In the Medbay"* on the Crew and Dispatch screens | Playtest: once bought, nothing showed the Medbay working | Author |
| 43 | **2.5, 2.3:** every hazard's category shown up front, not only the first; a hazard briefing (ⓘ on Scan cards, a panel on Dispatch); "Counters …" tags on Dispatch's crew; hazard icons on shuttles out | Playtest: "2 hazards" said nothing useful to a first-time player | Author |
| 44 | **A.5:** when the death memory applies to a Loyal crew member with a Bonded crewmate aboard, they protect the lowest-ranked crewmate (the memory wins) | The Builder's F07 question (run 25) | Author |
| 45 | **2.2, 2.3:** onboarding page 1 reads "You are Wayfarer's captain…"; Settings says "Replay the introduction"; report relationship changes say "trusts more / less"; "Every shuttle is out" (3 with the Shuttle Bay) | A text review before submission: "You captain" read as a typo, jargon, and "Both shuttles" was wrong with the Shuttle Bay | Author |

### Version 1.4

Version 1.4 settles three questions the style-guide agent (assignment 6) found while it enforced 2.14 on the game's fixed text, and adds the agent to the content tools. Nothing else changes:

| # | Change | Why | Source |
|---|---|---|---|
| 1 | **2.14 W8:** in hazard text, sensory detail means what the hazard itself looks, sounds and moves like; never objects, terrain features, mechanisms, causes or tactics the GDD doesn't name | The Evaluator read "use only these facts" as "no detail at all" and flattened good lines; it asked five times where illustration ends and invention begins | Style-guide agent, run 1 |
| 2 | **2.14 W8:** a failed Opportunity hazard line names no cause | 2.7 gives Opportunity hazards no failure mechanism, so every cause a writer gives is invented; the loop escalated two such lines | Style-guide agent, run 2 escalations |
| 3 | **2.14 G3:** Crew Log lines (2.13) are limited to 120 characters, not counting the name and colon | G3 listed no limit for them | Style-guide agent |
| 4 | **4.9, 1.6, 4.3:** the style-guide loop is a content tool; `memory-lines.json` exists, with a Crew screen and a Crew Log template for each memory type; the loop's cost | 4.9 still called the memory lines planned, and the Crew Log template unwritten | Style-guide agent |

### Version 1.3

Version 1.3 gives the Builder (4.2) a list of required features to check the codebase against, and settles how cargo bonuses apply. No values change:

| # | Change | Why | Source |
|---|---|---|---|
| 1 | **Appendix F:** every feature of this build with an ID, the sections it implements, its dependencies, its tier and the test that marks it done | The Builder finds what's missing by comparing the codebase with this list, and orders the work by dependencies and tier | Assignment 5 (goal-oriented Builder) |
| 2 | **4.2:** the Builder proposes the order of work from Appendix F and the developer approves each task; it is now a Python agent on the Claude API (Claude Opus 5.5) with a per-run dollar cap | The Builder now decides what to build next; the developer keeps the final say | Assignment 5 |
| 3 | **A.8, 2.6, 2.12:** the Engineer's +20% ore and the Fuel Refinery's +20% fuel apply to each hazard's share; every multiplier rounds down once per hazard | The bonuses' timing and rounding weren't defined | Feature checklist review |
| 4 | **A.7:** "a crewmate aboard" means any other crew member; when all 5 memories are strong, a new normal memory isn't kept | The A.7 limit rule could remove a live strong memory for a minor one, against 3.3's "strong ones kept first" | Builder questions (F08) |
| 5 | **4.9:** Crew screen memory lines are first-person fixed text written by the content pipeline (`memory-lines.json`, planned) | 3.3 gave only examples, in mixed forms | Builder question (F08) |

### Version 1.2

Version 1.2 answers four questions the content pipeline's agents raised instead of inventing an answer (4.9). No rule or value changes:

| # | Change | Why | Source |
|---|---|---|---|
| 1 | **W8:** sensory detail may also illustrate events, the ship and shuttles, but adds no rooms aboard beyond those the GDD names | Event text needs atmosphere; agents invented a "mess hall" and "the bridge" | Critic open question |
| 2 | **W10:** upgrades exist only once bought; fixed text never assumes an upgrade or a crew member is aboard | Lines assumed a Medbay and "Wayfarer's medics" | Critic open question |
| 3 | **G5:** hazard text may mention generic work gear, but no weapons or class-specific actions | The same hazard line is shown whoever is aboard | Critic open question |
| 4 | **G6:** event result lines give no numbers, and storm timing is the arrival moving, never the storm arriving | The game shows the effects beside the result, values will change in balancing (4.8), and "the storm arrived 1h sooner" read as if it had arrived | Report Writer and Critic open questions |
| 5 | The content pipeline's measured cost per run (4.3) | It was an estimate in v1.1 | Content pipeline runs |

### Version 1.1

Version 1.1 builds on v1.0 without changing any rule or value:

| # | Change | Why | Source |
|---|---|---|---|
| 1 | **World and Tone (2.14):** the world, the crew's pronouns, tone rules, the voice of game text, and character limits | The content tools need the author's world to write from; without it they fall back on generic science fiction | Author; content-pipeline assignment |
| 2 | Every agent and its output format (1.6), and the minimum shippable build (1.5), are now in Section 1 | "Surface all four dev agents and their output formats in the main body, and state the minimum shippable build there too" | Instructor feedback on v1.0 |
| 3 | **Content tools (4.9)** that write the fixed crew quotes, hazard text and event text, and their API cost (4.3) | They are now part of how the game is built | Author |
| 4 | Fixed quotes name the crewmate a memory is about (1.4, 3.5); an event shows a result line after a choice (2.11) | Matches the text the content tools write and the limits in 2.14 G3 | Author |
| 5 | US spelling throughout; "Shuttle 2" capitalized | Consistency with 2.14 (G4, W6) | Author |

### Version 1.0

Version 1.0 revises v0.1 using three sources:

| Source | What it contributed |
|---|---|
| **Agent stress test** | Six Claude subagents (Exploit Hunter, Narrative Consistency, Pacing & Flow, the Explorer, the Casual Player, Scope & Clarity Auditor) reviewed v0.1 as submitted: 60 findings, merged into 36 issues and triaged by the author (Appendix D) |
| **Instructor feedback on v0.1** | "Surface the dev agents more and frame the scale projections so they can't be misread." |
| **Author's decisions** | What to cut, what to bring into scope, and which findings to reject |

**Main changes:**

| # | Change | Why | Source |
|---|---|---|---|
| 1 | **7 agent types → 4**, each with input, output format and done criterion (4.2). Narrator agent removed; planning done by the developer | The "5+ agent types" red flag; development agents were described by role, not output | Scope Auditor, instructor |
| 2 | Development agents get their own place in 4.2, the At a Glance table and the schedule | They were hard to find | Instructor, Scope Auditor |
| 3 | The cost section leads with the real capstone cost; release projections are labeled illustrative, with assumptions stated first | The projections could be read as a launch plan | Instructor, Scope Auditor |
| 4 | **Cut from the design** and moved to a short wishlist (Appendix E): Rift Expansion, Narrator, Level 2 upgrades | Scope creep; "cut the wishes" | Scope Auditor, author |
| 5 | Schedule rebalanced: slice test early in Week 3 on the rules version; capacity, hosting and distribution stated; earlier cuts; a minimum build (Appendix C) | Weeks 2–3 held about three weeks of work | Scope Auditor |
| 6 | Memories follow the decision actually carried out; each strong memory adds only its own action; one fading rule | Overruled crew learned the opposite lesson; an exploit created an "obedient" leader | Explorer, Narrative, Exploit Hunter |
| 7 | Protecting by aborting now **shields** the crewmate (+1 trust) | The defining moment slowly turned the crew against Okafor | Narrative, Explorer, Casual Player |
| 8 | Okafor's **backstory memory**, shown in the tutorial's second mission | The defining moment appeared in about 1 in 5 runs, mostly on day 2 | Pacing, Exploit Hunter, Casual Player |
| 9 | Reports mark **"acted against type"** and show **"will remember this"** when a strong memory forms | The moment read as disobedience and a failed mission | Casual Player |
| 10 | Exact rules for crew size and solo flights, recall timing, Rest and Deep Scan, Opportunity hazards, all 6 events, danger by sector, hazard repeats | Undefined outcomes and softlocks | Explorer, Exploit Hunter, Scope Auditor |
| 11 | **The player chooses the shuttle leader** | Okafor always led and Lin never could, so orders and votes rarely mattered | Pacing, Narrative |
| 12 | Starting values retuned: safety 70%, rewards rise with danger, bad feelings ease over time, the storm starts closer, cheaper single-level upgrades | Failure was the default, low-star planets dominated, relationships only went down | Pacing, Exploit Hunter |
| 13 | Errors fixed: the Sector 3 scene contradicted the rules; Appendix B used the wrong jump cost; the v0.1 PDF's core-loop text pointed to the wrong section | Consistency | Narrative, author |

**Not changed, with reasons:**
- **Carry-over between runs** (Casual Player): meta-progression is beyond a 6-week solo build, and every run already ends with the Crew Log.
- **Onboarding tips and a guided post-jump flow** (Casual Player): UI polish for the build phase, not design specification.
- **Exact balance numbers** (Pacing, Exploit Hunter): set by the Balance Simulator (4.8); this document gives starting values.

---

## Appendix A — Rules Reference

### A.1 Safety Check

```
Safety = 70%
       + 20% if a crew member who counters the hazard is aboard
       + 5% × leader's Rank
       + 5% if a Bonded pair is aboard
       − 8% × danger stars (+1 star if no Pilot is aboard)
       − 10% if the crew push deeper
       − 10% on a solo flight
Limited to 10%–95%. Opportunity hazards: no check when proceeding.
```

**Examples:**
- Okafor (leader, Rank 3) and Lin, 3★ ore planet, acid storm (Environmental), no Pilot: 70 + 0 + 15 − 24 − 8 = **53%**; pushing deeper: **43%**.
- Okafor (leader) and Vasquez, 4★ fuel planet, territorial beast (Fauna, Okafor counters it), no Pilot: 70 + 20 + 15 − 32 − 8 = **65%**; pushing deeper: **55%**.
- Okafor (leader) and Reyes, 4★, Fauna hazard: **73%** per hazard, about 53% to pass both; pushing at both: 63% each, about 40%.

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

### A.4 Relationships

Each crew member has a score from −3 to +3 toward every other crew member, starting at 0. Changes apply when the shuttle returns.

| Event | Change |
|---|---|
| Mission together with at least one hazard passed and no injury | +1 |
| Protected by them (they took my injury) | +2 toward them |
| Shielded by them (they aborted to protect me) | +1 toward them |
| Overruled by the leader, and the leader's call then failed | −1 toward the leader (at most once per mission) |
| Injured after the crew pushed deeper and I voted otherwise | −1 toward the leader |
| Every 3 hours of ship time | Negative scores move 1 step toward 0 |
| Each jump | All scores move 1 step toward 0 |

States: **Bonded** (both scores +2 or higher) · **Strained** (either score −1) · **Distrust** (either score −2 or lower: they refuse to fly together).

- **"Every 3 hours"** counts on the run's ship clock: at each 3-hour mark (3h, 6h, 9h…), every negative score moves one step toward 0.
- **A mission's changes** to one pair are added up first, then the score is kept within −3 to +3. The report (B.5) shows the change actually applied, so a pair already at +3 shows none.
- **The leader's call failed** means its safety check failed (2.9).
- **A crew member who dies** leaves the table: their scores toward others, and others' toward them, are removed. A recruit starts at 0 toward everyone.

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
- **Protection:** one crewmate per vote. The lowest-ranked crewmate aboard, with a tie going to the one picked first for the shuttle. A Loyal crew member with two Bonded crewmates aboard protects the lower-ranked one, by the same rule. When the disobedience memory changes a Loyal crew member's action, they still protect their Bonded crewmate. When the death memory (`CREWMATE_DIED_AFTER_MY_DECISION`) applies, it wins: a Loyal crew member protects the lowest-ranked crewmate aboard, even with a Bonded crewmate aboard.
- **"A crewmate is injured on the ship"** (Cautious) means any other crew member injured on Wayfarer: B.1's `injuredOnShip`.

### A.6 Planets and Hazard Selection

- **Danger by sector:** Sector 1: 1–3★ · Sector 2: 2–4★ · Sectors 3–4: 3–5★.
- **Planets:** each sector shows 4 (2.1); each planet's danger and resource are drawn at random within the sector's range. The 2 tutorial planets are extra, outside Sector 1's four (A.9).
- **Fuel guarantee:** each sector's first 4 planets include at least 2 fuel planets whose combined listed fuel is at least 1.5× the next jump cost. Each Deep Scan reveals 2 planets, at least one of them fuel. When the draw falls short, ore planets among the four become fuel planets, then the lowest fuel planet's danger rises, until the guarantee is met. In Sector 1 (at most 3★, 90 fuel each) that always means at least 3 fuel planets.
- **Hazards:** any of the 12 can appear at any danger level; danger changes the safety check, not the hazard list. When choosing hazards for a sector or a Deep Scan:
  1. No hazard repeats in a sector until all 12 have appeared there.
  2. For each strong memory a living crew member holds, at least one planet has a hazard of that memory's category.
  3. If any crew member is injured or in a Distrust pair, at least one planet's first hazard is countered by that crew member's class.
  4. All other hazards are random.

  The rules apply in this order: a later rule is met only as far as the earlier ones allow. No hazard appears twice in one sector or Deep Scan batch, even when a new cycle starts partway through it, so a planet's two hazards always differ. An injured Medic, or one in a Distrust pair, asks for nothing under rule 3 (Medics counter no category). When a Deep Scan has fewer hazard slots than rule 2 asks for, the categories that get one are picked at random.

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

### A.9 Ship Time, Tutorial, Recall and Jumping

- **Ship time** runs while at least one shuttle is out, one-for-one with real time (a 60-minute mission is 1 hour of ship time). Deep Scan (+1 hour) and Rest (to the next recovery) advance it instantly and are available only with every shuttle home; Rest only when someone is injured. That instant ship time counts like any other: injury timers run down (a Deep Scan can heal someone), relationships ease at each 3-hour mark (A.4), and a Rest recovers everyone whose recovery comes at that moment.
- **The storm reaches the ship** only once ship time passes its arrival: at exactly the arrival (for example, exactly 18 hours in Sector 4) the ship is still safe.
- **Confirmation:** Rest or Deep Scan that would let the storm reach the ship, and a launch whose longest possible return time (every hazard pushed) is later than the storm's arrival, ask for confirmation first. The launch check uses the arrival as it stands at launch: a storm-tracking beacon on the planet isn't counted, since the crew might not get past it. Event options that would let the storm reach the ship aren't offered (every event has a safe option).
- **Tutorial:** two scripted missions on two fixed 1★ planets outside Sector 1's four, 2 minutes each, with fixed outcomes (2.2). Deep Scan, Rest, Recall, upgrades and jumping are locked, and the storm doesn't move, until both missions are collected. Only the two tutorial missions can be launched until then, mission 2 after mission 1 is collected; Sector 1's four planets unlock after. The tutorial planets leave with the tutorial (mission 2's isn't offered again, though it aborts at its first hazard). Both missions run on the rules version: votes and quotes the script doesn't give come from it, Okafor's cave-in abort protects Lin (so she is shielded), A.8's multipliers apply to the 2 minutes (push 2.5 minutes, abort 1), and the report shows the safety chance as usual. Ship time still runs during the tutorial, so injury timers do too; only the storm holds.
- **Recall:** each hazard is decided at the end of its part of the trip. A recall turns the shuttle back as if the crew had aborted at their next hazard: decided hazards keep all their results, and the rest of the sealed result is discarded. A hazard whose part ends exactly at the recall counts as decided. If the abort rule's return time is already past, the shuttle is home at the recall moment. A shuttle whose crew already turned back on their own can't be recalled, and a recalled report has `returnedEarly: true`.
- **Once the storm has reached the ship** the run is over: no launch, recall, Deep Scan, Rest or jump.
- **Jump:** needs every shuttle home and enough fuel. Leftover fuel and ore carry over; unvisited planets are left behind. Each jump also eases every relationship score one step toward 0 (A.4), applied together with the jump. Once the storm has reached the ship the run is lost, so there's no jump.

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

---

## Appendix B — AI Pipeline Data

### B.1 Crew Agent Input Contract

| Field | Contents | Why the agent needs it |
|---|---|---|
| `crewMember` | Name, class, trait, rank | Who they are |
| `isLeader` | Whether their vote decides | A leader's choice carries more weight |
| `memories` | All 5: type, strength, whether it applies now, sector, hazard and category, crewmate, when a strong memory fades | Their history |
| `aboard` | Each crewmate: name, class, trait, rank, and this crew member's relationship score toward them | Who they're with; whether to protect someone |
| `planet` | Resource type, danger, planned duration | Greed and risk |
| `hazard` | Name, category, number (1 of 2), whether a counter class is aboard | The situation |
| `missionSoFar` | Cargo collected, and the earlier hazards: each one's name, category and the decision taken. Every earlier hazard was passed (the mission ends after an Abort or a failed check, A.8), so the decision is its result | What has already happened |
| `order` | The Captain's Order | Obedience |
| `ship` | Fuel, fuel needed for the next jump, storm distance in ship hours, crew injured on the ship | Urgency; a Cautious crew member's trigger |
| `allowedActions` | The actions the rules allow for this vote | Limits the choice; also builds the output schema |

### B.2 Example Input (Stage 4)

```json
{
  "crewMember": {
    "name": "Okafor",
    "class": "Soldier",
    "trait": "Reckless",
    "rank": 3
  },
  "isLeader": true,
  "memories": [
    {
      "type": "CREWMATE_DIED_AFTER_MY_DECISION",
      "strength": "strong",
      "appliesNow": true,
      "sector": 3,
      "hazard": "Swarm nest",
      "category": "Fauna",
      "crewmate": "Reyes",
      "strongThroughSector": 4
    },
    {
      "type": "CREWMATE_DIED_AFTER_MY_DECISION",
      "strength": "normal",
      "appliesNow": false,
      "sector": 0,
      "hazard": "Cave-in",
      "category": "Structural",
      "crewmate": "Tomas"
    }
  ],
  "aboard": [
    {
      "name": "Vasquez",
      "class": "Engineer",
      "trait": "Greedy",
      "rank": 2,
      "myRelationship": 1
    }
  ],
  "planet": {
    "resource": "fuel",
    "danger": 4,
    "plannedMinutes": 60
  },
  "hazard": {
    "name": "Territorial beast",
    "category": "Fauna",
    "number": 1,
    "of": 2,
    "counterAboard": true
  },
  "missionSoFar": {
    "cargo": 0,
    "earlierHazards": []
  },
  "order": "BRING_IT_HOME",
  "ship": {
    "fuel": 120,
    "fuelNeededToJump": 200,
    "stormShipHours": 2.5,
    "injuredOnShip": []
  },
  "allowedActions": ["push_deeper", "proceed", "abort"]
}
```

Okafor is Reckless, so normally only `push_deeper` and `proceed` are allowed. His memory of Reyes applies (a Fauna hazard with a crewmate aboard), so it adds `abort`. His backstory memory of Tomas has faded to normal.

### B.3 Output Schema (Stage 4)

Enforced by the API's structured output. The `action` list is built for each call from `allowedActions`.

```json
{
  "type": "object",
  "properties": {
    "action": {
      "type": "string",
      "enum": ["push_deeper", "proceed", "abort"]
    },
    "protect": {
      "type": ["string", "null"]
    },
    "reason": {
      "type": "string"
    }
  },
  "required": ["action", "protect", "reason"],
  "additionalProperties": false
}
```

### B.4 Crew Agent Reply (Stage 5)

```json
{
  "action": "abort",
  "protect": "Vasquez",
  "reason": "Not losing another one. Not like Reyes."
}
```

### B.5 Mission Report Sent to the App (Stage 11)

The report the app shows when a shuttle returns (2.3), built at stage 10 (F15). The example is the key moment (1.1): Okafor aborts at the first hazard of a 4★ fuel planet. **A recalled mission** (A.9) lists only the hazards the crew decided, with `recalled: true`; the hazard where the shuttle turned back isn't listed. `stormDelayMinutes` is the storm-tracking beacon's delay (2.7), 0 when it wasn't passed.

```json
{
  "missionId": "m-0412",
  "returnedEarly": true,
  "recalled": false,
  "minutesAway": 15,
  "stormDelayMinutes": 0,
  "hazards": [
    {
      "name": "Territorial beast",
      "votes": [
        {
          "crew": "Vasquez",
          "action": "push_deeper",
          "quote": "We need every drop."
        },
        {
          "crew": "Okafor",
          "action": "abort",
          "protect": "Vasquez",
          "quote": "Not losing another one. Not like Reyes."
        }
      ],
      "category": "Fauna",
      "decision": "abort",
      "decidedBy": "Okafor",
      "result": "aborted",
      "cargo": 0,
      "tags": [
        {
          "crew": "Okafor",
          "tag": "ACTED_AGAINST_TYPE",
          "memoryOf": "Reyes"
        },
        {
          "crew": "Vasquez",
          "tag": "SHIELDED"
        }
      ]
    }
  ],
  "cargo": {
    "fuel": 0
  },
  "planetStillAvailable": true,
  "relationshipChanges": [
    {
      "from": "Vasquez",
      "to": "Okafor",
      "change": 1
    }
  ],
  "injuries": [],
  "newStrongMemories": [],
  "usedFallback": false
}
```

| Field | Contents |
|---|---|
| `hazards[].category` | The hazard's category (2.7) |
| `hazards[].result` | `passed`, `failed` (a failed check) or `aborted` |
| `hazards[].safetyChance` | The A.1 chance in percent; absent when no check was made (Abort, or proceeding at an Opportunity hazard) |
| `hazards[].cargo` | This hazard's cargo (A.8); 0 unless passed |
| `injuries[]` | Each injury: `crew`, `hazard`, `protectedCrew` (who it struck first, when a protector took it; absent otherwise), `died`, and `recoversInShipMinutes` (120, or 60 with the Medbay, counted from the return; absent if they died) |

As everywhere in the contracts, a field with no value is left out rather than sent as `null` (a vote without `protect` has no `protect` key).
| `relationshipChanges[]` | Each net change in a score (A.4); changes toward or from a crew member who died are left out, since their scores leave the table |
| `newStrongMemories[]` | Each strong memory formed (the report's *"Okafor will remember this."*): `crew`, the structured `memory` (3.3: `type`, `sector`, `hazard` with its `category`, `crewmate`, `strongThroughSector`) and its Crew screen `line` (4.9) |

From the swarm nest in Sector 3 (2.2), where Okafor pushed and Reyes was killed:

```json
{
  "injuries": [
    {
      "crew": "Reyes",
      "hazard": "Swarm nest",
      "died": true
    }
  ],
  "newStrongMemories": [
    {
      "crew": "Okafor",
      "memory": {
        "type": "CREWMATE_DIED_AFTER_MY_DECISION",
        "sector": 3,
        "hazard": { "name": "Swarm nest", "category": "Fauna" },
        "crewmate": "Reyes",
        "strongThroughSector": 4
      },
      "line": "Reyes died at the swarm nest. I pushed us deeper."
    }
  ]
}
```

---

## Appendix C — Schedule (7 Weeks)

**Capacity:** 1 developer, 6 build weeks after this document, about 15 hours per week (about 90 hours in total). The development agents write most of the code; these hours cover reviewing their work, setup, deployment, playtests and debugging.

| Week | Work | Agent used | Milestone |
|---|---|---|---|
| 1 ✔ | GDD v0.1 | — | Submitted |
| 2 | Shared rules module + tests (Appendix A); Bridge, Scan, Dispatch, Report and Crew screens with sped-up timers; tutorial and Okafor's backstory | Builder | **Sectors 1–2 playable with the rules version** |
| 3 | **Slice test** (start of week) with 3–5 players on the rules version; then Ktor + SQLite backend, AI pipeline (4.6) with call logging, Crew Agent behind the AI switch | Builder | Slice test results (4.7); Crew Agent votes in the game |
| 4 | Paired prompt tests; tune the Crew Agent; escalation decision if needed | Evaluator, Builder | **Crew Agent passes all tests** |
| 5 | Sectors 3–5 and events E3–E6; balance simulation and tuning. Recruits (with E1–E2) and upgrades only if the week is on schedule | Builder, Balance Simulator | Simulator targets met |
| 6 | Backend deployed to a small cloud VM; APK shared with testers; "shuttle home" and "returning early" notifications; full playtest with 5 people; final prompt test pass | Builder, Evaluator, Balance Simulator | Feature complete; playtest done |
| 7 | Fixes from the playtest; buffer; final submission | Builder | Submitted |

**If behind schedule, cut in this order** (each frees time in Weeks 2–5). At 15 hours a week, cuts 1 and 2 are expected unless the earlier weeks go well:
1. Recruits and their 2 events (Kade, Mira)
2. Upgrades
3. Sector 5 (the run ends at the 3→4 jump)
4. The Bonded state
5. Events E4–E6

**Minimum shippable build** (also in 1.5): Sectors 1–3, the 4 starting crew, the rules version plus the Crew Agent behind the AI switch, the tutorial, and the Crew Log.

**Never cut:** the Crew Agent, the memory system and memory-aware fallback rules, the Crew Log, the AI pipeline checks and logging, the prompt tests, the ship-time storm, win/loss, and the basic "shuttle home" notification.

---

## Appendix D — Stress Test and Revision Log

**Method:** Version 0.1, exactly as submitted, was reviewed by a crew of six Claude subagents run in parallel from Claude Code. Each read the whole document from one perspective and reported up to 10 findings in the same table format (ID, issue, section, who it affects, severity, suggested fix), plus the design choices it found strong. The author merged duplicates and decided on each issue. The six raw reports are kept with the project files.

| Agent | Perspective | Findings |
|---|---|---|
| Exploit Hunter | The optimizer: rules that can be gamed or broken | 10 (5 High) |
| Narrative Consistency | Contradictions between fiction, motivation and mechanics | 10 (3 High) |
| Pacing & Flow | Challenge escalation, rewards, downtime, frustration | 10 (3 High) |
| The Explorer | Synthetic player: edge cases and undefined outcomes | 10 (3 High) |
| The Casual Player | Synthetic player: confusion, overload, missed moments | 10 (6 High) |
| Scope & Clarity Auditor | Course stress areas: scope creep, agent output formats, missing mechanics | 10 (6 High) |

**Result:** 60 findings (26 High, 29 Medium, 5 Low) → **36 issues**: 30 accepted, 3 partly accepted, 3 rejected. The "world but no game loop" red flag was not triggered; the "5+ agent types" and "agents described by role" red flags were, and are fixed (Section 5, changes 1–2).

| ID | Issue | Decision | Where |
|---|---|---|---|
| T1 | 7 agent types (red flag) | Accepted: 4 types | 4.2 |
| T2 | Agents described by role, not output format | Accepted | 4.2 |
| T3 | Development agents hard to find | Accepted | 1.2, 4.2, C |
| T4 | Scale projections misreadable | Accepted | 4.3 |
| T5 | Weeks 2–3 overloaded; slice test ordering | Accepted | C, 4.7 |
| T6 | Cut list frees no time; no capacity, hosting or minimum build | Accepted | 4.4, C |
| T7 | Guilt memories and Disobeyed from own vote | Accepted | 3.3, A.2, A.7 |
| T8 | Protect does nothing on Abort; protected crewmate lost trust | Accepted: "shielded" | 2.9, A.2, A.4 |
| T9 | Strong memory unlocked every action | Accepted | 3.2, A.5 |
| T10 | Fading described three ways; reversal too late to fade | Accepted | 2.6, 3.3, A.7 |
| T11 | HURT_BY_CREWMATE_PUSH canceled itself | Accepted: now a normal memory | A.7 |
| T12 | Hazard selection planted the wrong trigger | Accepted | A.6, A.7 |
| T13 | Defining moment rare and late | Accepted: Okafor's backstory | 2.2, 2.6 |
| T14 | Moment read as disobedience | Accepted | 2.3, 2.8 |
| T15 | Moment felt like a penalty | Accepted: planet stays available | 2.5, A.8 |
| T16 | Crew size and solo flights undefined | Accepted | 2.9, A.2 |
| T17 | Softlocks (no legal crew; hazards run out) | Accepted | A.4, A.6 |
| T18 | Rest and Deep Scan while shuttles are out | Accepted | 2.10, A.9 |
| T19 | Recall could erase a decided hazard | Accepted | 4.6, A.9 |
| T20 | Tutorial gaps | Accepted | 2.2, A.9 |
| T21 | Only 1 of 6 events written | Accepted | A.10 |
| T22 | Small rule gaps (Loyal default, Cautious trigger, Opportunity hazards, danger by sector) | Accepted | 2.7, A.5, A.6 |
| T23 | Failure the default; early deaths decide runs | Accepted | A.1, A.6, A.10 |
| T24 | Low-star planets dominate | Accepted | 2.5 |
| T25 | Relationships spiral down; permanent Bonded pairs | Accepted | A.4 |
| T26 | Storm pressure weak and late | Partly: starting values; final from simulator | 2.10, 4.8 |
| T27 | Level 2 upgrades and late ore are dead content | Partly: one level, cheaper; ore trade in E5 | 2.12, A.10 |
| T28 | Rank fixes the leader | Accepted: player chooses | 2.6, A.2 |
| T29 | Nothing carries over after a lost run | Rejected: beyond a 6-week solo build | Section 5 |
| T30 | Safety % unclear; death risk hidden | Accepted | 2.3 |
| T31 | Too much to track; timers look frozen | Partly: relationship states and timer labels; tips left to the build | 2.3, 2.6 |
| T32 | Jump sessions run long | Rejected: UI polish for the build phase | Section 5 |
| T33 | Greedy plays like Reckless | Accepted | 2.6, A.5 |
| T34 | No in-world reason for the storm waiting | Accepted | 2.10 |
| T35 | Errors in examples | Accepted | 2.2, B.2 |
| T36 | Rift details undefined | Rejected: the Rift moved to the wishlist | E |

**What the crew found strong** (kept unchanged): ship time protects casual players and blocks idle tricks; the rules-first design keeps crew behavior learnable and gives a playable build, an outage fallback and a simulator engine; the Crew Agent was already specified with an input contract, a per-call schema and numeric pass marks; Okafor's arc is supported by the rules; results revealed on return, with the "returning early" alert, turn waiting into anticipation.

---

## Appendix E — Wishlist (Not in This Build)

Ideas cut from the design or never brought into it. They are recorded here so they aren't lost; none of them is part of the capstone build or its schedule.

| Idea | What it would add | Why it's not in this build | Origin |
|---|---|---|---|
| **Rift Expansion** | An alternate route from Sector 3 that the storm can't follow: 4 deadly fuel planets, temporary alien conditions that visibly change crew behavior (Void Insomnia, Spore Euphoria, Xeno-Dread), and temporal hazards. The pressure shifts from time to resources | A second win path to build and balance; too large for 6 weeks | v0.1 stretch goal |
| **Narrator agent** | Rewrites each mission report as a short story around the crew's quotes | A second in-game agent type; templates plus the crew's quotes already deliver the key moment | v0.1 planned extension |
| **Void Crystals** | A rare resource earned only by pushing deeper on 3★+ planets, spent on one-time prototype modules (Storm Anchor, Stasis Pod, Med Drone, Long-Range Scanner) | A new economy to balance | Author's idea |
| **Level 2 upgrades** | A second, stronger level for each module | The stress test found it unaffordable until the last sector | v0.1 |
| **Real-time storm mode** | A harder mode where the storm moves on the real clock | The main game promises casual players never lose while away | Design discussion |
| **Carry-over between runs** | An archive of past Crew Logs, or a small starting bonus after a lost run | Meta-progression beyond a 6-week solo build | Stress test (Casual Player) |
| **Alien conditions on the main route** | Visible, temporary behavior changes from dangerous Fauna hazards | Depends on the Rift systems | Author's idea |
| **Crew vote on taking the Rift** | Route choice becomes a crew decision | Needs the Rift | Author's idea |
| **Keepsakes** | Personal items the player can give a crew member to ease a strong memory | Would let players cancel the key moment on purpose | Author's idea |
| **Déjà vu, false memories, time loops** | Sci-fi twists on the memory system | Would weaken the reliable memories the Crew Agent depends on | Author's idea |
| **AI-written sector events** | Events written during play, tailored to the crew's history | 6 fixed events are enough, and it would add an in-game agent. The content tools write the fixed events' text during development (4.9) | Early drafts |
| **Content and platform growth** | iOS release, Survivor planets, Social hazards, rank progression, Legacy bonuses, player accounts | Content volume, not core design | Early drafts |

---

## Appendix F — Feature Checklist

### F.1 How the Builder Uses This List

Every feature of this build (1.5) is one row. The Builder (4.2) compares the codebase with this list to find what's missing, then orders the work using each row's dependencies and tier. The list says only **what** must exist and how to check it; whether a feature is built is worked out from the code each time, never written here.

- **Module:** `shared` (rules and JSON contracts), `server` (Ktor backend) or `app` (Compose client) (4.5). A row can only be built once its module exists.
- **Code:** the main Kotlin types the feature adds. If they exist but their test doesn't pass, the feature is partly built.
- **Test:** the `kotlin.test` class that must pass for the feature to count as done. *Developer check* means the developer confirms it by playing; the Builder can write it but not mark it done.
- **Tier**, from most to least important (1.5, Appendix C):

| Tier | Meaning |
|---|---|
| **Never cut** | Listed under "never cut" in 1.5 |
| **Minimum** | Part of the minimum shippable build |
| **Full** | In this build, but neither minimum nor on the cut list |
| **Cut 5 … Cut 1** | On the cut list; Cut 1 is cut first, so it's built last |

Where 1.5 doesn't name a feature directly, its tier follows from what depends on it:
- **Content loader (F23): Minimum.** The rules version needs the fixed quotes (3.5).
- **JSON contracts and the vote check (F11, F12): Never cut.** They are the AI pipeline checks.
- **Event drawing and E3 Ion current (F25): Full.** E3 is neither in the minimum build nor on the cut list.
- **Bonded state (F07): Cut 4,** its own row because the cut list names it.

Prompt tests (Evaluator) and balance runs (Balance Simulator) are separate agents (4.2) and aren't listed here.

### F.2 Shared Module: Rules and Contracts

| ID | Feature | GDD | Module | Code | Depends on | Tier | Test |
|---|---|---|---|---|---|---|---|
| F01 | Core data models: crew, classes, traits, hazards, planets, actions, orders, shuttle | 2.5–2.8, A.2 | shared | `CrewMember`, `Hazard`, `Planet`, `Shuttle` | — | Minimum | *Types exist* |
| F02 | Safety check | A.1 | shared | `SafetyCheck` | F01 | Minimum | `SafetyCheckTest` |
| F03 | The 12 hazards and their categories | 2.7 | shared | `Hazards` | F01 | Minimum | `HazardsTest` |
| F04 | Planet table: duration, fuel and ore by danger; danger range by sector | 2.5, A.6 | shared | `PlanetTable` | F01 | Minimum | `PlanetTableTest` |
| F05 | Cargo and return time, including the Engineer's +20% ore | A.8, 2.6, 2.12 | shared | `CargoAndTime` | F04 | Minimum | `CargoAndTimeTest` |
| F06 | Relationship scores, Strained and Distrust, easing with ship time and jumps | A.4 | shared | `Relationships` | F01 | Minimum | `RelationshipsTest` |
| F07 | Bonded state: +5% safety, Loyal protects a Bonded crewmate | A.1, A.4, A.5 | shared | `Relationships` (Bonded) | F02, F06 | Cut 4 | `BondedTest` |
| F08 | Memories: types, strength, when strong ones apply, fading, the 5-memory limit; Okafor's backstory | A.7, 3.3, 2.6, B.1, B.2 | shared | `CrewMemory` | F01 | Never cut | `CrewMemoryTest` |
| F09 | Allowed actions and fallback votes, including the actions strong memories add | A.5, 3.2 | shared | `CrewRules` | F01, F08 | Never cut | `CrewRulesTest` |
| F10 | Crew decider interface and its rules version | 3.5 | shared | `CrewDecider`, `RulesCrewDecider` | F09 | Never cut | `RulesCrewDeciderTest` |
| F11 | JSON contracts: launch request, Crew Agent input and vote, mission report | 4.6, B.1–B.5 | shared | `LaunchRequest`, `CrewAgentInput`, `CrewVoteDto`, `MissionReport` | F01, F08 | Never cut | `ContractsTest` |
| F12 | Vote check: protected crewmate aboard, quote ≤ 80 characters, profanity filter | 4.6 (stage 7) | shared | `CrewVoteCheck` | F11 | Never cut | `CrewVoteCheckTest` |
| F13 | Hazard resolution: leader's decision, safety check, protect and shield, injury, death; seeded random | A.2, A.3, 2.9 | shared | `HazardResolver` | F02, F05, F10 | Minimum | `HazardResolverTest` |
| F14 | Mission resolution: every hazard worked out at launch, sealed, with return and turn-back times | 2.9, A.8, 4.6 (stages 8–9) | shared | `MissionResolver` | F13 | Minimum | `MissionResolverTest` |
| F15 | Results at return: cargo, injuries, deaths, memories, relationship changes; Disobeyed, Acted against type and Shielded tags | 3.3, A.2, A.4, A.7, 4.6 (stage 10) | shared | `MissionReturn` | F06, F08, F14 | Never cut | `MissionReturnTest` |
| F16 | Ship time and the void storm | 2.10, A.9 | shared | `ShipClock` | F01 | Never cut | `ShipClockTest` |
| F17 | Jump: fuel costs, every shuttle home, leftovers carry over | 2.10, A.9 | shared | `Jump` | F16 | Minimum | `JumpTest` |
| F18 | Sector generation: planets, hazard selection, fuel guarantee | A.6 | shared | `SectorGenerator` | F03, F04, F06, F08 | Minimum | `SectorGeneratorTest` |
| F19 | Deep Scan and Rest | 2.4, A.9 | shared | `DeepScan`, `Rest` | F16, F18 | Minimum | `DeepScanAndRestTest` |
| F20 | Recall | A.9, 4.6 | shared | `Recall` | F14, F16 | Minimum | `RecallTest` |
| F21 | Storm warning: confirmation before a launch, Rest or Deep Scan that could end the run | A.9, 2.4 | shared | `StormWarning` | F05, F16 | Minimum | `StormWarningTest` |
| F22 | Tutorial: two scripted missions with fixed outcomes; locks until both are collected | 2.2, A.9 | shared | `Tutorial` | F08, F14 | Minimum | `TutorialTest` |
| F23 | Content loader: crew lines, hazard text and sector events from the content tools' JSON | 4.9, 3.5 | shared | `ContentLoader` | F01 | Minimum | `ContentLoaderTest` |
| F24 | Win, loss and the Crew Log | 2.13 | shared | `RunEnd`, `CrewLog` | F08, F16, F17 | Never cut | `RunEndTest` |
| F25 | Sector events: drawing rules and E3 Ion current | 2.11, A.10 | shared | `SectorEvents` | F06, F16 | Full | `SectorEventsTest` |
| F26 | Events E4–E6 | A.10 | shared | `SectorEvents` (E4–E6) | F25 | Cut 5 | `EventsE4E6Test` |
| F27 | Sector 5 and the 4→5 jump | 2.10, A.6 | shared | `Jump`, `SectorGenerator` (Sector 5) | F17, F18 | Cut 3 | `SectorFiveTest` |
| F28 | Upgrades: Shuttle Bay, Fuel Refinery, Medbay | 2.12 | shared | `Upgrades` | F05, F16 | Cut 2 | `UpgradesTest` |
| F29 | Recruits Kade and Mira, with events E1–E2, and the Crew screen's empty bunks | 2.3, 2.6, A.10 | shared | `Recruits` | F25 | Cut 1 | `RecruitsTest` |
| F37 | Game session: one run's state (ship time, fuel and ore, crew, planets, shuttles out, reports), every player action, launch → seal → return as time passes, saved between app launches | 2.1, 2.4, 2.9, 2.10, A.9, 4.5, 4.6 (stages 1–2, 9–10) | shared | `GameSession`, `RunState` | F15, F17, F18, F19, F20, F21, F22, F24 | Minimum | `GameSessionTest` |

### F.3 Backend and App

| ID | Feature | GDD | Module | Code | Depends on | Tier | Test |
|---|---|---|---|---|---|---|---|
| F30 | Backend: Ktor server and SQLite run state | 4.5 | server | `Application`, `RunStore` | F11 | Minimum | `RunStoreTest` |
| F31 | Crew Agent client: Claude Haiku 5.5, structured output, stop reason checked, retries within the 30-second deadline | 3.2, 4.2, 4.6 (stages 4–6) | server | `CrewAgent` | F10, F11, F12, F30 | Never cut | `CrewAgentContractTest` (recorded replies) |
| F32 | Agent call logging (`agent_calls`) | 4.6 | server | `AgentCallLog` | F31 | Never cut | `AgentCallLogTest` |
| F33 | AI switch and per-decision fallback, with the "Comms static" icon | 3.5 | server | `CrewDeciderSwitch` | F10, F31 | Never cut | `CrewDeciderSwitchTest` |
| F34 | Screens: Bridge, Scan, Dispatch, Mission Report, Crew | 2.3 | app | `BridgeScreen`, `ScanScreen`, `DispatchScreen`, `ReportScreen`, `CrewScreen` | F11 | Minimum | *Developer check* |
| F35 | "Shuttle home" notification | 1.5, 4.5 | app | `ShuttleHomeNotifier` | F34 | Never cut | *Developer check* |
| F36 | Splash screen and first-launch onboarding (six pages, shown once) | 2.2, 2.3 | app | `OnboardingScreen`, `OnboardingViewModel`, `DataStoreOnboardingStatusDataSource` | — | Full | `OnboardingViewModelTest`, *developer check* |
| F38 | Settings: replay onboarding, abandon run (the AI switch joins with F33) | 2.3 | app | `SettingsScreen`, `SettingsViewModel` | F34, F36, F37 | Full | `SettingsViewModelTest` |
