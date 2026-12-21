package io.github.emilmelgaard.pathwake.ui.difficulties

import io.github.emilmelgaard.pathwake.alarm.Alarm
import io.github.emilmelgaard.pathwake.data.FakeAlarmRepository
import io.github.emilmelgaard.pathwake.puzzle.Preset
import io.github.emilmelgaard.pathwake.settings.AlarmDefaults
import io.github.emilmelgaard.pathwake.settings.Difficulties
import io.github.emilmelgaard.pathwake.settings.Difficulty
import io.github.emilmelgaard.pathwake.settings.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DifficultiesViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val settings = MutableStateFlow(Settings())
    private val alarms = FakeAlarmRepository(
        Alarm(id = 1, difficulty = Preset.HARD.name),
        Alarm(id = 2, difficulty = Preset.HARD.name),
        Alarm(id = 3, difficulty = Preset.BRUTAL.name)
    )

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(): DifficultiesViewModel {
        var ids = 0
        val viewModel = DifficultiesViewModel(
            settings,
            { change -> settings.update(change) },
            alarms,
            newId = { "custom-${++ids}" }
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        advanceUntilIdle()
        return viewModel
    }

    private fun ids() = settings.value.difficulties.map { it.id }

    @Test
    fun countsTheAlarmsOfEachDifficulty() = runTest(dispatcher) {
        val state = viewModel().uiState.value
        assertEquals(mapOf(Preset.HARD.name to 2, Preset.BRUTAL.name to 1), state.alarmCounts)
    }

    @Test
    fun deleting_givesItsAlarmsAndTheDefaultTheNextEasierDifficulty() = runTest(dispatcher) {
        settings.value = Settings(alarmDefaults = AlarmDefaults(difficulty = Preset.HARD.name))
        val viewModel = viewModel()

        viewModel.delete(Preset.HARD.name)
        advanceUntilIdle()

        assertEquals(Preset.entries.map { it.name } - Preset.HARD.name, ids())
        assertEquals(
            listOf(Preset.MEDIUM.name, Preset.MEDIUM.name, Preset.BRUTAL.name),
            alarms.current.map { it.difficulty }
        )
        assertEquals(Preset.MEDIUM.name, settings.value.alarmDefaults.difficulty)
    }

    @Test
    fun theLastDifficulty_canNotBeDeleted() = runTest(dispatcher) {
        settings.value = Settings(difficulties = listOf(Difficulty(Preset.HARD.name)))
        val viewModel = viewModel()

        viewModel.delete(Preset.HARD.name)
        advanceUntilIdle()

        assertEquals(listOf(Preset.HARD.name), ids())
    }

    @Test
    fun copiesAndRenames() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.copy(Preset.HARD.name, "Hard (copy)")
        viewModel.rename(Preset.EASY.name, "Gentle")
        advanceUntilIdle()

        val difficulties = settings.value.difficulties
        assertEquals(Difficulty("custom-1", "Hard (copy)", Preset.HARD.recipe), difficulties[4])
        assertEquals("Gentle", difficulties[1].name)
    }

    @Test
    fun restoringDefaults_movesAlarmsOffAddedDifficulties() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.copy(Preset.BRUTAL.name, "Brutal (copy)")
        viewModel.delete(Preset.TRIVIAL.name)
        viewModel.rename(Preset.EASY.name, "Gentle")
        advanceUntilIdle()
        alarms.save(Alarm(id = 3, difficulty = "custom-1"))
        settings.update { it.copy(alarmDefaults = AlarmDefaults(difficulty = "custom-1")) }

        viewModel.restoreDefaults()
        advanceUntilIdle()

        assertEquals(Difficulties.DEFAULT, settings.value.difficulties)
        assertEquals(Preset.BRUTAL.name, alarms.current.single { it.id == 3L }.difficulty)
        assertEquals(Preset.BRUTAL.name, settings.value.alarmDefaults.difficulty)
    }
}
