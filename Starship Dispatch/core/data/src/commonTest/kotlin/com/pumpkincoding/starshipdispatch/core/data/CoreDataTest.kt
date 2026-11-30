package com.pumpkincoding.starshipdispatch.core.data

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isTrue
import com.pumpkincoding.starshipdispatch.core.data.content.BundledMemoryLinesDataSource
import com.pumpkincoding.starshipdispatch.core.data.crew.InMemoryCrewDataSource
import com.pumpkincoding.starshipdispatch.core.domain.content.MemoryLineView
import com.pumpkincoding.starshipdispatch.core.domain.model.Backstory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.fail

/*
 * Break vectors:
 *  - the embedded file must survive Kotlin string escaping (quotes, backslashes, $, newlines) and parse
 *  - every memory type has both views in the shipped file
 *  - run start: Sector 1, the four starting crew in GDD 2.6 order, only Okafor with a memory
 *  - a broken file is reported as an error, not thrown
 */
class CoreDataTest {

    @Test
    fun theBundledMemoryLinesParseAndCoverEveryTypeInBothViews() = runTest {
        val lines = when (val r = BundledMemoryLinesDataSource().memoryLines()) {
            is Result.Success -> r.data
            is Result.Error -> fail("the bundled memory-lines.json was rejected: ${r.error}")
        }
        for (type in MemoryType.entries) for (view in MemoryLineView.entries) {
            assertThat(lines.has(type, view), name = "$type $view").isTrue()
        }
        assertThat(lines.crewScreen(Backstory.okaforTomas)).isEqualTo("Tomas died at the cave-in. I pushed us deeper.")
    }

    @Test
    fun aBrokenFileIsAnErrorNotACrash() = runTest {
        assertThat(BundledMemoryLinesDataSource(json = "{\"not\": \"it\"}").memoryLines()).isInstanceOf(Result.Error::class)
    }

    @Test
    fun everyRunStartsInSector1WithTheStartingCrewAndOkaforSBackstory() = runTest {
        val roster = InMemoryCrewDataSource().observeRoster().first()
        assertThat(roster.sector).isEqualTo(1)
        assertThat(roster.crew.map { it.member.name }).containsExactly("Reyes", "Okafor", "Lin", "Vasquez")
        assertThat(roster.crew.filter { it.memories.memories.isNotEmpty() }.map { it.member.name }).containsExactly("Okafor")
        assertThat(roster.crew.first { it.member.name == "Okafor" }.memories.memories).containsExactly(Backstory.okaforTomas)
    }
}
