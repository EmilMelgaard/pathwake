package io.github.emilmelgaard.pathwake.settings

import io.github.emilmelgaard.pathwake.puzzle.Preset
import io.github.emilmelgaard.pathwake.puzzle.PuzzleRecipe
import kotlinx.serialization.Serializable

/**
 * A difficulty that alarms can have. The built-in ones have their [Preset]'s name as [id] (which is how alarms stored
 * them before difficulties could be changed); added ones get a random id.
 *
 * @property name the name the user gave it; null: the preset's translated name.
 * @property customRecipe null: the preset's recipe, which can improve with app updates.
 */
@Serializable
data class Difficulty(val id: String, val name: String? = null, val customRecipe: PuzzleRecipe? = null) {
    /** The built-in difficulty this is, or started as. */
    val preset: Preset? get() = Preset.entries.firstOrNull { it.name == id }

    val recipe: PuzzleRecipe get() = customRecipe ?: preset?.recipe ?: Difficulties.FALLBACK.recipe

    val isStraightLine: Boolean get() = recipe is PuzzleRecipe.StraightLine
}

/** The difficulties, easiest first. When alarms ring together, the hardest of their difficulties is used. */
object Difficulties {
    val DEFAULT: List<Difficulty> = Preset.entries.map { Difficulty(it.name) }

    /** For ids that aren't in the list, e.g. an alarm that kept the id of a deleted difficulty. */
    val FALLBACK = Preset.MEDIUM

    /** Ids of built-in difficulties that were renamed in the code. */
    private val LEGACY_IDS = mapOf("FIENDISH" to Preset.BRUTAL.name)

    /** The id for a [stored] one, which may be a legacy id. */
    fun idOf(stored: String?): String? = stored?.let { LEGACY_IDS[it] ?: it }

    /** [stored] ids that stand for [id]: the id itself and its legacy ids. */
    fun storedIds(id: String): List<String> = listOf(id) + LEGACY_IDS.filterValues { it == id }.keys

    /** A list that can be used: not empty, without duplicate ids. */
    fun sanitize(difficulties: List<Difficulty>): List<Difficulty> =
        difficulties.distinctBy { it.id }.ifEmpty { DEFAULT }
}

/** The difficulty with [id]. Unknown ids get [Difficulties.FALLBACK], or the middle difficulty if that is gone. */
fun List<Difficulty>.find(id: String): Difficulty {
    val wanted = Difficulties.idOf(id)
    return firstOrNull { it.id == wanted }
        ?: firstOrNull { it.id == Difficulties.FALLBACK.name }
        ?: getOrNull(size / 2)
        ?: Difficulty(Difficulties.FALLBACK.name)
}

/** The hardest (latest in the list) of the difficulties with [ids]. */
fun List<Difficulty>.hardest(ids: Collection<String>): Difficulty =
    ids.map { find(it) }.maxByOrNull { indexOf(it) } ?: find(Difficulties.FALLBACK.name)

/** The difficulty that alarms with [id] get when it is deleted: the next easier one, or else the next harder one. */
fun List<Difficulty>.replacementFor(id: String): Difficulty? {
    val index = indexOfFirst { it.id == id }
    if (index < 0) return null
    return getOrNull(index - 1) ?: getOrNull(index + 1)
}

fun List<Difficulty>.moved(id: String, by: Int): List<Difficulty> {
    val index = indexOfFirst { it.id == id }
    val target = (index + by).coerceIn(indices)
    if (index < 0 || target == index) return this
    return toMutableList().apply { add(target, removeAt(index)) }
}

fun List<Difficulty>.renamed(id: String, name: String?): List<Difficulty> =
    map { if (it.id == id) it.copy(name = name) else it }

/** Adds a copy of the difficulty with [id] right after it. */
fun List<Difficulty>.withCopy(id: String, newId: String, name: String): List<Difficulty> {
    val index = indexOfFirst { it.id == id }
    if (index < 0) return this
    val copy = Difficulty(newId, name, this[index].recipe)
    return toMutableList().apply { add(index + 1, copy) }
}

/** Built-in difficulties that were deleted. */
fun List<Difficulty>.missingPresets(): List<Preset> = Preset.entries.filter { preset -> none { it.id == preset.name } }

/** Adds [preset] back, after the built-in difficulties that come before it (or first). */
fun List<Difficulty>.withPreset(preset: Preset): List<Difficulty> {
    if (any { it.id == preset.name }) return this
    val after = indexOfLast { (it.preset?.ordinal ?: -1) in 0 until preset.ordinal }
    return toMutableList().apply { add(after + 1, Difficulty(preset.name)) }
}

/**
 * For restoring the defaults: the default difficulty that alarms with each difficulty that isn't a default one get,
 * the nearest built-in one before it (or else after it).
 */
fun List<Difficulty>.replacementsOnRestore(): Map<String, String> {
    val builtIn = { d: Difficulty -> d.preset != null }
    return withIndex().filterNot { builtIn(it.value) }.associate { (index, difficulty) ->
        val before = subList(0, index).lastOrNull(builtIn)
        val after = subList(index + 1, size).firstOrNull(builtIn)
        difficulty.id to ((before ?: after)?.id ?: Difficulties.FALLBACK.name)
    }
}
