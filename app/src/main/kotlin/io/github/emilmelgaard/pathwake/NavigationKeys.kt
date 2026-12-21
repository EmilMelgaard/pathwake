package io.github.emilmelgaard.pathwake

import androidx.navigation3.runtime.NavKey
import io.github.emilmelgaard.pathwake.puzzle.Preset
import kotlinx.serialization.Serializable

@Serializable
data object AlarmList : NavKey

/** Edits the alarm with [alarmId], or a new alarm if it is [NEW]. */
@Serializable
data class AlarmEditor(val alarmId: Long = NEW) : NavKey {
    companion object {
        const val NEW = 0L
    }
}

/** The puzzle playground, starting with the difficulty with id [difficulty]. */
@Serializable
data class Playground(val difficulty: String = Preset.MEDIUM.name) : NavKey

@Serializable
data object Settings : NavKey

@Serializable
data object PuzzleSymbols : NavKey

@Serializable
data object DifficultyList : NavKey

/** Edits the recipe of the difficulty with id [id]. */
@Serializable
data class DifficultyEditor(val id: String) : NavKey
