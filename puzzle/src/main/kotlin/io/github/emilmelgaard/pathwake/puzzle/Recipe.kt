package io.github.emilmelgaard.pathwake.puzzle

import kotlin.random.Random
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** How a difficulty makes its puzzles. */
@Serializable
sealed interface PuzzleRecipe {
    /** A single straight track without symbols, like the door panels of *The Witness*. */
    @Serializable
    @SerialName("straight_line")
    data object StraightLine : PuzzleRecipe

    /**
     * Generated puzzles. Each puzzle gets a size, kinds of symbols and board features picked at random within these
     * limits; then symbols are placed until it has at most [maxSolutions] solutions.
     *
     * @property kinds the symbols puzzles can have, each with how often it is picked compared with the others of its
     *   group ([Generator.BASIC_MECHANICS] or [Generator.ADVANCED_MECHANICS]). Missing kinds are never picked, unless
     *   every kind the recipe allows is turned off: then any kind that is on is used.
     * @property minKinds the number of basic kinds a puzzle mixes is picked from [minKinds]..[maxKinds].
     * @property advancedChance how likely a puzzle has symbols that change others: [minAdvanced]..[maxAdvanced] kinds.
     * @property gapChance how likely a puzzle has gaps; [multipleStartsChance] and [symmetryChance] likewise.
     * @property minSquareColors the number of square colors is picked from [minSquareColors]..[maxSquareColors].
     * @see PuzzleSpec for the other limits.
     */
    @Serializable
    @SerialName("generated")
    data class Generated(
        val minWidth: Int,
        val maxWidth: Int,
        val minHeight: Int,
        val maxHeight: Int,
        val kinds: Map<Mechanic, Float>,
        val minKinds: Int,
        val maxKinds: Int,
        val minAdvanced: Int = 0,
        val maxAdvanced: Int = 0,
        val advancedChance: Float = 0f,
        val gapChance: Float = 0f,
        val multipleStartsChance: Float = 0f,
        val symmetryChance: Float = 0f,
        val minSquareColors: Int = 2,
        val maxSquareColors: Int = 2,
        val maxSolutions: Int = 1,
        val minPathFraction: Float = 0.4f,
        val initialSymbols: Int = 3,
        val maxSymbols: Int = 12,
        val maxDots: Int = 5,
        val maxGaps: Int = 5,
        val rotatableChance: Float = 0f,
        val maxTetrisRegion: Int = 10
    ) : PuzzleRecipe {
        /**
         * Picks the parameters of one puzzle, leaving out the kinds in [excluded]. As many kinds are picked as without
         * exclusions, from the remaining ones.
         */
        fun spec(random: Random, excluded: Set<Mechanic> = emptySet()): PuzzleSpec {
            // Subtractive blocks only make sense with blocks.
            val off = if (Mechanic.TETRIS in excluded) excluded + Mechanic.NEGATIVE_TETRIS else excluded
            val width = random.between(minWidth, maxWidth, 2, Puzzle.MAX_SIZE)
            val height = random.between(minHeight, maxHeight, 2, Puzzle.MAX_SIZE)
            val mechanics = buildSet {
                val basic = Generator.BASIC_MECHANICS.filter { it !in off }
                addAll(pick(random, basic, random.between(minKinds, maxKinds, 1, basic.size), fallback = true))
                if (maxAdvanced > 0 && random.nextFloat() < advancedChance) {
                    val advanced = Generator.ADVANCED_MECHANICS.filter { it !in off }
                    addAll(pick(random, advanced, random.between(minAdvanced, maxAdvanced, 0, advanced.size)))
                }
                if (Mechanic.NEGATIVE_TETRIS in this) add(Mechanic.TETRIS)
                if (random.nextFloat() < gapChance && Mechanic.GAPS !in off) add(Mechanic.GAPS)
                if (random.nextFloat() < multipleStartsChance && Mechanic.MULTIPLE_STARTS_AND_EXITS !in off) {
                    add(Mechanic.MULTIPLE_STARTS_AND_EXITS)
                }
            }
            val symmetry = if (random.nextFloat() < symmetryChance && Mechanic.SYMMETRY !in off) {
                listOf(Symmetry.HORIZONTAL, Symmetry.VERTICAL, Symmetry.ROTATIONAL).random(random)
            } else {
                Symmetry.NONE
            }
            return PuzzleSpec(
                width = width,
                height = height,
                mechanics = mechanics,
                symmetry = symmetry,
                squareColors = random.between(minSquareColors, maxSquareColors, 2, 3),
                maxSolutions = maxSolutions.coerceAtLeast(1),
                minPathFraction = minPathFraction,
                initialSymbols = initialSymbols,
                maxSymbols = maxSymbols,
                maxDots = maxDots,
                maxGaps = maxGaps,
                rotatableChance = rotatableChance,
                maxTetrisRegion = maxTetrisRegion,
                excluded = off
            )
        }

        /**
         * Picks [count] of [options], each as likely as its weight in [kinds]. With [fallback], when none of the
         * options has a weight, they are all equally likely.
         */
        private fun pick(
            random: Random,
            options: List<Mechanic>,
            count: Int,
            fallback: Boolean = false
        ): List<Mechanic> {
            val weights = options.associateWith { kinds[it] ?: 0f }.filterValues { it > 0f }
                .ifEmpty { if (fallback) options.associateWith { 1f } else emptyMap() }
                .toMutableMap()
            return buildList {
                repeat(minOf(count, weights.size)) {
                    var r = random.nextFloat() * weights.values.sum()
                    val chosen = weights.keys.firstOrNull {
                        r -= weights.getValue(it)
                        r < 0f
                    } ?: weights.keys.last()
                    add(chosen)
                    weights -= chosen
                }
            }
        }
    }
}

/** A number in [min]..[max], kept within [lowest]..[highest] (stored recipes may be out of range). */
private fun Random.between(min: Int, max: Int, lowest: Int, highest: Int): Int {
    if (highest < lowest) return highest.coerceAtLeast(0)
    val from = min.coerceIn(lowest, highest)
    return nextInt(from, max.coerceIn(from, highest) + 1)
}

/** The built-in difficulties, easiest first. */
enum class Preset(val recipe: PuzzleRecipe) {
    TRIVIAL(PuzzleRecipe.StraightLine),
    EASY(
        PuzzleRecipe.Generated(
            minWidth = 3,
            maxWidth = 3,
            minHeight = 3,
            maxHeight = 3,
            kinds = basicKinds(triangles = 0f),
            minKinds = 1,
            maxKinds = 1,
            gapChance = 0.3f,
            maxSolutions = 3,
            minPathFraction = 0.3f,
            initialSymbols = 2,
            maxSymbols = 6,
            maxDots = 3,
            maxGaps = 2,
            maxTetrisRegion = 5
        )
    ),
    MEDIUM(
        PuzzleRecipe.Generated(
            minWidth = 4,
            maxWidth = 4,
            minHeight = 4,
            maxHeight = 4,
            kinds = basicKinds(triangles = 0.35f),
            minKinds = 2,
            maxKinds = 2,
            gapChance = 0.3f,
            multipleStartsChance = 0.2f,
            symmetryChance = 0.15f,
            maxSolutions = 2,
            minPathFraction = 0.35f,
            initialSymbols = 4,
            maxSymbols = 10,
            maxDots = 4,
            maxGaps = 3,
            rotatableChance = 0.25f,
            maxTetrisRegion = 8
        )
    ),
    HARD(
        PuzzleRecipe.Generated(
            minWidth = 5,
            maxWidth = 5,
            minHeight = 4,
            maxHeight = 5,
            kinds = allKinds(),
            minKinds = 2,
            maxKinds = 2,
            minAdvanced = 1,
            maxAdvanced = 1,
            advancedChance = 0.3f,
            gapChance = 0.4f,
            multipleStartsChance = 0.3f,
            symmetryChance = 0.2f,
            minSquareColors = 2,
            maxSquareColors = 3,
            maxSolutions = 1,
            minPathFraction = 0.4f,
            initialSymbols = 6,
            maxSymbols = 14,
            rotatableChance = 0.4f,
            maxTetrisRegion = 10
        )
    ),
    EXPERT(
        PuzzleRecipe.Generated(
            minWidth = 5,
            maxWidth = 5,
            minHeight = 5,
            maxHeight = 5,
            kinds = allKinds(),
            minKinds = 2,
            maxKinds = 2,
            minAdvanced = 1,
            maxAdvanced = 1,
            advancedChance = 1f,
            gapChance = 0.4f,
            multipleStartsChance = 0.4f,
            symmetryChance = 0.25f,
            minSquareColors = 3,
            maxSquareColors = 3,
            maxSolutions = 1,
            minPathFraction = 0.45f,
            initialSymbols = 8,
            maxSymbols = 18,
            rotatableChance = 0.5f,
            maxTetrisRegion = 12
        )
    ),
    BRUTAL(
        PuzzleRecipe.Generated(
            minWidth = 6,
            maxWidth = 6,
            minHeight = 6,
            maxHeight = 6,
            kinds = allKinds(),
            minKinds = 2,
            maxKinds = 3,
            minAdvanced = 1,
            maxAdvanced = 2,
            advancedChance = 1f,
            gapChance = 0.5f,
            multipleStartsChance = 0.5f,
            symmetryChance = 0.3f,
            minSquareColors = 3,
            maxSquareColors = 3,
            maxSolutions = 1,
            minPathFraction = 0.5f,
            initialSymbols = 10,
            maxSymbols = 24,
            maxDots = 6,
            rotatableChance = 0.6f,
            maxTetrisRegion = 14
        )
    )
}

/** Every basic kind equally often, except [triangles] (0: never). */
private fun basicKinds(triangles: Float) =
    Generator.BASIC_MECHANICS.associateWith { if (it == Mechanic.TRIANGLES) triangles else 1f }.filterValues { it > 0f }

private fun allKinds() = (Generator.BASIC_MECHANICS + Generator.ADVANCED_MECHANICS).associateWith { 1f }
