package io.github.emilmelgaard.pathwake.ui.ringing

import io.github.emilmelgaard.pathwake.alarm.Alarm
import io.github.emilmelgaard.pathwake.puzzle.GeneratedPuzzle
import io.github.emilmelgaard.pathwake.puzzle.Generator
import io.github.emilmelgaard.pathwake.puzzle.Mechanic
import io.github.emilmelgaard.pathwake.puzzle.Preset
import io.github.emilmelgaard.pathwake.ring.RingingController
import io.github.emilmelgaard.pathwake.ring.RingingSession
import io.github.emilmelgaard.pathwake.ring.RingingSessionStore
import io.github.emilmelgaard.pathwake.settings.Settings
import io.github.emilmelgaard.pathwake.settings.moved
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RingingViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val at = ZonedDateTime.of(2026, 11, 25, 7, 0, 0, 0, ZoneId.of("Europe/Copenhagen"))
    private val controller = RingingController(NoStore) { 42 }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val settings = MutableStateFlow(Settings())

    private fun TestScope.viewModel(): RingingViewModel {
        val viewModel =
            RingingViewModel(controller, settings, generatorDispatcher = dispatcher, solvedPause = 500.milliseconds)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun showsThePuzzleForTheCurrentSeed() = runTest(dispatcher) {
        controller.ring(listOf(Alarm(difficulty = Preset.EASY.name, puzzleCount = 2)), at)
        val state = viewModel().uiState.value

        assertEquals(42L, state.puzzle?.seed)
        assertEquals(Preset.EASY.name, state.difficulty?.id)
        assertEquals(Preset.EASY.recipe, state.puzzle?.recipe)
        assertFalse(state.finished)
    }

    @Test
    fun puzzles_leaveOutTheKindsTurnedOffInTheSettings() = runTest(dispatcher) {
        settings.update {
            it.copy(disabledMechanics = setOf(Mechanic.DOTS, Mechanic.SQUARES, Mechanic.STARS, Mechanic.TETRIS))
        }
        controller.ring(listOf(Alarm(difficulty = Preset.MEDIUM.name)), at)
        val viewModel = viewModel()
        assertEquals(setOf(Mechanic.TRIANGLES), viewModel.uiState.value.puzzle?.basicKinds())

        // A change while ringing applies to the puzzle on screen too.
        settings.update {
            it.copy(disabledMechanics = setOf(Mechanic.DOTS, Mechanic.SQUARES, Mechanic.TRIANGLES, Mechanic.TETRIS))
        }
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertEquals(42L, state.puzzle?.seed)
        assertEquals(setOf(Mechanic.STARS), state.puzzle?.basicKinds())
    }

    private fun GeneratedPuzzle.basicKinds() = mechanics intersect Generator.BASIC_MECHANICS.toSet()

    @Test
    fun alarmsRingingTogether_getTheHardestDifficultyInTheCurrentOrder() = runTest(dispatcher) {
        controller.ring(listOf(Alarm(difficulty = Preset.EASY.name), Alarm(id = 2, difficulty = Preset.HARD.name)), at)
        val viewModel = viewModel()
        assertEquals(Preset.HARD.name, viewModel.uiState.value.difficulty?.id)

        // Easy moved after Hard: now it is the harder one.
        settings.update { it.copy(difficulties = it.difficulties.moved(Preset.EASY.name, 3)) }
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertEquals(Preset.EASY.name, state.difficulty?.id)
        assertEquals(Preset.EASY.recipe, state.puzzle?.recipe)
    }

    @Test
    fun solving_showsSuccessThenMovesToTheNextPuzzle() = runTest(dispatcher) {
        controller.ring(listOf(Alarm(difficulty = Preset.EASY.name, puzzleCount = 2)), at)
        val viewModel = viewModel()

        viewModel.onSolved()
        advanceTimeBy(100)
        assertTrue(viewModel.uiState.value.solved)
        assertEquals(0, controller.session.value?.solved)

        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertFalse(state.solved)
        assertEquals(1, state.session?.solved)
        assertEquals(43L, state.puzzle?.seed)
    }

    @Test
    fun solvingTheLastPuzzle_finishes() = runTest(dispatcher) {
        controller.ring(listOf(Alarm(difficulty = Preset.EASY.name)), at)
        val viewModel = viewModel()

        viewModel.onSolved()
        viewModel.onSolved()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.finished)
    }

    @Test
    fun newPuzzle_replacesThePuzzleWithoutProgress() = runTest(dispatcher) {
        controller.ring(listOf(Alarm(difficulty = Preset.EASY.name, puzzleCount = 3)), at)
        val viewModel = viewModel()
        val first = viewModel.uiState.value.puzzle

        viewModel.newPuzzle()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotEquals(first, state.puzzle)
        assertEquals(0, state.session?.solved)
    }

    private object NoStore : RingingSessionStore {
        override fun load(): RingingSession? = null

        override fun save(session: RingingSession?) = Unit
    }
}
