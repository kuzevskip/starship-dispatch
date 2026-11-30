# F08, attempt 1: request

> **Reconstructed** after the run, from commit 8e42abf (the state the run started from). The run itself predates request logging; the Builder builds this request deterministically from the GDD, the code and the instructions at that commit, so this is the request that was sent.

## System block 1: context (cached)

# Starship Dispatch GDD v1.3: sections cited by F08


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
- **Limit:** 5 memories per crew member. When the list is full, the oldest normal memory is removed; if all 5 are strong, the oldest strong one is.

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

### 2.6 Crew

**Starting crew:**

| Name | Class | Trait | Rank |
|---|---|---|---|
| Reyes | Pilot | Loyal | 2 |
| Okafor | Soldier | Reckless | 3 |
| Lin | Medic | Cautious | 1 |
| Vasquez | Engineer | Greedy | 2 |

**Recruits** (one sector event each; maximum crew: 6): **Kade**, Pilot, Reckless, Rank 1 · **Mira**, Medic, Loyal, Rank 2.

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


# Checklist rows of the features this one depends on (already built)


- F01 Core data models: crew, classes, traits, hazards, planets, actions, orders, shuttle (GDD 2.5–2.8, A.2): types CrewMember, Hazard, Planet, Shuttle; test -


# Existing Kotlin files in module 'shared'


## shared/src/commonMain/kotlin/com/starshipdispatch/shared/model/Crew.kt
```kotlin
package com.starshipdispatch.shared.model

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

## shared/src/commonMain/kotlin/com/starshipdispatch/shared/model/Hazard.kt
```kotlin
package com.starshipdispatch.shared.model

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

## shared/src/commonMain/kotlin/com/starshipdispatch/shared/model/Mission.kt
```kotlin
package com.starshipdispatch.shared.model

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

## shared/src/commonMain/kotlin/com/starshipdispatch/shared/model/Planet.kt
```kotlin
package com.starshipdispatch.shared.model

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

## shared/src/commonMain/kotlin/com/starshipdispatch/shared/rules/SafetyCheck.kt
```kotlin
package com.starshipdispatch.shared.rules

import com.starshipdispatch.shared.model.Action
import com.starshipdispatch.shared.model.CrewClass
import com.starshipdispatch.shared.model.Hazard
import com.starshipdispatch.shared.model.HazardCategory
import com.starshipdispatch.shared.model.Planet
import com.starshipdispatch.shared.model.Shuttle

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

## shared/src/commonTest/kotlin/com/starshipdispatch/shared/rules/SafetyCheckTest.kt
```kotlin
package com.starshipdispatch.shared.rules

import com.starshipdispatch.shared.model.Action
import com.starshipdispatch.shared.model.Hazard
import com.starshipdispatch.shared.model.HazardCategory
import com.starshipdispatch.shared.model.Planet
import com.starshipdispatch.shared.model.Resource
import com.starshipdispatch.shared.model.Shuttle
import com.starshipdispatch.shared.model.StartingCrew.lin
import com.starshipdispatch.shared.model.StartingCrew.okafor
import com.starshipdispatch.shared.model.StartingCrew.reyes
import com.starshipdispatch.shared.model.StartingCrew.vasquez
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** GDD A.1 Safety Check. The first three tests are the worked examples in A.1. */
class SafetyCheckTest {
    private val acidStorm = Hazard("Acid storm", HazardCategory.ENVIRONMENTAL)
    private val territorialBeast = Hazard("Territorial beast", HazardCategory.FAUNA)
    private val caveIn = Hazard("Cave-in", HazardCategory.STRUCTURAL)
    private val richVein = Hazard("Rich deep vein", HazardCategory.OPPORTUNITY)

    @Test
    fun a1Example1_okaforAndLin_threeStars_noPilot() {
        val shuttle = Shuttle(listOf(okafor, lin), leader = okafor)
        val planet = Planet(Resource.ORE, danger = 3)
        assertEquals(53, SafetyCheck.chance(shuttle, planet, acidStorm, Action.PROCEED))
        assertEquals(43, SafetyCheck.chance(shuttle, planet, acidStorm, Action.PUSH_DEEPER))
    }

    @Test
    fun a1Example2_okaforAndVasquez_fourStars_counterAboard_noPilot() {
        val shuttle = Shuttle(listOf(okafor, vasquez), leader = okafor)
        val planet = Planet(Resource.FUEL, danger = 4)
        assertEquals(65, SafetyCheck.chance(shuttle, planet, territorialBeast, Action.PROCEED))
        assertEquals(55, SafetyCheck.chance(shuttle, planet, territorialBeast, Action.PUSH_DEEPER))
    }

    @Test
    fun a1Example3_okaforAndReyes_fourStars_pilotAboard() {
        val shuttle = Shuttle(listOf(okafor, reyes), leader = okafor)
        val planet = Planet(Resource.FUEL, danger = 4)
        assertEquals(73, SafetyCheck.chance(shuttle, planet, territorialBeast, Action.PROCEED))
        assertEquals(63, SafetyCheck.chance(shuttle, planet, territorialBeast, Action.PUSH_DEEPER))
    }

    @Test
    fun bondedPairAddsFive() {
        val shuttle = Shuttle(listOf(okafor, reyes), leader = okafor)
        val planet = Planet(Resource.FUEL, danger = 4)
        assertEquals(78, SafetyCheck.chance(shuttle, planet, territorialBeast, Action.PROCEED, bondedPairAboard = true))
    }

    @Test
    fun soloFlightCostsTen() {
        // Vasquez alone (Rank 2), 2★, Cave-in (Engineer counters), no Pilot: 70 + 20 + 10 − 24 − 10 = 66
        val shuttle = Shuttle(listOf(vasquez), leader = vasquez)
        assertEquals(66, SafetyCheck.chance(shuttle, Planet(Resource.ORE, danger = 2), caveIn, Action.PROCEED))
    }

    @Test
    fun limitedTo10Through95() {
        // Lin alone (Rank 1), 5★, no counter, no Pilot, pushing: 70 + 5 − 48 − 10 − 10 = 7 → 10
        val low = SafetyCheck.chance(Shuttle(listOf(lin), leader = lin), Planet(Resource.ORE, 5), acidStorm, Action.PUSH_DEEPER)
        assertEquals(10, low)
        // Okafor leads Reyes, 1★, Fauna, Bonded: 70 + 20 + 15 + 5 − 8 = 102 → 95
        val high = SafetyCheck.chance(
            Shuttle(listOf(okafor, reyes), leader = okafor), Planet(Resource.FUEL, 1), territorialBeast, Action.PROCEED,
            bondedPairAboard = true,
        )
        assertEquals(95, high)
    }

    @Test
    fun abortNeverNeedsACheck() {
        val shuttle = Shuttle(listOf(okafor, lin), leader = okafor)
        assertNull(SafetyCheck.chance(shuttle, Planet(Resource.ORE, 3), acidStorm, Action.ABORT))
    }

    @Test
    fun opportunity_proceedHasNoCheck_pushDeeperHasNormalCheck() {
        val shuttle = Shuttle(listOf(okafor, reyes), leader = okafor)
        val planet = Planet(Resource.ORE, danger = 3)
        assertNull(SafetyCheck.chance(shuttle, planet, richVein, Action.PROCEED))
        // No one counters Opportunity: 70 + 15 − 24 − 10 = 51
        assertEquals(51, SafetyCheck.chance(shuttle, planet, richVein, Action.PUSH_DEEPER))
    }
}

```

## System block 2: instructions

You are the Builder for Starship Dispatch, a mobile idle crew-management game. You write the Kotlin code for one feature from the Game Design Document's feature checklist (GDD Appendix F). The system context above holds the GDD sections this feature cites, the checklist rows of the features it builds on, and every existing Kotlin file in the module.

The GDD is the only source of design facts, and the developer owns every design decision. Implement exactly what the cited sections say: every number, name, rule and limit comes from them. When the GDD doesn't define something the code needs, don't invent it. Choose the smallest behavior that leaves the decision open (for example, take the value as a parameter rather than hard-coding a guess), and add a question to `gdd_questions` that names the section and says what is undefined.

## The codebase

- Kotlin 2.4 Multiplatform. The `shared` module currently targets the JVM, but its code lives in `commonMain`, so use only the Kotlin standard library and kotlinx.serialization (already a dependency). No `java.*` imports, no `String.format`, no `System`.
- Main code goes under `shared/src/commonMain/kotlin/com/starshipdispatch/shared/`, in the package that matches its folder: `model` for data, `rules` for rules. Tests go under `shared/src/commonTest/kotlin/` in the same package as the code they test.
- Follow the patterns in the existing files: KDoc on each type citing its GDD section, `@Serializable` data classes with `@SerialName` matching the GDD's JSON names, `require()` for invariants, rules as `object`s with named constants for the GDD's numbers.
- Reuse existing types (`CrewMember`, `Hazard`, `Planet`, `Shuttle`, `Action`, `Order`, and so on). Don't redeclare or rename them. Change an existing main file only when this feature needs it, keep its public API compatible, and return the whole file.
- Anything random takes a `kotlin.random.Random` parameter, so tests can pass a seeded one (GDD 4.6, stage 8).

## What to write

- The types named in `code_types`, plus small private helpers if needed.
- The test class named in `test_class`, using `kotlin.test`. Test the rules the cited sections state, and turn every worked example in those sections into a test with the GDD's exact numbers. Name tests after what they check.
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
    "id": "F08",
    "name": "Memories: types, strength, when strong ones apply, fading, the 5-memory limit; Okafor's backstory",
    "gdd_sections": [
      "A.7",
      "3.3",
      "2.6"
    ],
    "module": "shared",
    "code_types": [
      "CrewMemory"
    ],
    "code_note": "`CrewMemory`",
    "depends_on": [
      "F01"
    ],
    "tier": "Never cut",
    "test_class": "CrewMemoryTest"
  },
  "allowed_paths": "shared/src/**/*.kt"
}
```