package io.github.emilmelgaard.pathwake.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.emilmelgaard.pathwake.puzzle.Mechanic
import io.github.emilmelgaard.pathwake.puzzle.Preset
import io.github.emilmelgaard.pathwake.settings.Difficulty
import io.github.emilmelgaard.pathwake.settings.Settings
import io.github.emilmelgaard.pathwake.settings.SolvingVolume
import io.github.emilmelgaard.pathwake.settings.ThemeMode
import io.github.emilmelgaard.pathwake.ui.common.VolumeState
import io.github.emilmelgaard.pathwake.ui.theme.PathwakeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class SettingsContentTest {
    @get:Rule
    val rule = createComposeRule()

    private var settings by mutableStateOf(Settings())

    /** Shows the settings and applies every update to [settings], like the repository does. */
    private fun show(onTestSound: (Boolean) -> Unit = {}, onOpenLink: (String) -> Unit = {}) = rule.setContent {
        PathwakeTheme {
            SettingsContent(
                settings = settings,
                volume = VolumeState(level = 5, min = 1, max = 7),
                testing = false,
                version = "1.0",
                actions = SettingsActions(
                    onUpdate = { settings = it(settings) },
                    onTestSound = onTestSound,
                    onOpenLink = onOpenLink
                )
            )
        }
    }

    @Test
    fun choosingFromAMenu_updatesTheSetting() {
        show()

        rule.onNodeWithText("Volume while solving").performClick()
        rule.onNodeWithText("Mute while drawing").performClick()
        rule.onNodeWithText("Theme").performScrollTo().performClick()
        rule.onNodeWithText("Dark").performClick()

        assertEquals(SolvingVolume.MUTE, settings.solvingVolume)
        assertEquals(ThemeMode.DARK, settings.theme)
    }

    @Test
    fun switchesAndChips_updateTheSettings() {
        show()

        val lockButtons = rule.onNode(isToggleable() and hasText("Keep ringing alarms loud"))
        lockButtons.assertIsOn().performClick()
        lockButtons.assertIsOff()
        rule.onNodeWithText("Hard").performScrollTo().performClick()

        assertFalse(settings.lockVolumeButtons)
        assertEquals(Preset.HARD.name, settings.alarmDefaults.difficulty)
    }

    @Test
    fun puzzleRows_summarizeAndOpenTheirScreens() {
        settings = Settings(
            disabledMechanics = setOf(Mechanic.GAPS, Mechanic.TRIANGLES, Mechanic.TETRIS),
            difficulties = listOf(Difficulty(Preset.EASY.name), Difficulty("custom-1", "Morning"))
        )
        val opened = mutableListOf<String>()
        rule.setContent {
            PathwakeTheme {
                SettingsContent(
                    settings = settings,
                    volume = VolumeState(level = 5, min = 1, max = 7),
                    testing = false,
                    version = "1.0",
                    actions = SettingsActions(
                        onOpenPuzzleSymbols = { opened += "symbols" },
                        onOpenDifficulties = { opened += "difficulties" }
                    )
                )
            }
        }

        rule.onNodeWithText("Easy, Morning").performScrollTo().performClick()
        rule.onNodeWithText("Off: Blocks, Triangles, Gaps").performScrollTo().performClick()
        assertEquals(listOf("difficulties", "symbols"), opened)
    }

    @Test
    fun puzzleSymbols_switchKindsOnAndOff_keepingOneSymbolAndBlocksForSubtractiveBlocks() {
        rule.setContent {
            PathwakeTheme {
                PuzzleSymbolsContent(
                    disabled = settings.disabledMechanics,
                    onBack = {},
                    onToggle = { mechanic, on -> settings = settings.withMechanic(mechanic, on) }
                )
            }
        }
        fun switch(name: String) = rule.onNode(isToggleable() and hasText(name)).performScrollTo()

        switch("Triangles").assertIsOn().performClick().assertIsOff()
        switch("Blocks").performClick()
        switch("Subtractive blocks").assertIsOff().assertIsNotEnabled()
        rule.onNodeWithText("Needs blocks").assertExists()
        listOf("Dots", "Squares").forEach { switch(it).performClick() }
        switch("Stars").assertIsOn().assertIsNotEnabled()
        rule.onNodeWithText("At least one symbol stays on").assertExists()

        assertEquals(
            setOf(Mechanic.TRIANGLES, Mechanic.TETRIS, Mechanic.DOTS, Mechanic.SQUARES),
            settings.disabledMechanics
        )
    }

    @Test
    fun testButton_startsTheTestSound() {
        val tests = mutableListOf<Boolean>()
        show(onTestSound = { tests += it })

        rule.onNodeWithText("Test").performClick()
        assertEquals(listOf(true), tests)
    }

    @Test
    fun aboutRows_openTheSourceCodeAndPrivacyPolicy() {
        val links = mutableListOf<String>()
        show(onOpenLink = { links += it })

        rule.onNodeWithText("Source code").performScrollTo().performClick()
        rule.onNodeWithText("Privacy policy").performScrollTo().performClick()

        assertEquals(
            listOf(
                "https://github.com/EmilMelgaard/pathwake",
                "https://github.com/EmilMelgaard/pathwake/blob/main/PRIVACY.md"
            ),
            links
        )
    }
}
