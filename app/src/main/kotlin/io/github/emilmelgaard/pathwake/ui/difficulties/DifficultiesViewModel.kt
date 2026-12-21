package io.github.emilmelgaard.pathwake.ui.difficulties

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.emilmelgaard.pathwake.data.AlarmRepository
import io.github.emilmelgaard.pathwake.puzzle.Preset
import io.github.emilmelgaard.pathwake.settings.Difficulties
import io.github.emilmelgaard.pathwake.settings.Difficulty
import io.github.emilmelgaard.pathwake.settings.Settings
import io.github.emilmelgaard.pathwake.settings.moved
import io.github.emilmelgaard.pathwake.settings.renamed
import io.github.emilmelgaard.pathwake.settings.replacementFor
import io.github.emilmelgaard.pathwake.settings.replacementsOnRestore
import io.github.emilmelgaard.pathwake.settings.withCopy
import io.github.emilmelgaard.pathwake.settings.withPreset
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * @property alarmCounts how many alarms have each difficulty, by id.
 * @property defaultDifficulty the id of the difficulty new alarms start with.
 */
data class DifficultiesUiState(
    val difficulties: List<Difficulty> = Difficulties.DEFAULT,
    val alarmCounts: Map<String, Int> = emptyMap(),
    val defaultDifficulty: String = Preset.MEDIUM.name
)

/**
 * Adds, renames, reorders and deletes difficulties. Alarms (and the default for new alarms) with a difficulty that is
 * deleted get the nearest one instead.
 *
 * @param scope where changes are made, so they finish even if the screen is closed right away.
 */
class DifficultiesViewModel(
    private val settings: Flow<Settings>,
    private val updateSettings: suspend ((Settings) -> Settings) -> Unit,
    private val alarms: AlarmRepository,
    scope: CoroutineScope? = null,
    private val newId: () -> String = { "custom-${UUID.randomUUID()}" }
) : ViewModel() {
    private val scope = scope ?: viewModelScope

    val uiState: StateFlow<DifficultiesUiState> = combine(settings, alarms.alarms) { settings, alarms ->
        DifficultiesUiState(
            difficulties = settings.difficulties,
            alarmCounts = alarms.groupingBy { it.difficulty }.eachCount(),
            defaultDifficulty = settings.alarmDefaults.difficulty
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DifficultiesUiState())

    fun move(id: String, by: Int) = change { it.moved(id, by) }

    /** Renames the difficulty with [id]; null gives a built-in one its own name back. */
    fun rename(id: String, name: String?) = change { it.renamed(id, name) }

    /** Adds a copy of the difficulty with [id], called [name], right after it. */
    fun copy(id: String, name: String) = change { it.withCopy(id, newId(), name) }

    fun addBack(preset: Preset) = change { it.withPreset(preset) }

    /** Deletes the difficulty with [id], unless it is the only one. */
    fun delete(id: String) = scope.launch {
        val replacement = settings.first().difficulties.replacementFor(id) ?: return@launch
        replace(mapOf(id to replacement.id)) { difficulties -> difficulties.filter { it.id != id } }
    }

    /** Back to the built-in difficulties, in their order and with their names. */
    fun restoreDefaults() = scope.launch {
        replace(settings.first().difficulties.replacementsOnRestore()) { Difficulties.DEFAULT }
    }

    /** Moves alarms (and the default for new alarms) from the ids in [replacements] to their replacements. */
    private suspend fun replace(replacements: Map<String, String>, change: (List<Difficulty>) -> List<Difficulty>) {
        // Alarms first: if this stops halfway, the difficulty they had is still there.
        replacements.forEach { (from, to) -> alarms.replaceDifficulty(from, to) }
        updateSettings { settings ->
            val default = settings.alarmDefaults.difficulty
            settings.copy(
                difficulties = change(settings.difficulties),
                alarmDefaults = settings.alarmDefaults.copy(difficulty = replacements[default] ?: default)
            )
        }
    }

    private fun change(change: (List<Difficulty>) -> List<Difficulty>) = scope.launch {
        updateSettings { it.copy(difficulties = change(it.difficulties)) }
    }
}
