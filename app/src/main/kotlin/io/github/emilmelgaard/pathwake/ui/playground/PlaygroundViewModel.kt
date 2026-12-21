package io.github.emilmelgaard.pathwake.ui.playground

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.emilmelgaard.pathwake.puzzle.GeneratedPuzzle
import io.github.emilmelgaard.pathwake.puzzle.Generator
import io.github.emilmelgaard.pathwake.puzzle.Mechanic
import io.github.emilmelgaard.pathwake.puzzle.Preset
import io.github.emilmelgaard.pathwake.puzzle.PuzzleRecipe
import io.github.emilmelgaard.pathwake.settings.Difficulties
import io.github.emilmelgaard.pathwake.settings.Difficulty
import io.github.emilmelgaard.pathwake.settings.Settings
import io.github.emilmelgaard.pathwake.settings.find
import kotlin.random.Random
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * @property difficulty the id of the chosen difficulty.
 * @property disabledMechanics the puzzle kinds that are turned off in the settings, which the puzzles leave out.
 */
data class PlaygroundUiState(
    val difficulty: String = Preset.MEDIUM.name,
    val difficulties: List<Difficulty> = Difficulties.DEFAULT,
    val puzzle: GeneratedPuzzle? = null,
    val generating: Boolean = true,
    val generationMillis: Long = 0,
    val solved: Boolean = false,
    val solvedCount: Int = 0,
    val showSolution: Boolean = false,
    val disabledMechanics: Set<Mechanic> = emptySet()
)

/** Lets the user try generated puzzles outside of an alarm, made like the alarms' puzzles. */
class PlaygroundViewModel(
    initialDifficulty: String = Preset.MEDIUM.name,
    settings: Flow<Settings> = flowOf(Settings()),
    private val generatorDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val nextSeed: () -> Long = { Random.nextLong() }
) : ViewModel() {
    private val _uiState = MutableStateFlow(PlaygroundUiState(difficulty = initialDifficulty))
    val uiState: StateFlow<PlaygroundUiState> = _uiState.asStateFlow()

    private var generation: Job? = null

    /** What the current puzzle is made from. */
    private var madeFrom: Pair<PuzzleRecipe, Set<Mechanic>>? = null

    init {
        // The first puzzle waits for the settings; changes that affect it give a new puzzle.
        viewModelScope.launch {
            settings.collect { settings ->
                _uiState.update {
                    it.copy(
                        difficulty = settings.difficulties.find(it.difficulty).id,
                        difficulties = settings.difficulties,
                        disabledMechanics = settings.disabledMechanics
                    )
                }
                if (ingredients() != madeFrom) newPuzzle()
            }
        }
    }

    private fun ingredients() = _uiState.value.let {
        it.difficulties.find(it.difficulty).recipe to it.disabledMechanics
    }

    fun selectDifficulty(id: String) {
        if (id == _uiState.value.difficulty) return
        _uiState.update { it.copy(difficulty = id) }
        newPuzzle()
    }

    fun toggleSolution() = _uiState.update { it.copy(showSolution = !it.showSolution) }

    fun onSolved() = _uiState.update { if (it.solved) it else it.copy(solved = true, solvedCount = it.solvedCount + 1) }

    fun newPuzzle() {
        generation?.cancel()
        val (recipe, disabled) = ingredients()
        madeFrom = recipe to disabled
        val seed = nextSeed()
        _uiState.update { it.copy(generating = true, solved = false, showSolution = false) }
        generation = viewModelScope.launch {
            val started = TimeSource.Monotonic.markNow()
            val puzzle = withContext(generatorDispatcher) { Generator.generate(recipe, seed, disabled) }
            _uiState.update {
                it.copy(
                    puzzle = puzzle,
                    generating = false,
                    generationMillis = started.elapsedNow().inWholeMilliseconds
                )
            }
        }
    }
}
