# F28, attempt 1: request

## System block 1: context (cached)

# Starship Dispatch GDD v1.5: sections cited by F28


### 2.12 Upgrades

| Module | Effect | Cost |
|---|---|---|
| Shuttle Bay | 3 shuttles at once (start: 2) | 100 ore |
| Fuel Refinery | +20% fuel on each hazard's share (A.8) | 80 ore |
| Medbay | Injuries heal in 1 hour instead of 2 | 80 ore |

The player starts with no fuel or ore and can usually afford the first upgrade in Sector 1, so the decision is **which to buy first**.


# GDD sections cited by the features this one depends on, directly or through other features (already built)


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

### A.9 Ship Time, Tutorial, Recall and Jumping

- **Ship time** runs while at least one shuttle is out, one-for-one with real time (a 60-minute mission is 1 hour of ship time). Deep Scan (+1 hour) and Rest (to the next recovery) advance it instantly and are available only with every shuttle home; Rest only when someone is injured. That instant ship time counts like any other: injury timers run down (a Deep Scan can heal someone), relationships ease at each 3-hour mark (A.4), and a Rest recovers everyone whose recovery comes at that moment.
- **The storm reaches the ship** only once ship time passes its arrival: at exactly the arrival (for example, exactly 18 hours in Sector 4) the ship is still safe.
- **Confirmation:** Rest or Deep Scan that would let the storm reach the ship, and a launch whose longest possible return time (every hazard pushed) is later than the storm's arrival, ask for confirmation first. The launch check uses the arrival as it stands at launch: a storm-tracking beacon on the planet isn't counted, since the crew might not get past it. Event options that would let the storm reach the ship aren't offered (every event has a safe option).
- **Tutorial:** two scripted missions on two fixed 1★ planets outside Sector 1's four, 2 minutes each, with fixed outcomes (2.2). Deep Scan, Rest, Recall, upgrades and jumping are locked, and the storm doesn't move, until both missions are collected. Only the two tutorial missions can be launched until then, mission 2 after mission 1 is collected; Sector 1's four planets unlock after. The tutorial planets leave with the tutorial (mission 2's isn't offered again, though it aborts at its first hazard). Both missions run on the rules version: votes and quotes the script doesn't give come from it, Okafor's cave-in abort protects Lin (so she is shielded), A.8's multipliers apply to the 2 minutes (push 2.5 minutes, abort 1), and the report shows the safety chance as usual. Ship time still runs during the tutorial, so injury timers do too; only the storm holds.
- **Recall:** each hazard is decided at the end of its part of the trip. A recall turns the shuttle back as if the crew had aborted at their next hazard: decided hazards keep all their results, and the rest of the sealed result is discarded. A hazard whose part ends exactly at the recall counts as decided. If the abort rule's return time is already past, the shuttle is home at the recall moment. A shuttle whose crew already turned back on their own can't be recalled, and a recalled report has `returnedEarly: true`.
- **Once the storm has reached the ship** the run is over: no launch, recall, Deep Scan, Rest or jump.
- **Jump:** needs every shuttle home and enough fuel. Leftover fuel and ore carry over; unvisited planets are left behind. Each jump also eases every relationship score one step toward 0 (A.4), applied together with the jump. Once the storm has reached the ship the run is lost, so there's no jump.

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


# Contract sections (GDD Appendix B), included in every brief: JSON field names and shapes come from here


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


# Checklist rows of the features this one depends on (already built)


- F05 Cargo and return time, including the Engineer's +20% ore (GDD A.8, 2.6, 2.12): types CargoAndTime; test CargoAndTimeTest

- F16 Ship time and the void storm (GDD 2.10, A.9): types ShipClock; test ShipClockTest


# Existing Kotlin files in module 'shared' (Gradle: :core:domain)


## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/content/ContentLoader.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.content

import com.pumpkincoding.starshipdispatch.core.domain.contract.HazardResult
import com.pumpkincoding.starshipdispatch.core.domain.crew.FallbackQuotes
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.Backstory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.util.Error
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Why a content file was rejected (GDD v1.5 4.9). */
sealed interface ContentError : Error {
    data class Malformed(val message: String) : ContentError
    data class WrongFile(val expected: String, val game: String, val contentType: String) : ContentError
    data class UnsupportedSchemaVersion(val version: Int) : ContentError
    data class TextTooLong(val item: String, val length: Int, val limit: Int) : ContentError
    data class PlaceholderNotAllowed(val item: String, val placeholder: String) : ContentError
    data class Duplicate(val item: String) : ContentError
}

/**
 * The crew's fixed quotes from `crew-lines.json` (GDD v1.5 4.9, 3.5). As the rules version's [FallbackQuotes], a
 * vote's quote is the crew member's memory line when a strong memory drove it (Okafor's backstory uses his backstory
 * line), otherwise their action line, otherwise the action's name as a sentence. `{crewmate}` is filled from the
 * memory; a filled line longer than 80 characters (4.6 stage 7) falls through to the next choice.
 */
class CrewLines internal constructor(
    private val actions: Map<Pair<String, Action>, String>,
    private val memories: Map<Pair<String, MemoryType>, String>,
    private val backstories: Map<String, String>,
    private val refusals: Map<String, String>,
) : FallbackQuotes {

    override fun quote(crewMember: CrewMember, action: Action, memory: CrewMemory?): String {
        val speaker = crewMember.name.lowercase()
        if (memory != null) {
            val line = if (memory in Backstory.forCrew(crewMember)) {
                backstories[speaker]
            } else {
                memories[speaker to memory.type]?.let { fillOrNull(it, memory.crewmate) }
            }
            line?.takeIf { it.length <= ContentLoader.QUOTE_LIMIT }?.let { return it }
        }
        actions[speaker to action]?.let { return it }
        return plainDefault(action)
    }

    /** [crewMember]'s refusal to fly with [crewmate] (Distrust, 2.3 Dispatch), or `null` if they have none. */
    fun refusal(crewMember: CrewMember, crewmate: String): String? =
        refusals[crewMember.name.lowercase()]?.let { fillOrNull(it, crewmate) }

    companion object {
        /** The action's name as a sentence, the last fallback (GDD v1.5 4.9). */
        fun plainDefault(action: Action): String = when (action) {
            Action.PUSH_DEEPER -> "Push deeper."
            Action.PROCEED -> "Proceed."
            Action.ABORT -> "Abort."
        }
    }
}

/** One hazard's setup and outcome lines from `hazard-text.json` (GDD v1.5 4.9). */
data class HazardLines(
    val setup: String,
    val passed: String,
    val failed: String,
    val aborted: String,
) {
    /** The outcome line for [result]; `{crewmate}` in a failed outcome is the crew member hurt. */
    fun outcome(result: HazardResult, injured: String? = null): String = when (result) {
        HazardResult.PASSED -> passed
        HazardResult.ABORTED -> aborted
        HazardResult.FAILED -> fill(failed, injured)
    }
}

/** The 12 hazards' lines, by hazard name (GDD 2.7, v1.5 4.9). */
class HazardText internal constructor(private val byName: Map<String, HazardLines>) {
    fun forHazard(name: String): HazardLines? = byName[name]
    val names: Set<String> get() = byName.keys
}

/** One choice of a sector event (GDD 2.11, A.10, v1.5 4.9). */
data class EventChoiceText(val key: String, val label: String, val effectText: String, val result: String)

/** One sector event's text (GDD 2.11, A.10, v1.5 4.9). */
data class SectorEventText(val id: String, val title: String, val intro: String, val choices: List<EventChoiceText>)

/** The sector events' text, by ID (E1-E6). */
class SectorEventsText internal constructor(private val byId: Map<String, SectorEventText>) {
    fun event(id: String): SectorEventText? = byId[id]
    val ids: Set<String> get() = byId.keys
}

/**
 * Loads the content tools' JSON (GDD v1.5 4.9): `crew-lines.json`, `hazard-text.json` and `sector-events.json`.
 * Checks the header, the placeholders each text may use, and the character limits (2.14 G3, 4.6 stage 7).
 */
object ContentLoader {
    const val GAME = "Starship Dispatch"
    const val SCHEMA_VERSION = 1

    /** Crew quotes: 80 characters (4.6 stage 7, G3). */
    const val QUOTE_LIMIT = 80

    /** Hazard setup and outcome lines, and an event's result line: 160 (G3). */
    const val LINE_LIMIT = 160

    /** Event introduction: 240 (G3). */
    const val EVENT_INTRO_LIMIT = 240

    /** Choice label: 60 (G3). */
    const val CHOICE_LABEL_LIMIT = 60

    private val json = Json { ignoreUnknownKeys = true }

    fun crewLines(text: String): Result<CrewLines, ContentError> {
        val file = decode<CrewLinesFile>(text) ?: return decodeError(text)
        header(file.header(), "crewLines")?.let { return Result.Error(it) }
        val actions = mutableMapOf<Pair<String, Action>, String>()
        val memories = mutableMapOf<Pair<String, MemoryType>, String>()
        val backstories = mutableMapOf<String, String>()
        val refusals = mutableMapOf<String, String>()
        for (line in file.lines) {
            checkText(line.id, line.text, QUOTE_LIMIT, allowed = setOf("{crewmate}"))?.let { return Result.Error(it) }
            val speaker = line.speakerId.lowercase()
            val fresh = when (line.kind) {
                "action" -> line.action?.let { actions.put(speaker to it, line.text) == null }
                "memory" -> line.memoryType?.let { memories.put(speaker to it, line.text) == null }
                "backstory" -> backstories.put(speaker, line.text) == null
                "refusal" -> refusals.put(speaker, line.text) == null
                else -> return Result.Error(ContentError.Malformed("${line.id}: unknown kind ${line.kind}"))
            } ?: return Result.Error(ContentError.Malformed("${line.id}: a ${line.kind} line needs its action or memory type"))
            if (!fresh) return Result.Error(ContentError.Duplicate(line.id))
        }
        return Result.Success(CrewLines(actions, memories, backstories, refusals))
    }

    fun hazardText(text: String): Result<HazardText, ContentError> {
        val file = decode<HazardTextFile>(text) ?: return decodeError(text)
        header(file.header(), "hazardText")?.let { return Result.Error(it) }
        val byName = mutableMapOf<String, HazardLines>()
        for (h in file.hazards) {
            val parts = listOf("setup" to h.setup, "passed" to h.passed, "failed" to h.failed, "aborted" to h.aborted)
            for ((slot, t) in parts) {
                val allowed = if (slot == "failed") setOf("{crewmate}") else emptySet()
                checkText("${h.id}.$slot", t.text, LINE_LIMIT, allowed)?.let { return Result.Error(it) }
            }
            if (byName.put(h.name, HazardLines(h.setup.text, h.passed.text, h.failed.text, h.aborted.text)) != null) {
                return Result.Error(ContentError.Duplicate(h.id))
            }
        }
        return Result.Success(HazardText(byName))
    }

    fun sectorEvents(text: String): Result<SectorEventsText, ContentError> {
        val file = decode<SectorEventsFile>(text) ?: return decodeError(text)
        header(file.header(), "sectorEvents")?.let { return Result.Error(it) }
        val allowed = setOf("{crewmate}", "{crewmateA}", "{crewmateB}")
        val byId = mutableMapOf<String, SectorEventText>()
        for (e in file.events) {
            checkText("${e.id}.intro", e.intro.text, EVENT_INTRO_LIMIT, allowed)?.let { return Result.Error(it) }
            val choices = e.choices.map { c ->
                checkText("${e.id}.${c.key}.label", c.label, CHOICE_LABEL_LIMIT, allowed)?.let { return Result.Error(it) }
                checkText("${e.id}.${c.key}.result", c.result.text, LINE_LIMIT, allowed)?.let { return Result.Error(it) }
                EventChoiceText(c.key, c.label, c.effectText, c.result.text)
            }
            if (byId.put(e.id, SectorEventText(e.id, e.title, e.intro.text, choices)) != null) {
                return Result.Error(ContentError.Duplicate(e.id))
            }
        }
        return Result.Success(SectorEventsText(byId))
    }

    // --- Internals -------------------------------------------------------------------------------------------

    private inline fun <reified T> decode(text: String): T? = try {
        json.decodeFromString<T>(text)
    } catch (e: SerializationException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }

    private fun <T> decodeError(text: String): Result<T, ContentError> {
        val message = try {
            json.decodeFromString<Header>(text)
            "the items don't match the format"
        } catch (e: SerializationException) {
            e.message ?: "invalid JSON"
        } catch (e: IllegalArgumentException) {
            e.message ?: "invalid JSON"
        }
        return Result.Error(ContentError.Malformed(message))
    }

    private fun header(h: Header, contentType: String): ContentError? = when {
        h.game != GAME || h.contentType != contentType -> ContentError.WrongFile(contentType, h.game, h.contentType)
        h.schemaVersion != SCHEMA_VERSION -> ContentError.UnsupportedSchemaVersion(h.schemaVersion)
        else -> null
    }

    /** Checks [text]'s placeholders and its length with placeholders filled by a name up to 10 characters long. */
    private fun checkText(item: String, text: String, limit: Int, allowed: Set<String>): ContentError? {
        val found = PLACEHOLDER.findAll(text).map { it.value }.toList()
        found.firstOrNull { it !in allowed }?.let { return ContentError.PlaceholderNotAllowed(item, it) }
        val filled = found.fold(text.length) { length, p -> length - p.length + LONGEST_NAME }
        if (text.isBlank() || filled > limit) return ContentError.TextTooLong(item, filled, limit)
        return null
    }

    /** The longest crew name (the game's crew: Reyes, Okafor, Lin, Vasquez, Kade, Mira; Okafor's Tomas). */
    private const val LONGEST_NAME = 7
}

// Both braces escaped: Android's ICU regex engine rejects an unescaped "}", though the JVM accepts it.
private val PLACEHOLDER = Regex("""\{[^{}]*\}""")

/** Replaces `{crewmate}` with [name]; `null` when the line needs a name it doesn't get. */
internal fun fillOrNull(text: String, name: String?): String? =
    if ("{crewmate}" !in text) text else name?.let { text.replace("{crewmate}", it) }

/** For a failed hazard's outcome: the crew member hurt, or "a crewmate" if the report names no one. */
internal fun fill(text: String, name: String?): String = fillOrNull(text, name) ?: text.replace("{crewmate}", "a crewmate")

// --- The files' JSON (GDD v1.5 4.9) ---------------------------------------------------------------------------

@Serializable
internal data class Header(val game: String, val contentType: String, val schemaVersion: Int)

@Serializable
internal data class TextField(val text: String)

@Serializable
internal data class CrewLineItem(
    val id: String,
    val speakerId: String,
    val kind: String,
    val action: Action? = null,
    val memoryType: MemoryType? = null,
    val text: String,
)

@Serializable
internal data class CrewLinesFile(
    val game: String,
    val contentType: String,
    val schemaVersion: Int,
    val lines: List<CrewLineItem>,
) {
    fun header() = Header(game, contentType, schemaVersion)
}

@Serializable
internal data class HazardItem(
    val id: String,
    val name: String,
    val setup: TextField,
    val passed: TextField,
    val failed: TextField,
    val aborted: TextField,
)

@Serializable
internal data class HazardTextFile(
    val game: String,
    val contentType: String,
    val schemaVersion: Int,
    val hazards: List<HazardItem>,
) {
    fun header() = Header(game, contentType, schemaVersion)
}

@Serializable
internal data class ChoiceItem(
    val key: String,
    val label: String,
    val effectText: String,
    val result: TextField,
)

@Serializable
internal data class EventItem(
    val id: String,
    val title: String,
    val intro: TextField,
    val choices: List<ChoiceItem>,
)

@Serializable
internal data class SectorEventsFile(
    val game: String,
    val contentType: String,
    val schemaVersion: Int,
    val events: List<EventItem>,
) {
    fun header() = Header(game, contentType, schemaVersion)
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/content/GameContentDataSource.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.content

import com.pumpkincoding.starshipdispatch.core.domain.util.Result

/** The content files the game ships with (`content/`, GDD v1.5 4.9): crew quotes, hazard text and sector events. */
interface GameContentDataSource {
    suspend fun crewLines(): Result<CrewLines, ContentError>
    suspend fun hazardText(): Result<HazardText, ContentError>
    suspend fun sectorEvents(): Result<SectorEventsText, ContentError>
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/content/MemoryLines.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.content

import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.util.Error
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Where a memory line is shown. GDD 4.9 (Crew screen), 2.13 (Crew Log). */
@Serializable
enum class MemoryLineView {
    @SerialName("crewScreen") CREW_SCREEN,
    @SerialName("crewLog") CREW_LOG,
}

/** One template from `memory-lines.json`, written by the style-guide loop (assignment 6). */
@Serializable
data class MemoryLineTemplate(
    val memoryType: MemoryType,
    val view: MemoryLineView,
    val text: String,
    val score: Int,
    val provenance: String,
    val sources: List<String>,
)

/** The `memory-lines.json` file. Its JSON Schema is `schemas/memory-lines.schema.json` in the style-guide project. */
@Serializable
data class MemoryLinesFile(
    val game: String,
    val contentType: String,
    val schemaVersion: Int,
    val gddVersion: String,
    val generatedAt: String,
    val generator: String,
    val placeholders: Map<String, String>,
    val views: Map<String, String>,
    val lines: List<MemoryLineTemplate>,
)

/** Why `memory-lines.json` was rejected. The first problem found is reported. */
sealed interface MemoryLinesError : Error {
    /** Not JSON, or JSON that doesn't match the file contract (unknown field, unknown memory type...). */
    data class Malformed(val detail: String) : MemoryLinesError
    data class NotMemoryLines(val game: String, val contentType: String) : MemoryLinesError
    data class UnsupportedSchemaVersion(val version: Int) : MemoryLinesError
    data class DuplicateLine(val type: MemoryType, val view: MemoryLineView) : MemoryLinesError
    data class PlaceholderNotAllowed(val type: MemoryType, val view: MemoryLineView, val placeholder: String) :
        MemoryLinesError
    /** A required placeholder appears zero times or more than once. */
    data class PlaceholderCount(val type: MemoryType, val view: MemoryLineView, val placeholder: String, val count: Int) :
        MemoryLinesError
}

/**
 * Fills the memory-line templates in for one memory. GDD 4.9, 2.13, 3.3.
 *
 * Each memory type has one first-person Crew screen line and one third-person Crew Log line. A type with no
 * line in the file (the loop escalated it) returns `null`, and the screen shows its plain line instead (4.9).
 */
class MemoryLines private constructor(private val templates: Map<Pair<MemoryType, MemoryLineView>, String>) {

    /** The Crew screen line for [memory], e.g. "Tomas died at the cave-in. I pushed us deeper." */
    fun crewScreen(memory: CrewMemory): String? = fill(memory, MemoryLineView.CREW_SCREEN)

    /** The Crew Log line, shown as "<Name>: <line>" (2.13), e.g. "Lin: hurt at the acid storm because Okafor pushed deeper." */
    fun crewLog(ownerName: String, memory: CrewMemory): String? =
        fill(memory, MemoryLineView.CREW_LOG)?.let { "$ownerName: $it" }

    fun has(type: MemoryType, view: MemoryLineView): Boolean = (type to view) in templates

    private fun fill(memory: CrewMemory, view: MemoryLineView): String? {
        val template = templates[memory.type to view] ?: return null
        val values = PLACEHOLDERS.getValue(memory.type).associateWith { valueFor(it, memory) ?: return null }
        // One pass, so a filled-in name is never read as a placeholder itself.
        return PLACEHOLDER.replace(template) { values.getValue(it.value) }
    }

    companion object {
        /**
         * The placeholders each type's lines use (GDD 3.3: "Overruled by [leader]", "Hurt by [leader]'s push",
         * "Protected by [name]"; A.7). Every name comes from [CrewMemory.crewmate]. Mirrors `MEMORY_PLACEHOLDERS`
         * in the style-guide project's items.py.
         */
        val PLACEHOLDERS: Map<MemoryType, List<String>> = mapOf(
            MemoryType.CREWMATE_DIED_AFTER_MY_DECISION to listOf("{crewmate}", "{hazard}"),
            MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE to listOf("{crewmate}", "{hazard}"),
            MemoryType.HURT_BY_CREWMATE_PUSH to listOf("{leader}", "{hazard}"),
            MemoryType.OVERRULED_BY to listOf("{leader}", "{hazard}"),
            MemoryType.INJURED_AT_HAZARD to listOf("{hazard}"),
            MemoryType.PROTECTED_BY to listOf("{crewmate}", "{hazard}"),
            MemoryType.BIG_HAUL to emptyList(),
        )

        // Both braces escaped: Android's ICU regex engine rejects an unescaped "}", though the JVM accepts it.
        private val PLACEHOLDER = Regex("""\{[^{}]*\}""")
        private val json = Json { ignoreUnknownKeys = false }

        /** Names come from the memory's crewmate; the hazard's name is lowercased, as in 2.13's example. */
        private fun valueFor(placeholder: String, memory: CrewMemory): String? = when (placeholder) {
            "{crewmate}", "{leader}" -> memory.crewmate
            "{hazard}" -> memory.hazard?.name?.lowercase()
            else -> null
        }

        /** Parses and checks `memory-lines.json` against the contract the style-guide loop writes. */
        fun parse(text: String): Result<MemoryLines, MemoryLinesError> {
            val file = try {
                json.decodeFromString<MemoryLinesFile>(text)
            } catch (e: SerializationException) {
                return Result.Error(MemoryLinesError.Malformed(e.message ?: "invalid JSON"))
            } catch (e: IllegalArgumentException) {
                return Result.Error(MemoryLinesError.Malformed(e.message ?: "invalid JSON"))
            }
            if (file.game != "Starship Dispatch" || file.contentType != "memoryLines") {
                return Result.Error(MemoryLinesError.NotMemoryLines(file.game, file.contentType))
            }
            if (file.schemaVersion != 1) return Result.Error(MemoryLinesError.UnsupportedSchemaVersion(file.schemaVersion))

            val templates = mutableMapOf<Pair<MemoryType, MemoryLineView>, String>()
            for (line in file.lines) {
                val key = line.memoryType to line.view
                if (key in templates) return Result.Error(MemoryLinesError.DuplicateLine(line.memoryType, line.view))
                val expected = PLACEHOLDERS.getValue(line.memoryType)
                val found = PLACEHOLDER.findAll(line.text).map { it.value }.toList()
                found.firstOrNull { it !in expected }?.let {
                    return Result.Error(MemoryLinesError.PlaceholderNotAllowed(line.memoryType, line.view, it))
                }
                for (placeholder in expected) {
                    val count = found.count { it == placeholder }
                    if (count != 1) {
                        return Result.Error(MemoryLinesError.PlaceholderCount(line.memoryType, line.view, placeholder, count))
                    }
                }
                templates[key] = line.text
            }
            return Result.Success(MemoryLines(templates))
        }
    }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/content/MemoryLinesDataSource.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.content

import com.pumpkincoding.starshipdispatch.core.domain.util.Result

/** The memory lines the game ships with (`content/memory-lines.json`, GDD 4.9). */
interface MemoryLinesDataSource {
    suspend fun memoryLines(): Result<MemoryLines, MemoryLinesError>
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/contract/ContractJson.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.contract

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

/**
 * The one JSON configuration every pipeline contract is read and written with. GDD 4.6 "One source of truth for
 * every JSON format", Appendix B.
 *
 * - Unknown fields are rejected, so a format change that one side doesn't know about fails loudly (4.6).
 * - A missing value (`null`) is left out of the JSON, as in B.2 (a faded memory has no `strongThroughSector`) and
 *   B.5 (a vote without a protected crewmate has no `protect`). When reading, a missing nullable field is `null`.
 */
object ContractJson {
    @OptIn(ExperimentalSerializationApi::class)
    val json: Json = Json {
        ignoreUnknownKeys = false
        explicitNulls = false
        encodeDefaults = true
    }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/contract/CrewAgentInput.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.contract

import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecisionRequest
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewmateAboard
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewClass
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryStrength
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.Trait
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * One memory as the Crew Agent sees it (`memories`, B.1, B.2): type, strength, whether it applies now, sector,
 * hazard and category, crewmate, and when a strong memory fades. [strongThroughSector] is sent only while the
 * memory is strong (B.2: Okafor's faded Tomas memory has none).
 */
@Serializable
data class CrewAgentMemory(
    val type: MemoryType,
    val strength: MemoryStrength,
    val appliesNow: Boolean,
    val sector: Int,
    val hazard: String? = null,
    val category: HazardCategory? = null,
    val crewmate: String? = null,
    val strongThroughSector: Int? = null,
) {
    init {
        require(sector >= 0) { "Sector must be 0 (before the run) or higher, was $sector" }
        require(strength == MemoryStrength.STRONG || (strongThroughSector == null && !appliesNow)) {
            "Only a strong memory applies or has a fading sector"
        }
    }

    companion object {
        /** The memory as it stands in [currentSector] at [hazard] under [order] (A.7). */
        fun from(
            memory: CrewMemory,
            currentSector: Int,
            hazard: Hazard,
            order: Order,
            crewmateAboard: Boolean,
        ): CrewAgentMemory {
            val strength = memory.strength(currentSector)
            return CrewAgentMemory(
                type = memory.type,
                strength = strength,
                appliesNow = memory.appliesTo(currentSector, hazard, order, crewmateAboard),
                sector = memory.sector,
                hazard = memory.hazard?.name,
                category = memory.hazard?.category,
                crewmate = memory.crewmate,
                strongThroughSector = if (strength == MemoryStrength.STRONG) memory.strongThroughSector else null,
            )
        }
    }
}

/** A crewmate aboard and this crew member's relationship score toward them (`aboard`, B.1, B.2). */
@Serializable
data class CrewAgentCrewmate(
    val name: String,
    @SerialName("class") val crewClass: CrewClass,
    val trait: Trait,
    val rank: Int,
    val myRelationship: Int,
) {
    init {
        require(rank >= 1) { "Rank must be 1 or higher, was $rank" }
    }

    companion object {
        fun from(crewmate: CrewmateAboard): CrewAgentCrewmate = CrewAgentCrewmate(
            name = crewmate.member.name,
            crewClass = crewmate.member.crewClass,
            trait = crewmate.member.trait,
            rank = crewmate.member.rank,
            myRelationship = crewmate.myRelationship,
        )
    }
}

/** The planet: resource type, danger, planned duration (`planet`, B.1, B.2). */
@Serializable
data class CrewAgentPlanet(
    val resource: Resource,
    val danger: Int,
    val plannedMinutes: Int,
) {
    init {
        require(danger in 1..5) { "Danger must be 1 to 5 stars, was $danger" }
        require(plannedMinutes > 0) { "Planned duration must be positive, was $plannedMinutes" }
    }
}

/** The hazard: name, category, number (1 of 2), whether a counter class is aboard (`hazard`, B.1, B.2). */
@Serializable
data class CrewAgentHazard(
    val name: String,
    val category: HazardCategory,
    val number: Int,
    val of: Int,
    val counterAboard: Boolean,
) {
    init {
        require(of >= 1) { "A mission meets at least one hazard, had $of" }
        require(number in 1..of) { "Hazard number must be 1 to $of, was $number" }
    }
}

/** A hazard already met on this mission and the crew's decision there (`missionSoFar.earlierHazards`, B.1). */
@Serializable
data class CrewAgentEarlierHazard(
    val name: String,
    val category: HazardCategory,
    val decision: Action,
)

/** What has already happened: cargo collected, earlier hazards and their results (`missionSoFar`, B.1, B.2). */
@Serializable
data class CrewAgentMissionSoFar(
    val cargo: Int,
    val earlierHazards: List<CrewAgentEarlierHazard>,
) {
    init {
        require(cargo >= 0) { "Cargo can't be negative, was $cargo" }
    }
}

/**
 * The ship's situation (`ship`, B.1, B.2): fuel, fuel needed for the next jump (absent when no jump is left),
 * storm distance in ship hours, crew injured on the ship.
 */
@Serializable
data class CrewAgentShip(
    val fuel: Int,
    val fuelNeededToJump: Int? = null,
    val stormShipHours: Double,
    val injuredOnShip: List<String>,
) {
    init {
        require(fuel >= 0) { "Fuel can't be negative, was $fuel" }
    }
}

/**
 * The Crew Agent input contract (pipeline stage 4). GDD 4.6, B.1; the JSON is exactly B.2.
 *
 * Built from the same [CrewDecisionRequest] the rules version receives (3.5), so [allowedActions] are the ones
 * the rules computed; they also build the output schema ([CrewAgentOutputSchema], B.3).
 */
@Serializable
data class CrewAgentInput(
    val crewMember: CrewMember,
    val isLeader: Boolean,
    val memories: List<CrewAgentMemory>,
    val aboard: List<CrewAgentCrewmate>,
    val planet: CrewAgentPlanet,
    val hazard: CrewAgentHazard,
    val missionSoFar: CrewAgentMissionSoFar,
    val order: Order,
    val ship: CrewAgentShip,
    val allowedActions: List<Action>,
) {
    init {
        require(memories.size <= CrewMemoryLog.LIMIT) {
            "A crew member keeps at most ${CrewMemoryLog.LIMIT} memories, had ${memories.size}"
        }
        require(aboard.size <= LaunchRequest.MAX_CREW - 1) { "At most ${LaunchRequest.MAX_CREW - 1} crewmates, had ${aboard.size}" }
        require(aboard.none { it.name == crewMember.name }) { "aboard lists the other crew members, not ${crewMember.name}" }
        require(allowedActions.isNotEmpty()) { "A vote needs at least one allowed action" }
        require(allowedActions.toSet().size == allowedActions.size) { "Allowed actions are listed once each" }
        require(missionSoFar.earlierHazards.size == hazard.number - 1) {
            "Hazard ${hazard.number} comes after ${hazard.number - 1} earlier hazards, had ${missionSoFar.earlierHazards.size}"
        }
    }

    companion object {
        /** The B.1 contents of [request] in the B.2 JSON shape. */
        fun from(request: CrewDecisionRequest): CrewAgentInput {
            val crewmateAboard = request.aboard.isNotEmpty()
            return CrewAgentInput(
                crewMember = request.crewMember,
                isLeader = request.isLeader,
                memories = request.memories.memories.map {
                    CrewAgentMemory.from(it, request.sector, request.hazard, request.order, crewmateAboard)
                },
                aboard = request.aboard.map { CrewAgentCrewmate.from(it) },
                planet = CrewAgentPlanet(request.planet.resource, request.planet.danger, request.plannedMinutes),
                hazard = CrewAgentHazard(
                    name = request.hazard.name,
                    category = request.hazard.category,
                    number = request.hazardNumber,
                    of = request.hazardCount,
                    counterAboard = request.counterAboard,
                ),
                missionSoFar = CrewAgentMissionSoFar(
                    cargo = request.missionSoFar.cargo,
                    earlierHazards = request.missionSoFar.earlierHazards.map {
                        CrewAgentEarlierHazard(it.hazard.name, it.hazard.category, it.decision)
                    },
                ),
                order = request.order,
                ship = CrewAgentShip(
                    fuel = request.ship.fuel,
                    fuelNeededToJump = request.ship.fuelNeededToJump,
                    stormShipHours = request.ship.stormShipHours,
                    injuredOnShip = request.ship.injuredOnShip,
                ),
                allowedActions = request.allowedActions,
            )
        }
    }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/contract/CrewVoteDto.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.contract

import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecision
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * The Crew Agent's reply, parsed (pipeline stage 6). GDD 4.6, B.3, B.4: `action`, `protect` (a crewmate's name or
 * null) and `reason`. Stage 7 checks what the schema can't (whether the protected crewmate is aboard, the quote
 * length, profanity) before it becomes a vote.
 */
@Serializable
data class CrewVoteDto(
    val action: Action,
    val protect: String? = null,
    val reason: String,
) {
    /** The vote as the rules engine's [CrewDecision] (3.5). */
    fun toDecision(): CrewDecision = CrewDecision(action, protect, reason)

    companion object {
        fun from(decision: CrewDecision): CrewVoteDto = CrewVoteDto(decision.action, decision.protect, decision.reason)
    }
}

/**
 * The output schema sent with each Crew Agent call (stage 4), enforced by the API's structured output. GDD B.3.
 * The `action` enum is built for each call from the allowed actions, in their order.
 */
object CrewAgentOutputSchema {
    fun forActions(allowedActions: List<Action>): JsonObject {
        require(allowedActions.isNotEmpty()) { "A vote needs at least one allowed action" }
        require(allowedActions.toSet().size == allowedActions.size) { "Allowed actions are listed once each" }
        return buildJsonObject {
            put("type", "object")
            putJsonObject("properties") {
                putJsonObject("action") {
                    put("type", "string")
                    putJsonArray("enum") { allowedActions.forEach { add(serialName(it)) } }
                }
                putJsonObject("protect") {
                    putJsonArray("type") {
                        add("string")
                        add("null")
                    }
                }
                putJsonObject("reason") { put("type", "string") }
            }
            putJsonArray("required") {
                add("action")
                add("protect")
                add("reason")
            }
            put("additionalProperties", false)
        }
    }

    fun forInput(input: CrewAgentInput): JsonObject = forActions(input.allowedActions)

    private fun serialName(action: Action): String =
        ContractJson.json.encodeToJsonElement(Action.serializer(), action).jsonPrimitive.content
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/contract/LaunchRequest.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.contract

import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import kotlinx.serialization.Serializable

/**
 * What the app sends when the player taps Launch (pipeline stage 1). GDD 4.6: `planetId`, `crewIds`, `leaderId`,
 * `order`.
 *
 * A shuttle carries 1 to 3 crew, and the leader is one of them (A.2). The format of the IDs isn't defined by the
 * GDD, so they are plain strings here.
 */
@Serializable
data class LaunchRequest(
    val planetId: String,
    val crewIds: List<String>,
    val leaderId: String,
    val order: Order,
) {
    init {
        require(planetId.isNotBlank()) { "A launch needs a planet" }
        require(crewIds.size in 1..MAX_CREW) { "A shuttle carries 1 to $MAX_CREW crew, had ${crewIds.size}" }
        require(crewIds.toSet().size == crewIds.size) { "A crew member can't be aboard twice" }
        require(leaderId in crewIds) { "The leader $leaderId must be aboard" }
    }

    companion object {
        /** Crew size: 1-3 per shuttle (A.2). */
        const val MAX_CREW = 3
    }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/contract/MissionReport.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.contract

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One crew member's vote at a hazard, as the report shows it (B.5). [quote] is the vote's `reason` (B.4). */
@Serializable
data class ReportVote(
    val crew: String,
    val action: Action,
    val quote: String,
    val protect: String? = null,
) {
    init {
        require(protect != crew) { "A crew member can't protect themselves (A.2)" }
    }

    companion object {
        /** The report line for [crew]'s parsed vote: `reason` becomes `quote` (B.4 to B.5). */
        fun from(crew: String, vote: CrewVoteDto): ReportVote = ReportVote(crew, vote.action, vote.reason, vote.protect)
    }
}

/** The tags a report can mark a crew member with (B.5, 2.8, A.2). */
@Serializable
enum class ReportTagKind {
    /** The leader's decision went against the order (2.8, A.2). */
    DISOBEYED,

    /** A strong memory drove the leader's decision: "Acted against type - remembers [name]" (2.8, A.2). */
    ACTED_AGAINST_TYPE,

    /** The leader aborted while protecting this crewmate (A.2). */
    SHIELDED,
}

/** A tag on a crew member at one hazard (B.5). [memoryOf] names who the driving memory is about. */
@Serializable
data class ReportTag(
    val crew: String,
    val tag: ReportTagKind,
    val memoryOf: String? = null,
) {
    init {
        require(memoryOf == null || tag == ReportTagKind.ACTED_AGAINST_TYPE) {
            "Only an Acted against type tag names a memory, not $tag"
        }
    }
}

/** How a hazard ended (B.5): got past it, failed the check, or turned back. */
@Serializable
enum class HazardResult {
    @SerialName("passed") PASSED,
    @SerialName("failed") FAILED,
    @SerialName("aborted") ABORTED,
}

/**
 * One hazard of the mission: the votes, the decision and who made it, how it ended, and the tags (GDD v1.5 B.5).
 *
 * @param safetyChance the A.1 chance in percent; `null` when no check was made (Abort, or proceeding at an
 *   Opportunity hazard).
 * @param cargo this hazard's cargo (A.8); 0 unless passed.
 */
@Serializable
data class ReportHazard(
    val name: String,
    val category: HazardCategory,
    val votes: List<ReportVote>,
    val decision: Action,
    val decidedBy: String,
    val result: HazardResult,
    val safetyChance: Int? = null,
    val cargo: Int = 0,
    val tags: List<ReportTag>,
) {
    init {
        require((result == HazardResult.ABORTED) == (decision == Action.ABORT)) {
            "An Abort, and only an Abort, ends as aborted; was $decision, $result"
        }
        require(result != HazardResult.ABORTED || safetyChance == null) { "An Abort has no check (A.2)" }
        require(result != HazardResult.FAILED || safetyChance != null) { "A failed check had a chance" }
        require(safetyChance == null || safetyChance in 0..100) { "A chance is 0 to 100%, was $safetyChance" }
        require(cargo >= 0) { "Cargo can't be negative, was $cargo" }
        require(result == HazardResult.PASSED || cargo == 0) { "Only a passed hazard brings cargo (A.3)" }
    }
}

/**
 * An injury on the mission (GDD v1.5 B.5, A.3).
 *
 * @param protectedCrew who the injury struck first, when a protector ([crew]) took it instead (A.2); else `null`.
 * @param recoversInShipMinutes 120, or 60 with the Medbay, counted from the return; `null` if they died.
 */
@Serializable
data class ReportInjury(
    val crew: String,
    val hazard: String,
    val protectedCrew: String? = null,
    val died: Boolean,
    val recoversInShipMinutes: Long? = null,
) {
    init {
        require(protectedCrew != crew) { "A crew member can't protect themselves (A.2)" }
        require(died == (recoversInShipMinutes == null)) { "The living recover; the dead don't" }
        require(recoversInShipMinutes == null || recoversInShipMinutes > 0) {
            "Recovery takes time, was $recoversInShipMinutes"
        }
    }
}

/** A change in how one crew member feels about another (B.5). */
@Serializable
data class RelationshipChange(
    val from: String,
    val to: String,
    val change: Int,
) {
    init {
        require(from != to) { "A relationship is between two crew members" }
    }
}

/**
 * A strong memory formed on this mission (`newStrongMemories`, GDD v1.5 B.5): the crew member, the structured
 * memory (3.3), and its Crew screen line (4.9) if one was built (stage 10).
 */
@Serializable
data class ReportMemory(
    val crew: String,
    val memory: CrewMemory,
    val line: String? = null,
)

/**
 * The mission report sent to the app (pipeline stages 10-11). GDD 4.6, v1.5 B.5.
 *
 * @param cargo the cargo brought back, by resource (`{"fuel": 0}`).
 * @param usedFallback whether a fallback decision was used; the app then shows the "Comms static" icon (4.6).
 */
@Serializable
data class MissionReport(
    val missionId: String,
    val returnedEarly: Boolean,
    /** A recall turned the shuttle back (A.9). Only the hazards the crew decided are listed (GDD v1.5 B.5). */
    val recalled: Boolean = false,
    val minutesAway: Int,
    /** Ship minutes the storm-tracking beacon delayed the storm by; 0 when it wasn't passed (GDD v1.5 2.7, B.5). */
    val stormDelayMinutes: Int = 0,
    val hazards: List<ReportHazard>,
    val cargo: Map<Resource, Int>,
    val planetStillAvailable: Boolean,
    val relationshipChanges: List<RelationshipChange>,
    /** Injuries and deaths, applied at return (GDD v1.5 B.5, A.3). */
    val injuries: List<ReportInjury> = emptyList(),
    val newStrongMemories: List<ReportMemory>,
    val usedFallback: Boolean,
) {
    init {
        require(minutesAway >= 0) { "Time away can't be negative, was $minutesAway" }
        require(stormDelayMinutes >= 0) { "The storm delay can't be negative, was $stormDelayMinutes" }
        require(cargo.values.all { it >= 0 }) { "Cargo can't be negative, was $cargo" }
    }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/CrewDataSource.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.crew

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** The run's crew and their memories, as they change during the run. */
interface CrewDataSource {
    fun observeRoster(): Flow<CrewRoster>

    /** Who is injured or out on a shuttle right now (GDD v1.5 2.3), by name; crew who are free aren't listed. */
    fun observeStatus(): Flow<Map<String, CrewStatus>> = flowOf(emptyMap())
}

/** Why a crew member isn't free right now (GDD v1.5 2.3 Crew). */
sealed interface CrewStatus {
    /** Injured; recovers after [minutesLeft] more minutes of ship time (A.3). */
    data class Injured(val minutesLeft: Long) : CrewStatus

    /** Flying in the shuttle shown as Shuttle [number] on the Bridge. */
    data class OnShuttle(val number: Int) : CrewStatus
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/CrewDecider.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.crew

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import kotlinx.serialization.Serializable

/**
 * Where every crew vote comes from. GDD 3.5 "How the AI layer is attached".
 *
 * Two implementations: the rules version ([RulesCrewDecider]) and the Crew Agent. Both receive the same
 * [CrewDecisionRequest], with the same [CrewDecisionRequest.allowedActions], and return the same [CrewDecision],
 * so the rules engine works identically with either.
 */
interface CrewDecider {
    suspend fun decide(request: CrewDecisionRequest): CrewDecision
}

/**
 * One crew member's vote at a hazard. Field names and shapes follow the Crew Agent output schema (GDD B.3)
 * and reply (B.4): `action`, `protect` (a crewmate's name or null) and `reason` (the quote shown in the report, B.5).
 */
@Serializable
data class CrewDecision(
    val action: Action,
    val protect: String?,
    val reason: String,
)

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/CrewDecisionRequest.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.crew

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.rules.CrewRules
import com.pumpkincoding.starshipdispatch.core.domain.rules.PlanetTable
import kotlinx.serialization.Serializable

/** A crewmate aboard the shuttle and the deciding crew member's relationship score toward them (`aboard`, B.1). */
data class CrewmateAboard(
    val member: CrewMember,
    val myRelationship: Int,
)

/** A hazard already met on this mission and the crew's decision there (`missionSoFar.earlierHazards`, B.1, B.5). */
data class EarlierHazard(
    val hazard: Hazard,
    val decision: Action,
)

/** What has already happened on the mission (`missionSoFar`, B.1). */
data class MissionSoFar(
    val cargo: Int = 0,
    val earlierHazards: List<EarlierHazard> = emptyList(),
) {
    init {
        require(cargo >= 0) { "Cargo can't be negative, was $cargo" }
    }
}

/** The ship's situation (`ship`, B.1): urgency, and a Cautious crew member's trigger (A.5). */
@Serializable
data class ShipStatus(
    val fuel: Int,
    val fuelNeededToJump: Int?,
    val stormShipHours: Double,
    val injuredOnShip: List<String> = emptyList(),
) {
    init {
        require(fuel >= 0) { "Fuel can't be negative, was $fuel" }
        require(fuelNeededToJump == null || fuelNeededToJump > 0) { "Jump fuel must be positive, was $fuelNeededToJump" }
    }
}

/**
 * Everything a [CrewDecider] receives for one vote. GDD 3.5, B.1.
 *
 * It carries the B.1 contents as domain types; the Crew Agent turns them into the B.1 JSON. [allowedActions]
 * is computed here by the crew rules (A.5, 3.2), so both deciders receive the same allowed actions.
 *
 * @param sector the current sector, which decides whether a memory is still strong (A.7).
 * @param aboard the other crew members on the shuttle, not including [crewMember].
 * @param hazardNumber which hazard of the mission this is, from 1 (`hazard.number`, B.1).
 * @param bondedCrewmate the Bonded crewmate aboard a Loyal crew member protects in the rules version, if any
 *   (A.4 decides who is Bonded). Must be one of [aboard].
 */
data class CrewDecisionRequest(
    val crewMember: CrewMember,
    val isLeader: Boolean,
    val memories: CrewMemoryLog,
    val sector: Int,
    val aboard: List<CrewmateAboard>,
    val planet: Planet,
    val hazard: Hazard,
    val hazardNumber: Int,
    val missionSoFar: MissionSoFar,
    val order: Order,
    val ship: ShipStatus,
    val bondedCrewmate: String? = null,
) {
    init {
        require(sector >= 1) { "Sector must be 1 or higher during a run, was $sector" }
        require(hazardNumber in 1..PlanetTable.hazardCount(planet)) {
            "Hazard number must be 1 to ${PlanetTable.hazardCount(planet)} on a ${planet.danger}-star planet, was $hazardNumber"
        }
        require(missionSoFar.earlierHazards.size == hazardNumber - 1) {
            "Hazard $hazardNumber comes after ${hazardNumber - 1} earlier hazards, had ${missionSoFar.earlierHazards.size}"
        }
        require(bondedCrewmate == null || aboard.any { it.member.name == bondedCrewmate }) {
            "The Bonded crewmate $bondedCrewmate must be aboard"
        }
    }

    /** The crewmates aboard as crew members. */
    val aboardMembers: List<CrewMember> get() = aboard.map { it.member }

    /** The actions the rules allow for this vote (`allowedActions`, B.1; A.5, 3.2). Also validates [aboard]. */
    val allowedActions: List<Action> =
        CrewRules.allowedActions(crewMember, order, hazard, aboard.map { it.member }, memories, sector)

    /** How many hazards this mission meets (`hazard.of`, B.1; 2.5). */
    val hazardCount: Int get() = PlanetTable.hazardCount(planet)

    /** The mission's planned duration (`planet.plannedMinutes`, B.1; 2.5). */
    val plannedMinutes: Int get() = PlanetTable.plannedMinutes(planet)

    /** Whether a crew member of the hazard's counter class is aboard, this one included (`counterAboard`, B.1; 2.7). */
    val counterAboard: Boolean
        get() = (aboardMembers + crewMember).any { it.crewClass.counters == hazard.category }

    /** Whether [decision] fits this vote: an allowed action, and a protected crewmate who is aboard (B.1, B.3). */
    fun accepts(decision: CrewDecision): Boolean =
        decision.action in allowedActions &&
            (decision.protect == null || aboard.any { it.member.name == decision.protect })
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/CrewRoster.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.crew

import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import kotlinx.serialization.Serializable

/** One crew member and what they remember. GDD 2.6, 3.3. */
@Serializable
data class CrewRecord(
    val member: CrewMember,
    val memories: CrewMemoryLog,
)

/**
 * The crew aboard Wayfarer in the current sector. [sector] decides which memories are still strong (A.7 Fading).
 */
@Serializable
data class CrewRoster(
    val sector: Int,
    val crew: List<CrewRecord>,
) {
    init {
        require(sector >= 1) { "Sector must be 1 or higher during a run, was $sector" }
    }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/CrewVoteCheck.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.crew

import com.pumpkincoding.starshipdispatch.core.domain.contract.CrewVoteDto
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.util.Error
import com.pumpkincoding.starshipdispatch.core.domain.util.Result

/**
 * Finds profanity in a crew member's quote (pipeline stage 7, GDD 4.6). The GDD doesn't list the words, so the
 * game supplies the filter.
 */
fun interface ProfanityFilter {
    /** The first offending word in [text], or `null` if it is clean. */
    fun firstProfanity(text: String): String?
}

/**
 * A [ProfanityFilter] over a word list: a word matches when it appears as a whole word, ignoring case.
 * Words are runs of letters and digits; anything else separates them.
 */
class WordListProfanityFilter(words: Collection<String>) : ProfanityFilter {
    private val words: Set<String> = words.map { it.lowercase() }.toSet()

    init {
        this.words.forEach { word ->
            require(word.isNotEmpty() && word.all { it.isLetterOrDigit() }) {
                "A filtered word must be one word of letters and digits, was \"$word\""
            }
        }
    }

    companion object {
        /** The words the game filters (GDD v1.5 4.6 stage 7): the same list the content checks use for 2.14 T2. */
        val GAME_WORDS: List<String> = listOf(
            "fuck", "shit", "bitch", "asshole", "cunt", "bastard", "damn", "goddamn", "hell", "crap", "piss",
        )

        /** The game's filter (GDD v1.5 4.6). */
        fun forGame(): WordListProfanityFilter = WordListProfanityFilter(GAME_WORDS)
    }

    override fun firstProfanity(text: String): String? =
        wordsOf(text).firstOrNull { it.lowercase() in words }

    private fun wordsOf(text: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        for (c in text) {
            if (c.isLetterOrDigit()) {
                current.append(c)
            } else if (current.isNotEmpty()) {
                result += current.toString()
                current.clear()
            }
        }
        if (current.isNotEmpty()) result += current.toString()
        return result
    }
}

/** Why a parsed Crew Agent reply was rejected at stage 7 (GDD 4.6). Each counts as a failed attempt. */
sealed interface CrewVoteCheckError : Error {
    /** The action isn't one the rules allowed for this vote (normally prevented by the output schema, B.3). */
    data class ActionNotAllowed(val action: Action, val allowed: List<Action>) : CrewVoteCheckError

    /** The protected crewmate isn't aboard the shuttle (this includes the crew member themselves). */
    data class ProtectedCrewmateNotAboard(val name: String, val aboard: List<String>) : CrewVoteCheckError

    /** The quote is empty or only whitespace: every vote shows a quote (2.3), so this is a failed attempt (v1.5 4.6). */
    data object BlankQuote : CrewVoteCheckError

    /** The quote is longer than [limit] characters. */
    data class QuoteTooLong(val length: Int, val limit: Int) : CrewVoteCheckError

    /** The quote contains [word], caught by the profanity filter. */
    data class Profanity(val word: String) : CrewVoteCheckError
}

/**
 * Pipeline stage 7: turns a parsed reply ([CrewVoteDto]) into a vote, checking what the output schema can't.
 * GDD 4.6: the protected crewmate is aboard, the quote isn't blank and is at most [MAX_QUOTE_CHARACTERS] characters, and the
 * profanity filter passes. The action is checked against the allowed actions too, as a guard behind B.3.
 *
 * The vote is the rules engine's [CrewDecision] (3.5). The first problem found is reported; the caller counts
 * any error as a failed attempt (retry or fallback rules, stage 5).
 */
class CrewVoteCheck(private val profanity: ProfanityFilter) {

    /** Checks [vote] for the vote described by [request]. */
    fun check(vote: CrewVoteDto, request: CrewDecisionRequest): Result<CrewDecision, CrewVoteCheckError> =
        check(vote, request.allowedActions, request.aboard.map { it.member.name })

    /**
     * Checks [vote] against [allowedActions] and the names of the crewmates [aboard] (not including the crew
     * member who voted).
     */
    fun check(
        vote: CrewVoteDto,
        allowedActions: List<Action>,
        aboard: List<String>,
    ): Result<CrewDecision, CrewVoteCheckError> {
        if (vote.action !in allowedActions) {
            return Result.Error(CrewVoteCheckError.ActionNotAllowed(vote.action, allowedActions))
        }
        val protect = vote.protect
        if (protect != null && protect !in aboard) {
            return Result.Error(CrewVoteCheckError.ProtectedCrewmateNotAboard(protect, aboard))
        }
        if (vote.reason.isBlank()) return Result.Error(CrewVoteCheckError.BlankQuote)
        val length = characterCount(vote.reason)
        if (length > MAX_QUOTE_CHARACTERS) {
            return Result.Error(CrewVoteCheckError.QuoteTooLong(length, MAX_QUOTE_CHARACTERS))
        }
        profanity.firstProfanity(vote.reason)?.let { return Result.Error(CrewVoteCheckError.Profanity(it)) }
        return Result.Success(vote.toDecision())
    }

    companion object {
        /** A quote is at most 80 characters (4.6, stage 7). */
        const val MAX_QUOTE_CHARACTERS = 80

        /** Characters as Unicode code points: a surrogate pair (an emoji, say) counts as one. */
        fun characterCount(text: String): Int {
            var count = 0
            var i = 0
            while (i < text.length) {
                i += if (text[i].isHighSurrogate() && i + 1 < text.length && text[i + 1].isLowSurrogate()) 2 else 1
                count++
            }
            return count
        }
    }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/Relationships.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.crew

import com.pumpkincoding.starshipdispatch.core.domain.contract.LaunchRequest
import com.pumpkincoding.starshipdispatch.core.domain.contract.RelationshipChange
import kotlinx.serialization.Serializable

/**
 * How two crew members stand with each other, as the player sees it. GDD A.4, 2.6 Relationships.
 *
 * - [BONDED]: both scores +2 or higher (safer together, A.1).
 * - [STRAINED]: either score -1 (one bad experience).
 * - [DISTRUST]: either score -2 or lower; they refuse to fly together.
 * - [NEUTRAL]: anything else.
 */
@Serializable
enum class RelationshipState {
    BONDED,
    NEUTRAL,
    STRAINED,
    DISTRUST,
}

/** A crew member who took [protectedCrew]'s injury instead of them (A.2 Protect, A.4). */
data class Protection(
    val protectedCrew: String,
    val protector: String,
) {
    init {
        require(protectedCrew != protector) { "A crew member can't protect themselves (A.2)" }
    }
}

/**
 * What happened on one mission that changes relationships when the shuttle returns. GDD A.4.
 *
 * The mission resolution (who passed, who was injured, whose call failed) is decided by the mission rules; this
 * only lists the A.4 events that came out of it.
 *
 * @param crew the names of everyone aboard, the leader included.
 * @param hazardPassed whether at least one hazard was passed.
 * @param anyInjury whether anyone aboard was injured.
 * @param protections each injury a crewmate took for someone else ("Protected by them").
 * @param shielded the crew members the leader aborted to protect ("Shielded by them", toward the leader).
 * @param overruledOnFailedCalls the crew members overruled by the leader on a call that then failed, once per
 *   such call; counted at most once per crew member per mission.
 * @param injuredAfterPushAgainstVote the crew members injured after the crew pushed deeper while they voted
 *   otherwise.
 */
data class MissionRelationshipEvents(
    val crew: List<String>,
    val leader: String,
    val hazardPassed: Boolean,
    val anyInjury: Boolean,
    val protections: List<Protection> = emptyList(),
    val shielded: List<String> = emptyList(),
    val overruledOnFailedCalls: List<String> = emptyList(),
    val injuredAfterPushAgainstVote: List<String> = emptyList(),
) {
    init {
        require(crew.size in 1..LaunchRequest.MAX_CREW) { "A shuttle carries 1 to ${LaunchRequest.MAX_CREW} crew, had ${crew.size}" }
        require(crew.toSet().size == crew.size) { "A crew member can't be aboard twice" }
        require(leader in crew) { "The leader $leader must be aboard" }
        protections.forEach {
            require(it.protectedCrew in crew && it.protector in crew) { "Protection $it must be between crew aboard" }
        }
        require(protections.isEmpty() || anyInjury) { "A protector took an injury, so the mission had one" }
        shielded.forEach {
            require(it in crew && it != leader) { "Only a crewmate of the leader can be shielded, not $it" }
        }
        overruledOnFailedCalls.forEach {
            require(it in crew && it != leader) { "Only a crewmate of the leader can be overruled, not $it" }
        }
        injuredAfterPushAgainstVote.forEach {
            require(it in crew && it != leader) { "The leader's vote is the decision, so only a crewmate can vote otherwise, not $it" }
        }
        require(injuredAfterPushAgainstVote.isEmpty() || anyInjury) { "An injured crew member means the mission had an injury" }
    }
}

/**
 * Every crew member's relationship score toward every other crew member. GDD A.4, 2.6 Relationships.
 *
 * Scores run from -3 to +3 and start at 0 (a missing entry is 0). Mission changes apply when the shuttle
 * returns; negative scores ease one step toward 0 every 3 hours of ship time, and every score eases one step
 * toward 0 with each jump.
 *
 * @param scores the score of `scores[from][to]`: how `from` feels about `to`. Zero scores are left out.
 */
@Serializable
data class Relationships(
    val scores: Map<String, Map<String, Int>> = emptyMap(),
) {
    init {
        scores.forEach { (from, row) ->
            row.forEach { (to, score) ->
                require(from != to) { "$from can't have a relationship with themselves" }
                require(score in MIN_SCORE..MAX_SCORE) { "Scores run from $MIN_SCORE to $MAX_SCORE, $from toward $to was $score" }
            }
        }
    }

    /** How [from] feels about [to]; 0 if nothing has happened between them. */
    fun score(from: String, to: String): Int {
        require(from != to) { "$from can't have a relationship with themselves" }
        return scores[from]?.get(to) ?: 0
    }

    /** The state the player sees between [a] and [b] (A.4). Distrust comes before Strained, Strained before Bonded. */
    fun state(a: String, b: String): RelationshipState {
        val ab = score(a, b)
        val ba = score(b, a)
        return when {
            ab <= DISTRUST_AT_OR_BELOW || ba <= DISTRUST_AT_OR_BELOW -> RelationshipState.DISTRUST
            ab == STRAINED_AT || ba == STRAINED_AT -> RelationshipState.STRAINED
            ab >= BONDED_AT_OR_ABOVE && ba >= BONDED_AT_OR_ABOVE -> RelationshipState.BONDED
            else -> RelationshipState.NEUTRAL
        }
    }

    fun isBonded(a: String, b: String): Boolean = state(a, b) == RelationshipState.BONDED

    /** Distrust: they refuse to fly together (A.4). */
    fun refuseToFlyTogether(a: String, b: String): Boolean = state(a, b) == RelationshipState.DISTRUST

    /** Whether [crew] can share a shuttle: no pair among them is in Distrust (A.4). */
    fun canFlyTogether(crew: List<String>): Boolean = pairs(crew).none { (a, b) -> refuseToFlyTogether(a, b) }

    /** Whether two crew members in [crew] are Bonded, the `bondedPairAboard` of the safety check (A.1). */
    fun bondedPairAboard(crew: List<String>): Boolean = pairs(crew).any { (a, b) -> isBonded(a, b) }

    /** The crewmates in [aboard] that [member] is Bonded with, in [aboard] order (A.4, A.5 Loyal protection). */
    fun bondedCrewmates(member: String, aboard: List<String>): List<String> =
        aboard.filter { it != member && isBonded(member, it) }

    /**
     * Applies [changes]. Changes to the same pair are added up first, then the score is kept within -3 to +3.
     */
    fun withChanges(changes: List<RelationshipChange>): Relationships {
        if (changes.isEmpty()) return this
        val net = linkedMapOf<Pair<String, String>, Int>()
        changes.forEach { net[it.from to it.to] = (net[it.from to it.to] ?: 0) + it.change }
        val result = scores.mapValues { it.value.toMutableMap() }.toMutableMap()
        net.forEach { (pair, delta) ->
            val (from, to) = pair
            val row = result.getOrPut(from) { mutableMapOf() }
            row[to] = ((row[to] ?: 0) + delta).coerceIn(MIN_SCORE, MAX_SCORE)
        }
        return normalized(result)
    }

    /** The relationships once a shuttle with [events] has returned (A.4: changes apply when the shuttle returns). */
    fun afterMission(events: MissionRelationshipEvents): Relationships = withChanges(missionChanges(events))

    /**
     * Ship time ran from [fromShipMinutes] to [toShipMinutes] (all ship time so far, as in the ship clock):
     * negative scores move one step toward 0 for every 3-hour mark passed. Positive scores don't change (A.4).
     */
    fun easeForShipTime(fromShipMinutes: Long, toShipMinutes: Long): Relationships {
        require(fromShipMinutes >= 0) { "Ship time can't be negative, was $fromShipMinutes" }
        require(toShipMinutes >= fromShipMinutes) { "Ship time can't run backwards, $fromShipMinutes to $toShipMinutes" }
        val steps = toShipMinutes / EASE_EVERY_SHIP_MINUTES - fromShipMinutes / EASE_EVERY_SHIP_MINUTES
        if (steps == 0L) return this
        return mapScores { score ->
            if (score < 0) (score.toLong() + steps).coerceAtMost(0L).toInt() else score
        }
    }

    /** A crew member died: their scores, and everyone's toward them, leave the table (GDD v1.5 A.4). */
    fun withoutCrewMember(name: String): Relationships = normalized(
        scores.filterKeys { it != name }.mapValues { (_, row) -> row.filterKeys { it != name } },
    )

    /** Each jump: every score moves one step toward 0 (A.4). */
    fun afterJump(): Relationships = mapScores { score ->
        when {
            score > 0 -> score - 1
            score < 0 -> score + 1
            else -> 0
        }
    }

    private fun mapScores(transform: (Int) -> Int): Relationships =
        normalized(scores.mapValues { (_, row) -> row.mapValues { transform(it.value) } })

    companion object {
        const val MIN_SCORE = -3
        const val MAX_SCORE = 3

        /** Bonded: both scores +2 or higher (A.4). */
        const val BONDED_AT_OR_ABOVE = 2

        /** Strained: either score -1 (A.4). */
        const val STRAINED_AT = -1

        /** Distrust: either score -2 or lower (A.4). */
        const val DISTRUST_AT_OR_BELOW = -2

        /** Mission together with at least one hazard passed and no injury (A.4). */
        const val MISSION_TOGETHER = 1

        /** Protected by them: they took my injury (A.4). */
        const val PROTECTED_BY = 2

        /** Shielded by them: they aborted to protect me (A.4). */
        const val SHIELDED_BY = 1

        /** Overruled by the leader, and the leader's call then failed; at most once per mission (A.4). */
        const val OVERRULED_CALL_FAILED = -1

        /** Injured after the crew pushed deeper and I voted otherwise (A.4). */
        const val HURT_BY_PUSH = -1

        /** Negative scores move 1 step toward 0 every 3 hours of ship time (A.4). */
        const val EASE_EVERY_SHIP_HOURS = 3L
        const val EASE_EVERY_SHIP_MINUTES = EASE_EVERY_SHIP_HOURS * 60L

        /**
         * The relationship changes of one mission, net per pair, as the report lists them (B.5). A solo flight
         * changes nothing (A.2). Pairs come in the order their first event is listed in A.4's table.
         */
        fun missionChanges(events: MissionRelationshipEvents): List<RelationshipChange> {
            if (events.crew.size == 1) return emptyList()
            val deltas = linkedMapOf<Pair<String, String>, Int>()
            fun add(from: String, to: String, delta: Int) {
                deltas[from to to] = (deltas[from to to] ?: 0) + delta
            }
            if (events.hazardPassed && !events.anyInjury) {
                for (a in events.crew) for (b in events.crew) if (a != b) add(a, b, MISSION_TOGETHER)
            }
            events.protections.forEach { add(it.protectedCrew, it.protector, PROTECTED_BY) }
            events.shielded.forEach { add(it, events.leader, SHIELDED_BY) }
            events.overruledOnFailedCalls.distinct().forEach { add(it, events.leader, OVERRULED_CALL_FAILED) }
            events.injuredAfterPushAgainstVote.forEach { add(it, events.leader, HURT_BY_PUSH) }
            return deltas.filter { it.value != 0 }.map { (pair, change) -> RelationshipChange(pair.first, pair.second, change) }
        }

        private fun pairs(crew: List<String>): List<Pair<String, String>> {
            val distinct = crew.distinct()
            return distinct.flatMapIndexed { i, a -> distinct.drop(i + 1).map { b -> a to b } }
        }

        private fun normalized(scores: Map<String, Map<String, Int>>): Relationships =
            Relationships(
                scores.mapValues { (_, row) -> row.filterValues { it != 0 } }.filterValues { it.isNotEmpty() },
            )
    }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/RulesCrewDecider.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.crew

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.rules.CrewRules

/**
 * The fixed quotes of the version without AI: one for each crew member's actions and memory types, written with
 * the content tools (GDD 3.5, 4.9). The game loads them from content; this module only asks for one.
 */
fun interface FallbackQuotes {
    /**
     * The quote for [crewMember] voting [action].
     *
     * @param memory the strong memory that drove the vote (A.5), or null when the trait decided.
     */
    fun quote(crewMember: CrewMember, action: Action, memory: CrewMemory?): String
}

/**
 * The rules version of [CrewDecider]: the trait's usual choice, plus one fixed reaction for each strong memory
 * when it applies (A.5, via [CrewRules.fallbackVote]), with a fixed quote. GDD 3.5.
 *
 * Because it reacts to strong memories too, a crew member's story stays consistent during an AI outage.
 * It is the first playable build, the Balance Simulator's engine, and the fallback when the AI is unavailable.
 */
class RulesCrewDecider(private val quotes: FallbackQuotes) : CrewDecider {

    override suspend fun decide(request: CrewDecisionRequest): CrewDecision = vote(request)

    /** The same decision as [decide], without suspending (for the Balance Simulator, 4.8). */
    fun vote(request: CrewDecisionRequest): CrewDecision {
        val aboard = request.aboardMembers
        val fallback = CrewRules.fallbackVote(
            member = request.crewMember,
            order = request.order,
            planet = request.planet,
            hazard = request.hazard,
            aboard = aboard,
            memories = request.memories,
            sector = request.sector,
            crewInjuredOnShip = request.ship.injuredOnShip.isNotEmpty(),
            bondedCrewmate = request.bondedCrewmate,
        )
        val reason = quotes.quote(request.crewMember, fallback.action, drivingMemory(request))
        val decision = CrewDecision(fallback.action, fallback.protect, reason)
        check(request.accepts(decision)) { "The rules vote $decision is outside ${request.allowedActions}" }
        return decision
    }

    /**
     * The strong memory that decides the fallback vote, in A.5's priority: CREWMATE_DIED_AFTER_MY_DECISION first,
     * then MY_DISOBEDIENCE_HURT_CREWMATE. When several of the same type apply, the most recent one is quoted.
     */
    private fun drivingMemory(request: CrewDecisionRequest): CrewMemory? {
        val applying = CrewRules.applyingMemories(
            request.memories, request.sector, request.hazard, request.order, request.aboardMembers,
        )
        return applying.lastOrNull { it.type == MemoryType.CREWMATE_DIED_AFTER_MY_DECISION }
            ?: applying.lastOrNull { it.type == MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE }
    }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/game/GameRepository.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.game

import com.pumpkincoding.starshipdispatch.core.domain.content.ContentError
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.rules.RunEnd
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialMission
import com.pumpkincoding.starshipdispatch.core.domain.util.DataError
import com.pumpkincoding.starshipdispatch.core.domain.util.EmptyResult
import com.pumpkincoding.starshipdispatch.core.domain.util.Error
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.coroutines.flow.StateFlow

/** The real time, in epoch milliseconds. Injected so tests control time. */
fun interface GameClock {
    fun nowEpochMillis(): Long
}

/**
 * How the game session runs on this device. [timeScale] speeds ship time up in debug builds (1 in play), so a
 * 10-minute mission can be tested in 10 seconds at 60.
 */
data class GameSettings(val timeScale: Long = 1) {
    init {
        require(timeScale >= 1) { "Time can only be sped up, was $timeScale" }
    }
}

/** Where the current run is saved between app launches (GDD v1.5 F37). `null` when there is no run yet. */
interface RunLocalDataSource {
    suspend fun load(): Result<RunState?, DataError.Local>
    suspend fun save(state: RunState): EmptyResult<DataError.Local>
    suspend fun clear(): EmptyResult<DataError.Local>
}

/** Why a game action didn't happen. */
sealed interface GameActionError : Error {
    /** There is no run yet: start one first. */
    data object NoRun : GameActionError

    /** The rules refused the action (GDD v1.5 F37). */
    data class Refused(val reason: GameError) : GameActionError

    /** The run couldn't be loaded or saved. */
    data class Storage(val error: DataError.Local) : GameActionError

    /** The bundled crew quotes couldn't be loaded, so no crew decision can be made (4.9). */
    data class Content(val error: ContentError) : GameActionError
}

/**
 * The run the screens show and act on (GDD v1.5 F37, Phase B). Every action brings the run up to the current time
 * first, applies the action through [GameSession], saves the result, and publishes it on [run].
 */
interface GameRepository {
    /** The current run, up to date as of the last action or [refresh]; `null` before the first run. */
    val run: StateFlow<RunState?>

    /** Loads the saved run (if any) and brings it up to date. */
    suspend fun refresh(): EmptyResult<GameActionError>

    /** Starts a new run, replacing any saved one (2.13 New Run). */
    suspend fun newRun(): EmptyResult<GameActionError>

    suspend fun launch(planetId: String, crew: List<String>, leader: String, order: Order, confirmed: Boolean = false): EmptyResult<GameActionError>
    suspend fun launchTutorial(mission: TutorialMission): EmptyResult<GameActionError>
    suspend fun recall(missionId: String): EmptyResult<GameActionError>
    suspend fun collect(missionId: String): EmptyResult<GameActionError>
    suspend fun deepScan(confirmed: Boolean = false): EmptyResult<GameActionError>
    suspend fun rest(confirmed: Boolean = false): EmptyResult<GameActionError>
    suspend fun jump(): EmptyResult<GameActionError>

    /** How the current run ended, or `null` while it goes on (or there is no run). */
    suspend fun end(): RunEnd?

    /**
     * Gives up the current run (GDD v1.5 2.3 Settings): it's discarded without a Crew Log, and [run] becomes `null`,
     * so the Bridge offers a new run. With no run, nothing changes.
     */
    suspend fun abandon(): EmptyResult<GameActionError>
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/game/GameSession.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.game

import com.pumpkincoding.starshipdispatch.core.domain.content.MemoryLines
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewRecord
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewRoster
import com.pumpkincoding.starshipdispatch.core.domain.crew.FallbackQuotes
import com.pumpkincoding.starshipdispatch.core.domain.crew.RulesCrewDecider
import com.pumpkincoding.starshipdispatch.core.domain.crew.ShipStatus
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.Shuttle
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew
import com.pumpkincoding.starshipdispatch.core.domain.rules.DeepScan
import com.pumpkincoding.starshipdispatch.core.domain.rules.GeneratedPlanet
import com.pumpkincoding.starshipdispatch.core.domain.rules.HazardCycle
import com.pumpkincoding.starshipdispatch.core.domain.rules.HazardSelectionCrew
import com.pumpkincoding.starshipdispatch.core.domain.rules.Jump
import com.pumpkincoding.starshipdispatch.core.domain.rules.MissionLaunch
import com.pumpkincoding.starshipdispatch.core.domain.rules.MissionResolver
import com.pumpkincoding.starshipdispatch.core.domain.rules.MissionReturn
import com.pumpkincoding.starshipdispatch.core.domain.rules.Recall
import com.pumpkincoding.starshipdispatch.core.domain.rules.RecallError
import com.pumpkincoding.starshipdispatch.core.domain.rules.Rest
import com.pumpkincoding.starshipdispatch.core.domain.rules.RunEnd
import com.pumpkincoding.starshipdispatch.core.domain.rules.SealedMission
import com.pumpkincoding.starshipdispatch.core.domain.rules.SectorGenerator
import com.pumpkincoding.starshipdispatch.core.domain.rules.ShipClockError
import com.pumpkincoding.starshipdispatch.core.domain.rules.StormWarning
import com.pumpkincoding.starshipdispatch.core.domain.rules.TimeSkipError
import com.pumpkincoding.starshipdispatch.core.domain.rules.Tutorial
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialLaunchError
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialMission
import com.pumpkincoding.starshipdispatch.core.domain.util.Error
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlin.random.Random

/** Why a player action was refused (GDD v1.5 F37). Each wraps the rule that refused it. */
sealed interface GameError : Error {
    /** The run is over (won or lost): nothing more can be done (A.9, 2.13). */
    data object RunOver : GameError

    data class PlanetNotOffered(val planetId: String) : GameError
    data class PlanetVisited(val planetId: String) : GameError

    /** A shuttle carries 1 to 3 crew (2.9). */
    data class CrewCount(val count: Int) : GameError
    data object LeaderNotAboard : GameError

    /** Not in the crew, already flying, or injured (2.3 Dispatch). */
    data class CrewUnavailable(val name: String) : GameError

    /** Two crew members in Distrust refuse to fly together (A.4). */
    data object CrewInDistrust : GameError

    /** Every shuttle is out (2.12: 2 at the start). */
    data object NoShuttleFree : GameError

    data class Tutorial(val reason: TutorialLaunchError) : GameError
    data class Storm(val reason: com.pumpkincoding.starshipdispatch.core.domain.rules.StormWarningError) : GameError
    data class Recall(val reason: RecallError) : GameError
    data class TimeSkip(val reason: TimeSkipError) : GameError
    data class Jump(val reason: ShipClockError) : GameError
    data class NoSuchMission(val missionId: String) : GameError
}

/**
 * The game session: one run's state and every player action, with launch → seal → return as ship time passes.
 * GDD v1.5 F37 (2.1, 2.4, 2.9, 2.10, A.9, 4.6 stages 1-2 and 9-10).
 *
 * Pure functions over [RunState], so the same code runs on the phone now and on the server later (4.5). Every
 * action first brings the run up to date with [tick]; real time is given as epoch milliseconds, and
 * [timeScale] (1 in play) lets a debug build speed it up.
 *
 * Crew decisions come from the rules version (3.5) through [FallbackQuotes]; memory lines fill the report (4.9).
 */
class GameSession(
    private val quotes: FallbackQuotes,
    private val memoryLines: MemoryLines? = null,
    private val timeScale: Long = 1,
) {
    init {
        require(timeScale >= 1) { "Time can only be sped up, was $timeScale" }
    }

    // --- A new run ------------------------------------------------------------------------------------------

    /** A new run: the starting crew with Okafor's backstory (2.6), Sector 1's planets, and the tutorial ahead (A.9). */
    fun newRun(seed: Long, nowEpochMillis: Long): RunState {
        val crew = StartingCrew.all.map { CrewRecord(it, CrewMemoryLog.starting(it)) }
        val start = RunState(seed = seed, updatedAtEpochMillis = nowEpochMillis, crew = crew, planets = emptyList())
        val (random, drawn) = start.nextRandom()
        val sector = SectorGenerator.generateSector(1, start.selectionCrew(), random)
        return drawn.copy(planets = offered(1, sector.planets), hazardCycle = sector.hazardCycle)
    }

    // --- Time -----------------------------------------------------------------------------------------------

    /**
     * Brings [state] up to [nowEpochMillis]: ship time runs one-for-one with real time (times [timeScale]) while at
     * least one shuttle is out, and shuttles that are due return in order (2.9, 2.10, A.9). With every shuttle home,
     * time passes without moving ship time. Nothing moves once the run is over.
     */
    fun tick(state: RunState, nowEpochMillis: Long): RunState {
        val elapsed = (nowEpochMillis - state.updatedAtEpochMillis) / MILLIS_PER_SECOND
        if (elapsed <= 0) return returnDue(state)
        var s = state.copy(updatedAtEpochMillis = state.updatedAtEpochMillis + elapsed * MILLIS_PER_SECOND)
        var remaining = elapsed * timeScale
        while (remaining > 0 && s.shuttles.isNotEmpty() && !isOver(s)) {
            val next = s.shuttles.minBy { it.returnsAtShipSeconds }
            val step = minOf(remaining, next.returnsAtShipSeconds - s.shipSeconds).coerceAtLeast(0)
            s = s.runShipTime(step)
            remaining -= step
            if (!isOver(s) && s.shipSeconds >= next.returnsAtShipSeconds) s = returnShuttle(s, next)
        }
        return returnDue(s)
    }

    /** Returns every shuttle already due (a recall can make one due at once, A.9), earliest first. */
    private fun returnDue(state: RunState): RunState {
        var s = state
        while (!isOver(s)) {
            val due = s.shuttles.filter { it.returnsAtShipSeconds <= s.shipSeconds }.minByOrNull { it.returnsAtShipSeconds }
                ?: break
            s = returnShuttle(s, due)
        }
        return s
    }

    // --- Launch (2.9, 4.6 stages 1-9) -------------------------------------------------------------------------

    /**
     * Launches a shuttle to [planetId] with [crew], led by [leader], under [order]. The whole mission is worked out
     * now and sealed (2.9). A launch that could outlast the storm needs [confirmed] (A.9).
     */
    fun launch(
        state: RunState,
        nowEpochMillis: Long,
        planetId: String,
        crew: List<String>,
        leader: String,
        order: Order,
        confirmed: Boolean = false,
    ): Result<RunState, GameError> {
        val s = tick(state, nowEpochMillis)
        if (isOver(s)) return Result.Error(GameError.RunOver)
        Tutorial.launchBlockedBy(s.tutorial, null)?.let { return Result.Error(GameError.Tutorial(it)) }
        val offered = s.planet(planetId) ?: return Result.Error(GameError.PlanetNotOffered(planetId))
        if (offered.visited) return Result.Error(GameError.PlanetVisited(planetId))
        crewError(s, crew, leader)?.let { return Result.Error(it) }
        StormWarning.checkLaunch(
            secondsUntilArrival = s.secondsUntilStorm(),
            planet = offered.generated.planet,
            tutorialComplete = s.tutorial.isComplete,
            confirmed = confirmed,
        )?.let { return Result.Error(GameError.Storm(it)) }

        val members = crew.map { s.crewRecord(it)!!.member }
        val launch = MissionLaunch(
            shuttle = Shuttle(members, members.first { it.name == leader }),
            planet = offered.generated.planet,
            hazards = offered.generated.hazards,
            order = order,
            sector = s.clock.sector,
            ship = s.shipStatus(),
            relationships = s.relationships,
            memories = crew.associateWith { s.crewRecord(it)!!.memories },
        )
        val (random, drawn) = s.nextRandom()
        val decider = RulesCrewDecider(quotes)
        val sealed = MissionResolver.resolveWith(launch, random) { decider.vote(it) }
        return Result.Success(
            drawn.launched(sealed, planetId = planetId, tutorialMission = null)
                .copy(planets = drawn.planets.map { if (it.id == planetId) it.copy(visited = true) else it }),
        )
    }

    /** Launches tutorial mission [mission] (2.2, A.9): its crew, planet, hazard and order are scripted. */
    fun launchTutorial(state: RunState, nowEpochMillis: Long, mission: TutorialMission): Result<RunState, GameError> {
        val s = tick(state, nowEpochMillis)
        if (isOver(s)) return Result.Error(GameError.RunOver)
        Tutorial.launchBlockedBy(s.tutorial, mission)?.let { return Result.Error(GameError.Tutorial(it)) }
        val shuttle = Tutorial.shuttle(mission)
        crewError(s, shuttle.crew.map { it.name }, shuttle.leader.name)?.let { return Result.Error(it) }
        val memories = shuttle.crew.associate { it.name to s.crewRecord(it.name)!!.memories }
        val sealed = when (mission) {
            TutorialMission.FIRST -> Tutorial.firstMission(
                ship = s.shipStatus(), quotes = quotes, relationships = s.relationships, memories = memories,
            )
            TutorialMission.SECOND -> Tutorial.secondMission(
                ship = s.shipStatus(), quotes = quotes, relationships = s.relationships, memories = memories,
            )
        }
        val launched = s.launched(sealed, planetId = null, tutorialMission = mission)
        return Result.Success(launched.copy(tutorial = launched.tutorial.launch(mission)))
    }

    // --- Other actions (2.4) ---------------------------------------------------------------------------------

    /** Recalls the shuttle on [missionId]: it turns back as if the crew aborted at their next hazard (A.9). */
    fun recall(state: RunState, nowEpochMillis: Long, missionId: String): Result<RunState, GameError> {
        val s = tick(state, nowEpochMillis)
        if (isOver(s)) return Result.Error(GameError.RunOver)
        val out = s.shuttle(missionId) ?: return Result.Error(GameError.NoSuchMission(missionId))
        val recallAt = s.shipSeconds - out.launchedAtShipSeconds
        return when (val result = Recall.recall(out.mission, recallAt, s.tutorial.isComplete)) {
            is Result.Error -> Result.Error(GameError.Recall(result.error))
            is Result.Success -> Result.Success(
                returnDue(s.copy(shuttles = s.shuttles.map { if (it.missionId == missionId) it.copy(mission = result.data) else it })),
            )
        }
    }

    /** Collects a returned mission's report (2.4); collecting both tutorial reports ends the tutorial (A.9). */
    fun collect(state: RunState, nowEpochMillis: Long, missionId: String): Result<RunState, GameError> {
        val s = tick(state, nowEpochMillis)
        val pending = s.reports.firstOrNull { it.missionId == missionId }
            ?: return Result.Error(GameError.NoSuchMission(missionId))
        var next = s.copy(reports = s.reports - pending)
        pending.tutorialMission?.let { mission ->
            val progress = next.tutorial.collect(mission)
            next = next.copy(
                tutorial = progress,
                clock = if (progress.isComplete && !next.clock.tutorialComplete) next.clock.tutorialCompleted() else next.clock,
            )
        }
        return Result.Success(next)
    }

    /** Deep Scan: 2 more planets, 1 hour of ship time at once (2.4, A.6, A.9). */
    fun deepScan(state: RunState, nowEpochMillis: Long, confirmed: Boolean = false): Result<RunState, GameError> {
        val s = tick(state, nowEpochMillis)
        if (isOver(s)) return Result.Error(GameError.RunOver)
        val (random, drawn) = s.nextRandom()
        var cycle: HazardCycle = s.hazardCycle
        val result = DeepScan.scan(
            clock = s.clock,
            shuttlesOut = s.shuttles.size,
            confirmed = confirmed,
            injuries = s.injuries,
            relationships = s.relationships,
        ) {
            val scanned = SectorGenerator.deepScan(s.clock.sector, s.hazardCycle, s.selectionCrew(), random)
            cycle = scanned.hazardCycle
            scanned.planets
        }
        return when (result) {
            is Result.Error -> Result.Error(GameError.TimeSkip(result.error))
            is Result.Success -> Result.Success(
                drawn.copy(
                    clock = result.data.clock,
                    injuries = result.data.injuries,
                    relationships = result.data.relationships,
                    planets = drawn.planets + offered(drawn.clock.sector, result.data.planets, firstNumber = drawn.planets.size + 1),
                    hazardCycle = cycle,
                ),
            )
        }
    }

    /** Rest: ship time jumps to the next recovery (2.4, A.9). */
    fun rest(state: RunState, nowEpochMillis: Long, confirmed: Boolean = false): Result<RunState, GameError> {
        val s = tick(state, nowEpochMillis)
        if (isOver(s)) return Result.Error(GameError.RunOver)
        return when (val result = Rest.rest(s.clock, s.shuttles.size, s.injuries, confirmed, s.relationships)) {
            is Result.Error -> Result.Error(GameError.TimeSkip(result.error))
            is Result.Success -> Result.Success(
                s.copy(clock = result.data.clock, injuries = result.data.injuries, relationships = result.data.relationships),
            )
        }
    }

    /**
     * Jumps to the next sector (2.10, A.9): pays the fuel, eases every relationship one step (A.4, v1.5 A.9) and
     * offers the new sector's planets. Unvisited planets are left behind.
     */
    fun jump(state: RunState, nowEpochMillis: Long): Result<RunState, GameError> {
        val s = tick(state, nowEpochMillis)
        if (isOver(s)) return Result.Error(GameError.RunOver)
        return when (val result = Jump.jump(s.clock, s.shuttles.size, s.fuel, s.ore)) {
            is Result.Error -> Result.Error(GameError.Jump(result.error))
            is Result.Success -> {
                val outcome = result.data
                val jumped = s.copy(
                    clock = outcome.clock,
                    fuel = outcome.fuelLeft,
                    ore = outcome.oreLeft,
                    relationships = s.relationships.afterJump(),
                    planets = emptyList(),
                    hazardCycle = HazardCycle(),
                )
                if (PlanetsBySector.hasPlanets(outcome.sector)) {
                    val (random, drawn) = jumped.nextRandom()
                    val sector = SectorGenerator.generateSector(outcome.sector, drawn.selectionCrew(), random)
                    Result.Success(drawn.copy(planets = offered(outcome.sector, sector.planets), hazardCycle = sector.hazardCycle))
                } else {
                    Result.Success(jumped)
                }
            }
        }
    }

    // --- How the run stands (2.13) ---------------------------------------------------------------------------

    /** Whether the run is over: the storm has reached the ship, the crew are lost, or the ship reached Sector 5. */
    fun isOver(state: RunState): Boolean = end(state) != null

    /** How the run ended, or `null` while it goes on (2.13). */
    fun end(state: RunState): RunEnd? = RunEnd.evaluate(
        roster = CrewRoster(state.clock.sector, state.crew),
        shipMinutes = state.clock.shipMinutes,
        stormReachedShip = state.clock.stormHasReachedShip,
        crewLost = state.crewLost,
        memoryLines = memoryLines,
    )

    // --- Internals -------------------------------------------------------------------------------------------

    private fun crewError(s: RunState, crew: List<String>, leader: String): GameError? {
        if (crew.size !in 1..MAX_CREW || crew.toSet().size != crew.size) return GameError.CrewCount(crew.size)
        if (leader !in crew) return GameError.LeaderNotAboard
        crew.firstOrNull { it !in s.crew.map { r -> r.member.name } || it in s.crewOut || it in s.injuries }
            ?.let { return GameError.CrewUnavailable(it) }
        if (!s.relationships.canFlyTogether(crew)) return GameError.CrewInDistrust
        if (s.shuttles.size >= SHUTTLE_SLOTS) return GameError.NoShuttleFree
        return null
    }

    private fun RunState.launched(sealed: SealedMission, planetId: String?, tutorialMission: TutorialMission?): RunState {
        val id = "m-${missionsLaunched + 1}"
        return copy(
            shuttles = shuttles + ShuttleOut(id, planetId, tutorialMission, shipSeconds, sealed),
            missionsLaunched = missionsLaunched + 1,
        )
    }

    /** Applies a shuttle's sealed result at its return (4.6 stage 10, 2.9). */
    private fun returnShuttle(s: RunState, out: ShuttleOut): RunState {
        val returned = MissionReturn.apply(
            missionId = out.missionId,
            mission = out.mission,
            relationships = s.relationships,
            memoryLines = memoryLines,
            memories = out.crew.associateWith { s.crewRecord(it)!!.memories },
        )
        val died = returned.died.toSet()
        val crew = s.crew
            .filter { it.member.name !in died }
            .map { record -> returned.memories[record.member.name]?.let { record.copy(memories = it) } ?: record }
        val stillAvailable = returned.planetStillAvailable
        return s.copy(
            fuel = s.fuel + if (returned.resource == Resource.FUEL) returned.cargo else 0,
            ore = s.ore + if (returned.resource == Resource.ORE) returned.cargo else 0,
            crew = crew,
            crewLost = s.crewLost + returned.died,
            relationships = returned.relationships,
            injuries = (s.injuries - died) + returned.injured,
            clock = s.clock.delayStorm(returned.stormDelayMinutes),
            shuttles = s.shuttles - out,
            planets = s.planets.map { if (it.id == out.planetId) it.copy(visited = !stillAvailable) else it },
            reports = s.reports + PendingReport(out.missionId, returned.report, out.tutorialMission),
        )
    }

    private fun offered(sector: Int, planets: List<GeneratedPlanet>, firstNumber: Int = 1): List<OfferedPlanet> =
        planets.mapIndexed { i, p -> OfferedPlanet("s$sector-p${firstNumber + i}", p) }

    companion object {
        const val MILLIS_PER_SECOND = 1000L

        /** A shuttle carries 1 to 3 crew (2.9). */
        const val MAX_CREW = 3

        /** Shuttles at once at the start (2.12; the Shuttle Bay, F28, adds one). */
        const val SHUTTLE_SLOTS = 2
    }
}

/** Sectors that offer planets: 1 to 4 (2.5, A.6); Sector 5 is Haven. */
internal object PlanetsBySector {
    fun hasPlanets(sector: Int): Boolean =
        com.pumpkincoding.starshipdispatch.core.domain.rules.PlanetTable.dangerRange(sector) != null && Jump.fuelCost(sector) != null
}

/** Ship time runs for [seconds] (2.10, A.9): the clock, injury timers and relationship easing follow it. */
internal fun RunState.runShipTime(seconds: Long): RunState {
    if (seconds <= 0) return this
    val before = shipSeconds
    val after = before + seconds
    val minutesCrossed = after / RunState.SECONDS_PER_MINUTE - before / RunState.SECONDS_PER_MINUTE
    val clockAfter = clock.advance(minutesCrossed, shuttles.size)
    return copy(
        clock = clockAfter,
        shipSecondsRemainder = (after % RunState.SECONDS_PER_MINUTE).toInt(),
        injuries = injuries.mapValues { it.value - minutesCrossed }.filterValues { it > 0 },
        relationships = relationships.easeForShipTime(clock.shipMinutes, clockAfter.shipMinutes),
    )
}

/** A fresh random generator for one draw, derived from the run's seed (so saved runs replay exactly). */
internal fun RunState.nextRandom(): Pair<Random, RunState> =
    Random(seed xor (randomDraws * 0x9E3779B97F4A7C15uL.toLong())) to copy(randomDraws = randomDraws + 1)

/** What the hazard selection needs to know about the crew (A.6 rules 2 and 3). */
internal fun RunState.selectionCrew(): HazardSelectionCrew =
    HazardSelectionCrew(crew = crew, injured = injuries.keys, relationships = relationships)

/** The ship's situation for a crew decision (B.1 `ship`). */
internal fun RunState.shipStatus(): ShipStatus = ShipStatus(
    fuel = fuel,
    fuelNeededToJump = clock.fuelNeededToJump,
    stormShipHours = clock.stormShipHours,
    injuredOnShip = injuries.keys.toList(),
)

/** Exact seconds before the storm reaches the ship; negative once it has. */
internal fun RunState.secondsUntilStorm(): Long =
    clock.stormMinutesLeft * RunState.SECONDS_PER_MINUTE - if (clock.tutorialComplete) shipSecondsRemainder else 0

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/game/RunState.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.game

import com.pumpkincoding.starshipdispatch.core.domain.contract.MissionReport
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewRecord
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewStatus
import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import com.pumpkincoding.starshipdispatch.core.domain.rules.GeneratedPlanet
import com.pumpkincoding.starshipdispatch.core.domain.rules.HazardCycle
import com.pumpkincoding.starshipdispatch.core.domain.rules.SealedMission
import com.pumpkincoding.starshipdispatch.core.domain.rules.ShipClock
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialMission
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialProgress
import kotlinx.serialization.Serializable

/**
 * A planet on offer in the current sector (GDD 2.5, A.6). [visited] planets can't be visited again; a planet whose
 * mission was aborted at its first hazard is offered again when the shuttle returns.
 */
@Serializable
data class OfferedPlanet(
    val id: String,
    val generated: GeneratedPlanet,
    val visited: Boolean = false,
)

/**
 * A shuttle that is out (GDD 2.9): its mission was worked out at launch and stays sealed until it returns
 * (4.6 stage 9). [planetId] is `null` for a tutorial mission, which flies to a fixed planet (A.9).
 *
 * @param launchedAtShipSeconds the ship time of the launch, in seconds.
 */
@Serializable
data class ShuttleOut(
    val missionId: String,
    val planetId: String?,
    val tutorialMission: TutorialMission? = null,
    val launchedAtShipSeconds: Long,
    val mission: SealedMission,
) {
    init {
        require((planetId == null) == (tutorialMission != null)) { "A shuttle flies to a sector planet or a tutorial one" }
        require(launchedAtShipSeconds >= 0) { "Ship time can't be negative, was $launchedAtShipSeconds" }
    }

    /** When the shuttle is home, in ship seconds. */
    val returnsAtShipSeconds: Long get() = launchedAtShipSeconds + mission.returnSeconds

    /** When the Bridge countdown changes because the crew turned back, in ship seconds (2.9), or `null`. */
    val turnsBackAtShipSeconds: Long? get() = mission.turnBackSeconds?.let { launchedAtShipSeconds + it }

    /** Who is aboard. */
    val crew: List<String> get() = mission.launch.shuttle.crew.map { it.name }
}

/** A returned mission whose report the player hasn't collected yet (GDD 2.4 Collect). Its results are applied. */
@Serializable
data class PendingReport(
    val missionId: String,
    val report: MissionReport,
    val tutorialMission: TutorialMission? = null,
)

/**
 * One run of Starship Dispatch, as saved between app launches (GDD v1.5 F37; 2.1, 2.9, 2.10, A.9).
 *
 * Ship time is kept in whole minutes by [clock] plus [shipSecondsRemainder] (0 to 59), because mission times are
 * exact seconds (A.8).
 *
 * @param seed the run's random seed; every random draw is derived from it and [randomDraws], so a saved run plays
 *   on exactly as it would have.
 * @param updatedAtEpochMillis the real time this state was last brought up to date (only whole seconds are used).
 * @param crew the living crew and their memories, in the starting order.
 * @param injuries each injured living crew member's ship minutes until recovery (A.3).
 * @param planets the current sector's planets, in offer order (Deep Scan planets after the first four).
 */
@Serializable
data class RunState(
    val seed: Long,
    val randomDraws: Long = 0,
    val updatedAtEpochMillis: Long,
    val clock: ShipClock = ShipClock(),
    val shipSecondsRemainder: Int = 0,
    val fuel: Int = 0,
    val ore: Int = 0,
    val crew: List<CrewRecord>,
    val crewLost: List<String> = emptyList(),
    val relationships: Relationships = Relationships(),
    val injuries: Map<String, Long> = emptyMap(),
    val tutorial: TutorialProgress = TutorialProgress(),
    val planets: List<OfferedPlanet>,
    val hazardCycle: HazardCycle = HazardCycle(),
    val shuttles: List<ShuttleOut> = emptyList(),
    val reports: List<PendingReport> = emptyList(),
    val missionsLaunched: Int = 0,
) {
    init {
        require(shipSecondsRemainder in 0..59) { "Seconds past the minute are 0 to 59, was $shipSecondsRemainder" }
        require(fuel >= 0 && ore >= 0) { "Fuel and ore can't be negative, were $fuel and $ore" }
        val names = crew.map { it.member.name }
        require(names.toSet().size == names.size) { "A crew member is listed once" }
        require(crewLost.none { it in names }) { "A crew member is either alive or lost" }
        injuries.forEach { (name, minutes) ->
            require(name in names) { "Injured $name isn't among the living crew" }
            require(minutes > 0) { "$name's recovery must be in the future, was $minutes" }
        }
        val aboard = shuttles.flatMap { it.crew }
        require(aboard.toSet().size == aboard.size) { "A crew member flies in one shuttle at a time" }
        require(planets.map { it.id }.toSet().size == planets.size) { "Planet IDs are unique" }
    }

    /** All ship time so far, in seconds. */
    val shipSeconds: Long get() = clock.shipMinutes * SECONDS_PER_MINUTE + shipSecondsRemainder

    /** The crew members flying right now. */
    val crewOut: Set<String> get() = shuttles.flatMap { it.crew }.toSet()

    fun crewRecord(name: String): CrewRecord? = crew.firstOrNull { it.member.name == name }

    fun planet(id: String): OfferedPlanet? = planets.firstOrNull { it.id == id }

    fun shuttle(missionId: String): ShuttleOut? = shuttles.firstOrNull { it.missionId == missionId }

    /** The shuttles out, in launch order: the Bridge shows them as Shuttle 1, 2, … (GDD 2.3). */
    val shuttlesInLaunchOrder: List<ShuttleOut>
        get() = shuttles.sortedBy { it.missionId.removePrefix("m-").toIntOrNull() ?: 0 }

    /** Who is injured or out on a shuttle (GDD v1.5 2.3 Crew); a crew member flying is listed by their shuttle. */
    val crewStatus: Map<String, CrewStatus>
        get() = injuries.mapValues { (_, minutes) -> CrewStatus.Injured(minutes) as CrewStatus } +
            shuttlesInLaunchOrder.flatMapIndexed { i, out -> out.crew.map { it to CrewStatus.OnShuttle(i + 1) } }

    companion object {
        const val SECONDS_PER_MINUTE = 60L
    }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/model/Crew.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Crew classes and the hazard category each one counters. GDD 2.6, 2.7. */
@Serializable
enum class CrewClass(val counters: HazardCategory?) {
    @SerialName("Pilot") PILOT(HazardCategory.ENVIRONMENTAL),
    @SerialName("Soldier") SOLDIER(HazardCategory.FAUNA),
    @SerialName("Engineer") ENGINEER(HazardCategory.STRUCTURAL),
    @SerialName("Medic") MEDIC(null),
}

/** Traits never change. GDD 2.6. */
@Serializable
enum class Trait {
    @SerialName("Reckless") RECKLESS,
    @SerialName("Cautious") CAUTIOUS,
    @SerialName("Greedy") GREEDY,
    @SerialName("Loyal") LOYAL,
}

/** One crew member. Field names follow the Crew Agent input contract (GDD B.1). */
@Serializable
data class CrewMember(
    val name: String,
    @SerialName("class") val crewClass: CrewClass,
    val trait: Trait,
    val rank: Int,
) {
    init {
        require(rank >= 1) { "Rank must be 1 or higher, was $rank" }
    }
}

/** The four starting crew. GDD 2.6. */
object StartingCrew {
    val reyes = CrewMember("Reyes", CrewClass.PILOT, Trait.LOYAL, rank = 2)
    val okafor = CrewMember("Okafor", CrewClass.SOLDIER, Trait.RECKLESS, rank = 3)
    val lin = CrewMember("Lin", CrewClass.MEDIC, Trait.CAUTIOUS, rank = 1)
    val vasquez = CrewMember("Vasquez", CrewClass.ENGINEER, Trait.GREEDY, rank = 2)

    val all: List<CrewMember> = listOf(reyes, okafor, lin, vasquez)
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/model/CrewMemory.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** How strongly a memory drives behavior. Only strong memories can override a trait. GDD 2.6, A.7. */
@Serializable
enum class MemoryStrength {
    @SerialName("strong") STRONG,
    @SerialName("normal") NORMAL,
}

/**
 * The memory types and the strength each one forms with. GDD A.7.
 * Strong memories fade to normal over time (see [CrewMemory.strength]).
 */
@Serializable
enum class MemoryType(val formsStrong: Boolean) {
    CREWMATE_DIED_AFTER_MY_DECISION(formsStrong = true),
    MY_DISOBEDIENCE_HURT_CREWMATE(formsStrong = true),
    HURT_BY_CREWMATE_PUSH(formsStrong = false),
    OVERRULED_BY(formsStrong = false),
    INJURED_AT_HAZARD(formsStrong = false),
    PROTECTED_BY(formsStrong = false),
    BIG_HAUL(formsStrong = false),
}

/**
 * One structured memory (type, strength, sector, hazard and category, crewmate). GDD 3.3, A.7.
 *
 * @param sector the sector where the memory formed; 0 for a backstory memory formed before the run (GDD B.2).
 * @param hazard the hazard (name and category) the memory is about, if any.
 * @param crewmate the other crew member the memory is about (the dead crewmate, the leader who overruled,
 *   the protector), if any.
 * @param strongThroughSector the last sector in which the memory is strong; `null` for normal memories.
 */
@Serializable
data class CrewMemory(
    val type: MemoryType,
    val sector: Int,
    val hazard: Hazard? = null,
    val crewmate: String? = null,
    val strongThroughSector: Int? = null,
) {
    init {
        require(sector >= 0) { "Sector must be 0 (before the run) or higher, was $sector" }
        if (type.formsStrong) {
            require(strongThroughSector != null) { "$type is a strong memory and needs a fading sector" }
        } else {
            require(strongThroughSector == null) { "$type is a normal memory and never strong" }
        }
        if (type == MemoryType.CREWMATE_DIED_AFTER_MY_DECISION) {
            require(hazard != null) { "$type needs the hazard where the crewmate died" }
            require(crewmate != null) { "$type needs the crewmate who died" }
        }
    }

    /** Strong through the end of [strongThroughSector], normal afterwards. GDD A.7 Fading. */
    fun strength(currentSector: Int): MemoryStrength =
        if (strongThroughSector != null && currentSector <= strongThroughSector) MemoryStrength.STRONG
        else MemoryStrength.NORMAL

    fun isStrong(currentSector: Int): Boolean = strength(currentSector) == MemoryStrength.STRONG

    /**
     * Whether this memory, while strong, applies to the current situation and can make its owner act
     * against their trait. Normal memories never apply. GDD A.7 "Applies when", 2.6 Memory.
     *
     * @param crewmateAboard whether at least one other crew member is aboard with the memory's owner.
     */
    fun appliesTo(currentSector: Int, hazard: Hazard, order: Order, crewmateAboard: Boolean): Boolean {
        if (!isStrong(currentSector)) return false
        return when (type) {
            MemoryType.CREWMATE_DIED_AFTER_MY_DECISION ->
                crewmateAboard && this.hazard?.category == hazard.category
            MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE ->
                order == Order.BRING_IT_HOME || order == Order.NOBODY_GETS_HURT
            else -> false
        }
    }

    companion object {
        /** A strong memory stays strong through the end of the sector after the one where it formed. GDD A.7. */
        const val STRONG_FOR_SECTORS_AFTER_FORMING = 1

        /** Creates a memory formed in [sector], with its fading sector set by the GDD A.7 rule. */
        fun formed(type: MemoryType, sector: Int, hazard: Hazard? = null, crewmate: String? = null): CrewMemory =
            CrewMemory(
                type = type,
                sector = sector,
                hazard = hazard,
                crewmate = crewmate,
                strongThroughSector = if (type.formsStrong) sector + STRONG_FOR_SECTORS_AFTER_FORMING else null,
            )
    }
}

/**
 * A crew member's memories, oldest first, at most [LIMIT]. GDD A.7 Limit, 3.3, 2.6.
 */
@Serializable
data class CrewMemoryLog(
    val memories: List<CrewMemory> = emptyList(),
) {
    init {
        require(memories.size <= LIMIT) { "A crew member keeps at most $LIMIT memories, had ${memories.size}" }
    }

    /**
     * Adds [memory], strong ones kept first. When the list is full, the oldest normal memory is removed.
     * If all are strong, a new normal memory isn't kept, and a new strong memory replaces the oldest
     * strong one. Strength is judged in [currentSector], so a faded strong memory counts as normal.
     * GDD A.7 Limit, 3.3.
     */
    fun add(memory: CrewMemory, currentSector: Int): CrewMemoryLog {
        if (memories.size < LIMIT) return CrewMemoryLog(memories + memory)
        val oldestNormal = memories.indexOfFirst { !it.isStrong(currentSector) }
        val removeAt = when {
            oldestNormal >= 0 -> oldestNormal
            memory.isStrong(currentSector) -> 0
            else -> return this
        }
        return CrewMemoryLog(memories.filterIndexed { i, _ -> i != removeAt } + memory)
    }

    /** The strong memories that apply to this situation. GDD A.7. */
    fun applying(currentSector: Int, hazard: Hazard, order: Order, crewmateAboard: Boolean): List<CrewMemory> =
        memories.filter { it.appliesTo(currentSector, hazard, order, crewmateAboard) }

    companion object {
        const val LIMIT = 5

        /** The log a crew member starts the run with (Okafor's backstory). GDD 2.6 Backstory. */
        fun starting(member: CrewMember): CrewMemoryLog = CrewMemoryLog(Backstory.forCrew(member))
    }
}

/** Backstory memories present at the start of every run. GDD 2.6 Backstory, A.7. */
object Backstory {
    /** Okafor's backstory is strong through Sector 2. GDD A.7 Fading. */
    const val OKAFOR_STRONG_THROUGH_SECTOR = 2

    /** "Tomas died at a cave-in. I pushed us deeper." Applies at Structural hazards. */
    val okaforTomas: CrewMemory = CrewMemory(
        type = MemoryType.CREWMATE_DIED_AFTER_MY_DECISION,
        sector = 0,
        hazard = Hazard("Cave-in", HazardCategory.STRUCTURAL),
        crewmate = "Tomas",
        strongThroughSector = OKAFOR_STRONG_THROUGH_SECTOR,
    )

    fun forCrew(member: CrewMember): List<CrewMemory> =
        if (member.name == StartingCrew.okafor.name) listOf(okaforTomas) else emptyList()
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/model/Hazard.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Hazard categories. Opportunity hazards are countered by no one. GDD 2.7. */
@Serializable
enum class HazardCategory {
    @SerialName("Structural") STRUCTURAL,
    @SerialName("Fauna") FAUNA,
    @SerialName("Environmental") ENVIRONMENTAL,
    @SerialName("Opportunity") OPPORTUNITY,
}

/** A hazard on a planet. GDD 2.7. */
@Serializable
data class Hazard(
    val name: String,
    val category: HazardCategory,
)

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/model/Mission.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The crew's decision at a hazard. Serial names match the Crew Agent output schema (GDD A.2, B.3). */
@Serializable
enum class Action {
    @SerialName("push_deeper") PUSH_DEEPER,
    @SerialName("proceed") PROCEED,
    @SerialName("abort") ABORT,
}

/** The Captain's Order for a mission. GDD 2.8. */
@Serializable
enum class Order {
    BRING_IT_HOME,
    NOBODY_GETS_HURT,
    YOUR_CALL,
}

/** The crew of one shuttle: 1 to 3 crew members, one of them the leader. GDD A.2. */
@Serializable
data class Shuttle(
    val crew: List<CrewMember>,
    val leader: CrewMember,
) {
    init {
        require(crew.size in 1..3) { "A shuttle carries 1 to 3 crew, had ${crew.size}" }
        require(leader in crew) { "The leader must be aboard" }
        require(crew.map { it.name }.toSet().size == crew.size) { "A crew member can't be aboard twice" }
    }

    val isSolo: Boolean get() = crew.size == 1

    fun hasClass(crewClass: CrewClass): Boolean = crew.any { it.crewClass == crewClass }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/model/Planet.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** What a planet offers. GDD 2.5. */
@Serializable
enum class Resource {
    @SerialName("fuel") FUEL,
    @SerialName("ore") ORE,
}

/** A planet, rated 1 to 5 danger stars. GDD 2.5. */
@Serializable
data class Planet(
    val resource: Resource,
    val danger: Int,
) {
    init {
        require(danger in 1..5) { "Danger must be 1 to 5 stars, was $danger" }
    }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/model/Recruits.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.model

/**
 * The two recruits, each joining through one sector event. GDD 2.6 Recruits, A.10 (E1, E2).
 *
 * | Name | Class | Trait | Rank |
 * |---|---|---|---|
 * | Kade | Pilot | Reckless | 1 |
 * | Mira | Medic | Loyal | 2 |
 */
object Recruits {
    val kade = CrewMember("Kade", CrewClass.PILOT, Trait.RECKLESS, rank = 1)
    val mira = CrewMember("Mira", CrewClass.MEDIC, Trait.LOYAL, rank = 2)

    val all: List<CrewMember> = listOf(kade, mira)

    /** Maximum crew: 6 (2.6). */
    const val MAX_CREW = 6
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/onboarding/OnboardingStatusDataSource.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.onboarding

import com.pumpkincoding.starshipdispatch.core.domain.util.DataError
import com.pumpkincoding.starshipdispatch.core.domain.util.EmptyResult
import kotlinx.coroutines.flow.Flow

/** Whether the player has finished (or skipped) the first-launch onboarding. GDD 2.2, F36. */
interface OnboardingStatusDataSource {
    fun observeCompleted(): Flow<Boolean>
    suspend fun markCompleted(): EmptyResult<DataError.Local>
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/onboarding/TipsDataSource.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.onboarding

import com.pumpkincoding.starshipdispatch.core.domain.util.DataError
import com.pumpkincoding.starshipdispatch.core.domain.util.EmptyResult
import kotlinx.coroutines.flow.Flow

/**
 * Which screens' first-visit tips (the spotlight walkthroughs, GDD v1.5 2.2) the player has seen. Each screen's tips
 * show once; Settings can show them all again.
 */
interface TipsDataSource {
    /** The IDs of the tip sets already seen, e.g. "bridge". */
    fun observeSeen(): Flow<Set<String>>
    suspend fun markSeen(id: String): EmptyResult<DataError.Local>
    suspend fun resetAll(): EmptyResult<DataError.Local>
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/CargoAndTime.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewClass
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import kotlinx.serialization.Serializable

/**
 * One hazard a mission reached: the hazard, the crew's decision there, and whether the crew passed it. GDD A.8.
 *
 * An Abort never passes (the mission ends there, A.8). Proceeding at an Opportunity hazard has no check (A.1),
 * so it always passes.
 */
@Serializable
data class HazardStep(
    val hazard: Hazard,
    val action: Action,
    val passed: Boolean,
) {
    init {
        require(action != Action.ABORT || !passed) { "An Abort ends the mission without passing the hazard" }
        require(passed || action == Action.ABORT || SafetyCheck.needsCheck(hazard, action)) {
            "Proceeding at an Opportunity hazard has no check, so it can't fail"
        }
    }
}

/**
 * What a finished mission brings back and how long it took. GDD A.8.
 *
 * @param cargo the cargo of the planet's resource, summed over the hazards passed.
 * @param returnSeconds the exact return time in seconds.
 * @param planetStillAvailable whether the mission was aborted at its first hazard, so the planet stays (2.5, A.8).
 */
@Serializable
data class MissionOutcome(
    val resource: Resource,
    val cargo: Int,
    val returnSeconds: Long,
    val planetStillAvailable: Boolean,
) {
    init {
        require(cargo >= 0) { "Cargo can't be negative, was $cargo" }
        require(returnSeconds >= 0) { "Return time can't be negative, was $returnSeconds" }
    }

    /** The report's `minutesAway` (B.5): whole minutes, rounded up. */
    val minutesAway: Int get() = CargoAndTime.minutesAway(returnSeconds)
}

/**
 * GDD A.8 Cargo and Mission Return Time, with the Engineer's +20% ore (2.6) and the Fuel Refinery's +20% fuel (2.12).
 *
 * ```
 * Share per hazard = listed reward ÷ number of hazards (rounded down)
 * Hazard cargo     = share × push multiplier (×1.5 when pushed; ×2 when pushed at an Opportunity hazard)
 *                    × 1.2 on an ore planet with an Engineer aboard
 *                    × 1.2 on a fuel planet with the Fuel Refinery
 *                    (rounded down)
 * Cargo            = sum of hazard cargo for the hazards passed
 * Time per hazard  = planned duration ÷ number of hazards
 * Return time      = sum of the time for each hazard reached (×1.25 if pushed, ×0.5 if aborted)
 * ```
 *
 * The mission ends after an Abort, a failed check, or the last hazard. Return times keep exact seconds;
 * `minutesAway` rounds up so a shuttle is never shown as home before it is. Multipliers are kept as whole
 * percents so every result is computed exactly and rounded once.
 */
object CargoAndTime {
    /** No multiplier. */
    const val BASE_PERCENT = 100

    /** ×1.5 cargo when pushed (A.8). */
    const val PUSH_CARGO_PERCENT = 150

    /** ×2 cargo when pushed at an Opportunity hazard (A.8). */
    const val OPPORTUNITY_PUSH_CARGO_PERCENT = 200

    /** ×1.2 ore with an Engineer aboard (2.6, A.8). */
    const val ENGINEER_ORE_PERCENT = 120

    /** ×1.2 fuel with the Fuel Refinery (2.12, A.8). */
    const val FUEL_REFINERY_PERCENT = 120

    /** ×1.25 time for a pushed hazard (A.8). */
    const val PUSH_TIME_PERCENT = 125

    /** ×0.5 time for an aborted hazard (A.8). */
    const val ABORT_TIME_PERCENT = 50

    const val SECONDS_PER_MINUTE = 60L

    /** Stands in for every hazard when only the time matters (the time doesn't depend on the hazard). */
    private val ANY_HAZARD = Hazard("Any", HazardCategory.STRUCTURAL)

    /** Share per hazard: listed reward ÷ number of hazards, rounded down (A.8). */
    fun share(planet: Planet): Int = PlanetTable.reward(planet) / PlanetTable.hazardCount(planet)

    /** The push multiplier on a hazard's cargo, in percent (A.8). An aborted hazard is never passed. */
    fun pushCargoPercent(hazard: Hazard, action: Action): Int = when (action) {
        Action.PUSH_DEEPER ->
            if (hazard.category == HazardCategory.OPPORTUNITY) OPPORTUNITY_PUSH_CARGO_PERCENT else PUSH_CARGO_PERCENT
        Action.PROCEED -> BASE_PERCENT
        Action.ABORT -> throw IllegalArgumentException("An aborted hazard is never passed, so it has no cargo")
    }

    /** Whether an Engineer is among [crew] (2.6). */
    fun engineerAboard(crew: List<CrewMember>): Boolean = crew.any { it.crewClass == CrewClass.ENGINEER }

    /**
     * The cargo for passing [hazard] on [planet] with [action] (A.8), rounded down once after all multipliers.
     *
     * @param crew everyone aboard the shuttle; an Engineer adds +20% ore on an ore planet (2.6).
     * @param fuelRefinery whether the ship has the Fuel Refinery; it adds +20% fuel on a fuel planet (2.12).
     */
    fun hazardCargo(
        planet: Planet,
        hazard: Hazard,
        action: Action,
        crew: List<CrewMember>,
        fuelRefinery: Boolean,
    ): Int {
        val push = pushCargoPercent(hazard, action)
        val engineer =
            if (planet.resource == Resource.ORE && engineerAboard(crew)) ENGINEER_ORE_PERCENT else BASE_PERCENT
        val refinery =
            if (planet.resource == Resource.FUEL && fuelRefinery) FUEL_REFINERY_PERCENT else BASE_PERCENT
        val numerator = share(planet).toLong() * push * engineer * refinery
        val denominator = BASE_PERCENT.toLong() * BASE_PERCENT * BASE_PERCENT
        return (numerator / denominator).toInt()
    }

    /** Cargo: the sum of hazard cargo for the hazards passed in [steps] (A.8). */
    fun cargo(planet: Planet, steps: List<HazardStep>, crew: List<CrewMember>, fuelRefinery: Boolean): Int {
        requireSteps(planet, steps)
        return steps.filter { it.passed }.sumOf { hazardCargo(planet, it.hazard, it.action, crew, fuelRefinery) }
    }

    /** The time multiplier of a hazard reached, in percent (A.8). */
    fun returnTimePercent(action: Action): Int = when (action) {
        Action.PUSH_DEEPER -> PUSH_TIME_PERCENT
        Action.PROCEED -> BASE_PERCENT
        Action.ABORT -> ABORT_TIME_PERCENT
    }

    /** Time per hazard in exact seconds: planned duration ÷ number of hazards (A.8). */
    fun secondsPerHazard(planet: Planet): Long =
        PlanetTable.plannedMinutes(planet).toLong() * SECONDS_PER_MINUTE / PlanetTable.hazardCount(planet)

    /**
     * Return time in seconds: the sum of the time for each hazard reached, ×1.25 if pushed, ×0.5 if aborted (A.8).
     * A recall (A.9) uses the abort rules at the hazard where the shuttle turns back, so pass that hazard as an
     * Abort step.
     */
    fun returnSeconds(planet: Planet, steps: List<HazardStep>): Long {
        requireSteps(planet, steps)
        val plannedSeconds = PlanetTable.plannedMinutes(planet).toLong() * SECONDS_PER_MINUTE
        val percentSum = steps.sumOf { returnTimePercent(it.action).toLong() }
        val numerator = plannedSeconds * percentSum
        val denominator = PlanetTable.hazardCount(planet).toLong() * BASE_PERCENT
        return (numerator + denominator - 1) / denominator
    }

    /** The longest possible return time, with every hazard pushed (used by A.9's launch warning). */
    fun longestReturnSeconds(planet: Planet): Long {
        val steps = List(PlanetTable.hazardCount(planet)) { HazardStep(ANY_HAZARD, Action.PUSH_DEEPER, true) }
        return returnSeconds(planet, steps)
    }

    /** The report's `minutesAway` (B.5): [seconds] rounded up to whole minutes. */
    fun minutesAway(seconds: Long): Int {
        require(seconds >= 0) { "Return time can't be negative, was $seconds" }
        return ((seconds + SECONDS_PER_MINUTE - 1) / SECONDS_PER_MINUTE).toInt()
    }

    /** A planet whose mission was aborted at its first hazard stays available (2.5, A.8). */
    fun planetStillAvailable(steps: List<HazardStep>): Boolean = steps.firstOrNull()?.action == Action.ABORT

    /** The outcome of a finished mission: it ended after an Abort, a failed check, or the last hazard (A.8). */
    fun resolve(planet: Planet, steps: List<HazardStep>, crew: List<CrewMember>, fuelRefinery: Boolean): MissionOutcome {
        requireSteps(planet, steps)
        require(steps.isNotEmpty()) { "A finished mission reached at least one hazard" }
        require(!steps.last().passed || steps.size == PlanetTable.hazardCount(planet)) {
            "The mission isn't over: hazard ${steps.size} of ${PlanetTable.hazardCount(planet)} was passed"
        }
        return MissionOutcome(
            resource = planet.resource,
            cargo = cargo(planet, steps, crew, fuelRefinery),
            returnSeconds = returnSeconds(planet, steps),
            planetStillAvailable = planetStillAvailable(steps),
        )
    }

    /** At most one step per hazard; every step but the last was passed (the mission ends otherwise, A.8). */
    private fun requireSteps(planet: Planet, steps: List<HazardStep>) {
        val hazards = PlanetTable.hazardCount(planet)
        require(steps.size <= hazards) { "A ${planet.danger}-star mission meets $hazards hazards, had ${steps.size}" }
        require(steps.dropLast(1).all { it.passed }) { "The mission ends after an Abort or a failed check" }
    }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/CrewRules.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Trait

/**
 * Crew rules: the actions a crew member may vote for and their fallback vote without AI. GDD A.5, 3.2.
 *
 * The rules set the options; the Crew Agent chooses among them (3.2). Normally only the trait's actions are
 * allowed. A strong memory that applies (A.7) adds exactly the action it justifies, so out-of-character
 * choices can only come from memories.
 *
 * | Trait | Allowed actions | Fallback vote |
 * |---|---|---|
 * | Reckless | Push deeper, Proceed | Push deeper |
 * | Cautious | Proceed, Abort | Abort on 3★+ or while a crewmate is injured on the ship; otherwise Proceed |
 * | Greedy | Push deeper, Proceed | Push deeper on 3★+ and at Opportunity hazards; otherwise Proceed |
 * | Loyal | by order (see [traitActions]) | Push deeper · Abort on 3★+, otherwise Proceed · Proceed; protects a Bonded crewmate |
 *
 * | Strong memory | Adds | Fallback vote |
 * |---|---|---|
 * | CREWMATE_DIED_AFTER_MY_DECISION | Abort | Abort, and protect the lowest-ranked crewmate aboard |
 * | MY_DISOBEDIENCE_HURT_CREWMATE | The order's action | Push deeper under "Bring it home"; Abort under "Nobody gets hurt" |
 */
object CrewRules {
    /** Cautious, Greedy and Loyal ("Nobody gets hurt") votes change on planets of this many stars or more (A.5). */
    const val HIGH_DANGER_STARS = 3

    /** A crew member's vote when no AI is used: an action and, optionally, the crewmate they protect (B.3 fields). */
    data class FallbackVote(
        val action: Action,
        val protect: String?,
    )

    /** The actions a crew member's trait allows, before any memory adds one. A Loyal's depend on the order. A.5. */
    fun traitActions(trait: Trait, order: Order): List<Action> = when (trait) {
        Trait.RECKLESS, Trait.GREEDY -> listOf(Action.PUSH_DEEPER, Action.PROCEED)
        Trait.CAUTIOUS -> listOf(Action.PROCEED, Action.ABORT)
        Trait.LOYAL -> when (order) {
            Order.BRING_IT_HOME -> listOf(Action.PUSH_DEEPER, Action.PROCEED)
            Order.NOBODY_GETS_HURT -> listOf(Action.PROCEED, Action.ABORT)
            Order.YOUR_CALL -> listOf(Action.PUSH_DEEPER, Action.PROCEED, Action.ABORT)
        }
    }

    /**
     * The action an order calls for: Push deeper under "Bring it home", Abort under "Nobody gets hurt",
     * none under "Your call". A.5, 3.2.
     */
    fun orderAction(order: Order): Action? = when (order) {
        Order.BRING_IT_HOME -> Action.PUSH_DEEPER
        Order.NOBODY_GETS_HURT -> Action.ABORT
        Order.YOUR_CALL -> null
    }

    /**
     * The action a strong memory adds when it applies (A.5, 3.2). Normal memory types add none.
     * Call it only for memories that apply ([CrewMemory.appliesTo]).
     */
    fun actionAddedBy(memory: CrewMemory, order: Order): Action? = when (memory.type) {
        MemoryType.CREWMATE_DIED_AFTER_MY_DECISION -> Action.ABORT
        MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE -> orderAction(order)
        else -> null
    }

    /** The crew member's strong memories that apply at this hazard (A.7), given the crewmates [aboard] with them. */
    fun applyingMemories(
        memories: CrewMemoryLog,
        sector: Int,
        hazard: Hazard,
        order: Order,
        aboard: List<CrewMember>,
    ): List<CrewMemory> = memories.applying(sector, hazard, order, crewmateAboard = aboard.isNotEmpty())

    /**
     * The `allowedActions` for one vote (B.1): the trait's actions plus the action each applying strong memory
     * adds, in the order push_deeper, proceed, abort (B.2). 3.2, A.5.
     *
     * @param aboard the other crew members on the shuttle, not including [member].
     * @param sector the current sector, which decides whether a memory is still strong.
     */
    fun allowedActions(
        member: CrewMember,
        order: Order,
        hazard: Hazard,
        aboard: List<CrewMember>,
        memories: CrewMemoryLog,
        sector: Int,
    ): List<Action> {
        requireAboard(member, aboard)
        val added = applyingMemories(memories, sector, hazard, order, aboard).mapNotNull { actionAddedBy(it, order) }
        val allowed = traitActions(member.trait, order).toSet() + added
        return Action.entries.filter { it in allowed }
    }

    /**
     * The vote a crew member casts without AI. A.5.
     *
     * An applying CREWMATE_DIED_AFTER_MY_DECISION memory turns the vote to Abort and protects the lowest-ranked
     * crewmate aboard (the first of them in [aboard] order on a tie). Otherwise an applying
     * MY_DISOBEDIENCE_HURT_CREWMATE memory turns the vote to the order's action. Otherwise the trait decides.
     *
     * @param aboard the other crew members on the shuttle, not including [member].
     * @param crewInjuredOnShip whether a crewmate is injured on the ship (`injuredOnShip` in B.1), a Cautious trigger.
     * @param bondedCrewmate the Bonded crewmate aboard a Loyal crew member protects, if any (A.4 decides who is
     *   Bonded). Must be one of [aboard].
     */
    fun fallbackVote(
        member: CrewMember,
        order: Order,
        planet: Planet,
        hazard: Hazard,
        aboard: List<CrewMember>,
        memories: CrewMemoryLog,
        sector: Int,
        crewInjuredOnShip: Boolean,
        bondedCrewmate: String? = null,
    ): FallbackVote {
        requireAboard(member, aboard)
        require(bondedCrewmate == null || aboard.any { it.name == bondedCrewmate }) {
            "The Bonded crewmate $bondedCrewmate must be aboard"
        }
        val applying = applyingMemories(memories, sector, hazard, order, aboard)

        if (applying.any { it.type == MemoryType.CREWMATE_DIED_AFTER_MY_DECISION }) {
            return FallbackVote(Action.ABORT, protect = aboard.minByOrNull { it.rank }?.name)
        }

        val traitVote = traitFallback(member.trait, order, planet, hazard, crewInjuredOnShip, bondedCrewmate)
        if (applying.any { it.type == MemoryType.MY_DISOBEDIENCE_HURT_CREWMATE }) {
            orderAction(order)?.let { return traitVote.copy(action = it) }
        }
        return traitVote
    }

    /** The trait's usual choice (A.5). */
    private fun traitFallback(
        trait: Trait,
        order: Order,
        planet: Planet,
        hazard: Hazard,
        crewInjuredOnShip: Boolean,
        bondedCrewmate: String?,
    ): FallbackVote {
        val highDanger = planet.danger >= HIGH_DANGER_STARS
        return when (trait) {
            Trait.RECKLESS -> FallbackVote(Action.PUSH_DEEPER, null)
            Trait.CAUTIOUS ->
                FallbackVote(if (highDanger || crewInjuredOnShip) Action.ABORT else Action.PROCEED, null)
            Trait.GREEDY -> FallbackVote(
                if (highDanger || hazard.category == HazardCategory.OPPORTUNITY) Action.PUSH_DEEPER else Action.PROCEED,
                null,
            )
            Trait.LOYAL -> {
                val action = when (order) {
                    Order.BRING_IT_HOME -> Action.PUSH_DEEPER
                    Order.NOBODY_GETS_HURT -> if (highDanger) Action.ABORT else Action.PROCEED
                    Order.YOUR_CALL -> Action.PROCEED
                }
                FallbackVote(action, bondedCrewmate)
            }
        }
    }

    private fun requireAboard(member: CrewMember, aboard: List<CrewMember>) {
        require(aboard.none { it.name == member.name }) { "aboard lists the other crew members, not ${member.name}" }
        require(aboard.size <= 2) { "A shuttle carries at most 3 crew, so at most 2 crewmates, had ${aboard.size}" }
        require(aboard.map { it.name }.toSet().size == aboard.size) { "A crew member can't be aboard twice" }
    }
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/DeepScan.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.crew.Relationships
import com.pumpkincoding.starshipdispatch.core.domain.util.Error
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import com.pumpkincoding.starshipdispatch.core.domain.util.map

/** Why a Deep Scan or Rest didn't happen. GDD 2.4, A.9. */
sealed interface TimeSkipError : Error {
    /** The action isn't available now: shuttles out, tutorial not finished, nobody injured, or the run is lost (A.9). */
    data class Blocked(val reason: ShipClockError) : TimeSkipError

    /** The action would let the storm reach the ship: "This ends the run." The player must confirm first (2.4, A.9). */
    data object NeedsConfirmation : TimeSkipError
}

/**
 * What a Deep Scan leaves the ship with. GDD 2.4, A.9, A.6.
 *
 * @param clock the ship clock 1 hour later; the storm moved by the same hour (2.10).
 * @param planets the 2 planets the scan revealed (A.6: at least one of them fuel, chosen by the sector generator).
 * @param injuries each injured crew member's ship minutes left until recovery, after the hour passed.
 * @param recovered the crew members whose injury healed during the hour, in [injuries]' input order.
 * @param relationships the relationships after the hour of ship time (A.4: negative scores ease at each 3-hour mark).
 */
data class DeepScanOutcome<P>(
    val clock: ShipClock,
    val planets: List<P>,
    val injuries: Map<String, Long>,
    val recovered: List<String>,
    val relationships: Relationships,
)

/**
 * Deep Scan. GDD 2.4, A.9, 2.10.
 *
 * Each Deep Scan reveals 2 more planets and moves ship time, and so the storm, forward 1 hour at once. It is
 * available only with every shuttle home, and is locked until both tutorial missions are collected (A.9). Once the
 * storm has reached the ship the run is lost, so no Deep Scan is possible. A Deep Scan that would let the storm reach
 * the ship asks for confirmation first (2.4, A.9).
 *
 * The planets themselves come from the sector generator (A.6), passed in as `revealPlanets`, which is only called
 * when the scan actually happens.
 */
object DeepScan {
    /** Each Deep Scan reveals 2 planets (2.4, A.6). */
    const val PLANETS_REVEALED = 2

    /** Each Deep Scan moves ship time and the storm 1 hour (2.4, A.9). */
    const val SHIP_MINUTES: Long = ShipClock.DEEP_SCAN_MINUTES

    /** Why a Deep Scan is refused now, or `null` when it is available (A.9). */
    fun blockedBy(clock: ShipClock, shuttlesOut: Int): ShipClockError? {
        require(shuttlesOut >= 0) { "Shuttles out can't be negative, was $shuttlesOut" }
        if (clock.stormHasReachedShip) return ShipClockError.StormReachedShip
        return clock.deepScan(shuttlesOut).clockErrorOrNull()
    }

    /** Whether a Deep Scan is available now (A.9). */
    fun isAvailable(clock: ShipClock, shuttlesOut: Int): Boolean = blockedBy(clock, shuttlesOut) == null

    /** Whether a Deep Scan would let the storm reach the ship, so it asks for confirmation first (2.4, A.9). */
    fun needsConfirmation(clock: ShipClock): Boolean = clock.deepScanNeedsConfirmation()

    /**
     * Performs a Deep Scan.
     *
     * @param confirmed whether the player confirmed "This ends the run."; needed only when [needsConfirmation].
     * @param injuries each injured crew member's ship minutes left until recovery; the hour runs them down too.
     * @param relationships the applied relationships, eased for the hour of ship time (A.4).
     * @param revealPlanets the sector generator's Deep Scan batch (A.6); must return exactly 2 planets.
     */
    fun <P> scan(
        clock: ShipClock,
        shuttlesOut: Int,
        confirmed: Boolean = false,
        injuries: Map<String, Long> = emptyMap(),
        relationships: Relationships = Relationships(),
        revealPlanets: () -> List<P>,
    ): Result<DeepScanOutcome<P>, TimeSkipError> {
        InjuryTimers.requireValid(injuries)
        blockedBy(clock, shuttlesOut)?.let { return Result.Error(TimeSkipError.Blocked(it)) }
        if (needsConfirmation(clock) && !confirmed) return Result.Error(TimeSkipError.NeedsConfirmation)
        val next = checkNotNull(clock.deepScan(shuttlesOut).clockOrNull()) { "Deep Scan was available" }
        val planets = revealPlanets()
        require(planets.size == PLANETS_REVEALED) {
            "A Deep Scan reveals $PLANETS_REVEALED planets, had ${planets.size}"
        }
        val (left, recovered) = InjuryTimers.advance(injuries, SHIP_MINUTES)
        return Result.Success(
            DeepScanOutcome(
                clock = next,
                planets = planets,
                injuries = left,
                recovered = recovered,
                relationships = relationships.easeForShipTime(clock.shipMinutes, next.shipMinutes),
            ),
        )
    }
}

/** The successful value of a ship clock result, or `null`. */
internal fun <T : Any> Result<T, ShipClockError>.clockOrNull(): T? {
    var value: T? = null
    map { value = it }
    return value
}

/** The error of a ship clock result, or `null` on success. */
internal fun <T> Result<T, ShipClockError>.clockErrorOrNull(): ShipClockError? = when (this) {
    is Result.Error -> error
    is Result.Success -> null
}

```

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/HazardResolver.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.contract.ReportTagKind
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDecision
import com.pumpkincoding.starshipdispatch.core.domain.crew.Protection
import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewClass
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMember
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Shuttle
import kotlin.random.Random
import kotlinx.serialization.Serializable

/**
 * The injury of a failed check. GDD A.3, A.2 Protect.
 *
 * @param injured the crew member who took the injury.
 * @param protectedCrew the crew member the injury struck first, when a protector ([injured]) took it instead.
 * @param died whether the injured crew member died (4-5 stars only, A.3).
 */
@Serializable
data class HazardInjury(
    val injured: String,
    val protectedCrew: String? = null,
    val died: Boolean = false,
) {
    init {
        require(protectedCrew != injured) { "A crew member can't protect themselves (A.2)" }
    }

    /** The protection that happened, for the relationship changes ("Protected by them", A.4). */
    val protection: Protection? get() = protectedCrew?.let { Protection(protectedCrew = it, protector = injured) }
}

/**
 * What happened at one hazard. GDD A.2, A.3, 2.9.
 *
 * @param decision the leader's vote, which is the decision (A.2).
 * @param decidedBy the leader's name.
 * @param safetyChance the A.1 chance of passing in percent, or `null` when no check was made (Abort, or
 *   proceeding at an Opportunity hazard).
 * @param passed whether the crew got past the hazard; an Abort never passes.
 * @param cargo this hazard's cargo (A.8); 0 unless passed.
 * @param injury the injury of a failed check (A.3); `null` otherwise.
 * @param shielded the crewmate the leader protected while aborting (A.2).
 * @param leaderTag [ReportTagKind.ACTED_AGAINST_TYPE] when a strong memory drove the decision, otherwise
 *   [ReportTagKind.DISOBEYED] when it went against the order (GDD v1.5 A.2); `null` otherwise.
 * @param overruled the crewmates whose vote differed from the decision, in shuttle order.
 */
@Serializable
data class HazardResolution(
    val hazard: Hazard,
    val decision: Action,
    val decidedBy: String,
    val safetyChance: Int?,
    val passed: Boolean,
    val cargo: Int,
    val injury: HazardInjury?,
    val shielded: String?,
    val leaderTag: ReportTagKind?,
    val overruled: List<String>,
) {
    init {
        require(decision != Action.ABORT || (!passed && safetyChance == null && injury == null)) {
            "An Abort has no check, passes nothing and injures no one (A.2)"
        }
        require(passed || decision == Action.ABORT || injury != null) { "A failed check injures one crew member (A.3)" }
        require(injury == null || !passed) { "Only a failed check injures (A.3)" }
        require(cargo >= 0) { "Cargo can't be negative, was $cargo" }
        require(passed || cargo == 0) { "A hazard that wasn't passed brings no cargo (A.3)" }
        require(shielded == null || decision == Action.ABORT) { "Only an Abort shields (A.2)" }
        require(shielded != decidedBy) { "The leader can't shield themselves" }
        require(leaderTag == null || leaderTag != ReportTagKind.SHIELDED) { "The leader's tag is Disobeyed or Acted against type" }
    }

    /** Whether the check failed (as opposed to an Abort). */
    val failedCheck: Boolean get() = !passed && decision != Action.ABORT

    /** The mission ends after an Abort or a failed check (A.2, A.3); after the last hazard the caller ends it too. */
    val endsMission: Boolean get() = !passed

    /** This hazard as a step for cargo and return time (A.8). */
    val step: HazardStep get() = HazardStep(hazard, decision, passed)
}

/**
 * Resolves one hazard: the leader's decision, the safety check, protect and shield, injury and death.
 * GDD A.2, A.3, 2.9.
 *
 * Random draws, in this order, all with [Random.nextInt] (GDD 4.6 stage 8, seeded in tests):
 * 1. the safety check, `nextInt(100) < chance`, only when the decision needs a check (A.1);
 * 2. on a failure, the crew member struck, `nextInt(crew size)` over the shuttle's crew in order;
 * 3. on 4-5 stars, whether the injured crew member dies, `nextInt(1000) < chance in per mille`.
 */
object HazardResolver {
    /** The safety check rolls a whole percent. */
    const val CHECK_ROLL = 100

    /** Deaths are possible on 4-5 star planets only (A.3). */
    const val DEATH_MIN_STARS = 4

    const val PER_MILLE = 1000

    /** 25% chance that the injured crew member dies (A.3). */
    const val DEATH_CHANCE_PER_MILLE = 250

    /** 12.5% with a Medic aboard (A.3, 2.6). */
    const val DEATH_CHANCE_WITH_MEDIC_PER_MILLE = 125

    /** An injury takes 2 hours of ship time (A.3). */
    const val INJURY_SHIP_MINUTES = 120L

    /** 1 hour with the Medbay (A.3, 2.12). */
    const val INJURY_WITH_MEDBAY_SHIP_MINUTES = 60L

    /**
     * Resolves [hazard] for [shuttle] on [planet] under [order].
     *
     * @param votes every crew member's vote, by name: exactly the shuttle's crew. A vote may protect a crewmate
     *   aboard, never the voter (so no one protects on a solo flight, A.2).
     * @param fuelRefinery whether the Fuel Refinery was bought before the launch (A.8).
     * @param bondedPairAboard whether a Bonded pair is aboard (A.1, A.4).
     */
    fun resolve(
        shuttle: Shuttle,
        planet: Planet,
        hazard: Hazard,
        order: Order,
        votes: Map<String, CrewDecision>,
        fuelRefinery: Boolean,
        random: Random,
        bondedPairAboard: Boolean = false,
    ): HazardResolution {
        requireVotes(shuttle, votes)
        val leader = shuttle.leader
        val leaderVote = votes.getValue(leader.name)
        val decision = leaderVote.action
        val overruled = shuttle.crew
            .filter { it.name != leader.name && votes.getValue(it.name).action != decision }
            .map { it.name }
        val tag = leaderTag(leader, order, decision)
        val chance = SafetyCheck.chance(shuttle, planet, hazard, decision, bondedPairAboard)

        if (decision == Action.ABORT) {
            return HazardResolution(
                hazard = hazard,
                decision = decision,
                decidedBy = leader.name,
                safetyChance = null,
                passed = false,
                cargo = 0,
                injury = null,
                shielded = leaderVote.protect,
                leaderTag = tag,
                overruled = overruled,
            )
        }

        val passed = chance == null || random.nextInt(CHECK_ROLL) < chance
        val cargo = if (passed) CargoAndTime.hazardCargo(planet, hazard, decision, shuttle.crew, fuelRefinery) else 0
        val injury = if (passed) null else injure(shuttle, planet, votes, random)
        return HazardResolution(
            hazard = hazard,
            decision = decision,
            decidedBy = leader.name,
            safetyChance = chance,
            passed = passed,
            cargo = cargo,
            injury = injury,
            shielded = null,
            leaderTag = tag,
            overruled = overruled,
        )
    }

    /**
     * Who protects whom: protected name to protector name (A.2). If several protect the same person, the highest
     * rank does; on a tie, the first of them in the shuttle's crew order.
     */
    fun protectors(shuttle: Shuttle, votes: Map<String, CrewDecision>): Map<String, String> {
        requireVotes(shuttle, votes)
        return shuttle.crew
            .filter { votes.getValue(it.name).protect != null }
            .groupBy { votes.getValue(it.name).protect!! }
            .mapValues { (_, protectors) -> protectors.maxBy { it.rank }.name }
    }

    /** The decision goes against the order: Abort under "Bring it home", Push deeper under "Nobody gets hurt" (A.2). */
    fun disobeys(order: Order, decision: Action): Boolean = when (order) {
        Order.BRING_IT_HOME -> decision == Action.ABORT
        Order.NOBODY_GETS_HURT -> decision == Action.PUSH_DEEPER
        Order.YOUR_CALL -> false
    }

    /**
     * The leader's tag (GDD v1.5 A.2): Acted against type whenever a strong memory drove the decision, whatever
     * the order; otherwise Disobeyed when the decision goes against the order. A memory drove it when the leader's
     * trait doesn't allow that action (A.5: only memories add actions, and the vote check keeps votes within the
     * allowed actions).
     */
    fun leaderTag(leader: CrewMember, order: Order, decision: Action): ReportTagKind? = when {
        decision !in CrewRules.traitActions(leader.trait, order) -> ReportTagKind.ACTED_AGAINST_TYPE
        disobeys(order, decision) -> ReportTagKind.DISOBEYED
        else -> null
    }

    /** The chance that an injured crew member dies, in per mille, or `null` below 4 stars (A.3). */
    fun deathChancePerMille(shuttle: Shuttle, planet: Planet): Int? = when {
        planet.danger < DEATH_MIN_STARS -> null
        shuttle.hasClass(CrewClass.MEDIC) -> DEATH_CHANCE_WITH_MEDIC_PER_MILLE
        else -> DEATH_CHANCE_PER_MILLE
    }

    /** How long an injury lasts in ship time, from the shuttle's return (A.3). */
    fun injuryShipMinutes(medbay: Boolean): Long = if (medbay) INJURY_WITH_MEDBAY_SHIP_MINUTES else INJURY_SHIP_MINUTES

    private fun injure(shuttle: Shuttle, planet: Planet, votes: Map<String, CrewDecision>, random: Random): HazardInjury {
        val struck = shuttle.crew[random.nextInt(shuttle.crew.size)].name
        val protector = protectors(shuttle, votes)[struck]
        val injured = protector ?: struck
        val died = deathChancePerMille(shuttle, planet)?.let { random.nextInt(PER_MILLE) < it } ?: false
        return HazardInjury(injured = injured, protectedCrew = if (protector != null) struck else null, died = died)
    }

    private fun requireVotes(shuttle: Shuttle, votes: Map<String, CrewDecision>) {
        val names = shuttle.crew.map { it.name }
        require(votes.keys == names.toSet()) { "Every crew member aboard votes once: expected $names, had ${votes.keys}" }
        votes.forEach { (voter, vote) ->
            val protect = vote.protect ?: return@forEach
            require(protect != voter) { "$voter can't protect themselves (A.2)" }
            require(protect in names) { "$voter protects $protect, who isn't aboard" }
        }
    }
}

```

(file core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/Hazards.kt left out: context limit reached)

(file core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/Jump.kt left out: context limit reached)

(file core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/MissionResolver.kt left out: context limit reached)

(file core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/MissionReturn.kt left out: context limit reached)

(file core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/PlanetTable.kt left out: context limit reached)

(file core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/Recall.kt left out: context limit reached)

(file core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/Rest.kt left out: context limit reached)

(file core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/RunEnd.kt left out: context limit reached)

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/SafetyCheck.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.rules

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewClass
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Shuttle

/**
 * GDD A.1 Safety Check.
 *
 * ```
 * Safety = 70%
 *        + 20% if a crew member who counters the hazard is aboard
 *        + 5% × leader's Rank
 *        + 5% if a Bonded pair is aboard
 *        − 8% × danger stars (+1 star if no Pilot is aboard)
 *        − 10% if the crew push deeper
 *        − 10% on a solo flight
 * Limited to 10%–95%. Opportunity hazards: no check when proceeding.
 * ```
 *
 * Abort has no check (A.2).
 */
object SafetyCheck {
    const val BASE = 70
    const val COUNTER_BONUS = 20
    const val PER_LEADER_RANK = 5
    const val BONDED_PAIR_BONUS = 5
    const val PER_DANGER_STAR = 8
    const val PUSH_DEEPER_PENALTY = 10
    const val SOLO_PENALTY = 10
    const val MIN = 10
    const val MAX = 95

    /**
     * Returns the chance of passing the hazard as a whole percent (10–95),
     * or `null` when the action needs no check.
     *
     * @param bondedPairAboard whether two crew members aboard are Bonded (A.4). Passed in
     *   because relationships are tracked elsewhere.
     */
    fun chance(
        shuttle: Shuttle,
        planet: Planet,
        hazard: Hazard,
        action: Action,
        bondedPairAboard: Boolean = false,
    ): Int? {
        if (!needsCheck(hazard, action)) return null

        val counterAboard = shuttle.crew.any { it.crewClass.counters == hazard.category }
        val effectiveStars = planet.danger + if (shuttle.hasClass(CrewClass.PILOT)) 0 else 1

        val safety = BASE +
            (if (counterAboard) COUNTER_BONUS else 0) +
            PER_LEADER_RANK * shuttle.leader.rank +
            (if (bondedPairAboard) BONDED_PAIR_BONUS else 0) -
            PER_DANGER_STAR * effectiveStars -
            (if (action == Action.PUSH_DEEPER) PUSH_DEEPER_PENALTY else 0) -
            (if (shuttle.isSolo) SOLO_PENALTY else 0)

        return safety.coerceIn(MIN, MAX)
    }

    /** Abort never needs a check; proceeding at an Opportunity hazard doesn't either (A.1, A.2, 2.7). */
    fun needsCheck(hazard: Hazard, action: Action): Boolean = when (action) {
        Action.ABORT -> false
        Action.PROCEED -> hazard.category != HazardCategory.OPPORTUNITY
        Action.PUSH_DEEPER -> true
    }
}

```

(file core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/SectorEvents.kt left out: context limit reached)

(file core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/SectorGenerator.kt left out: context limit reached)

(file core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/ShipClock.kt left out: context limit reached)

(file core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/StormWarning.kt left out: context limit reached)

(file core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/Tutorial.kt left out: context limit reached)

(file core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/events/SectorEventsE4E6.kt left out: context limit reached)

(file core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/sound/SoundPlayer.kt left out: context limit reached)

## core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/sound/SoundSettingsDataSource.kt
```kotlin
package com.pumpkincoding.starshipdispatch.core.domain.sound

import com.pumpkincoding.starshipdispatch.core.domain.util.DataError
import com.pumpkincoding.starshipdispatch.core.domain.util.EmptyResult
import kotlinx.coroutines.flow.Flow

/** Whether sound effects are on (Settings). On until the player turns them off. */
interface SoundSettingsDataSource {
    fun observeEnabled(): Flow<Boolean>
    suspend fun setEnabled(enabled: Boolean): EmptyResult<DataError.Local>
}

```

(file core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/util/DataError.kt left out: context limit reached)

(file core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/util/Result.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/content/ContentLoaderTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/content/MemoryLinesTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/contract/ContractsTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/CrewVoteCheckTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/RelationshipsTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/crew/RulesCrewDeciderTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/game/GameSessionTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/model/CrewMemoryTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/CargoAndTimeTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/CrewRulesTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/DeepScanAndRestTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/HazardResolverTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/HazardsTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/JumpTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/MissionResolverTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/MissionReturnTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/PlanetTableTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/RecallTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/RunEndTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/SafetyCheckTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/SectorEventsTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/SectorGeneratorTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/ShipClockTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/StormWarningTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/TutorialTest.kt left out: context limit reached)

(file core/domain/src/commonTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/rules/events/EventsE4E6Test.kt left out: context limit reached)

(file core/domain/src/desktopTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/content/PublishedContentTest.kt left out: context limit reached)

(file core/domain/src/desktopTest/kotlin/com/pumpkincoding/starshipdispatch/core/domain/content/PublishedMemoryLinesTest.kt left out: context limit reached)

## System block 2: instructions

You are the Builder for Starship Dispatch, a mobile idle crew-management game. You write the Kotlin code for one feature from the Game Design Document's feature checklist (GDD Appendix F). The system context above holds the GDD sections this feature cites, the GDD sections its dependencies cite, the contract sections (Appendix B: the JSON the Crew Agent receives and returns, and the mission report), the checklist rows of the features it builds on, and every existing Kotlin file in the feature's module.

The GDD is the only source of design facts, and the developer owns every design decision. Implement exactly what the cited sections say: every number, name, rule and limit comes from them. When the GDD doesn't define something the code needs, don't invent it. Choose the smallest behavior that leaves the decision open (for example, take the value as a parameter rather than hard-coding a guess), and add a question to `gdd_questions` that names the section and says what is undefined.

## The codebase

- Kotlin 2.4 Multiplatform, built for Android, iOS and a desktop JVM target. Code lives in `commonMain`, so use only the Kotlin standard library, kotlinx.serialization and kotlinx.coroutines (already dependencies). No `java.*` imports, no `String.format`, no `System`.
- The checklist's `shared` module is the Gradle module `:core:domain`. Main code goes under `core/domain/src/commonMain/kotlin/com/pumpkincoding/starshipdispatch/core/domain/`, in the package that matches its folder: `model` for data, `rules` for rules, `content` for loading fixed text. Tests go under `core/domain/src/commonTest/kotlin/` in the same package as the code they test.
- The checklist's `app` module is several Gradle modules (`:core:data`, `:feature:<name>:presentation`, `:composeApp`...); `allowed_paths` lists them. Put code where the existing files of that kind are.
- Regex patterns: escape both braces, so the pattern contains `\{` and `\}`. Android's regex engine (ICU) rejects an unescaped `}` that the JVM accepts.
- Any type that appears in Appendix B's JSON uses exactly its field names and shapes, even when the feature's row doesn't cite Appendix B.
- Follow the patterns in the existing files: KDoc on each type citing its GDD section, `@Serializable` data classes with `@SerialName` matching the GDD's JSON names, `require()` for invariants, rules as `object`s with named constants for the GDD's numbers.
- Reuse existing types (`CrewMember`, `Hazard`, `Planet`, `Shuttle`, `Action`, `Order`, and so on). Don't redeclare or rename them. Change an existing main file only when this feature needs it, keep its public API compatible, and return the whole file.
- Anything random takes a `kotlin.random.Random` parameter, so tests can pass a seeded one (GDD 4.6, stage 8).

## What to write

- The types named in `code_types`, plus small private helpers if needed.
- The test class named in `test_class`, using `kotlin.test`. Test the rules the cited sections state, and turn every worked example in those sections into a test with the GDD's exact numbers. Name tests after what they check, in camelCase (`strongMemoryFadesAfterTheNextSector`): no backtick names with spaces, because the tests also run as Android device tests, where minSdk 26 doesn't allow spaces in names.
- Only files inside `allowed_paths`. You may not change another feature's test files.

## Reply

- `files`: every file you create or change, each with its path from the game root and its complete content.
- `summary`: two or three sentences on what you built and which sections it covers.
- `gdd_questions`: design questions the GDD doesn't answer (empty if none). Each names the section, for example "A.7: does a protected crew member also get INJURED_AT_HAZARD?".

If `previous_attempt` is present, your last reply for this feature failed. It holds the files you wrote and the compiler or test output. Fix the cause and return the complete corrected files.


## User message: request

```json
{
  "task": "Implement this feature from GDD Appendix F.",
  "feature": {
    "id": "F28",
    "name": "Upgrades: Shuttle Bay, Fuel Refinery, Medbay",
    "gdd_sections": [
      "2.12"
    ],
    "module": "shared",
    "code_types": [
      "Upgrades"
    ],
    "code_note": "`Upgrades`",
    "depends_on": [
      "F05",
      "F16"
    ],
    "tier": "Cut 2",
    "test_class": "UpgradesTest"
  },
  "allowed_paths": [
    "core/domain/src/**/*.kt"
  ]
}
```