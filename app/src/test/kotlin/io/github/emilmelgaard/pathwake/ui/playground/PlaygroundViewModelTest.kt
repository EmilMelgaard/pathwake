package io.github.emilmelgaard.pathwake.ui.playground

import io.github.emilmelgaard.pathwake.puzzle.Difficulty
import io.github.emilmelgaard.pathwake.puzzle.Generator
import io.github.emilmelgaard.pathwake.puzzle.Mechanic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlaygroundViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val disabled = MutableStateFlow(emptySet<Mechanic>())

    private fun TestScope.viewModel(): PlaygroundViewModel {
        var seed = 0L
        return PlaygroundViewModel(
            disabledMechanics = disabled,
            generatorDispatcher = dispatcher,
            nextSeed = { seed++ }
        ).also { advanceUntilIdle() }
    }

    @Test
    fun turningKindsOff_givesANewPuzzleWithoutThem() = runTest(dispatcher) {
        val vm = viewModel()
        val first = vm.uiState.value.puzzle

        val off = setOf(Mechanic.DOTS, Mechanic.SQUARES, Mechanic.TRIANGLES, Mechanic.TETRIS)
        disabled.value = off
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(off, state.disabledMechanics)
        assertNotEquals(first, state.puzzle)
        assertEquals(
            setOf(Mechanic.STARS),
            state.puzzle?.mechanics.orEmpty() intersect Generator.BASIC_MECHANICS.toSet()
        )
    }

    @Test
    fun generatesAPuzzleOnStart() = runTest(dispatcher) {
        val state = viewModel().uiState.value
        assertFalse(state.generating)
        assertNotNull(state.puzzle)
        assertEquals(Difficulty.MEDIUM, state.puzzle?.difficulty)
    }

    @Test
    fun changingDifficultyGeneratesANewPuzzle() = runTest(dispatcher) {
        val vm = viewModel()
        vm.selectDifficulty(Difficulty.EASY)
        assertTrue(vm.uiState.value.generating)
        advanceUntilIdle()
        assertEquals(Difficulty.EASY, vm.uiState.value.puzzle?.difficulty)
    }

    @Test
    fun solvingCountsOncePerPuzzle() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onSolved()
        vm.onSolved()
        assertTrue(vm.uiState.value.solved)
        assertEquals(1, vm.uiState.value.solvedCount)
        vm.newPuzzle()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.solved)
        vm.onSolved()
        assertEquals(2, vm.uiState.value.solvedCount)
    }

    @Test
    fun solutionToggle_doesNotRegenerate() = runTest(dispatcher) {
        val vm = viewModel()
        val puzzle = vm.uiState.value.puzzle
        vm.toggleSolution()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.showSolution)
        assertEquals(puzzle, vm.uiState.value.puzzle)
    }
}
