package io.github.emilmelgaard.pathwake.settings

import io.github.emilmelgaard.pathwake.puzzle.Preset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DifficultyTest {
    private val easy = Difficulty(Preset.EASY.name)
    private val medium = Difficulty(Preset.MEDIUM.name)
    private val hard = Difficulty(Preset.HARD.name)
    private val custom = Difficulty("custom-1", "Morning", Preset.EXPERT.recipe)

    private fun List<Difficulty>.ids() = map { it.id }

    @Test
    fun find_knowsLegacyIds_andFallsBackToMediumOrTheMiddleOne() {
        val all = Difficulties.DEFAULT
        assertEquals(Preset.BRUTAL.name, all.find("FIENDISH").id)
        assertEquals(Preset.MEDIUM.name, all.find("custom-gone").id)
        assertEquals(hard, listOf(easy, hard, custom).find("custom-gone"))
    }

    @Test
    fun hardest_followsTheOrderOfTheList() {
        assertEquals(hard, listOf(easy, medium, hard).hardest(listOf(Preset.HARD.name, Preset.EASY.name)))
        assertEquals(easy, listOf(medium, hard, easy).hardest(listOf(Preset.HARD.name, Preset.EASY.name)))
    }

    @Test
    fun replacementFor_isTheNextEasierOne_orElseTheNextHarder() {
        val list = listOf(easy, medium, hard)
        assertEquals(easy, list.replacementFor(Preset.MEDIUM.name))
        assertEquals(medium, list.replacementFor(Preset.EASY.name))
        assertNull(listOf(easy).replacementFor(Preset.EASY.name))
    }

    @Test
    fun copies_comeRightAfterTheirOriginal_withItsRecipe() {
        val copied = listOf(easy, medium, hard).withCopy(Preset.MEDIUM.name, "new", "Medium (copy)")
        assertEquals(listOf(Preset.EASY.name, Preset.MEDIUM.name, "new", Preset.HARD.name), copied.ids())
        assertEquals(Difficulty("new", "Medium (copy)", Preset.MEDIUM.recipe), copied[2])
    }

    @Test
    fun moving_staysWithinTheList() {
        val list = listOf(easy, medium, hard)
        assertEquals(listOf(medium, easy, hard), list.moved(Preset.EASY.name, 1))
        assertEquals(list, list.moved(Preset.EASY.name, -1))
        assertEquals(listOf(easy, hard, medium), list.moved(Preset.MEDIUM.name, 5))
    }

    @Test
    fun deletedPresets_comeBackAfterTheBuiltInOnesBeforeThem() {
        val list = listOf(custom, medium, hard)
        assertEquals(listOf(Preset.TRIVIAL, Preset.EASY, Preset.EXPERT, Preset.BRUTAL), list.missingPresets())
        assertEquals(
            listOf(Preset.TRIVIAL.name, "custom-1", Preset.MEDIUM.name, Preset.HARD.name),
            list.withPreset(Preset.TRIVIAL).ids()
        )
        assertEquals(
            listOf("custom-1", Preset.MEDIUM.name, Preset.HARD.name, Preset.BRUTAL.name),
            list.withPreset(Preset.BRUTAL).ids()
        )
        assertEquals(
            listOf(Preset.EASY.name, "custom-1", Preset.MEDIUM.name, Preset.HARD.name),
            list.withPreset(Preset.EASY).ids()
        )
    }

    @Test
    fun restoringDefaults_givesAddedDifficultiesTheNearestBuiltInOne() {
        val second = Difficulty("custom-2", "Night", Preset.EASY.recipe)
        assertEquals(
            mapOf("custom-1" to Preset.MEDIUM.name, "custom-2" to Preset.EASY.name),
            listOf(second, easy, medium, custom, hard).replacementsOnRestore()
        )
    }

    @Test
    fun sanitize_dropsDuplicates_andNeverLeavesTheListEmpty() {
        assertEquals(listOf(easy), Difficulties.sanitize(listOf(easy, easy.copy(name = "Other"))))
        assertEquals(Difficulties.DEFAULT, Difficulties.sanitize(emptyList()))
    }
}
