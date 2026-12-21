package io.github.emilmelgaard.pathwake.ui.difficulties

import io.github.emilmelgaard.pathwake.puzzle.Generator
import io.github.emilmelgaard.pathwake.puzzle.Mechanic
import io.github.emilmelgaard.pathwake.puzzle.PuzzleRecipe

/** How often a kind of symbol is picked for a puzzle, compared with the other kinds. */
enum class KindLevel(val weight: Float) {
    OFF(0f),
    RARELY(0.35f),
    NORMALLY(1f),
    OFTEN(2f);

    companion object {
        fun of(weight: Float?): KindLevel = when {
            weight == null || weight <= 0f -> OFF
            weight < 0.7f -> RARELY
            weight < 1.5f -> NORMALLY
            else -> OFTEN
        }
    }
}

/** What the editor offers: the ranges of a recipe's settings. */
object RecipeLimits {
    val SIZE = 2..8
    val KINDS = 1..Generator.BASIC_MECHANICS.size
    val ADVANCED_KINDS = 1..Generator.ADVANCED_MECHANICS.size
    val SOLUTIONS = 1..5
    val SQUARE_COLORS = 2..4
    val MAX_SYMBOLS = 1..40
    val MAX_DOTS = 0..10
    val MAX_GAPS = 0..10
    val TETRIS_REGION = 1..64

    /** Share of the corners the line visits at least, in percent. */
    val LINE_LENGTH = 20..80
}

fun PuzzleRecipe.Generated.level(mechanic: Mechanic) = KindLevel.of(kinds[mechanic])

fun PuzzleRecipe.Generated.withLevel(mechanic: Mechanic, level: KindLevel): PuzzleRecipe.Generated =
    copy(kinds = if (level == KindLevel.OFF) kinds - mechanic else kinds + (mechanic to level.weight))

/** The basic kinds the recipe uses. */
fun PuzzleRecipe.Generated.basicKinds() = Generator.BASIC_MECHANICS.filter { level(it) != KindLevel.OFF }

/** Every setting within [RecipeLimits], ranges in order, and at least one basic kind. */
fun PuzzleRecipe.Generated.sanitized(): PuzzleRecipe.Generated {
    fun IntRange.clamp(value: Int) = value.coerceIn(this)
    fun chance(value: Float) = value.coerceIn(0f, 1f)
    val minW = RecipeLimits.SIZE.clamp(minWidth)
    val minH = RecipeLimits.SIZE.clamp(minHeight)
    val minK = RecipeLimits.KINDS.clamp(minKinds)
    val minA = RecipeLimits.ADVANCED_KINDS.clamp(minAdvanced)
    val minC = RecipeLimits.SQUARE_COLORS.clamp(minSquareColors)
    val maxS = RecipeLimits.MAX_SYMBOLS.clamp(maxSymbols)
    val withKind = if (basicKinds().isEmpty()) {
        withLevel(
            Generator.BASIC_MECHANICS.first(),
            KindLevel.NORMALLY
        )
    } else {
        this
    }
    return withKind.copy(
        minWidth = minW,
        maxWidth = maxWidth.coerceIn(minW, RecipeLimits.SIZE.last),
        minHeight = minH,
        maxHeight = maxHeight.coerceIn(minH, RecipeLimits.SIZE.last),
        minKinds = minK,
        maxKinds = maxKinds.coerceIn(minK, RecipeLimits.KINDS.last),
        minAdvanced = minA,
        maxAdvanced = maxAdvanced.coerceIn(minA, RecipeLimits.ADVANCED_KINDS.last),
        advancedChance = chance(advancedChance),
        gapChance = chance(gapChance),
        multipleStartsChance = chance(multipleStartsChance),
        symmetryChance = chance(symmetryChance),
        minSquareColors = minC,
        maxSquareColors = maxSquareColors.coerceIn(minC, RecipeLimits.SQUARE_COLORS.last),
        maxSolutions = RecipeLimits.SOLUTIONS.clamp(maxSolutions),
        minPathFraction = minPathFraction.coerceIn(
            RecipeLimits.LINE_LENGTH.first / 100f,
            RecipeLimits.LINE_LENGTH.last / 100f
        ),
        initialSymbols = initialSymbols.coerceIn(0, maxS),
        maxSymbols = maxS,
        maxDots = RecipeLimits.MAX_DOTS.clamp(maxDots),
        maxGaps = RecipeLimits.MAX_GAPS.clamp(maxGaps),
        rotatableChance = chance(rotatableChance),
        maxTetrisRegion = RecipeLimits.TETRIS_REGION.clamp(maxTetrisRegion)
    )
}
