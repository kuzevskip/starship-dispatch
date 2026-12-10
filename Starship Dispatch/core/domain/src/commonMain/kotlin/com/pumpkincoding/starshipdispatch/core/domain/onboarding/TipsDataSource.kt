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
