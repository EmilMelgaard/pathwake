package io.github.emilmelgaard.pathwake.ui.difficulties

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import io.github.emilmelgaard.pathwake.puzzle.Preset
import io.github.emilmelgaard.pathwake.settings.Difficulties
import io.github.emilmelgaard.pathwake.settings.Difficulty
import io.github.emilmelgaard.pathwake.settings.moved
import io.github.emilmelgaard.pathwake.settings.renamed
import io.github.emilmelgaard.pathwake.settings.withCopy
import io.github.emilmelgaard.pathwake.settings.withPreset
import io.github.emilmelgaard.pathwake.ui.theme.PathwakeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DifficultiesContentTest {
    @get:Rule
    val rule = createComposeRule()

    private var difficulties by mutableStateOf(Difficulties.DEFAULT)
    private val deleted = mutableListOf<String>()
    private var restored = 0

    /** Shows the screen and applies the changes to [difficulties], like the view model does. */
    private fun show(alarmCounts: Map<String, Int> = emptyMap()) = rule.setContent {
        PathwakeTheme {
            DifficultiesContent(
                DifficultiesUiState(difficulties, alarmCounts),
                DifficultiesActions(
                    onMove = { id, by -> difficulties = difficulties.moved(id, by) },
                    onRename = { id, name -> difficulties = difficulties.renamed(id, name) },
                    onCopy = { id, name -> difficulties = difficulties.withCopy(id, "copy", name) },
                    onDelete = { deleted += it },
                    onAddBack = { difficulties = difficulties.withPreset(it) },
                    onRestoreDefaults = { restored++ }
                )
            )
        }
    }

    private fun ids() = difficulties.map { it.id }

    @Test
    fun arrowsMoveDifficulties_butNotPastTheEnds() {
        show()

        rule.onNodeWithContentDescription("Move Trivial up").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Move Hard up").performScrollTo().performClick()

        assertEquals(listOf("TRIVIAL", "EASY", "HARD", "MEDIUM", "EXPERT", "BRUTAL"), ids())
    }

    @Test
    fun copying_namesTheCopy() {
        show()

        rule.onNodeWithContentDescription("Options for Hard").performScrollTo().performClick()
        rule.onNodeWithText("Copy").performClick()

        assertEquals(Difficulty("copy", "Hard (copy)", Preset.HARD.recipe), difficulties[4])
    }

    @Test
    fun renaming_rejectsNamesThatAreTaken_andTheOwnNameGoesBackToTheBuiltInOne() {
        difficulties = difficulties.renamed(Preset.EASY.name, "Gentle")
        show()

        rule.onNodeWithContentDescription("Options for Gentle").performClick()
        rule.onNodeWithText("Rename").performClick()
        rule.onNodeWithTag(NAME_FIELD_TAG).performTextReplacement("medium")
        rule.onNodeWithText("Another difficulty has this name").assertExists()
        rule.onNodeWithText("Save").assertIsNotEnabled()
        rule.onNodeWithTag(NAME_FIELD_TAG).performTextReplacement("Easy")
        rule.onNodeWithText("Save").performClick()

        assertEquals(null, difficulties[1].name)
    }

    @Test
    fun deleting_saysWhereTheAlarmsGo() {
        show(alarmCounts = mapOf(Preset.HARD.name to 2))

        rule.onNodeWithContentDescription("Options for Hard").performScrollTo().performClick()
        rule.onNodeWithText("Delete").performClick()
        rule.onNodeWithText("2 alarms have it. They will get Medium instead.").assertExists()
        rule.onNodeWithText("Delete").performClick()

        assertEquals(listOf(Preset.HARD.name), deleted)
    }

    @Test
    fun deletedBuiltInDifficulties_canBeAddedBack() {
        difficulties = difficulties.drop(1)
        show()

        rule.onNodeWithText("Add back").performScrollTo().performClick()

        assertEquals(Difficulties.DEFAULT, difficulties)
    }

    @Test
    fun restoringDefaults_asksFirst() {
        show()

        rule.onNodeWithContentDescription("More options").performClick()
        rule.onNodeWithText("Restore defaults").performClick()
        rule.onNodeWithText("Restore").performClick()

        assertEquals(1, restored)
    }
}
