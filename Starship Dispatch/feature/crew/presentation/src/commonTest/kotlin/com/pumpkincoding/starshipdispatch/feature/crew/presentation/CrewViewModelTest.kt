package com.pumpkincoding.starshipdispatch.feature.crew.presentation

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.pumpkincoding.starshipdispatch.core.domain.content.MemoryLines
import com.pumpkincoding.starshipdispatch.core.domain.content.MemoryLinesDataSource
import com.pumpkincoding.starshipdispatch.core.domain.content.MemoryLinesError
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewDataSource
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewRecord
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewRoster
import com.pumpkincoding.starshipdispatch.core.domain.crew.CrewStatus
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewClass
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemory
import com.pumpkincoding.starshipdispatch.core.domain.model.CrewMemoryLog
import com.pumpkincoding.starshipdispatch.core.domain.model.Hazard
import com.pumpkincoding.starshipdispatch.core.domain.model.HazardCategory
import com.pumpkincoding.starshipdispatch.core.domain.model.MemoryType
import com.pumpkincoding.starshipdispatch.core.domain.model.StartingCrew
import com.pumpkincoding.starshipdispatch.core.domain.model.Trait
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import com.pumpkincoding.starshipdispatch.core.presentation.UiText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.fail

/*
 * Break vectors for CrewViewModel:
 *  - before the roster arrives: loading, no crew (a data source that never emits must not show an empty crew)
 *  - run start: crew order kept; Okafor's backstory filled from the template and marked strong through Sector 2
 *  - fading boundary: strong in the fade sector itself, normal one sector later
 *  - memory lines fail to load: the crew still shows, with plain lines, and the error is set
 *  - a type missing from the file (escalated by the loop): plain line, but no error
 *  - a memory missing the value its template needs: plain line, never a line with a raw {placeholder}
 *  - several memories: newest first
 *  - the roster changes after the first emission: the state follows (no stale snapshot)
 *  - status (GDD v1.5 2.3): injured and on-shuttle reach the right card only; it follows changes and clears
 *    when they're free again; a status for a name not on the roster shows nowhere
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CrewViewModelTest {

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private class FakeCrewDataSource(roster: CrewRoster? = runStart()) : CrewDataSource {
        val roster = MutableStateFlow(roster)
        val status = MutableStateFlow<Map<String, CrewStatus>>(emptyMap())
        override fun observeStatus(): Flow<Map<String, CrewStatus>> = status
        override fun observeRoster(): Flow<CrewRoster> =
            if (roster.value == null) emptyFlow() else this.roster.asNonNull()

        private fun MutableStateFlow<CrewRoster?>.asNonNull(): Flow<CrewRoster> =
            kotlinx.coroutines.flow.flow { collect { if (it != null) emit(it) } }
    }

    private class FakeMemoryLinesDataSource(
        var result: Result<MemoryLines, MemoryLinesError> = MemoryLines.parse(FILE),
    ) : MemoryLinesDataSource {
        override suspend fun memoryLines() = result
    }

    private fun viewModel(crew: FakeCrewDataSource = FakeCrewDataSource(), lines: FakeMemoryLinesDataSource = FakeMemoryLinesDataSource()) =
        CrewViewModel(crew, lines)

    private fun CrewState.member(name: String) = crew.firstOrNull { it.name == name } ?: fail("$name isn't on the screen")

    private fun UiText.dynamic(): String = (this as? UiText.DynamicString)?.value ?: fail("expected a template line, got a plain line")

    @Test
    fun nothingShowsAsAnEmptyCrewBeforeTheRosterArrives() {
        val state = viewModel(crew = FakeCrewDataSource(roster = null)).state.value
        assertThat(state.isLoading).isTrue()
        assertThat(state.crew).isEmpty()
    }

    @Test
    fun atRunStartOkaforRemembersTomasStrongThroughSector2() {
        val state = viewModel().state.value
        assertThat(state.isLoading).isFalse()
        assertThat(state.crew.map { it.name }).containsExactly("Reyes", "Okafor", "Lin", "Vasquez")
        val memory = state.member("Okafor").memories.single()
        assertThat(memory.text.dynamic()).isEqualTo("Tomas died at the cave-in. I pushed us deeper.")
        assertThat(memory.strongThroughSector).isEqualTo(2)
        assertThat(state.member("Lin").memories).isEmpty()
        assertThat(state.error).isNull()
    }

    @Test
    fun aStrongMemoryIsStrongThroughItsFadeSectorAndNormalAfterIt() {
        listOf(2 to 2, 3 to null).forEach { (sector, expected) ->
            val vm = viewModel(crew = FakeCrewDataSource(runStart(sector = sector)))
            assertThat(vm.state.value.member("Okafor").memories.single().strongThroughSector, name = "sector $sector")
                .isEqualTo(expected)
        }
    }

    @Test
    fun whenTheMemoryLinesFailToLoadTheCrewStillShowsWithPlainLinesAndAnError() {
        val lines = FakeMemoryLinesDataSource(Result.Error(MemoryLinesError.Malformed("broken")))
        val state = viewModel(lines = lines).state.value
        assertThat(state.crew.size).isEqualTo(4)
        assertThat(state.member("Okafor").memories.single().text).isInstanceOf(UiText.Resource::class)
        assertThat(state.error).isNotNull()
    }

    @Test
    fun aTypeWithNoLineInTheFileGetsItsPlainLineWithoutAnError() {
        val memory = CrewMemory.formed(MemoryType.PROTECTED_BY, sector = 1, hazard = caveIn, crewmate = "Lin")
        val state = viewModel(crew = FakeCrewDataSource(runStart(extraForReyes = listOf(memory)))).state.value
        assertThat(state.member("Reyes").memories.single().text).isInstanceOf(UiText.Resource::class)
        assertThat(state.error).isNull()
    }

    @Test
    fun aMemoryMissingTheNameItsLineNeedsNeverShowsARawPlaceholder() {
        val noLeader = CrewMemory.formed(MemoryType.OVERRULED_BY, sector = 1, hazard = caveIn, crewmate = null)
        val state = viewModel(crew = FakeCrewDataSource(runStart(extraForReyes = listOf(noLeader)))).state.value
        assertThat(state.member("Reyes").memories.single().text).isInstanceOf(UiText.Resource::class)
    }

    @Test
    fun memoriesAreListedNewestFirst() {
        val older = CrewMemory.formed(MemoryType.OVERRULED_BY, sector = 1, hazard = caveIn, crewmate = "Okafor")
        val newer = CrewMemory.formed(MemoryType.OVERRULED_BY, sector = 1, hazard = Hazard("Acid storm", HazardCategory.ENVIRONMENTAL), crewmate = "Lin")
        val state = viewModel(crew = FakeCrewDataSource(runStart(extraForReyes = listOf(older, newer)))).state.value
        assertThat(state.member("Reyes").memories.map { it.text.dynamic() })
            .containsExactly("Lin overruled me at the acid storm.", "Okafor overruled me at the cave-in.")
    }

    @Test
    fun theScreenFollowsTheRosterWhenItChanges() = runTest {
        val crew = FakeCrewDataSource()
        val vm = viewModel(crew = crew)
        vm.state.test {
            assertThat(awaitItem().member("Okafor").memories.single().isStrong).isTrue()
            crew.roster.value = runStart(sector = 3)
            assertThat(awaitItem().member("Okafor").memories.single().isStrong).isFalse()
        }
    }

    @Test
    fun everyMemoriesSectionStartsClosed() {
        assertThat(viewModel().state.value.expandedMemories).isEmpty()
    }

    @Test
    fun tappingAHeaderOpensThatSectionOnlyAndTappingAgainClosesIt() {
        val vm = viewModel()
        vm.onAction(CrewAction.OnMemoriesClick("Okafor"))
        assertThat(vm.state.value.expandedMemories).isEqualTo(setOf("Okafor"))
        vm.onAction(CrewAction.OnMemoriesClick("Lin"))
        assertThat(vm.state.value.expandedMemories).isEqualTo(setOf("Lin", "Okafor"))
        vm.onAction(CrewAction.OnMemoriesClick("Okafor"))
        assertThat(vm.state.value.expandedMemories).isEqualTo(setOf("Lin"))
    }

    @Test
    fun anOpenSectionStaysOpenWhenTheRosterChanges() {
        val crew = FakeCrewDataSource()
        val vm = viewModel(crew = crew)
        vm.onAction(CrewAction.OnMemoriesClick("Okafor"))
        crew.roster.value = runStart(sector = 3)
        assertThat(vm.state.value.expandedMemories).isEqualTo(setOf("Okafor"))
        assertThat(vm.state.value.member("Okafor").strongMemoryCount).isEqualTo(0)
    }

    @Test
    fun statusReachesTheRightCardAndFollowsChanges() {
        val crew = FakeCrewDataSource()
        val vm = viewModel(crew = crew)
        assertThat(vm.state.value.crew.map { it.status }).containsExactly(null, null, null, null)
        crew.status.value = mapOf("Lin" to CrewStatus.Injured(80), "Okafor" to CrewStatus.OnShuttle(2), "Kade" to CrewStatus.OnShuttle(1))
        val state = vm.state.value
        assertThat(state.member("Lin").status).isEqualTo(CrewStatus.Injured(80))
        assertThat(state.member("Okafor").status).isEqualTo(CrewStatus.OnShuttle(2))
        assertThat(state.member("Reyes").status).isNull()
        assertThat(state.crew.map { it.name }).containsExactly("Reyes", "Okafor", "Lin", "Vasquez")   // no card for Kade
        crew.status.value = mapOf("Lin" to CrewStatus.Injured(20))
        assertThat(vm.state.value.member("Lin").status).isEqualTo(CrewStatus.Injured(20))
        assertThat(vm.state.value.member("Okafor").status).isNull()
    }

    @Test
    fun eachCrewMemberKeepsTheirClassTraitAndRankWithTheLeadersSafetyBonus() {
        val okafor = viewModel().state.value.member("Okafor")
        assertThat(okafor.crewClass).isEqualTo(CrewClass.SOLDIER)
        assertThat(okafor.trait).isEqualTo(Trait.RECKLESS)
        assertThat(okafor.rank).isEqualTo(3)
        assertThat(okafor.leaderSafetyBonus).isEqualTo(15)   // A.1: 5% per rank
        assertThat(okafor.strongMemoryCount).isEqualTo(1)
    }

    private companion object {
        val caveIn = Hazard("Cave-in", HazardCategory.STRUCTURAL)

        fun runStart(sector: Int = 1, extraForReyes: List<CrewMemory> = emptyList()) = CrewRoster(
            sector = sector,
            crew = StartingCrew.all.map { member ->
                var log = CrewMemoryLog.starting(member)
                if (member == StartingCrew.reyes) extraForReyes.forEach { log = log.add(it, sector) }
                CrewRecord(member, log)
            },
        )

        private fun line(type: String, text: String) =
            """{"memoryType":"$type","view":"crewScreen","text":"$text","score":95,"provenance":"ai-generated","sources":["4.9"]}"""

        /** A file without a PROTECTED_BY line, as if the loop had escalated it. */
        val FILE = """{"game":"Starship Dispatch","contentType":"memoryLines","schemaVersion":1,"gddVersion":"1.4",
            "generatedAt":"2026-11-23T00:00:00+00:00","generator":"test","placeholders":{},"views":{},"lines":[
            ${line("CREWMATE_DIED_AFTER_MY_DECISION", "{crewmate} died at the {hazard}. I pushed us deeper.")},
            ${line("OVERRULED_BY", "{leader} overruled me at the {hazard}.")}]}"""
    }
}
