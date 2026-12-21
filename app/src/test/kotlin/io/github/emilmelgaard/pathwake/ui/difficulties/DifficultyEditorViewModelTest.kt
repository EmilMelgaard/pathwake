package io.github.emilmelgaard.pathwake.ui.difficulties

import io.github.emilmelgaard.pathwake.puzzle.Mechanic
import io.github.emilmelgaard.pathwake.puzzle.Preset
import io.github.emilmelgaard.pathwake.puzzle.PuzzleRecipe
import io.github.emilmelgaard.pathwake.settings.Difficulty
import io.github.emilmelgaard.pathwake.settings.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DifficultyEditorViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val settings = MutableStateFlow(Settings())
    private val hard = (Preset.HARD.recipe as PuzzleRecipe.Generated).sanitized()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(id: String = Preset.HARD.name): DifficultyEditorViewModel {
        var seed = 0L
        return DifficultyEditorViewModel(
            id,
            settings,
            { change -> settings.update(change) },
            scope = this,
            generatorDispatcher = dispatcher,
            nextSeed = { seed++ }
        ).also { advanceUntilIdle() }
    }

    private fun difficulty(id: String) = settings.value.difficulties.single { it.id == id }

    @Test
    fun opens_withAPuzzleAndAChecked_recipe() = runTest(dispatcher) {
        val state = viewModel().uiState.value
        assertEquals(hard, state.recipe)
        assertFalse(state.isDirty)
        assertNull(state.builtIn)
        assertEquals(hard, state.preview?.recipe)
        assertEquals(RecipeCheck(5, state.check!!.slowestMillis, fallbacks = 0), state.check)
    }

    @Test
    fun editing_remakesThePuzzle_andSavingStoresTheRecipe() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.edit { it.copy(minWidth = 3, maxWidth = 3).withLevel(Mechanic.TRIANGLES, KindLevel.OFF) }
        assertTrue(viewModel.uiState.value.isDirty)
        assertNull(viewModel.uiState.value.preview)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(3, state.preview?.puzzle?.width)
        assertNotNull(state.builtIn)

        viewModel.save {}
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isDirty)
        assertEquals(state.recipe, difficulty(Preset.HARD.name).customRecipe)
    }

    @Test
    fun resettingABuiltInDifficulty_makesItFollowAppUpdatesAgain() = runTest(dispatcher) {
        settings.update {
            it.copy(difficulties = listOf(Difficulty(Preset.HARD.name, customRecipe = hard.copy(maxSolutions = 3))))
        }
        val viewModel = viewModel()
        assertNotNull(viewModel.uiState.value.builtIn)

        viewModel.resetToBuiltIn()
        viewModel.save {}
        advanceUntilIdle()

        assertNull(difficulty(Preset.HARD.name).customRecipe)
    }

    @Test
    fun straightLinesAndMissingDifficulties_cantBeEdited() = runTest(dispatcher) {
        assertTrue(viewModel(Preset.TRIVIAL.name).uiState.value.missing)
        assertTrue(viewModel("custom-gone").uiState.value.missing)
    }

    @Test
    fun samplePuzzles_leaveOutTheKindsTurnedOffInTheSettings() = runTest(dispatcher) {
        settings.update { it.copy(disabledMechanics = setOf(Mechanic.DOTS, Mechanic.SQUARES, Mechanic.STARS)) }
        val preview = viewModel().uiState.value.preview!!
        assertTrue(preview.mechanics.none { it in setOf(Mechanic.DOTS, Mechanic.SQUARES, Mechanic.STARS) })
    }
}
