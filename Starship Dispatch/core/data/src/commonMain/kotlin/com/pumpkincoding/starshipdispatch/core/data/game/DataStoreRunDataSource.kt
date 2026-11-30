package com.pumpkincoding.starshipdispatch.core.data.game

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.pumpkincoding.starshipdispatch.core.domain.contract.ContractJson
import com.pumpkincoding.starshipdispatch.core.domain.game.RunLocalDataSource
import com.pumpkincoding.starshipdispatch.core.domain.game.RunState
import com.pumpkincoding.starshipdispatch.core.domain.util.DataError
import com.pumpkincoding.starshipdispatch.core.domain.util.EmptyResult
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/**
 * The current run, saved in DataStore as one JSON string (GDD v1.5 F37), so shuttles stay out and timers keep
 * running while the app is closed (2.10). A save that can't be read is reported, not silently dropped.
 */
class DataStoreRunDataSource(
    private val dataStore: DataStore<Preferences>,
) : RunLocalDataSource {

    override suspend fun load(): Result<RunState?, DataError.Local> = try {
        val json = dataStore.data.first()[RUN_STATE]
        Result.Success(json?.let { ContractJson.json.decodeFromString(RunState.serializer(), it) })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // An unreadable file, or a save the current RunState format can't read.
        Result.Error(DataError.Local.UNKNOWN)
    }

    override suspend fun save(state: RunState): EmptyResult<DataError.Local> = write {
        it[RUN_STATE] = ContractJson.json.encodeToString(RunState.serializer(), state)
    }

    override suspend fun clear(): EmptyResult<DataError.Local> = write { it.remove(RUN_STATE) }

    private suspend fun write(change: (MutablePreferences) -> Unit): EmptyResult<DataError.Local> =
        try {
            dataStore.edit { change(it) }
            Result.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.Error(DataError.Local.UNKNOWN)
        }

    private companion object {
        val RUN_STATE = stringPreferencesKey("run_state")
    }
}
