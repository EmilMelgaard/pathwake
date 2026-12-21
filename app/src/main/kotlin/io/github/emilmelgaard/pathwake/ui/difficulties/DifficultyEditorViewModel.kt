package io.github.emilmelgaard.pathwake.ui.difficulties

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.emilmelgaard.pathwake.puzzle.GeneratedPuzzle
import io.github.emilmelgaard.pathwake.puzzle.Generator
import io.github.emilmelgaard.pathwake.puzzle.Mechanic
import io.github.emilmelgaard.pathwake.puzzle.PuzzleRecipe
import io.github.emilmelgaard.pathwake.settings.Difficulty
import io.github.emilmelgaard.pathwake.settings.Settings
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * What sample puzzles showed about a recipe.
 *
 * @property slowestMillis the longest one took to make, in milliseconds (on this device).
 * @property fallbacks how many couldn't be made from the recipe (see [GeneratedPuzzle.fallback]).
 */
data class RecipeCheck(val samples: Int, val slowestMillis: Long, val fallbacks: Int)

/**
 * @property difficulty the difficulty as saved; null while loading.
 * @property recipe the recipe as edited.
 * @property preview a puzzle made from [recipe]; null while it is made.
 * @property check null while sample puzzles are made.
 * @property missing the difficulty doesn't exist (any more) or can't be edited.
 */
data class DifficultyEditorUiState(
    val difficulty: Difficulty? = null,
    val recipe: PuzzleRecipe.Generated? = null,
    val saved: PuzzleRecipe.Generated? = null,
    val disabledMechanics: Set<Mechanic> = emptySet(),
    val preview: GeneratedPuzzle? = null,
    val check: RecipeCheck? = null,
    val missing: Boolean = false
) {
    val isDirty: Boolean get() = recipe != null && recipe != saved

    /** The recipe of the built-in difficulty this is, if it differs from the edited one. */
    val builtIn: PuzzleRecipe.Generated?
        get() = (difficulty?.preset?.recipe as? PuzzleRecipe.Generated)?.sanitized()?.takeIf { it != recipe }
}

/**
 * Edits the recipe of the difficulty with [id], showing a puzzle made from it and checking a few more in the
 * background: how long they take to make, and whether the recipe works at all.
 *
 * @param scope where saving happens, so it finishes even if the screen is closed right away.
 */
class DifficultyEditorViewModel(
    private val id: String,
    private val settings: Flow<Settings>,
    private val updateSettings: suspend ((Settings) -> Settings) -> Unit,
    scope: CoroutineScope? = null,
    private val generatorDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val nextSeed: () -> Long = { Random.nextLong() },
    private val settleTime: Duration = 400.milliseconds
) : ViewModel() {
    private val scope = scope ?: viewModelScope
    private val _uiState = MutableStateFlow(DifficultyEditorUiState())
    val uiState: StateFlow<DifficultyEditorUiState> = _uiState.asStateFlow()

    private var preview: Job? = null

    init {
        viewModelScope.launch {
            val current = settings.first()
            val difficulty = current.difficulties.firstOrNull { it.id == id }
            val recipe = (difficulty?.recipe as? PuzzleRecipe.Generated)?.sanitized()
            if (difficulty == null || recipe == null) {
                _uiState.update { it.copy(missing = true) }
                return@launch
            }
            _uiState.update {
                it.copy(
                    difficulty = difficulty,
                    recipe = recipe,
                    saved = recipe,
                    disabledMechanics = current.disabledMechanics
                )
            }
            remake(settle = false)
        }
    }

    fun edit(change: (PuzzleRecipe.Generated) -> PuzzleRecipe.Generated) {
        val recipe = _uiState.value.recipe ?: return
        val edited = change(recipe).sanitized()
        if (edited == recipe) return
        _uiState.update { it.copy(recipe = edited) }
        remake(settle = true)
    }

    /** Back to the built-in recipe (saved with [save]). */
    fun resetToBuiltIn() {
        val builtIn = _uiState.value.builtIn ?: return
        edit { builtIn }
    }

    /** Shows another puzzle made from the recipe. */
    fun newPuzzle() = remake(settle = false, check = false)

    fun save(onSaved: () -> Unit) {
        val state = _uiState.value
        val recipe = state.recipe ?: return
        val builtIn = (state.difficulty?.preset?.recipe as? PuzzleRecipe.Generated)?.sanitized()
        _uiState.update { it.copy(saved = recipe) }
        scope.launch {
            updateSettings { settings ->
                settings.copy(
                    difficulties = settings.difficulties.map {
                        // A built-in difficulty that is back to its recipe follows it again in app updates.
                        if (it.id == id) it.copy(customRecipe = recipe.takeIf { recipe != builtIn }) else it
                    }
                )
            }
            onSaved()
        }
    }

    /**
     * Makes a puzzle to show (after [settle] time, so dragging a slider doesn't start one for every step), then, with
     * [check], a few more to see how the recipe does.
     */
    private fun remake(settle: Boolean, check: Boolean = true) {
        preview?.cancel()
        _uiState.update { it.copy(preview = null, check = if (check) null else it.check) }
        preview = viewModelScope.launch {
            if (settle) delay(settleTime)
            val state = _uiState.value
            val recipe = state.recipe ?: return@launch
            var slowest = 0L
            var fallbacks = 0
            for (sample in 0 until if (check) CHECK_SAMPLES else 1) {
                val started = TimeSource.Monotonic.markNow()
                val puzzle = withContext(generatorDispatcher) {
                    Generator.generate(recipe, nextSeed(), state.disabledMechanics)
                }
                slowest = maxOf(slowest, started.elapsedNow().inWholeMilliseconds)
                if (puzzle.fallback) fallbacks++
                if (sample == 0) _uiState.update { it.copy(preview = puzzle) }
            }
            if (check) _uiState.update { it.copy(check = RecipeCheck(CHECK_SAMPLES, slowest, fallbacks)) }
        }
    }

    private companion object {
        const val CHECK_SAMPLES = 5
    }
}
