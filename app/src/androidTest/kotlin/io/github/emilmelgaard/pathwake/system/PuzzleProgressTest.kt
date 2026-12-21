package io.github.emilmelgaard.pathwake.system

import androidx.test.platform.app.InstrumentationRegistry
import io.github.emilmelgaard.pathwake.puzzle.Preset
import io.github.emilmelgaard.pathwake.settings.Difficulty
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PuzzleProgressTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun clear() {
        context.createDeviceProtectedStorageContext().deleteSharedPreferences("progress")
    }

    @Test
    fun warnsOncePerDifficulty_untilAPuzzleOfItIsSolved() {
        val progress = PuzzleProgress(context)
        assertFalse(progress.needsWarning(Difficulty(Preset.TRIVIAL.name)))
        assertTrue(progress.needsWarning(Difficulty(Preset.HARD.name)))

        progress.warned(Preset.HARD.name)
        progress.solved(Preset.EASY.name)

        val reloaded = PuzzleProgress(context)
        assertFalse(reloaded.needsWarning(Difficulty(Preset.HARD.name)))
        assertFalse(reloaded.needsWarning(Difficulty(Preset.EASY.name)))
        assertTrue(reloaded.needsWarning(Difficulty(Preset.MEDIUM.name)))
    }
}
