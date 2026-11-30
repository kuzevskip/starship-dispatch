**GAME DESIGN DOCUMENT** 

**Starship Dispatch** An idle crew-management RPG for mobile 

Version 0.1 · Capstone first version · October 2026 

**CONTENTS** 

1\. Executive Summary 

2\. Game Mechanics 

3\. AI Architecture 

4\. Technical Strategy 

**APPENDICES (SEPARATE DOCUMENTS)** 

Appendix A — Rules Reference 

Appendix B — AI Pipeline Data 

Appendix C — Rift Expansion (Stretch) 

Appendix D — Schedule (7 Weeks) 

Appendix E — Future Ideas 

Each appendix is provided as its own PDF. Section references such as “A.6” point to them.  
**1\. Executive Summary** 

Starship Dispatch is a mobile game where you command a spaceship fleeing a deadly storm. You send small crews down to planets on timed missions to bring back fuel, but the crew decide for themselves what to do when things go wrong. Reach the fifth sector before the storm catches you to win. You lose if the storm reaches you or your whole crew dies. 

**1.1 Core Experience** 

**What the player does:** The player sends small crews on timed planet missions to gather fuel and outrun a storm, choosing who goes together, who leads, and what order they get. 

**The moment that makes it worth playing:** A shuttle returns, and the report shows a crew member **acting against their usual personality because of something that happened to them earlier**, and saying why. 

Okafor is Reckless and has pushed deeper on every mission. In Sector 3, his push got Reyes killed. Now, in Sector 4, at a radiation spike, Vasquez votes to push deeper, but Okafor, who leads the shuttle, votes **Abort** and protects Vasquez: *"Not losing another one. Not like Reyes."* The shuttle comes home early and empty-handed. 

This is the game's single AI-driven key moment. 

**The agent behind it:** the **Crew Agent**, which decides what one crew member does at a hazard, in character and shaped by their memories. 

Every other part of the design, and the whole Technical Strategy (Section 4), exists to make this moment work. 

**1.2 At a Glance**

| Title  | Starship Dispatch |
| :---- | :---- |
| **Genre**  | Idle crew-management RPG |
| **Platform**  | Android (built so iOS can be added later) |
| **Controls**  | Taps only: every action is a button or a choice from a list. The player never types text |
| **Session length**  | 3–10 minutes, as often as the player likes |
| **Run length**  | Up to about 20 hours of ship time (1–3 days of real time, depending on how often the player plays) |
| **Audience**  | Mobile players aged 18–40 who play management and idle games |
| **Win**  | Reach Sector 5 (Haven) |
| **Lose**  | The void storm enters the ship's sector, or every crew member is dead |
| **Core loop**  | Scan → Dispatch → Wait → Collect → Upgrade → Jump (2.1) |
| **AI agents**  | **Crew Agent** (core): decides what one crew member does when a mission goes wrong. **Narrator** (planned): writes mission reports (3.1) |
| **AI model and cost**  | Claude Haiku 5.5 · about 1 cent per run (4.3) |
| **Built with**  | Kotlin Multiplatform \+ Compose Multiplatform (app), Ktor \+ SQLite (backend), Claude API (4.5) |

Starship Dispatch · Game Design Document v0.1 2 / 23   
**1.3 Core Idea** 

Each crew member has a fixed personality trait, a memory of what has happened to them, and feelings toward their crewmates. When a mission goes wrong, **they decide for themselves**: push deeper, proceed, abort, or protect a crewmate. That changes what the mission brings back, who gets hurt, and **how long the shuttle is away**. The storm only moves while shuttles are out, so time on a planet is time the storm gains, but the player can put the game down at any time without falling behind. 

The player never controls a mission. Their power is **choosing who goes together, who leads, and what order to give them**. The skill the game tests is learning each crew member, and noticing when they change. 

**1.4 With and Without AI** 

The crew can be run by rules or by AI agents. Rules decide what each crew member **can** do in both versions. Everything else in the game is the same. 

|  | Without AI  | With AI |
| :---- | :---- | :---- |
| **Crew decisions**  | Trait rules, plus one fixed  reaction for each type of strong memory | Weighs trait, memories, relationships, the order, the cargo so far and the ship's situation together |
| **Strong memories**  | Always trigger the same reaction when they apply | May or may not change the decision, depending on the situation; when they do, the crew member says why |
| **Learning the crew**  | The player learns a rule table  | The player learns people: consistent, but responsive to context |
| **Quotes in reports**  | Fixed line per action and memory type: *"Not again."* | In character, naming the specific memory: *"Not like Reyes."* |
| **Hazards, outcomes,  memories, relationships** | Rules  | Same rules |

The rules set the limits of what a crew member can do. The AI decides what they actually do in a specific situation, and explains it in their own voice. 

**1.5 Capstone Scope**

| Included  | Crew decisions change cargo and  Crew Agents (core agent)  mission time  Memory system with memory-aware  Template reports with the crew's quotes;  fallback rules  end-of-run Crew Log  Relationships, Captain's Orders, voting,  Rule-based hazards and 6 pre-written  explicit mission leader  sector events  Ship-time storm, planet depletion, Deep  5 sectors, 4 \+ 2 crew, 2 planet types, 12  Scan, Rest, recall  hazards, 3 upgrades |
| :---- | ----- |
| **Planned extension**  | Narrator agent for mission reports (after the Crew Agent passes its tests) |
| **Stretch**  | **Rift Expansion** (2.14, Appendix C): alternate route, alien conditions, temporal hazards. Only if everything else is done. |
| **Deferred (Appendix E)**  | iOS release; Survivor planets and Social hazards; rank progression and Legacy bonuses; AI-written sector events; player-chosen mission leader; real-time storm mode; player accounts |
| **Schedule**  | Week-by-week plan and cut list in **Appendix D** |

Starship Dispatch · Game Design Document v0.1 3 / 23   
**1.6 Technical Approach in Brief** 

**One core agent, rules in charge.** The Crew Agent (Claude Haiku 5.5) chooses among the actions the rules allow. A Kotlin rules engine decides outcomes, cargo and time (3.2, 4.2). 

**Players never wait.** All of a mission's AI calls start at launch and finish within seconds. Results are revealed when the shuttle returns, 10–90 minutes later (4.4). 

**It never breaks.** Every reply is checked before use. If the AI is unavailable, memory-aware fallback rules keep each character consistent (3.6, 4.6). 

**About 1 cent per run,** with a daily per-player cap so costs can't run away (4.3). 

**Tested early.** A playable slice is tested with real players, and paired prompt tests check that memories, not randomness, change decisions (4.7).

Starship Dispatch · Game Design Document v0.1 4 / 23   
**2\. Game Mechanics** 

**2.1 Core Loop** 

**Scan Dispatch Wait Collect** 4 planets \+ Deep Scan crew, leader, order 10–90 min report \+ cargo 

*not enough fuel yet* 

**Upgrade** spend ore 

*next sector*   
*enough fuel, all shuttles home* 

**Jump** 

spend fuel 

Void storm: 1 sector per 4 hours of ship time · ship time runs only while shuttles are out 

Dispatch, Wait, Collect and Upgrade repeat until the player has enough fuel to jump and every shuttle is home. **The void storm advances 1 sector for every 4 hours of ship time**, and ship time only runs while shuttles are out (2.9). 

**2.2 Player Experience** 

**First session (5 minutes):** 

The player meets the 4 crew. During the tutorial (the storm doesn't move yet), they send Okafor and Reyes to a 1★ fuel planet with **"Bring it home"**. The mission takes 2 minutes in the tutorial. The report: Okafor led, pushed deeper, and Reyes followed the order. They got past the hazard and brought back 30 fuel instead of 20, a little later than planned. From the first mission, the player sees that **the crew make their own choices, and those choices cost time**. 

**Typical session (Sector 3):** 

Storm: 1 sector · 2h 40m of ship time. Fuel: 160 / 175 to jump. 

A shuttle has returned early. The report says that at the cave-in, Lin voted Abort (*"This roof is coming down."*) and Okafor voted Push deeper (*"Deeper. We need this."*). Okafor led, so they pushed. They didn't get past it: no ore, and Lin is injured for 2 hours. Lin now **distrusts** Okafor and won't fly with him until it eases. 

The player has a problem: their only Medic won't fly with their best Soldier, and they need 15 more fuel. They send Reyes (Loyal) and Vasquez (Greedy) to a 2★ fuel planet with **"Bring it home"**, knowing both will probably push deeper and run 25% late. They buy Medbay Level 1 so Lin heals in 1 hour, then close the app. While they're away, the storm moves only for as long as that shuttle is out.

Starship Dispatch · Game Design Document v0.1 5 / 23   
**The moment Okafor changes (Sector 4):** 

Later in Sector 3, Okafor and Reyes took a 4★ ore planet. Okafor pushed deeper, they didn't get past it, and Reyes was killed. Okafor now carries a strong memory: *"Reyes died at the swarm nest. I voted to push deeper."* 

In Sector 4, the player sends Okafor and Vasquez to a 4★ fuel planet with "Bring it home", expecting both to push deeper. Partway through, the alert appears: *"Shuttle 1 is returning early."* The report: at the radiation spike, Vasquez voted Push deeper, but Okafor voted **Abort** and protected Vasquez: *"Not losing another one. Not like Reyes."* Okafor led, so the shuttle came back after 15 minutes instead of 60, with no fuel and no one hurt. The player has gained time and lost a planet's worth of fuel, and they've learned that Okafor has changed. For the next two sectors, every dispatch decision has to account for it. 

**What the player thinks about between sessions:** 

*"Who can fly with Okafor now, and do I want him leading? If Vasquez leads that 4*★ *ore run, will he push us into trouble? Is a Deep Scan worth an hour of storm? Should I recall shuttle 2 and jump now?"* 

**2.3 What the Player Sees**

| Screen  | What's on it  | What the  player does |
| ----- | :---- | :---- |
| **Bridge**  (home) | Storm bar ("1 sector · 2h 40m of ship time"; *"Storm holding: no shuttles out"* when idle), fuel ("160 / 175 to jump"), ore, shuttle slots with countdowns and **Recall** buttons, **Rest** button, **Jump** button (needs every shuttle home). A countdown changes when a shuttle turns back early, with the alert *"Shuttle 2 is returning early."* | Checks status, recalls shuttles, rests, jumps |
| **Scan**  | Planet cards: resource (Fuel/Ore), danger ★, planned duration, first hazard icon; visited planets are greyed out. **Deep Scan** button (+1h ship time) | Picks a planet,  or scans for  more |
| **Dispatch**  | Crew portraits. Injured crew are greyed out with a timer. Crew who distrust each other can't be selected together, and one says why (*Lin: "I'm not flying with him."*). **Leader:** the highest-ranked crew member selected (*"Leader: Okafor. Decides when the crew disagree."*). Safety % for the first hazard. 3 order buttons. A warning if the mission could outlast the storm. **Launch** | Picks crew and an order,  launches |
| **Mission  Report** | What happened at each hazard, each crew member's vote with a one-line quote, who decided, a **Disobeyed** tag, cargo, time away, injuries, relationship changes ("Lin → Okafor: Distrust") | Learns how the crew behaved |
| **Crew**  | Portrait, class, trait, rank, relationships, and *"What Lin remembers"* (5 memory lines; strong memories are highlighted, with when they will fade) | Studies the  crew before  choosing |

Starship Dispatch · Game Design Document v0.1 6 / 23   
**2.4 Player Actions** 

| Action  | Decision it creates |
| :---- | :---- |
| **Scan / Deep Scan**  | Which risk and reward to take; whether more options are worth an hour of ship time |
| **Dispatch** crew with an order  | Who goes together, who leads, and what to prioritize |
| **Collect** a report  | What to learn from how the crew behaved |
| **Recall** a shuttle  | Cut a mission short to keep its cargo and save time |
| **Rest**  | Let injured crew recover, at a cost in ship time |
| **Choose** a sector event option  | Resources vs. storm time vs. crew |
| **Upgrade** the ship  | Long-term strength vs. short-term speed |
| **Jump**  | Leave now, or gather more fuel first |

Every action is a button or a choice from a list; **the player never types text**. This keeps the game quick to play one-handed, and it means nothing the player does can change what an AI agent is told (4.5). 

**2.5 Planets** 

| Danger  | Planned duration  | Fuel  | Ore  | Hazards |
| :---- | :---- | :---- | :---- | :---- |
| 1★  | 10 min  | 20  | 30  | 1 |
| 2★  | 20 min  | 40  | 60  | 1 |
| 3★  | 40 min  | 70  | 105  | 2 |
| 4★  | 60 min  | 110  | 165  | 2 |
| 5★  | 90 min  | 160  | 240  | 2 |

Each planet offers either fuel or ore, and **can be visited only once**. 

Each sector starts with 4 planets. A **Deep Scan** reveals 2 more for 1 hour of ship time, so there is always a way forward, but never for free. 

Unvisited planets are left behind when the ship jumps. Fuel and ore carry over between sectors. The planet card shows the **first hazard's category**. The second hazard on 3–5★ planets is a surprise revealed in the report. 

Hazards are chosen so that each sector tests the crew. At least one planet usually has a hazard someone has bad memories of, and at least one planet's obvious crew choice is unavailable. 

Planet generation rules are in Appendix A.6 and A.9.

Starship Dispatch · Game Design Document v0.1 7 / 23   
**2.6 Crew** 

**Starting crew:** 

| Name  | Class  | Trait  | Rank |
| :---- | :---- | :---- | :---- |
| Reyes  | Pilot  | Loyal  | 2 |
| Okafor  | Soldier  | Reckless  | 3 |
| Lin  | Medic  | Cautious  | 1 |
| Vasquez  | Engineer  | Greedy  | 2 |

**Can join through sector events** (maximum crew: 6): 

| Name  | Class  | Trait  | Rank |
| :---- | :---- | :---- | :---- |
| Kade  | Pilot  | Reckless  | 1 |
| Mira  | Medic  | Loyal  | 2 |

**Classes:** 

| Class  | Strength |
| :---- | :---- |
| Pilot  | Counters Environmental hazards. A shuttle without a Pilot is more dangerous. |
| Soldier  | Counters Fauna hazards |
| Engineer  | Counters Structural hazards; \+20% ore |
| Medic  | Halves the chance that an injured crew member dies |

**Traits** never change: 

| Trait  | How they tend to act |
| :---- | :---- |
| Reckless  | Pushes deeper; ignores "Nobody gets hurt" |
| Cautious  | Aborts on dangerous planets or when someone is hurt |
| Greedy  | Pushes deeper when the haul is big or fuel is short |
| Loyal  | Follows the captain's order; protects friends |

**Rank and leader:** Rank (1–3) is fixed. The highest-ranked crew member on a shuttle is its **leader**, shown on the Dispatch screen. The leader decides when the crew disagree, so choosing who goes also means choosing who commands. The other crew members' votes still matter: they decide whether to protect someone, and being overruled changes how they feel about the leader. 

**Relationships:** Each crew member feels something about every other crew member. The player sees two states: 

**Bonded:** These two are safer together. 

**Distrust:** These two refuse to fly together. 

Relationships improve when crew succeed together or one protects the other. They get worse when one overrules the other or gets them hurt. **Distrust eases with time:** after each jump, bad feelings soften by one

Starship Dispatch · Game Design Document v0.1 8 / 23   
step. 

**Memory:** Each crew member remembers their **5 most recent important events**, shown on the Crew screen. Most memories only nudge how a crew member acts. **Strong memories**, such as a crewmate dying after their vote, can make a crew member act against their personality, but only in situations the memory applies to, and only for a while. A strong memory fades to a normal one after 2 more sectors, so a reversal is a chapter in a character's story, not a permanent personality change. 

**2.7 Hazards** 

| Category  | Hazards  | Countered by |
| :---- | :---- | :---- |
| Structural  | Cave-in, collapsing shaft, drill failure  | Engineer |
| Fauna  | Burrowing predators, swarm nest, territorial beast  | Soldier |
| Environmental  | Radiation spike, acid storm, fuel vent eruption  | Pilot |
| Opportunity  | Rich deep vein, derelict cargo pod, storm-tracking beacon  | No one (tests greed) |

**Storm-tracking beacon:** If the crew get past it, the beacon's data shows a safer route, and **the storm arrives 1 hour of ship time later**. 

**2.8 Captain's Orders** 

| Order  | Meaning |
| :---- | :---- |
| **Bring it home**  | Cargo comes first |
| **Nobody gets hurt**  | Safety comes first |
| **Your call**  | The crew decide freely |

Crew can ignore orders. Aborting under "Bring it home" or pushing deeper under "Nobody gets hurt" marks a crew member **Disobeyed** in the report, and they remember it. 

**2.9 What Happens on a Mission** 

The player doesn't watch the mission. They launch it, and when the shuttle returns they read what happened. 

**Cargo is earned hazard by hazard.** A planet's reward is split evenly between its hazards. The crew collect a hazard's share only by getting past it.

Starship Dispatch · Game Design Document v0.1 9 / 23   
At each hazard, every crew member on the shuttle chooses one action: 

| Action  | Cargo  | Risk  | Time |
| ----- | :---- | :---- | :---- |
| **Push deeper**  | This hazard's share ×1.5, if they get past it | The hazard becomes more  dangerous | This part of the trip takes 25% longer |
| **Proceed**  | This hazard's share, if they get past it | Normal  | Normal |
| **Abort**  | Skip this hazard and keep what's already collected | No risk  | The shuttle turns back; this part takes half the time |
| **Protect a  crewmate** *(optional)* | —  | If someone gets hurt, the  protector takes the injury instead | — |

If the crew disagree, **the leader decides**, and the others remember being overruled. If a hazard goes badly, its share is lost, one crew member is **injured** (out for 2 hours of ship time), and the shuttle comes home with what it had already collected. 

On 4–5★ planets, an injured crew member can **die**. 

Each successful push multiplies only its own hazard's share, so the best possible haul is 1.5× the listed reward. 

A Greedy leader who pushes deeper can bring home much more, or nothing at all, and the storm moves the whole time. A Cautious leader who aborts saves time but comes back light. Exact numbers are in Appendix A. 

**When results take effect:** The game works out the mission's outcome at launch but keeps it sealed. Cargo, injuries, deaths, memories and relationship changes take effect **only when the shuttle returns**, so nothing in the game reacts to events that haven't "happened" yet. If the crew turn back early, the Bridge countdown changes at the point in the trip where they turn around. 

**2.10 Void Storm, Ship Time and Jumping** 

**Ship time** is the game's clock for everything that matters: 

Ship time **runs only while at least one shuttle is out**. With no shuttles out, the storm holds, and so does everything else. 

The storm, injury recovery and Medbay treatment are all measured in ship time. 

A **Deep Scan** moves ship time forward 1 hour. **Rest** moves it forward until the next injured crew member recovers. Both happen instantly, and the storm moves by the same amount. 

Several shuttles out at once share the same ship time, so a bigger Shuttle Bay gets more done before the storm arrives. 

**The storm:** 

It starts **2 sectors behind** the ship and advances **1 sector for every 4 hours of ship time**. **It doesn't move during the tutorial** (the first 2 missions). After that, ship time counts in every sector, including Sector 1\. 

The Bridge always shows the storm's distance and remaining ship time. 

**Away from the game:** Missions keep running and finish in real time while the app is closed. Ship time only runs while they're out. The game can only be lost while the player is away if they launched a mission that the Dispatch screen warned could outlast the storm.

Starship Dispatch · Game Design Document v0.1 10 / 23   
**Jumping:** 

| Jump  | 1→2  | 2→3  | 3→4  | 4→5 |
| :---- | :---- | :---- | :---- | :---- |
| Fuel cost  | 125  | 150  | 175  | 200 |

The full run needs **650 fuel**. 

**Every shuttle must be home to jump.** Any shuttle can be **recalled**: it turns back, keeps the cargo collected so far, and returns within 10 minutes. 

**2.11 Sector Events** 

On arrival in Sectors 2, 3 and 4, the player gets one event, drawn from a pool of **6 pre-written events**. Each event has 2–3 choices, and their effects are shown before choosing. If the storm is 1 sector away or closer, the event drawn always includes a choice that buys storm time at a cost. 

**Distress beacon from a stranded mining crew.** 

A) Rescue them: **Kade joins the crew**, and the storm arrives **2h of ship time sooner** B) Strip their abandoned rig: **\+80 ore**, but Reyes objects, so **Reyes and Vasquez trust each other less** C) Ignore it: nothing happens 

**2.12 Upgrades** 

| Module  | Level 1  | Level 2 |
| :---- | :---- | :---- |
| Shuttle Bay  | 3 shuttles at once — 150 ore  | 4 shuttles — 400 ore |
| Fuel Refinery  | \+15% fuel — 100 ore  | \+30% fuel — 250 ore |
| Medbay  | Injuries heal in 1h — 120 ore  | 30 min — 300 ore |

The player starts with 2 shuttles and no fuel or ore. Buying everything costs 1,320 ore, which a typical run can't afford, so the player has to choose. 

**2.13 End of Run** 

**Win:** ship time taken, crew alive, crew lost, and a **Crew Log** showing each crew member's strongest memory, such as *"Lin: hurt at the cave-in because Okafor pushed deeper."* 

**Loss:** the cause (storm or crew lost), the Crew Log, and a **New Run** button. 

**2.14 Stretch: The Rift Expansion** 

Built only if everything else in the schedule is done, and cut as one package if not. On arrival in Sector 3, the player can jump through an unstable rift for 150 fuel. The storm can't follow, but the Rift has only 4 deadly fuel planets, **alien conditions** that temporarily change how crew behave, and **temporal hazards**. The pressure changes from **time** to **resources**: the player wins by collecting 200 fuel to reach Haven, and loses if they're stranded. 

The key design rule: **conditions are always visible; memories are the surprise.** Full rules are in **Appendix C**.

Starship Dispatch · Game Design Document v0.1 11 / 23   
**3\. AI Architecture** 

The game has **one core agent**, the Crew Agent, which creates the game's defining moment (1.1). A second agent, the Narrator, is a planned extension. Everything else is done by rules, because rules can do it reliably. 

**Rules decide** what each crew member is allowed to do, whether a hazard is survived, what it pays, how long the mission takes, which hazards appear, and what gets remembered. **Agents decide** which allowed action a crew member takes, and what they say about it. Agents never change numbers directly. 

**3.1 The Agents** 

| Agent  | Role  | Status  | What the player sees |
| :---- | :---- | :---- | :---- |
| **Crew Agent**  (one per crew  member) | Decides what one crew member does when a mission goes wrong, in  character and shaped by their  memories. | **Core agent**  | Each crew member's vote and quote in every report, and its effect on cargo, injuries and return time |
| **Narrator**  | Writes the mission report around the crew's votes and quotes. | Planned extension  (after the Crew Agent passes its tests) | A short written story in each  report, instead of a template |

**Done by rules, not agents:** 

| System  | Why rules |
| :---- | :---- |
| Allowed actions  | Keeps crew in character unless a strong memory applies (3.2) |
| Hazard selection  | Its goals ("include a hazard someone has bad memories of") are simple checks on structured memory data |
| Sector events  | 6 pre-written events are enough for 3 events per run |
| Memory creation and  fading | The Crew Agent depends on memories, so they must be reliable and testable |
| Cargo and mission time  | Fixed formulas from the crew's decisions (A.8) |

**3.2 Crew Agent (Core Agent)** 

**Role:** Decides what one crew member does when a mission goes wrong, in character and shaped by their memories. 

**What the player sees:** In every report, each crew member's vote and a short quote explaining it, plus a **Disobeyed** tag when they ignored the order. On the Bridge, the effect can show before the report, when a shuttle turns back early. 

**What it changes in gameplay:** Who the player sends together, and who leads, becomes the main decision. Crew usually act according to their trait, so the player can learn them. **Strong memories** can make them act against it for a while, so the player has to keep paying attention to them. 

**Rules set the options; the agent chooses.** For every vote, the rules give the Crew Agent a list of **allowed actions**: 

**Normally,** only the actions that fit the crew member's trait are allowed. For example, a Reckless crew member can push deeper or proceed, but not abort.

Starship Dispatch · Game Design Document v0.1 12 / 23   
**When a strong memory applies** to the situation, every action is allowed. The agent then decides whether the memory changes this decision. If it does, the quote must name what they remember. 

This means **out-of-character choices can only come from memories**, never from random AI inconsistency. 

| What they remember  | Strength  | Applies when  | How they may act |
| ----- | ----- | :---- | :---- |
| A crewmate died after my vote  | Strong  | Any 4–5★ planet with a crewmate aboard | Abort and protect others, even if Reckless |
| I was hurt because a crewmate pushed deeper | Strong  | That crewmate is aboard  | Vote against that crewmate's likely choice; refuse to protect them |
| I disobeyed an order and a crewmate got hurt | Strong  | An order other than "Your call" is given | Follow the order, even against their trait |
| I was injured at a hazard type  | Normal  | —  | Lean toward the cautious choice within their trait |
| I was overruled by a crewmate  | Normal  | —  | Shows in quotes; lean against that  crewmate within their trait |
| A big haul on a 4–5★ planet  | Normal  | —  | A Greedy crew member leans toward pushing deeper |

**What the AI adds:** A rule can make a Reckless character abort after causing a death, and the version without AI does exactly that (3.6). What the Crew Agent adds is judgment and voice: 

It weighs several memories, relationships, the order, the cargo collected so far and the fuel situation together. 

It decides whether a memory really matters in this moment. 

It explains its choice in character. 

**Why each crew member is a separate agent:** Each crew member decides **without seeing the others' votes**, so disagreements come from their own trait and memories. The leader's vote decides the action, and the results change relationships, which in turn decide who can fly together. 

**3.3 Crew Memory (Rules)** 

The rules engine records memories when a shuttle returns. Each memory is structured data: 

| Field  | Example |
| :---- | :---- |
| Type  | CREWMATE\_DIED\_AFTER\_MY\_VOTE |
| Strength  | Strong (until the end of Sector 4\) |
| Sector  | 3 |
| Hazard  | Swarm nest (Fauna) |
| Crewmate  | Reyes |

The Crew screen shows each memory as a template line: *"Reyes died at the swarm nest. I voted to push deeper."* The Crew Agent receives the structured version (Appendix B). 

**Fading:** a strong memory stays strong for the sector where it formed and the next one, then becomes a normal memory. A new event of the same kind creates a new strong memory.

Starship Dispatch · Game Design Document v0.1 13 / 23   
Each crew member keeps 5 memories. Strong memories are kept ahead of normal ones when the list is full. All memory types are listed in Appendix A.7. 

**3.4 Narrator (Planned Extension)** 

**Role:** Writes the mission report around the crew's votes and quotes. 

**Capstone version (templates):** The report is assembled from template lines plus the Crew Agents' own quotes: 

**Radiation spike.** Vasquez voted Push deeper: *"We need every drop."* Okafor voted Abort and protected Vasquez: *"Not losing another one. Not like Reyes."* Okafor led. **Shuttle returned early (15 min): no fuel.** 

**Extension (Narrator agent):** The same report as a short story: 

*"The radiation spike hit as Vasquez reached for the deep tank. Okafor grabbed his arm and turned the shuttle around. 'Not losing another one. Not like Reyes.' They came home early, empty-handed, and no one hurt."* 

The Narrator only rewrites how the report is told. It never changes votes, outcomes or memories, so adding it can't change how the crew behave. 

**3.5 How the Parts Fit Together** 

1\. **Player** scans a new sector. **Rules** choose each planet's hazards, using crew memories. 2\. **Player** picks crew and an order, then launches. 

3\. For each hazard, **rules** work out each crew member's allowed actions, and the **Crew Agents** vote without seeing each other's votes. 

4\. **Rules** apply the leader's decision, check whether the hazard is survived, and calculate cargo and time. Step 3 repeats for the next hazard if the mission continues. 

5\. **Rules** seal the outcome until the shuttle's return time. 

6\. When the shuttle returns, **rules** apply cargo, injuries, memories and relationship changes, and the **report** is built from templates and quotes (or, later, by the Narrator). 

7\. **Player** reads the report. 

The new memories from step 6 feed into steps 1 and 3 for every mission after this one. 

**3.6 The Game Without the AI Layer** 

The version without AI (1.4) replaces the agents with rules: 

**Crew:** trait rules, plus one fixed reaction for each type of strong memory when it applies (Appendix A.5), with one fixed quote per action and memory type. 

**Reports:** templates (same as the capstone version). 

Because the fallback rules also react to strong memories, **a crew member's story stays consistent during an AI outage.** A traumatized Okafor doesn't suddenly turn Reckless again because the AI is unavailable. 

This version is used in two ways: 

1\. It's the first playable build. 

2\. It takes over if the AI is unavailable. Those missions show a **"Comms static"** icon so the player knows.

Starship Dispatch · Game Design Document v0.1 14 / 23   
**How the AI layer is attached:** Each agent sits behind an interface with two implementations: a rules version and an AI version. 

| Interface  | Rules version  | AI version |
| :---- | :---- | :---- |
| CrewDecider  | Trait and memory rules (A.5)  | Crew Agent |
| ReportWriter  | Templates \+ crew quotes  | Narrator (extension) |

Both versions return the same data type and receive the same allowed actions, so the rules engine works identically with either. A single configuration setting turns the AI layer on or off. When it's on, every agent call is wrapped so that any failure falls back to the rules for that decision only. Adding the Narrator later means adding one new ReportWriter implementation, with no other changes.

Starship Dispatch · Game Design Document v0.1 15 / 23   
**4\. Technical Strategy** 

**4.1 Built Around One Moment** 

The technical plan is designed around making the game's defining moment (1.1) work: **a crew member acts against their personality because of a memory, and says why.** These conditions must all be true: 

| For this moment to  work… | How  | How we test it |
| ----- | ----- | :---- |
| Crew act **in character**  unless a memory applies | Rules offer only in-character actions unless a strong memory applies (3.2) | Guaranteed by the allowed-action list; variation within in-character choices  measured (4.7) |
| A strong memory **changes the decision** | Structured memories and an "applies" flag in the input (Appendix B) | Paired tests with and without the memory (4.7) |
| The quote **names the  memory** | The prompt requires naming the crewmate or hazard when a memory changed the vote | Checked in the paired tests (4.7) |
| Changes stay **rare enough to surprise** | Strong memories apply only in matching situations and fade after 2 sectors | 2–5 memory-driven changes per simulated run (4.8) |
| Players **notice and  understand** the change | Quotes, the Crew screen and the Crew Log  | Playable slice test with players (4.7) |
| It **never breaks the game**  | Stop-reason check, structured output, reply checking, memory-aware fallback (4.6) | ≥98% of decisions made by AI (4.4) |
| The player **never waits**  | Calls start at launch; one 30-second deadline per mission (4.4) | Report ready before the shuttle returns |
| It's **affordable**  | Haiku 5.5 with thinking off; a daily attempt budget (4.2, 4.3) | About \$0.01 per run (4.3) |

**4.2 Agent Roles** 

Two AI agents run inside the game (their gameplay roles are in Section 3), and five agent roles are used to build it. 

**In-game agents:**

| Agent  | Model  | When it runs  | Calls per  run |
| :---- | :---- | ----- | :---- |
| **Crew Agent** (core)  | claude-haiku-5- 5 | Once per crew member at each hazard, starting at launch | About 80 |
| **Narrator** (planned  extension) | claude-haiku-5- 5 | Once per mission, right after the mission is resolved  | About 20 |

Starship Dispatch · Game Design Document v0.1 16 / 23   
**Crew Agent call settings:** 

| Setting  | Value  | Why |
| ----- | :---- | :---- |
| Model  | claude-haiku-5-5  | Fastest and cheapest; the decision is short and well defined |
| Thinking  | Off (Haiku 5.5 allows this at effort high or below) | Thinking tokens are billed as output and add latency |
| Output  | Structured output; the schema's action list is built for each call from the allowed actions | The model can only choose actions the rules allow |
| Stop reason  | Checked before parsing  | Refusals and max\_tokens cut-offs are exceptions to structured output. Haiku 5.5 has no server-side refusal fallback, so the fallback rules are the safety net |
| max\_tokens  | 150  | A reply is about 80 tokens; a small cap limits cost |
| Timeout  | 6 s per call, within the 30-second mission deadline and shared retry budget | Keeps a whole mission well under 30 s |
| Prompt  caching | Not relied on  | The fixed prompt (\~400 tokens) is likely below the minimum length the API will cache |

**If the Crew Agent fails the tests in 4.7, the escalation steps are:** 

1\. Improve the prompt. 

2\. Turn on adaptive thinking at low effort on Haiku 5.5, estimated at about \+200 output tokens per call. 3\. Switch to claude-sonnet-5-5 at low effort, at about 20× the cost per run (4.3). 

**Development agents:** The game is built by one developer using Claude Code, with these agent roles: 

| Agent  | Role |
| :---- | :---- |
| **Planner**  | Breaks each milestone into tasks and checks them against this GDD. |
| **Implementer**  | Writes the Kotlin code for the shared rules module, backend and screens. |
| **Tester**  | Writes and runs unit and contract tests for the rules and the AI pipeline (4.6). |
| **Prompt Evaluator**  | Runs the Crew Agent against the tests in 4.7 and reports which pass marks are met. |
| **Balance Simulator**  | Writes and runs a script that plays 1,000 runs and reports the metrics in 4.8. |

**4.3 Token Budget and Cost Projections** 

**Prices used** (Anthropic API list prices, October 2026, per million tokens):

| Model  | Input  | Output |
| :---- | :---- | :---- |
| Claude Haiku 5.5  | \$0.10  | \$0.50 |
| Claude Sonnet 5.5  | \$2.00  | \$10.00 |

Starship Dispatch · Game Design Document v0.1 17 / 23   
**Per call and per run** (Haiku 5.5, thinking off): 

| Call  | Input tokens  | Output tokens  | Cost per call  | Calls per run  | Cost per run |
| :---- | ----- | :---- | :---- | ----- | :---- |
| Crew Agent vote  | 800  | 80  | \$0.00012  | 80  | \$0.0096 |
| Narrator report *(extension)*  | 900  | 200  | \$0.00019  | 20  | \$0.0038 |
| **Capstone (templates)**  |  |  |  | **80**  | **≈ \$0.010** |
| **With Narrator**  |  |  |  | **100**  | **≈ \$0.013** |

**Tokens per run:** about 70,000 (templates) or 92,000 (with Narrator) 

**Per mission:** about 3,500 tokens (4 crew votes) 

**Other scenarios per run:** 

| Scenario  | Cost per  run | Compared with  capstone |
| :---- | :---- | :---- |
| Haiku 5.5 with thinking at low effort (escalation step 2; \~200 extra output tokens per call, estimated) | ≈ \$0.018  | \~2× |
| Crew Agent on Sonnet 5.5 (escalation step 3\)  | ≈ \$0.19  | \~20× |

**Projection at scale** (assumes each daily player plays the equivalent of 1 run per day, 30 days per month): 

| Daily players  | Haiku (templates)  | Haiku \+ Narrator  | Sonnet Crew Agent |
| :---- | :---- | :---- | :---- |
| 1 (one player, per month)  | \$0.29  | \$0.40  | \$5.76 |
| 1,000  | \$288 / month  | \$402 / month  | \$5,760 / month |
| 10,000  | \$2,880 / month  | \$4,020 / month  | \$57,600 / month |

**Maximum per player** (all 150 daily attempts used at the 1,000-token input cap and 150-token output cap, retries included): 

| Model  | Per day  | Per month |
| :---- | :---- | :---- |
| Haiku 5.5  | \$0.026  | \$0.79 |
| Sonnet 5.5  | \$0.53  | \$15.75 |

**What this means commercially:** On Haiku, AI costs about **1 cent per run**, so any business model that earns more than that per daily player covers it. On Sonnet, it would cost about 19 cents per run, which would need a paid game or subscription. **This is why Haiku is the target, and why the prompt test results (4.7) are the main cost decision.** The daily attempt budget means a single player can never generate a large bill.

Starship Dispatch · Game Design Document v0.1 18 / 23   
**Development and testing costs:** 

| Activity  | Volume  | Haiku cost  | Sonnet cost (if needed) |
| ----- | ----- | ----- | ----- |
| Prompt test passes  | 15 passes × 280 calls  | \$0.50 (\$0.25 with Batch API)  | \$10.08 (\$5.04 with Batch API) |
| Simulated AI runs  | 3 runs × 3 tuning rounds  | \$0.09  | \$1.73 |
| Playtesting (slice \+ full game)  | 5 testers each  | \$0.15  | \$2.20 |
| **Total**  | about 5.3M tokens  | **\< \$1**  | **\< \$15** |

Development agents (4.2) run under the developer's own Claude Code plan and are not part of the game's API budget. 

**Checking projections against reality:** The agent\_calls log (4.6) records real token use for every attempt. During development, actual tokens per run are compared with this section after each test round, and the budget is updated if they differ by more than 20%. 

**Cost controls:** 

**Small prompts:** a 1,000-token cap per call and exactly 5 structured memories per crew member. Full history is never sent. 

**Cheapest model that passes the tests:** Haiku 5.5 with thinking off, escalating only if the tests in 4.7 require it. 

**Daily attempt budget:** 150 API attempts per player per day, **retries included**. A normal run uses about 80, or 100 with the Narrator. Above the budget, the fallback rules take over. 

**Shared retry budget:** at most 2 retries per mission. 

**Batch API for bulk testing:** half price for test passes that don't need instant results. **No AI where rules work:** allowed actions, hazards, events, memories, cargo and mission time are all rules. 

**4.4 Technical Requirements and Constraints** 

**Requirements:**

| Area  | Requirement |
| :---- | :---- |
| Device  | Android 8.0 (API 26\) or newer; internet connection to launch missions |
| Backend  | One Ktor server (1 vCPU and 1 GB RAM are enough for the capstone), SQLite, HTTPS |
| AI  | Claude API account; the API key is stored only on the backend |
| Data  | No personal data is collected; nothing that identifies a player is sent to Claude |

Starship Dispatch · Game Design Document v0.1 19 / 23   
**Constraints:** 

| Constraint  | Limit or target  | Design response |
| :---- | :---- | :---- |
| **API rate  limits** | Set by the API account's usage tier. Capstone peak: about 30 requests per minute (5 playtesters launching at once). At 10,000 daily players: about 1,700 requests per minute at peak | Backend queue; the votes for one hazard are sent together; confirm the account's real limits before AI integration begins; raise the tier before any public launch |
| **Context  window** | Model limit: 1M tokens. Our own cap: **1,000 input tokens per call** (average about 800\) | Every call is stateless, so nothing builds up between calls; each crew member keeps 5 memories; a test measures prompt size with the API's token-counting endpoint |
| **Processing  latency** | **One 30-second deadline per mission**; 6-second timeout per call; **2 retries shared by the whole mission**. Worst case: 2 hazards × (6 s \+ 6 s retry) \= 24 s | All calls start at launch; the shortest mission is 10 minutes; no "speed up" button; votes not finished by the deadline use the fallback rules |
| **Output size**  | max\_tokens 150; quote ≤ 80 characters  | Short replies keep cost and latency low and fit the report screen |
| **Refusals and cut-offs** | A refused or cut-off reply has no usable vote  | The stop reason is checked before parsing; it counts as a failed attempt |
| **Availability**  | ≥98% of crew decisions made by AI  | Retries within the shared budget, then memory aware fallback with the "Comms static" icon |
| **Cost**  | **Daily budget: 150 API attempts per player, retries included.** At most about \$0.026 per player per day; typically about \$0.01 per run | Attempts are counted from the call log; above the budget, the fallback rules take over |

**Constraints that became features:** 

**Latency → missions are timers.** The AI has minutes to think, and results are revealed when the shuttle returns. The *"Shuttle 2 is returning early"* alert turns a technical event into a story beat. **Context cap → crew remember only 5 things,** and strong memories are kept first, so crew remember what matters. That selectiveness is part of their personality. 

**Cost → one agent, everything else rules.** Budget pressure is what led to building the game around a single core agent. 

**4.5 System Architecture**

| Part  | Technology  | Responsibility |
| ----- | :---- | :---- |
| **Mobile app**  | Kotlin Multiplatform \+ Compose Multiplatform (Android build) | Screens, countdown timers, local notifications. Holds no API key and doesn't decide outcomes. |
| **Backend**  | Ktor (Kotlin) \+ SQLite, single server  | Rules engine (final say), ship time, run state, memories, relationships, all Claude API calls, reply checking, call logging |
| **Shared  module** | Kotlin \+ kotlinx.serialization  | Data models and JSON contracts used by both app and backend; rules engine; safety formula. The app uses the rules engine only to preview safety %. |
| **AI**  | Claude API via the official Anthropic Java SDK (called from Kotlin) | Crew Agents (Narrator later) |

Starship Dispatch · Game Design Document v0.1 20 / 23   
Starship Dispatch doesn't use Unity or Unreal. Its "game engine" is the **Kotlin rules engine** on the backend plus the **Compose client** that renders the game state. The AI pipeline (4.6) delivers typed game objects into that engine. 

Players are identified by an anonymous device ID. There are no accounts, and **the device ID is never sent to Claude**. 

**The player never types text.** All input is button choices, so nothing the player does can manipulate an agent's prompt. 

**4.6 AI Pipeline: From Game State to Game Engine** 

Every mission follows the same path. Each stage has a fixed input and output format, and every failure is detected and recorded rather than ignored.

| \#  | Stage  | Input → Output  | If it fails |
| :---: | ----- | :---- | :---- |
| 1  | **Trigger** —  player taps  Launch | Button tap → LaunchRequest JSON ( planetId , crewIds , order ) sent to the backend | App shows "No connection"; nothing is launched |
| 2  | **Load state**  | SQLite rows → CrewContext per crew member (applied state only; sealed results from other missions are not visible) | Server error logged; launch rejected |
| 3  | **Prepare the  vote** (rules) | CrewContext \+ hazard → allowed actions and which memories apply | Unit-tested |
| 4  | **Build prompt**  | Everything in the input contract (B.1) → API request: fixed system prompt, crew state as compact JSON, and an output schema whose action list is the allowed actions | Prompt size checked against the 1,000- token cap (4.4) |
| 5  | **AI node** —  Claude Haiku 5.5 | API request → response  | Timeout, API error, refusal or cut-off → retry if the mission's shared retry budget and deadline allow, otherwise fallback rules |
| 6  | **Check stop  reason, then parse** | Stop reason must be a normal finish; text → CrewVoteDto (kotlinx.serialization) | Refusal, max\_tokens cut-off or parse error → counts as a failed attempt (as stage 5\) |
| 7  | **Check**  | CrewVoteDto → CrewVote game object: protected crewmate aboard, quote ≤ 80 characters, profanity filter | Failed check → counts as a failed attempt (as stage 5\) |
| 8  | **Resolve**  (rules) | All CrewVote s → hazard result (leader's decision, safety check, cargo, injury, time). Stages 3–8 repeat for the next hazard if the mission continues | Deterministic code with a seeded random generator, so failures reproduce in tests |
| 9  | **Seal**  | Mission result → saved as pending, with the shuttle's return time and the time the crew turn back (if early) | Transaction rolled back; mission retried |
| 10  | **Apply at  return** | Pending result → cargo, injuries (recovery starts now), deaths, memories and relationship changes become active; MissionReport built | Template fallback always exists |
| 11  | **Client**  | MissionReport JSON → Compose screens  | Report cached; shown when the app reconnects |

Starship Dispatch · Game Design Document v0.1 21 / 23   
**Data at each end of the AI node** (full contract and examples in Appendix B): 

**In:** the crew member, their memories (with which ones apply), who's aboard and how they feel about them, the planet and hazard, the cargo and events so far this mission, the order, the ship's situation, and the allowed actions (B.1, B.2). 

**Schema:** the reply must contain action (one of the allowed actions for this call), protect (a crewmate's name or null) and reason (B.3). 

**Out:** { "action": "abort", "protect": "Vasquez", "reason": "Not losing another one. Not like Reyes." } (B.4) 

**To the app:** the mission report with votes, decision, cargo, time and relationship changes (B.5). 

When the stop reason shows a normal finish, structured output guarantees valid JSON with an allowed action. Stage 7 checks what a schema can't, such as whether Vasquez is actually aboard. 

**Recall:** A recalled shuttle's sealed result is cut off at the recall time. Hazards the crew hadn't finished yet are discarded, and the shuttle returns within 10 minutes with what it had collected. 

**Keeping the pipeline from breaking silently:** 

**One source of truth for every JSON format.** The shared Kotlin module defines LaunchRequest , CrewVoteDto and MissionReport once. The app and backend both compile against it, so a format change that breaks either side fails the build, not the game. 

**Contract tests:** recorded example replies (valid, invalid, refused, cut off) run through stages 6–8 in unit tests. 

**Every API attempt is logged** in an agent\_calls table with the mission ID, stage reached, stop reason, latency, input and output tokens (from the API's usage report), and result ( ok , retried or fallback ). **Failures are visible to the player too.** A fallback decision shows the "Comms static" icon. 

**4.7 Prompt Evaluation and Player Testing** 

Because the allowed actions keep crew in character unless a memory applies, the tests measure two things **separately**: ordinary variation in AI choices, and changes caused by memories. 

**Prompt tests** (each prompt run 10 times): 

| Test  | What it checks  | Pass mark |
| :---- | :---- | :---- |
| **Consistency:** 12 scenarios with no strong memory (3 per trait) | The same situation gets the same choice | The most common choice in ≥8 of 10 runs, and it matches the trait's usual action |
| **Paired memory tests:** 8 scenarios, each run with and without a strong memory that applies | The memory changes the decision  | Without the memory: the usual choice in ≥8 of 10 runs. With it: a different choice in ≥7 of 10 runs |
| **Explanation:** the same 8 paired  scenarios | When the memory changed the vote, the quote names the  crewmate or hazard from it | ≥7 of 10 changed votes |
| **Reliability:** all 280 calls  | Normal stop reason and a reply that passes stage 7 | ≥98% |

Large test passes that aren't needed right away use the **Batch API**, which costs half as much but returns results later. Quick tuning passes use normal calls. If the Rift Expansion is built, 6 more paired scenarios (2 per alien condition) are added.

Starship Dispatch · Game Design Document v0.1 22 / 23   
**Playable slice test:** Before the full game is built, a short slice tests the defining moment with real players: 

**Slice contents:** 4 crew, a few planets, sped-up timers, one strong memory seeded early, and the Crew Log. 

**Three questions for each tester:** 

Did they **notice** a crew member's behavior change? 

Can they **explain why** it changed? 

Did they **change their next dispatch** because of it? 

**Target:** at least 3 of 5 testers say yes to each. 

**Full playtest goal:** Asked "What was the most memorable moment?", at least 3 of 5 testers name a crew member's decision. Testers are also asked whether any vote other than the leader's mattered to them. If not, a player-chosen leader is the first refinement to try (Appendix E). 

**4.8 Balance Simulation** 

The Balance Simulator plays 1,000 runs using the rules version, including the memory-aware rules, so it can measure memory-driven changes at no API cost. It reports more than win rate: 

| Metric  | Target |
| :---- | :---- |
| Win rate (simple-strategy bot)  | 40–60% |
| Ship time with at least one crew combination able to fly  | ≥90% |
| Ship time with 3 or more possible crew combinations  | ≥60% |
| Downtime (no one able to fly, waiting or resting)  | ≤10% of ship time |
| Crew alive at the end of a run (average)  | ≥3 |
| Runs with at least one memory-driven change  | ≥70% |
| Memory-driven changes per run  | 2–5 |
| How often a non-leader's vote affected the outcome (through Protect)  | Tracked and compared with playtest answers |

If a target is missed, the first values to tune are base safety, injury duration, the chance of death, and how fast Distrust eases (Appendix A).

Starship Dispatch · Game Design Document v0.1 23 / 23 

---

**STARSHIP DISPATCH · GAME DESIGN DOCUMENT V0.1** 

**Appendix A — Rules Reference** 

Appendix to the Starship Dispatch Game Design Document · October 2026 

**A.1 Safety Check** 

Safety \= 60% 

\+ 30% if a crew member who counters the hazard is aboard 

\+ 5% × leader's Rank 

\+ 5% if a Bonded pair is aboard 

− 8% × danger stars (+1 star if no Pilot is aboard) 

− 15% if the crew push deeper 

Limited to 10%–95%. 

All values are starting points, tuned with the Balance Simulator (4.8). 

**Examples:** 

Okafor (Rank 3\) and Lin, 3★ ore planet, Structural hazard, no Engineer, no Pilot: 60 \+ 0 \+ 15 − 24 − 8 \= **43%**, shown on the Dispatch screen. If Okafor pushes deeper: **28%**. 

Okafor and Reyes, 4★ planet, Fauna hazard (Okafor counters it): 60 \+ 30 \+ 15 − 32 \= **73%** per hazard, or about 53% to get past both. Pushing deeper at both: 58% each, about 34% for both. 

**A.2 Actions** 

| Action  | Cargo  | Safety  | Mission  | Time for this part of the trip |
| :---- | ----- | :---- | :---- | :---- |
| Push deeper  | This hazard's share ×1.5 if passed  | −15%  | Continues  | ×1.25 |
| Proceed  | This hazard's share if passed  | —  | Continues  | ×1 |
| Abort  | Nothing from this hazard; keep what's collected | No  check | Ends now  | ×0.5 |
| Protect  *(personal)* | —  | —  | Protector takes the injury if the check fails | — |

**Disagreement:** The leader (highest Rank aboard) decides. Ties go to the Pilot, then to the crew member who has been aboard the ship longest. 

**Disobeyed:** Abort under "Bring it home", or Push deeper under "Nobody gets hurt". 

**A.3 Failure, Injury and Death** 

**Failed check:** This hazard's share is lost. One crew member is injured, at random unless protected. The mission ends, and the shuttle returns with the cargo collected before this hazard. 

**Injury:** 2 hours of ship time, or 1h / 30 min with Medbay. Recovery starts when the shuttle returns. **Death (4–5**★ **only):** 25% chance that the injured crew member dies, or 12.5% with a Medic aboard.  
**A.4 Relationships** 

Each crew member has a score from −3 to \+3 toward every other crew member, starting at 0\. Changes apply when the shuttle returns. 

| Event  | Change |
| :---- | :---- |
| Successful mission together  | \+1 |
| Protected by them  | \+2 toward the protector |
| Overruled by them  | −1 toward the leader (−2 with Void Insomnia) |
| Injured after they pushed deeper and I didn't  | −1 toward them |
| Each jump  | Every negative score moves 1 step toward 0 |

**Bonded:** both scores are \+2 or higher. 

**Distrust:** either score is −2 or lower. They refuse to fly together. 

**A.5 Crew Rules: Allowed Actions and Fallback Votes** 

**Allowed actions by trait** (used with and without AI): 

| Trait  | Allowed actions  | Usual choice (fallback vote) |
| ----- | :---- | :---- |
| Reckless  | Push deeper, Proceed  | Push deeper |
| Cautious  | Proceed, Abort  | Abort on 3★+ planets or after an injury this mission; otherwise Proceed |
| Greedy  | Push deeper, Proceed  | Push deeper on Ore planets, and on Fuel planets when fuel is below the next jump cost; otherwise Proceed |
| Loyal  | "Bring it home": Push deeper, Proceed. "Nobody gets hurt": Proceed, Abort. "Your call": all three | Push deeper / Abort on 3★+, otherwise Proceed / Proceed. Protects any Bonded crewmate aboard |

When a strong memory applies (A.7), **all actions are allowed.** 

**Memory-aware fallback votes** (used without AI, replacing the usual choice when the memory applies): 

| Strong memory  | Fallback vote |
| :---- | :---- |
| CREWMATE\_DIED\_AFTER\_MY\_VOTE  | Abort, and protect the lowest-ranked crewmate aboard |
| HURT\_BY\_CREWMATE\_PUSH  | Abort if that crewmate usually pushes deeper, otherwise Proceed; never protect them |
| MY\_DISOBEDIENCE\_HURT\_CREWMATE  | Follow the order: Push deeper under "Bring it home", Abort under "Nobody gets hurt" on 3★+ planets, otherwise Proceed |
| HURT\_CREWMATE\_WHILE\_AFFECTED *(Rift)* | Protect that crewmate |

No one protects a crewmate they distrust. In the Rift Expansion, an alien condition replaces the trait's allowed actions while it lasts.

Starship Dispatch · Game Design Document v0.1 2 / 4   
**A.6 Hazard Selection Rules** 

For each sector (and each Deep Scan), the rules pick each planet's hazards from those valid for its danger level: 

1\. No hazard appears twice in the same sector. 

2\. If any living crew member has a strong memory, at least one planet's first hazard matches that memory's hazard category. 

3\. If any crew member is injured or in a Distrust pair, at least one planet's first hazard is countered by that crew member's class. 

4\. All other hazards are random. 

**A.7 Memory Types** 

| Type  | Strength  | Recorded when  | Applies when  (strong only) |
| ----- | ----- | :---- | :---- |
| CREWMATE\_DIED\_AFTER\_MY\_VOTE  | Strong  | A crewmate died at a hazard where I voted Push deeper | Any 4–5★ planet with a crewmate aboard |
| HURT\_BY\_CREWMATE\_PUSH  | Strong  | I was injured after a crewmate pushed deeper and I didn't | That crewmate is  aboard |
| MY\_DISOBEDIENCE\_HURT\_CREWMATE  | Strong  | I disobeyed the order and a crewmate was injured at that hazard | The order is not "Your call" |
| HURT\_CREWMATE\_WHILE\_AFFECTED *(Rift)* | Strong  | A crewmate was injured at a hazard where I voted under an alien condition | That crewmate is  aboard |
| INJURED\_AT\_HAZARD  | Normal  | I was injured (any other case)  | — |
| OVERRULED\_BY  | Normal  | The leader's vote was followed instead of mine | — |
| BIG\_HAUL  | Normal  | The mission returned at least 1.5× the listed reward of the hazards passed, on a 4–5★ planet | — |
| PROTECTED\_BY  | Normal  | A crewmate took an injury for me  | — |

**Fading:** a strong memory stays strong through the sector where it formed and the next sector, then becomes normal. 

**Limit:** each crew member keeps 5 memories. When a new memory arrives and the list is full, the oldest normal memory is removed. If all 5 are strong, the oldest strong memory is removed. 

**A.8 Cargo and Mission Return Time** 

Share per hazard \= listed reward ÷ number of hazards (rounded down) 

Cargo \= sum of shares passed (×1.5 for each share passed with Push deeper) Time per hazard \= planned duration ÷ number of hazards   
Return time \= sum of time for each hazard reached 

(×1.25 if pushed, ×0.5 if aborted) 

The mission ends after an Abort, a failed check, or the last hazard.

Starship Dispatch · Game Design Document v0.1 3 / 4   
**Examples:** 

| Planet  | What happened  | Cargo  | Return time |
| :---- | :---- | :---- | :---- |
| 4★ fuel (110, 60 min)  | Aborted at the first hazard  | 0  | 30 × 0.5 \= **15 min** |
| 3★ ore (105, 40 min)  | Pushed deeper at the first hazard and failed  | 0  | 20 × 1.25 \= **25 min** |
| 3★ fuel (70, 40 min)  | Proceeded past both hazards  | 35 \+ 35 \= **70**  | **40 min** |
| 3★ fuel (70, 40 min)  | Pushed deeper past both hazards  | 52 \+ 52 \= **104**  | 25 \+ 25 \= **50 min** |
| 1★ fuel (20, 10 min)  | Pushed deeper and passed  | **30**  | **12.5 min** |

Results are revealed on schedule. The Bridge countdown changes to the real return time at the moment the crew turn back (halfway through the actual trip), not at launch. 

**A.9 Ship Time, Planets and Recall** 

**Ship time** runs while at least one shuttle is out. Deep Scan (+1h) and Rest (until the next crew member recovers) advance it instantly. 

**Tutorial:** the first 2 missions don't advance the storm. 

**Planet generation:** each sector's first 4 planets include at least 2 fuel planets, whose combined listed fuel is at least 1.2× the next jump cost. Each Deep Scan reveals 2 planets, at least one of them fuel. **Depletion:** each planet can be visited once; a planet with a shuttle on the way can't be chosen again. **Storm warning:** if a mission's longest possible return time (every hazard pushed) is later than the storm's arrival, the Dispatch screen warns before launch. 

**Recall:** the shuttle keeps the cargo from hazards already finished, discards the rest of its sealed result, and returns within 10 minutes (or at its original return time, if sooner). 

**Jump:** needs every shuttle home and enough fuel. Leftover fuel and ore carry over; unvisited planets are left behind.

Starship Dispatch · Game Design Document v0.1 4 / 4 

---

**STARSHIP DISPATCH · GAME DESIGN DOCUMENT V0.1** 

**Appendix B — AI Pipeline Data** 

Appendix to the Starship Dispatch Game Design Document · October 2026 

**B.1 Crew Agent Input Contract** 

Everything the Crew Agent receives for one vote:

| Field  | Contents  | Why the agent needs it |
| :---- | :---- | :---- |
| crewMember  | Name, class, trait, rank  | Who they are |
| isLeader  | Whether their vote decides  | A leader's choice carries more weight |
| memories  | All 5: type, strength, whether it applies now, sector, hazard, crewmate, when a strong memory fades | Their history |
| aboard  | Each crewmate: name, class, trait, rank, and this crew member's relationship score toward them | Who they're with; whether to  protect someone |
| planet  | Resource type (fuel or ore), danger, planned duration  | Greed and risk |
| hazard  | Name, category, its number (1 of 2), whether a counter class is aboard | The situation |
| missionSoFar  | Cargo collected, earlier hazards and their results, injuries this mission | A Cautious crew member aborts after an injury |
| order  | The Captain's Order  | Obedience |
| ship  | Fuel, fuel needed for the next jump, storm distance in sectors and ship hours | Urgency |
| allowedActions  | The actions the rules allow for this vote  | Limits the choice; also used to build the output schema |
| condition *(Rift  only)* | An active alien condition, if any  | Explains strange behavior |

**B.2 Example Input (Stage 4\)** 

{ 

"crewMember": { "name": "Okafor", "class": "Soldier", "trait": "Reckless", "rank": 3 }, "isLeader": true, 

"memories": \[ 

{ "type": "CREWMATE\_DIED\_AFTER\_MY\_VOTE", "strength": "strong", "appliesNow": true, "sector": 3, "hazard": "Swarm nest", "crewmate": "Reyes", "strongThroughSector": 4 }, { "type": "BIG\_HAUL", "strength": "normal", "appliesNow": false, "sector": 2 } \], 

"aboard": \[ 

{ "name": "Vasquez", "class": "Engineer", "trait": "Greedy", "rank": 2, "myRelationship": 1 } \], 

"planet": { "resource": "fuel", "danger": 4, "plannedMinutes": 60 }, 

"hazard": { "name": "Radiation spike", "category": "Environmental", "number": 1, "of": 2, "counterAboard": false }, 

"missionSoFar": { "cargo": 0, "earlierHazards": \[\], "injuries": \[\] }, 

"order": "BRING\_IT\_HOME",   
"ship": { "fuel": 120, "fuelNeededToJump": 175, "stormSectorsAway": 1, "stormShipHours": 2.5 }, "allowedActions": \["push\_deeper", "proceed", "abort"\] 

} 

Okafor is Reckless, so normally only push\_deeper and proceed would be allowed. His strong memory applies (a 4★ planet with a crewmate aboard), so abort is allowed too. 

**B.3 Output Schema (Stage 4\)** 

Enforced by the API's structured output. The action list is built for each call from allowedActions . 

{ 

"type": "object", 

"properties": { 

"action": { "type": "string", "enum": \["push\_deeper", "proceed", "abort"\] }, "protect": { "type": \["string", "null"\] }, 

"reason": { "type": "string" } 

}, 

"required": \["action", "protect", "reason"\], 

"additionalProperties": false   
} 

**B.4 Crew Agent Reply (Stage 5\)** 

{ "action": "abort", "protect": "Vasquez", "reason": "Not losing another one. Not like Reyes." }

Starship Dispatch · Game Design Document v0.1 2 / 3   
**B.5 Mission Report Sent to the App (Stage 11, Abbreviated)** 

{ 

"missionId": "m-0412", 

"returnedEarly": true, 

"minutesAway": 15, 

"hazards": \[{ 

"name": "Radiation spike", 

"votes": \[ 

{ "crew": "Vasquez", "action": "push\_deeper", "quote": "We need every drop." }, { "crew": "Okafor", "action": "abort", "protect": "Vasquez", 

"quote": "Not losing another one. Not like Reyes." } 

\], 

"decision": "abort", 

"decidedBy": "Okafor" 

}\], 

"cargo": { "fuel": 0 }, 

"relationshipChanges": \[ { "from": "Vasquez", "to": "Okafor", "change": \-1 } \], "usedFallback": false 

}

Starship Dispatch · Game Design Document v0.1 3 / 3 

---

**STARSHIP DISPATCH · GAME DESIGN DOCUMENT V0.1** 

**Appendix C — Rift Expansion (Stretch)** Appendix to the Starship Dispatch Game Design Document · October 2026 

Built only if everything else in the schedule is done, and cut as one package if not. It reuses the existing systems: one event, one special sector, new hazard and condition data, and one new loss condition. 

**C.1 The Rift Route** 

On arrival in Sector 3, a special event can appear: *"Unstable rift detected. Jump through: 150 fuel."* In **the Rift**, the storm can't follow, so ship time no longer matters. Instead: 

There are only **4 planets**, each visited once, and Deep Scans don't work. 

All are 4–5★ **fuel** planets with Fauna, Environmental and Temporal hazards. 

**Win:** Collect 200 fuel and jump from the Rift to Haven. 

**New way to lose — Stranded:** fuel below 200, no planets left and no shuttles out. 

|  | Storm route  | Rift route |
| :---- | :---- | :---- |
| Pressure  | **Time:** the storm is coming  | **Resources:** fuel and crew are limited |
| Key question  | "Can I jump in time?"  | "Can I survive with what I have?" |

**C.2 Alien Conditions** 

Temporary conditions caught in the Rift: 

| Condition  | Caused by  | How the crew member acts |
| ----- | :---- | :---- |
| **Void Insomnia**  | A Temporal eddy  | Irritable: being overruled costs −2 relationship instead of −1 |
| **Spore  Euphoria** | A failed Fauna check  | No restraint: allowed actions become Reckless's, and they ignore orders |
| **Xeno-Dread**  | A failed Echo of Self  check | Panics: allowed actions become Cautious's, and they never protect anyone |

Each crew member aboard has a 50% chance of catching the condition, or 25% with a Medic aboard. A condition lasts the crew member's next 2 missions, or until they spend 1 hour in the Medbay. **Conditions are always visible; memories are the surprise.** A condition shows as an icon on the Crew and Dispatch screens, so the player always knows why someone is acting strangely. A change caused by memory has no icon, and the player has to notice it. 

**A condition can lead to a memory, and the memory can lead to a later change in behavior.** If a Spore-Euphoric Lin gets Vasquez hurt, she keeps a strong memory once it wears off (*"I got Vasquez hurt while I wasn't myself"*), and Cautious Lin becomes even more protective of him.  
**C.3 Temporal Hazards** 

Rift only, countered by no one:

| Hazard  | Effect |
| :---- | :---- |
| Time slip  | The shuttle is thrown back early: the mission ends and this hazard's share is lost |
| Temporal eddy  | This part of the trip takes twice as long; crew aboard may catch Void Insomnia |
| Echo of Self  | The crew meet their future selves; a failed check causes Xeno-Dread instead of an injury |

Starship Dispatch · Game Design Document v0.1 2 / 2 

---

**STARSHIP DISPATCH · GAME DESIGN DOCUMENT V0.1** 

**Appendix D — Schedule (7 Weeks)** 

Appendix to the Starship Dispatch Game Design Document · October 2026 

| Week  | Work  | Milestone |
| ----- | :---- | :---- |
| 1 ✔  | GDD  | This document |
| 2  | Shared rules module \+ tests (cargo shares, mission time, ship time, depletion, Deep Scan, Rest, recall, allowed actions, memory-aware rules); Bridge, Scan, Dispatch, Report and Crew screens with sped-up timers | **Rules version playable start to finish, no AI** |
| 3  | Ktor \+ SQLite backend; AI pipeline (4.6) with call logging; Crew Agent. **Playable slice:** 4 crew, a few planets, sped-up timers, one seeded strong memory, Crew Log; slice test with 3–5 players | **Players notice the change,  understand why, and change their next dispatch** (4.7) |
| 4  | Paired prompt tests; tune the Crew Agent; decide on the escalation step if needed | **Crew Agent passes all tests** |
| 5  | Full content (5 sectors, events, upgrades, recruits); Balance Simulator with the metrics in 4.8; tuning | Simulator targets met |
| 6  | Notifications, "returning early" alerts, storm warnings, polish; full playtest with 5 people | Feature complete |
| 7  | Fixes from playtest; buffer; final submission. Narrator, then Rift Expansion, only if everything else is finished | Submitted |

**If behind schedule, cut in this order:** 

1\. Rift Expansion (stretch) 

2\. Narrator agent (keep templates) 

3\. Notifications 

4\. Recruits (Kade, Mira) 

5\. Level 2 upgrades 

**Never cut:** Crew Agents, the memory system and memory-aware fallback rules, the Crew Log, the AI pipeline checks and logging, the prompt tests, the ship-time storm, and win/loss.

---

**STARSHIP DISPATCH · GAME DESIGN DOCUMENT V0.1** 

**Appendix E — Future Ideas** 

Appendix to the Starship Dispatch Game Design Document · October 2026 

These are deliberately outside the capstone scope:

| Idea  | Why it's interesting  | Why it's not in the capstone |
| :---- | :---- | :---- |
| **Player-chosen mission leader**  | Makes every crew member's vote matter more | First refinement to try if playtests show players only care about the leader |
| **Real-time storm mode**  | More tension for players who want it | The capstone uses ship time so casual players never lose while away |
| **Alien conditions on the main route**  | The cheapest way to add variety to the Crew Agent | Part of the Rift Expansion first |
| **Crew vote on taking the Rift**  | Route choice becomes a crew decision too | Needs the Rift first |
| **Déjà vu**  | A crew member "remembers" a hazard's outcome before it  happens | Hard to explain to the player and to test |
| **False memories, time loops, a future crew member appearing** | Strong sci-fi hooks that play with the memory system | Would weaken the reliable  memories the Crew Agent  depends on |
| **AI-written sector events**  | Events tailored to the crew's history | Rules and 6 pre-written events are enough for now |
| **iOS release, Survivor planets, Social  hazards, rank progression, Legacy bonuses, player accounts** | Content and platform growth  | Content volume, not core design |

