package com.pumpkincoding.starshipdispatch.core.data.game

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.pumpkincoding.starshipdispatch.core.data.content.BundledGameContentDataSource
import com.pumpkincoding.starshipdispatch.core.data.datastore.createDataStore
import com.pumpkincoding.starshipdispatch.core.domain.game.GameSession
import com.pumpkincoding.starshipdispatch.core.domain.rules.TutorialMission
import com.pumpkincoding.starshipdispatch.core.domain.util.DataError
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.coroutines.test.runTest
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail

/**
 * An integration test, not a unit test: the run is saved to a real DataStore file and read back (GDD v1.5 F37).
 * Desktop (JVM) only, since it writes a file.
 */
class DataStoreRunDataSourceTest {
    private fun newDataSource(): DataStoreRunDataSource {
        val dir = Files.createTempDirectory("starship-run").toFile().apply { deleteOnExit() }
        return DataStoreRunDataSource(createDataStore { File(dir, "test.preferences_pb").absolutePath })
    }

    @Test
    fun `a run with a shuttle out is saved and read back exactly`() = runTest {
        val quotes = (BundledGameContentDataSource().crewLines() as Result.Success).data
        val session = GameSession(quotes)
        val run = (session.launchTutorial(session.newRun(5, 0), 0, TutorialMission.FIRST) as Result.Success).data
        val runs = newDataSource()
        assertEquals(Result.Success(null), runs.load())
        assertEquals(Result.Success(Unit), runs.save(run))
        assertEquals(Result.Success(run), runs.load())
        assertEquals(Result.Success(Unit), runs.clear())
        assertEquals(Result.Success(null), runs.load())
    }

    @Test
    fun `a save the current format can't read is reported`() = runTest {
        val dir = Files.createTempDirectory("starship-run").toFile().apply { deleteOnExit() }
        val store = createDataStore { File(dir, "broken.preferences_pb").absolutePath }
        store.edit { it[stringPreferencesKey("run_state")] = """{"seed": 1}""" }
        when (val result = DataStoreRunDataSource(store).load()) {
            is Result.Error -> assertEquals(DataError.Local.UNKNOWN, result.error)
            is Result.Success -> fail("expected the broken save to be reported, got ${result.data}")
        }
    }
}
