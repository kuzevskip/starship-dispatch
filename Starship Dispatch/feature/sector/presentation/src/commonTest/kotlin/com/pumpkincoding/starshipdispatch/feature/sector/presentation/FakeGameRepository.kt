package com.pumpkincoding.starshipdispatch.feature.sector.presentation

import com.pumpkincoding.starshipdispatch.core.domain.rules.Upgrade
import com.pumpkincoding.starshipdispatch.core.domain.game.GameActionError
import com.pumpkincoding.starshipdispatch.core.domain.game.GameRepository
import com.pumpkincoding.starshipdispatch.core.domain.game.RunState
import com.pumpkincoding.starshipdispatch.core.domain.model.Order
import com.pumpkincoding.starshipdispatch.core.domain.rules.RunEnd
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialMission
import com.pumpkincoding.starshipdispatch.core.domain.util.EmptyResult
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.coroutines.flow.MutableStateFlow

/** A game repository whose run and results the test sets. */
class FakeGameRepository(run: RunState? = null) : GameRepository {
    override val run = MutableStateFlow(run)
    var deepScanResults = ArrayDeque<EmptyResult<GameActionError>>()
    val deepScanCalls = mutableListOf<Boolean>()
    var launches = mutableListOf<List<Any>>()
    var launchResult: EmptyResult<GameActionError> = Result.Success(Unit)

    override suspend fun refresh(): EmptyResult<GameActionError> = Result.Success(Unit)
    override suspend fun newRun(): EmptyResult<GameActionError> = Result.Success(Unit)
    override suspend fun launch(planetId: String, crew: List<String>, leader: String, order: Order, confirmed: Boolean): EmptyResult<GameActionError> {
        launches += listOf(planetId, crew, leader, order, confirmed)
        return launchResult
    }
    override suspend fun launchTutorial(mission: TutorialMission): EmptyResult<GameActionError> = Result.Success(Unit)
    override suspend fun recall(missionId: String): EmptyResult<GameActionError> = Result.Success(Unit)
    override suspend fun collect(missionId: String): EmptyResult<GameActionError> = Result.Success(Unit)
    override suspend fun deepScan(confirmed: Boolean): EmptyResult<GameActionError> {
        deepScanCalls += confirmed
        return deepScanResults.removeFirstOrNull() ?: Result.Success(Unit)
    }
    override suspend fun rest(confirmed: Boolean): EmptyResult<GameActionError> = Result.Success(Unit)
    override suspend fun jump(): EmptyResult<GameActionError> = Result.Success(Unit)
    override suspend fun buyUpgrade(upgrade: Upgrade): EmptyResult<GameActionError> = Result.Success(Unit)
    override suspend fun end(): RunEnd? = null
    override suspend fun abandon(): EmptyResult<GameActionError> = Result.Success(Unit).also { run.value = null }
}
