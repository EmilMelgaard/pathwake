package io.github.emilmelgaard.pathwake.ui.alarms

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import io.github.emilmelgaard.pathwake.alarm.Alarm
import io.github.emilmelgaard.pathwake.alarm.AlarmSchedule
import io.github.emilmelgaard.pathwake.puzzle.Difficulty
import io.github.emilmelgaard.pathwake.system.AlarmPermission
import io.github.emilmelgaard.pathwake.ui.theme.PathwakeTheme
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AlarmListContentTest {
    @get:Rule
    val rule = createComposeRule()

    /** Wednesday 2026-11-25 06:00. */
    private val now = ZonedDateTime.of(2026, 11, 25, 6, 0, 0, 0, ZoneId.of("Europe/Copenhagen"))

    private fun show(
        alarms: List<Alarm>,
        actions: AlarmListActions = AlarmListActions(),
        notices: AlarmListNotices = AlarmListNotices()
    ) {
        val items = alarms.map { AlarmListItem(it, AlarmSchedule.nextOccurrence(it, now), null, emptyList()) }
        val upcoming = items.firstOrNull { it.next != null }
            ?.let { UpcomingAlarm(it.alarm, it.next!!, AlarmSchedule.timeUntil(it.next, now)) }
        rule.setContent {
            PathwakeTheme {
                AlarmListContent(
                    state = AlarmListUiState(loading = false, items = items, upcoming = upcoming, now = now),
                    selectedAlarmId = null,
                    actions = actions,
                    notices = notices
                )
            }
        }
    }

    @Test
    fun withoutAlarms_explainsWhatToDo() {
        show(emptyList())
        rule.onNodeWithText("No alarms yet").assertExists()
        rule.onNodeWithText("Add alarm", useUnmergedTree = true).assertExists()
    }

    @Test
    fun withoutAlarms_pointsAtThePlaygroundButtonAboveNotices() {
        show(emptyList(), notices = AlarmListNotices(missingPermissions = listOf(AlarmPermission.NOTIFICATIONS)))
        rule.onNodeWithText("Practice the puzzles here").assertIsDisplayed()

        val hint = rule.onNodeWithTag(PLAYGROUND_HINT_TAG).getBoundsInRoot()
        val button = rule.onNodeWithContentDescription("Try puzzles").getBoundsInRoot()
        assertTrue(hint.bottom <= rule.onNodeWithTag(PERMISSIONS_TAG).getBoundsInRoot().top)

        // Just below the tip, the arrow runs straight down from the middle of the button.
        val image = rule.onNodeWithTag(PLAYGROUND_HINT_TAG).captureToImage().toPixelMap()
        val background = image[0, 0]
        with(rule.density) {
            val x = ((button.left + button.right) / 2 - hint.left).roundToPx()
            for (y in 6.dp.roundToPx()..10.dp.roundToPx()) {
                val drawn = (x - 1..x + 1).any { image[it, y].differsFrom(background) }
                assertTrue("No arrow at ($x, $y)", drawn)
            }
        }
    }

    private fun Color.differsFrom(other: Color) =
        abs(red - other.red) + abs(green - other.green) + abs(blue - other.blue) > 0.2f

    @Test
    fun showsTheAlarmsAndTheNextOne() {
        show(
            listOf(
                Alarm(
                    id = 1,
                    time = LocalTime.of(7, 30),
                    label = "Work",
                    repeatDays = AlarmSchedule.WEEKDAYS,
                    difficulty = Difficulty.HARD,
                    puzzleCount = 2
                )
            )
        )
        rule.onNodeWithText("Work").assertExists()
        rule.onNodeWithText("Weekdays · Hard · 2 puzzles").assertExists()
        rule.onNodeWithText("Today", substring = true).assertExists()
        rule.onNodeWithText("in 1 h 30 min").assertExists()
        rule.onNodeWithTag(PLAYGROUND_HINT_TAG).assertDoesNotExist()
    }

    @Test
    fun togglesAndOpensAlarms() {
        val alarm = Alarm(id = 3, time = LocalTime.of(8, 0), enabled = false)
        var toggled: Pair<Alarm, Boolean>? = null
        var opened: Alarm? = null
        show(listOf(alarm), AlarmListActions(onToggle = { a, on -> toggled = a to on }, onOpen = { opened = it }))

        rule.onNodeWithText("No alarms on").assertExists()
        rule.onNodeWithContentDescription("Alarm at", substring = true).assertIsOff().performClick()
        assertEquals(alarm to true, toggled)

        rule.onNodeWithText("Once · Medium · 1 puzzle").performClick()
        assertEquals(alarm, opened)
    }
}
