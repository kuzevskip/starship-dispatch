package com.pumpkincoding.starshipdispatch.core.data.onboarding

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.pumpkincoding.starshipdispatch.core.domain.onboarding.OnboardingStatusDataSource
import com.pumpkincoding.starshipdispatch.core.domain.util.DataError
import com.pumpkincoding.starshipdispatch.core.domain.util.EmptyResult
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** The onboarding flag, kept in DataStore so it survives restarts on Android and iOS. */
class DataStoreOnboardingStatusDataSource(
    private val dataStore: DataStore<Preferences>,
) : OnboardingStatusDataSource {

    /** A file that can't be read counts as "not completed": the worst case is seeing onboarding again. */
    override fun observeCompleted(): Flow<Boolean> =
        dataStore.data
            .catch { emit(emptyPreferences()) }
            .map { it[COMPLETED] ?: false }

    override suspend fun markCompleted(): EmptyResult<DataError.Local> = try {
        dataStore.edit { it[COMPLETED] = true }
        Result.Success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.Error(DataError.Local.UNKNOWN)
    }

    private companion object {
        val COMPLETED = booleanPreferencesKey("onboarding_completed")
    }
}
