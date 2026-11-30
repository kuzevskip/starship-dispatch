package com.pumpkincoding.starshipdispatch.core.data.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.pumpkincoding.starshipdispatch.core.data.datastore.createDataStore
import com.pumpkincoding.starshipdispatch.core.domain.game.GameRepository
import com.pumpkincoding.starshipdispatch.core.domain.game.GameSettings
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.coroutines.test.runTest
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** The Koin graph builds the game repository, with or without a debug GameSettings (a wiring check). */
class CoreDataModuleTest {
    private fun tempStore(): DataStore<Preferences> {
        val dir = Files.createTempDirectory("starship-koin").toFile().apply { deleteOnExit() }
        return createDataStore { File(dir, "koin.preferences_pb").absolutePath }
    }

    @Test
    fun `the game repository resolves and starts a run`() = runTest {
        val store = tempStore()
        val koin = koinApplication {
            allowOverride(true)
            modules(coreDataModule, module { single { store } })
        }.koin
        val repo = koin.get<GameRepository>()
        assertEquals(Result.Success(Unit), repo.newRun())
        assertNotNull(repo.run.value)
    }

    @Test
    fun `a debug GameSettings is picked up`() = runTest {
        val store = tempStore()
        val koin = koinApplication {
            allowOverride(true)
            modules(module { single { GameSettings(timeScale = 60) } }, coreDataModule, module { single { store } })
        }.koin
        assertEquals(60L, koin.get<GameSettings>().timeScale)
        assertNotNull(koin.get<GameRepository>())
    }
}
