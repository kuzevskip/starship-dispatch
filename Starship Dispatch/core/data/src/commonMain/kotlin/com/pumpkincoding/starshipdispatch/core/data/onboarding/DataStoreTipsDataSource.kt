package com.pumpkincoding.starshipdispatch.core.data.onboarding

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.pumpkincoding.starshipdispatch.core.domain.onboarding.TipsDataSource
import com.pumpkincoding.starshipdispatch.core.domain.util.DataError
import com.pumpkincoding.starshipdispatch.core.domain.util.EmptyResult
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** The tips already seen, kept in DataStore. A file that can't be read counts as "none seen": tips show again. */
class DataStoreTipsDataSource(
    private val dataStore: DataStore<Preferences>,
) : TipsDataSource {

    override fun observeSeen(): Flow<Set<String>> =
        dataStore.data
            .catch { emit(emptyPreferences()) }
            .map { it[SEEN] ?: emptySet() }
            .distinctUntilChanged()

    override suspend fun markSeen(id: String): EmptyResult<DataError.Local> = edit { it[SEEN] = (it[SEEN] ?: emptySet()) + id }

    override suspend fun resetAll(): EmptyResult<DataError.Local> = edit { it.remove(SEEN) }

    private suspend fun edit(change: (androidx.datastore.preferences.core.MutablePreferences) -> Unit): EmptyResult<DataError.Local> = try {
        dataStore.edit(change)
        Result.Success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.Error(DataError.Local.UNKNOWN)
    }

    private companion object {
        val SEEN = stringSetPreferencesKey("tips_seen")
    }
}
