package io.github.emilmelgaard.pathwake.ui.difficulties

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.emilmelgaard.pathwake.puzzle.Mechanic
import io.github.emilmelgaard.pathwake.puzzle.Preset
import io.github.emilmelgaard.pathwake.puzzle.PuzzleRecipe
import io.github.emilmelgaard.pathwake.settings.Difficulty
import io.github.emilmelgaard.pathwake.ui.theme.PathwakeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DifficultyEditorContentTest {
    @get:Rule
    val rule = createComposeRule()

    private val medium = (Preset.MEDIUM.recipe as PuzzleRecipe.Generated).sanitized()
    private var state by mutableStateOf(
        DifficultyEditorUiState(Difficulty(Preset.MEDIUM.name), medium, medium, check = RecipeCheck(5, 300, 0))
    )
    private var saved = 0
    private var reset = 0

    /** Shows the editor and applies edits to [state], like the view model does. */
    private fun show() = rule.setContent {
        PathwakeTheme {
            DifficultyEditorContent(
                state,
                DifficultyEditorActions(
                    onSave = { saved++ },
                    onEdit = { change -> state = state.copy(recipe = change(state.recipe!!).sanitized()) },
                    onResetToBuiltIn = { reset++ }
                )
            )
        }
    }

    private fun level(kind: String, level: String) =
        rule.onNode(hasText(level) and hasAnyAncestor(hasContentDescription("How often: $kind"))).performScrollTo()

    @Test
    fun levelButtons_setHowOftenAKindIsPicked() {
        show()

        level("Triangles", "Rarely").assertIsSelected()
        level("Triangles", "Often").performClick()
        level("Elimination", "Normally").performClick()

        assertEquals(KindLevel.OFTEN, state.recipe!!.level(Mechanic.TRIANGLES))
        assertEquals(KindLevel.NORMALLY, state.recipe!!.level(Mechanic.ELIMINATION))
    }

    @Test
    fun theLastSymbol_cantBeTurnedOff() {
        state = state.copy(recipe = medium.copy(kinds = mapOf(Mechanic.STARS to 1f)))
        show()

        level("Stars", "Off").assertIsNotEnabled()
        level("Dots", "Off").assertIsEnabled()
    }

    @Test
    fun saveIsOnlyOfferedForChanges() {
        show()
        rule.onNodeWithText("Save").assertIsNotEnabled()

        level("Dots", "Off").performClick()
        rule.onNodeWithText("Save").assertIsEnabled().performClick()

        assertEquals(1, saved)
    }

    @Test
    fun moreSettings_showTheLimits() {
        show()
        rule.onNodeWithText("Most symbols").assertDoesNotExist()

        rule.onNodeWithText("More settings").performScrollTo().performClick()

        rule.onNodeWithText("Most symbols").performScrollTo().assertExists()
        rule.onNodeWithText("Line length").performScrollTo().assertExists()
    }

    @Test
    fun recipesThatDontWork_areFlagged() {
        state = state.copy(check = RecipeCheck(5, 300, fallbacks = 2))
        show()

        rule.onNodeWithTag(CHECK_TAG)
            .assert(hasText("These settings leave no room for a puzzle", substring = true))
    }

    @Test
    fun changedBuiltInDifficulties_canBeReset() {
        state = state.copy(recipe = medium.copy(maxSolutions = 4), saved = medium.copy(maxSolutions = 4))
        show()

        rule.onNodeWithContentDescription("More options").performClick()
        rule.onNodeWithText("Reset to built-in").performClick()

        assertEquals(1, reset)
    }
}
