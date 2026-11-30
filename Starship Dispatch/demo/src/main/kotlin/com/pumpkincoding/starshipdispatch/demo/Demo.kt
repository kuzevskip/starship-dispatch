package com.pumpkincoding.starshipdispatch.demo

import com.pumpkincoding.starshipdispatch.core.domain.model.Action
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.model.Planet
import com.pumpkincoding.starshipdispatch.core.domain.model.Resource
import com.pumpkincoding.starshipdispatch.core.domain.model.Shuttle
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew
import com.pumpkincoding.starshipdispatch.core.domain.rules.SafetyCheck

/**
 * Plays GDD 2.2's second tutorial mission with the rules built so far: the A.1 safety check and
 * F08 memories. Votes, mission results and screens come with later features, so this only shows
 * the numbers and the memory check the game will use at that moment.
 *
 * Run: ./gradlew :demo:run -q
 */
fun main() {
    val okafor = StartingCrew.okafor
    val lin = StartingCrew.lin
    val planet = Planet(Resource.ORE, danger = 1)
    val caveIn = Hazard("Cave-in", HazardCategory.STRUCTURAL)
    val swarmNest = Hazard("Swarm nest", HazardCategory.FAUNA)
    // The tutorial doesn't name the order for this mission, and it doesn't affect this memory.
    val order = Order.YOUR_CALL
    var memories = CrewMemoryLog.starting(okafor)

    title("Tutorial, mission 2 (GDD 2.2)")
    println("Okafor (Soldier, Reckless, Rank 3) leads Lin (Medic, Cautious, Rank 1) to a 1★ ore planet.")
    println("They reach a cave-in (Structural).")

    title("Safety check (A.1)")
    val pair = Shuttle(listOf(okafor, lin), leader = okafor)
    for (action in listOf(Action.PROCEED, Action.PUSH_DEEPER, Action.ABORT)) {
        val chance = SafetyCheck.chance(pair, planet, caveIn, action)
        println("  ${action.label().padEnd(12)} ${chance?.let { "$it% to get past it" } ?: "no check"}")
    }

    title("What Okafor remembers (A.7)")
    memories.memories.forEach { println("  ${it.describe()}") }

    title("Does a strong memory apply? (A.7)")
    check("Cave-in, sector 1, Lin aboard", memories, 1, caveIn, order, pair)
    check("Cave-in, sector 1, Okafor flying solo", memories, 1, caveIn, order, Shuttle(listOf(okafor), okafor))
    check("Swarm nest (Fauna), sector 1, Lin aboard", memories, 1, swarmNest, order, pair)
    check("Cave-in, sector 3, Lin aboard", memories, 3, caveIn, order, pair)
    println("  When it applies, the rules add Abort to Okafor's allowed actions (A.5, not built yet):")
    println("  that is what lets a Reckless crew member turn back. \"Not again. Not like Tomas.\"")

    title("Five memories at most, strong ones kept first (A.7)")
    for (n in 1..5) {
        memories = memories.add(CrewMemory.formed(MemoryType.OVERRULED_BY, sector = 1, crewmate = "Lin"), currentSector = 1)
    }
    memories.memories.forEach { println("  ${it.describe()}") }
    println("  Five more memories came in; the backstory, still strong, was kept.")
}

private fun title(text: String) = println("\n── $text " + "─".repeat(maxOf(3, 60 - text.length)))

private fun Action.label() = when (this) {
    Action.PUSH_DEEPER -> "Push deeper"
    Action.PROCEED -> "Proceed"
    Action.ABORT -> "Abort"
}

private fun CrewMemory.describe(): String {
    val about = listOfNotNull(crewmate, hazard?.let { "${it.name} (${it.category.name.lowercase()})" })
    val formed = if (sector == 0) "before the run" else "sector $sector"
    val strength = strongThroughSector?.let { "strong through sector $it" } ?: "normal"
    return "$type: ${about.joinToString(", ")}; formed $formed; $strength"
}

private fun check(label: String, log: CrewMemoryLog, sector: Int, hazard: Hazard, order: Order, shuttle: Shuttle) {
    val applying = log.applying(sector, hazard, order, crewmateAboard = shuttle.crew.size > 1)
    val answer = if (applying.isEmpty()) "no" else "YES: " + applying.joinToString { "remembers ${it.crewmate}" }
    println("  ${label.padEnd(42)} $answer")
}
