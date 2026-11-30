package com.pumpkincoding.starshipdispatch.core.data

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isTrue
import com.pumpkincoding.starshipdispatch.core.data.datastore.createDataStore
import com.pumpkincoding.starshipdispatch.core.data.onboarding.DataStoreOnboardingStatusDataSource
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.io.File
import java.nio.file.Files
import kotlin.test.Test

/**
 * The onboarding flag on a real DataStore file (desktop JVM, so it touches the disk: closer to an integration
 * test than a unit test). Break vectors: a fresh install, saving, and a file that's been corrupted.
 */
class DataStoreOnboardingStatusTest {

    private fun file(): File = Files.createTempDirectory("onboarding").toFile().resolve("prefs.preferences_pb")

    @Test
    fun aFreshInstallHasNotSeenOnboarding() = runTest {
        val status = DataStoreOnboardingStatusDataSource(createDataStore { file().path })
        assertThat(status.observeCompleted().first()).isFalse()
    }

    @Test
    fun savingTheFlagIsReadBack() = runTest {
        val status = DataStoreOnboardingStatusDataSource(createDataStore { file().path })
        assertThat(status.markCompleted()).isEqualTo(Result.Success(Unit))
        assertThat(status.observeCompleted().first()).isTrue()
    }

    @Test
    fun aCorruptedFileReadsAsNotSeenAndSavingReportsAnErrorInsteadOfCrashing() = runTest {
        val f = file().apply { writeBytes(byteArrayOf(0x7F, 0x00, 0x13, 0x37)) }
        val status = DataStoreOnboardingStatusDataSource(createDataStore { f.path })
        assertThat(status.observeCompleted().first()).isFalse()
        assertThat(status.markCompleted()).isInstanceOf(Result.Error::class)
    }
}
