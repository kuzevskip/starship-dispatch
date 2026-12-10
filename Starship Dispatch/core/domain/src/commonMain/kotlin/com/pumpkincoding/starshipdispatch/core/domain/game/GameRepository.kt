package com.pumpkincoding.starshipdispatch.core.domain.game

import com.pumpkincoding.starshipdispatch.core.domain.rules.Upgrade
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

    /** Buys a ship upgrade with ore (2.12). */
    suspend fun buyUpgrade(upgrade: Upgrade): EmptyResult<GameActionError>

    /** How the current run ended, or `null` while it goes on (or there is no run). */
    suspend fun end(): RunEnd?

    /**
     * Gives up the current run (GDD v1.5 2.3 Settings): it's discarded without a Crew Log, and [run] becomes `null`,
     * so the Bridge offers a new run. With no run, nothing changes.
     */
    suspend fun abandon(): EmptyResult<GameActionError>
}
