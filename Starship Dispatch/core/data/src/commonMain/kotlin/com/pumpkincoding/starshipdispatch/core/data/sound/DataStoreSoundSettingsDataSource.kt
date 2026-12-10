package com.pumpkincoding.starshipdispatch.core.data.sound

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.pumpkincoding.starshipdispatch.core.domain.sound.SoundSettingsDataSource
import com.pumpkincoding.starshipdispatch.core.domain.util.DataError
import com.pumpkincoding.starshipdispatch.core.domain.util.EmptyResult
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** The sound switch, kept in DataStore next to the run. A file that can't be read counts as "sound on". */
class DataStoreSoundSettingsDataSource(
    private val dataStore: DataStore<Preferences>,
) : SoundSettingsDataSource {

    override fun observeEnabled(): Flow<Boolean> =
        dataStore.data
            .catch { emit(emptyPreferences()) }
            .map { it[ENABLED] ?: true }
            .distinctUntilChanged()

    override suspend fun setEnabled(enabled: Boolean): EmptyResult<DataError.Local> = try {
        dataStore.edit { it[ENABLED] = enabled }
        Result.Success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.Error(DataError.Local.UNKNOWN)
    }

    private companion object {
        val ENABLED = booleanPreferencesKey("sound_enabled")
    }
}
