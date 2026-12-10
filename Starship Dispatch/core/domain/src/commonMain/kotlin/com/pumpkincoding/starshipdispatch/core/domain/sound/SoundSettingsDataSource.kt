package com.pumpkincoding.starshipdispatch.core.domain.sound

import com.pumpkincoding.starshipdispatch.core.domain.util.DataError
import com.pumpkincoding.starshipdispatch.core.domain.util.EmptyResult
import kotlinx.coroutines.flow.Flow

/** Whether sound effects are on (Settings). On until the player turns them off. */
interface SoundSettingsDataSource {
    fun observeEnabled(): Flow<Boolean>
    suspend fun setEnabled(enabled: Boolean): EmptyResult<DataError.Local>
}
