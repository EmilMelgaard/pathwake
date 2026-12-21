package io.github.emilmelgaard.pathwake.ui.difficulties

import io.github.emilmelgaard.pathwake.puzzle.Mechanic
import io.github.emilmelgaard.pathwake.puzzle.Preset
import io.github.emilmelgaard.pathwake.puzzle.PuzzleRecipe
import org.junit.Assert.assertEquals
import org.junit.Test

class RecipeEditsTest {
    private val medium = Preset.MEDIUM.recipe as PuzzleRecipe.Generated

    @Test
    fun levels_matchTheBuiltInWeights() {
        assertEquals(KindLevel.RARELY, medium.level(Mechanic.TRIANGLES))
        assertEquals(KindLevel.NORMALLY, medium.level(Mechanic.DOTS))
        assertEquals(KindLevel.OFF, medium.level(Mechanic.ELIMINATION))
        assertEquals(KindLevel.OFF, (Preset.EASY.recipe as PuzzleRecipe.Generated).level(Mechanic.TRIANGLES))
    }

    @Test
    fun changingLevels_setsOrRemovesTheWeight() {
        val often = medium.withLevel(Mechanic.ELIMINATION, KindLevel.OFTEN)
        assertEquals(2f, often.kinds[Mechanic.ELIMINATION])
        assertEquals(null, often.withLevel(Mechanic.ELIMINATION, KindLevel.OFF).kinds[Mechanic.ELIMINATION])
    }

    @Test
    fun sanitized_keepsSettingsWithinTheEditorsLimits() {
        val odd = medium.copy(
            minWidth = 1,
            maxWidth = 12,
            minHeight = 6,
            maxHeight = 3,
            kinds = emptyMap(),
            minKinds = 4,
            maxKinds = 2,
            advancedChance = 1.5f,
            maxSolutions = 0,
            minPathFraction = 2f,
            initialSymbols = 30,
            maxSymbols = 20
        ).sanitized()
        assertEquals(2..8, odd.minWidth..odd.maxWidth)
        assertEquals(6..6, odd.minHeight..odd.maxHeight)
        assertEquals(listOf(Mechanic.DOTS), odd.basicKinds())
        assertEquals(4..4, odd.minKinds..odd.maxKinds)
        assertEquals(1f, odd.advancedChance)
        assertEquals(1, odd.maxSolutions)
        assertEquals(0.8f, odd.minPathFraction)
        assertEquals(20, odd.initialSymbols)
    }

    @Test
    fun sanitized_leavesTheBuiltInDifficultiesAsTheyAre_exceptForUnusedAdvancedCounts() {
        for (preset in Preset.entries.drop(1)) {
            val recipe = preset.recipe as PuzzleRecipe.Generated
            assertEquals(
                preset.name,
                recipe.copy(
                    minAdvanced = recipe.minAdvanced.coerceAtLeast(1),
                    maxAdvanced = recipe.maxAdvanced.coerceAtLeast(1)
                ),
                recipe.sanitized()
            )
        }
    }
}
