package com.pumpkincoding.starshipdispatch.core.data.game

import com.pumpkincoding.starshipdispatch.core.domain.rules.Upgrade
import com.pumpkincoding.starshipdispatch.core.domain.content.GameContentDataSource
import com.pumpkincoding.starshipdispatch.core.domain.content.MemoryLinesDataSource
import com.pumpkincoding.starshipdispatch.core.domain.game.GameActionError
import com.pumpkincoding.starshipdispatch.core.domain.game.GameClock
import com.pumpkincoding.starshipdispatch.core.domain.game.GameError
import com.pumpkincoding.starshipdispatch.core.domain.game.GameRepository
import com.pumpkincoding.starshipdispatch.core.domain.game.GameSession
import com.pumpkincoding.starshipdispatch.core.domain.game.GameSettings
import com.pumpkincoding.starshipdispatch.core.domain.game.RunLocalDataSource
import com.pumpkincoding.starshipdispatch.core.domain.game.RunState
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.rules.RunEnd
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialMission
import com.pumpkincoding.starshipdispatch.core.domain.util.EmptyResult
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.random.Random

/**
 * The run on this device (GDD v1.5 4.5 staging step, F37): the game session runs here, on the saved [RunState],
 * until the backend (F30) takes over. Actions run one at a time; each brings the run up to [clock]'s time, applies
 * the action, saves, and publishes the new state on [run]. A refused action changes nothing, but the time update
 * before it is still saved.
 */
class OfflineGameRepository(
    private val runs: RunLocalDataSource,
    private val content: GameContentDataSource,
    private val memoryLines: MemoryLinesDataSource,
    private val clock: GameClock,
    private val settings: GameSettings = GameSettings(),
    private val seeds: () -> Long = { Random.nextLong() },
) : GameRepository {

    private val mutex = Mutex()
    private val state = MutableStateFlow<RunState?>(null)
    private var loaded = false
    private var session: GameSession? = null

    override val run: StateFlow<RunState?> = state.asStateFlow()

    override suspend fun refresh(): EmptyResult<GameActionError> = mutex.withLock {
        val current = when (val r = current()) {
            is Result.Error -> return@withLock Result.Error(r.error)
            is Result.Success -> r.data ?: return@withLock Result.Success(Unit)
        }
        val s = when (val r = sessionOrError()) {
            is Result.Error -> return@withLock Result.Error(r.error)
            is Result.Success -> r.data
        }
        store(s.tick(current, clock.nowEpochMillis()))
    }

    override suspend fun newRun(): EmptyResult<GameActionError> = mutex.withLock {
        val s = when (val r = sessionOrError()) {
            is Result.Error -> return@withLock Result.Error(r.error)
            is Result.Success -> r.data
        }
        loaded = true
        store(s.newRun(seeds(), clock.nowEpochMillis()))
    }

    override suspend fun launch(planetId: String, crew: List<String>, leader: String, order: Order, confirmed: Boolean): EmptyResult<GameActionError> =
        act { s, run, now -> s.launch(run, now, planetId, crew, leader, order, confirmed) }

    override suspend fun launchTutorial(mission: TutorialMission): EmptyResult<GameActionError> = act { s, run, now -> s.launchTutorial(run, now, mission) }
    override suspend fun recall(missionId: String): EmptyResult<GameActionError> = act { s, run, now -> s.recall(run, now, missionId) }
    override suspend fun collect(missionId: String): EmptyResult<GameActionError> = act { s, run, now -> s.collect(run, now, missionId) }
    override suspend fun deepScan(confirmed: Boolean): EmptyResult<GameActionError> = act { s, run, now -> s.deepScan(run, now, confirmed) }
    override suspend fun rest(confirmed: Boolean): EmptyResult<GameActionError> = act { s, run, now -> s.rest(run, now, confirmed) }
    override suspend fun jump(): EmptyResult<GameActionError> = act { s, run, now -> s.jump(run, now) }

    override suspend fun buyUpgrade(upgrade: Upgrade): EmptyResult<GameActionError> = act { s, run, now -> s.buyUpgrade(run, now, upgrade) }

    override suspend fun end(): RunEnd? = mutex.withLock {
        val run = state.value ?: return@withLock null
        (sessionOrError() as? Result.Success)?.data?.end(run)
    }

    override suspend fun abandon(): EmptyResult<GameActionError> = mutex.withLock {
        when (val cleared = runs.clear()) {
            // Kept as it was: a run that couldn't be removed from storage would come back on the next launch.
            is Result.Error -> Result.Error(GameActionError.Storage(cleared.error))
            is Result.Success -> {
                loaded = true
                state.value = null
                Result.Success(Unit)
            }
        }
    }

    // --- Internals -------------------------------------------------------------------------------------------

    private suspend fun act(action: (GameSession, RunState, Long) -> Result<RunState, GameError>): EmptyResult<GameActionError> =
        mutex.withLock {
            val current = when (val r = current()) {
                is Result.Error -> return@withLock Result.Error(r.error)
                is Result.Success -> r.data ?: return@withLock Result.Error(GameActionError.NoRun)
            }
            val s = when (val r = sessionOrError()) {
                is Result.Error -> return@withLock Result.Error(r.error)
                is Result.Success -> r.data
            }
            val now = clock.nowEpochMillis()
            when (val result = action(s, current, now)) {
                is Result.Success -> store(result.data)
                is Result.Error -> {
                    // The rules refused; keep the time update the action brought.
                    store(s.tick(current, now))
                    Result.Error(GameActionError.Refused(result.error))
                }
            }
        }

    /** The run in memory, loaded from storage the first time. */
    private suspend fun current(): Result<RunState?, GameActionError> {
        if (!loaded) {
            when (val result = runs.load()) {
                is Result.Error -> return Result.Error(GameActionError.Storage(result.error))
                is Result.Success -> {
                    state.value = result.data
                    loaded = true
                }
            }
        }
        return Result.Success(state.value)
    }

    /** The session, built once: crew quotes are required (4.9), memory lines only fill report lines. */
    private suspend fun sessionOrError(): Result<GameSession, GameActionError> {
        session?.let { return Result.Success(it) }
        val quotes = when (val result = content.crewLines()) {
            is Result.Error -> return Result.Error(GameActionError.Content(result.error))
            is Result.Success -> result.data
        }
        val lines = (memoryLines.memoryLines() as? Result.Success)?.data
        return Result.Success(GameSession(quotes, lines, settings.timeScale).also { session = it })
    }

    private suspend fun store(run: RunState): EmptyResult<GameActionError> {
        state.value = run
        return when (val saved = runs.save(run)) {
            is Result.Error -> Result.Error(GameActionError.Storage(saved.error))
            is Result.Success -> Result.Success(Unit)
        }
    }
}
