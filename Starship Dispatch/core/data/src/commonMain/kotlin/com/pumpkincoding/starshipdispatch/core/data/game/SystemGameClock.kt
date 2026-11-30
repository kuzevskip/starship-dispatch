package com.pumpkincoding.starshipdispatch.core.data.game

import com.pumpkincoding.starshipdispatch.core.domain.game.GameClock
import kotlin.time.Clock

/** The device's clock. */
class SystemGameClock : GameClock {
    override fun nowEpochMillis(): Long = Clock.System.now().toEpochMilliseconds()
}
