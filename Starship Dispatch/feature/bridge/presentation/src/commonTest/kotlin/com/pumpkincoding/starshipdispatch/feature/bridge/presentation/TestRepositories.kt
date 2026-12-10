package com.pumpkincoding.starshipdispatch.feature.bridge.presentation

import com.pumpkincoding.starshipdispatch.core.domain.rules.Upgrade
import com.pumpkincoding.starshipdispatch.core.domain.game.GameActionError
import com.pumpkincoding.starshipdispatch.core.domain.game.GameClock
import com.pumpkincoding.starshipdispatch.core.domain.game.GameError
import com.pumpkincoding.starshipdispatch.core.domain.game.GameRepository
import com.pumpkincoding.starshipdispatch.core.domain.game.GameSession
import com.pumpkincoding.starshipdispatch.core.domain.game.RunState
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.rules.RunEnd
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialMission
import com.pumpkincoding.starshipdispatch.core.domain.util.EmptyResult
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.coroutines.flow.MutableStateFlow

class TestClock(var now: Long = 0) : GameClock {
    override fun nowEpochMillis() = now
}

/** A repository that runs the real game session in memory, so the run evolves as in the game. */
class SessionRepository(private val session: GameSession, start: RunState?, private val clock: TestClock) : GameRepository {
    override val run = MutableStateFlow(start)
    var refreshes = 0
    val collected = mutableListOf<String>()
    var restResults = ArrayDeque<EmptyResult<GameActionError>>()

    private fun apply(r: Result<RunState, GameError>): EmptyResult<GameActionError> = when (r) {
        is Result.Success -> { run.value = r.data; Result.Success(Unit) }
        is Result.Error -> Result.Error(GameActionError.Refused(r.error))
    }

    override suspend fun refresh(): EmptyResult<GameActionError> {
        refreshes++
        run.value?.let { run.value = session.tick(it, clock.now) }
        return Result.Success(Unit)
    }
    override suspend fun newRun(): EmptyResult<GameActionError> { run.value = session.newRun(1, clock.now); return Result.Success(Unit) }
    override suspend fun launch(planetId: String, crew: List<String>, leader: String, order: Order, confirmed: Boolean) =
        apply(session.launch(run.value!!, clock.now, planetId, crew, leader, order, confirmed))
    override suspend fun launchTutorial(mission: TutorialMission) = apply(session.launchTutorial(run.value!!, clock.now, mission))
    override suspend fun recall(missionId: String) = apply(session.recall(run.value!!, clock.now, missionId))
    override suspend fun collect(missionId: String): EmptyResult<GameActionError> {
        collected += missionId
        return apply(session.collect(run.value!!, clock.now, missionId))
    }
    override suspend fun deepScan(confirmed: Boolean) = apply(session.deepScan(run.value!!, clock.now, confirmed))
    override suspend fun rest(confirmed: Boolean) = restResults.removeFirstOrNull() ?: apply(session.rest(run.value!!, clock.now, confirmed))
    override suspend fun jump() = apply(session.jump(run.value!!, clock.now))
    override suspend fun buyUpgrade(upgrade: Upgrade) = apply(session.buyUpgrade(run.value!!, clock.now, upgrade))
    override suspend fun end(): RunEnd? = run.value?.let { session.end(it) }
    override suspend fun abandon(): EmptyResult<GameActionError> = Result.Success(Unit).also { run.value = null }
}
