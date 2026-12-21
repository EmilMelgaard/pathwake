package io.github.emilmelgaard.pathwake.ui.editor

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.TimePickerDialogDefaults
import androidx.compose.material3.TimePickerDisplayMode
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.emilmelgaard.pathwake.R
import io.github.emilmelgaard.pathwake.alarm.Alarm
import io.github.emilmelgaard.pathwake.alarm.AlarmSound
import io.github.emilmelgaard.pathwake.alarm.AutoSilence
import io.github.emilmelgaard.pathwake.alarm.DateRange
import io.github.emilmelgaard.pathwake.appContainer
import io.github.emilmelgaard.pathwake.settings.find
import io.github.emilmelgaard.pathwake.system.AlarmPermissions
import io.github.emilmelgaard.pathwake.system.AlarmVolume
import io.github.emilmelgaard.pathwake.system.VolumePreview
import io.github.emilmelgaard.pathwake.ui.common.ChoiceField
import io.github.emilmelgaard.pathwake.ui.common.DifficultyChips
import io.github.emilmelgaard.pathwake.ui.common.LocalMessenger
import io.github.emilmelgaard.pathwake.ui.common.LocalUnsavedChangesGuard
import io.github.emilmelgaard.pathwake.ui.common.PuzzleCountRow
import io.github.emilmelgaard.pathwake.ui.common.SwitchRow
import io.github.emilmelgaard.pathwake.ui.common.ValueRow
import io.github.emilmelgaard.pathwake.ui.common.VolumeSlider
import io.github.emilmelgaard.pathwake.ui.common.VolumeState
import io.github.emilmelgaard.pathwake.ui.common.autoSilenceText
import io.github.emilmelgaard.pathwake.ui.common.countdown
import io.github.emilmelgaard.pathwake.ui.common.currentLocale
import io.github.emilmelgaard.pathwake.ui.common.difficultyName
import io.github.emilmelgaard.pathwake.ui.common.firstDayOfWeek
import io.github.emilmelgaard.pathwake.ui.common.formatCountdown
import io.github.emilmelgaard.pathwake.ui.common.formatDate
import io.github.emilmelgaard.pathwake.ui.common.formatDayName
import io.github.emilmelgaard.pathwake.ui.common.formatTime
import io.github.emilmelgaard.pathwake.ui.common.formatWhen
import io.github.emilmelgaard.pathwake.ui.common.orderedWeek
import io.github.emilmelgaard.pathwake.ui.common.soundTitle
import io.github.emilmelgaard.pathwake.ui.ringing.RingingActivity
import io.github.emilmelgaard.pathwake.ui.sound.SoundPickerDialog
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.TextStyle

/** Callbacks of the alarm editor. */
data class AlarmEditorActions(
    val onClose: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onDelete: () -> Unit = {},
    /** Opens the playground with the difficulty with this id. */
    val onTryPuzzle: (String) -> Unit = {},
    val onTest: () -> Unit = {},
    val onTimeChange: (LocalTime) -> Unit = {},
    val onLabelChange: (String) -> Unit = {},
    val onToggleDay: (DayOfWeek) -> Unit = {},
    val onDateChange: (LocalDate?) -> Unit = {},
    val onAddPause: (DateRange) -> Unit = {},
    val onRemovePause: (DateRange) -> Unit = {},
    val onSkipNextChange: (Boolean) -> Unit = {},
    val onDifficultyChange: (String) -> Unit = {},
    val onPuzzleCountChange: (Int) -> Unit = {},
    val onAutoSilenceChange: (AutoSilence) -> Unit = {},
    val onSoundChange: (AlarmSound) -> Unit = {},
    val onVibrateChange: (Boolean) -> Unit = {},
    /** The alarm's own volume in percent ([Alarm.volume]), or null. */
    val onVolumeChange: (Int?) -> Unit = {},
    val onTestVolume: (Boolean) -> Unit = {}
)

/**
 * The device's alarm volume scale, which an alarm's own volume is set on.
 *
 * @property deviceLevel the device's alarm volume, where an alarm's own volume starts.
 * @property testing a sound plays at the alarm's own volume.
 */
data class AlarmVolumeScale(val min: Int = 1, val max: Int = 7, val deviceLevel: Int = 5, val testing: Boolean = false)

@Composable
fun AlarmEditorScreen(
    alarmId: Long,
    onClose: () -> Unit,
    onTryPuzzle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val container = LocalContext.current.appContainer
    val viewModel: AlarmEditorViewModel = viewModel {
        AlarmEditorViewModel(alarmId, container.alarmRepository, container.now) {
            container.settings.get().alarmDefaults.newAlarm()
        }
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messenger = LocalMessenger.current
    val guard = LocalUnsavedChangesGuard.current
    val resources = LocalResources.current

    LaunchedEffect(state.isDirty) { guard.hasUnsavedChanges = state.isDirty }
    DisposableEffect(guard) { onDispose { guard.hasUnsavedChanges = false } }
    LaunchedEffect(state.missing) { if (state.missing) onClose() }
    BackHandler(enabled = state.isDirty) { guard.runOrConfirm(onClose) }

    fun save() = viewModel.save { saved ->
        guard.hasUnsavedChanges = false
        messenger.show(
            saved.timeUntil?.let { resources.getString(R.string.alarm_set, resources.countdown(it)) }
                ?: resources.getString(R.string.alarm_saved)
        )
        onClose()
    }
    val context = LocalContext.current
    // Saves whether or not notifications are allowed; the alarm list explains what is missing.
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        save()
    }

    fun saveAskingPermission() {
        // A ringing alarm needs notifications to show its puzzles: ask once, when the first alarm is saved.
        if (AlarmPermissions.needsNotificationPermission(context) &&
            !container.preferences.notificationPermissionRequested
        ) {
            container.preferences.notificationPermissionRequested = true
            AlarmPermissions.requestNotifications(notificationPermission)
        } else {
            save()
        }
    }

    // The first time an alarm is set with a difficulty that hasn't been solved yet, the user gets to try it first.
    var unsolved by rememberSaveable { mutableStateOf<String?>(null) }
    unsolved?.let { difficulty ->
        UnsolvedDifficultyDialog(
            difficulty = difficulty,
            onTry = {
                unsolved = null
                onTryPuzzle(difficulty)
            },
            onSaveAnyway = {
                unsolved = null
                container.progress.warned(difficulty)
                saveAskingPermission()
            },
            onDismiss = { unsolved = null }
        )
    }

    // Trying the alarm's own volume sets the device's alarm volume while the sound plays.
    val alarmVolume = remember { AlarmVolume(context) }
    val volumePreview = remember { VolumePreview(context, container.soundLibrary) }
    var testingVolume by remember { mutableStateOf(false) }
    var deviceLevel by remember { mutableIntStateOf(alarmVolume.level) }
    fun stopVolumeTest() {
        volumePreview.stop()
        testingVolume = false
    }
    LifecycleResumeEffect(volumePreview) {
        deviceLevel = alarmVolume.level
        onPauseOrDispose { stopVolumeTest() }
    }

    AlarmEditorContent(
        state = state,
        actions = AlarmEditorActions(
            onClose = { guard.runOrConfirm(onClose) },
            onSave = {
                val difficulty = container.settings.current.value.difficulties.find(state.alarm.difficulty)
                if (container.progress.needsWarning(difficulty)) unsolved = difficulty.id else saveAskingPermission()
            },
            onDelete = {
                viewModel.delete { alarm ->
                    guard.hasUnsavedChanges = false
                    messenger.show(resources.getString(R.string.alarm_deleted), resources.getString(R.string.undo)) {
                        container.alarmRepository.restore(alarm)
                    }
                    onClose()
                }
            },
            onTryPuzzle = onTryPuzzle,
            onTest = {
                stopVolumeTest()
                // Tests what is in the editor, saved or not.
                container.testAlarm(state.alarm)
                context.startActivity(RingingActivity.intent(context))
            },
            onTimeChange = viewModel::setTime,
            onLabelChange = viewModel::setLabel,
            onToggleDay = viewModel::toggleDay,
            onDateChange = viewModel::setDate,
            onAddPause = viewModel::addPause,
            onRemovePause = viewModel::removePause,
            onSkipNextChange = viewModel::setSkipNext,
            onDifficultyChange = viewModel::setDifficulty,
            onPuzzleCountChange = viewModel::setPuzzleCount,
            onAutoSilenceChange = viewModel::setAutoSilence,
            onSoundChange = {
                stopVolumeTest()
                viewModel.setSound(it)
            },
            onVibrateChange = viewModel::setVibrate,
            onVolumeChange = { percent ->
                viewModel.setVolume(percent)
                if (percent == null) stopVolumeTest() else volumePreview.setLevel(alarmVolume.levelOf(percent))
            },
            onTestVolume = { test ->
                val percent = state.alarm.volume
                if (test && percent != null) {
                    volumePreview.play(state.alarm.sound, alarmVolume.levelOf(percent))
                    testingVolume = true
                } else {
                    stopVolumeTest()
                }
            }
        ),
        modifier = modifier,
        volumeScale = AlarmVolumeScale(alarmVolume.min, alarmVolume.max, deviceLevel, testingVolume)
    )
}

@Composable
private fun UnsolvedDifficultyDialog(
    difficulty: String,
    onTry: () -> Unit,
    onSaveAnyway: () -> Unit,
    onDismiss: () -> Unit
) {
    val name = difficultyName(difficulty)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.unsolved_title, name)) },
        text = { Text(stringResource(R.string.unsolved_text, name)) },
        confirmButton = { TextButton(onClick = onTry) { Text(stringResource(R.string.try_puzzle)) } },
        dismissButton = { TextButton(onClick = onSaveAnyway) { Text(stringResource(R.string.save_anyway)) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditorContent(
    state: AlarmEditorUiState,
    actions: AlarmEditorActions,
    modifier: Modifier = Modifier,
    volumeScale: AlarmVolumeScale = AlarmVolumeScale()
) {
    val inputModeManager = LocalInputModeManager.current
    Scaffold(
        // The list-detail scaffold moves focus into the detail pane when its layout changes (e.g. when a phone is
        // rotated). On touch screens the editor itself takes that focus; otherwise the label would get it and pop up
        // the keyboard. With a keyboard, focus passes on to the first control as usual.
        modifier = modifier
            .focusProperties { canFocus = inputModeManager.inputMode == InputMode.Touch }
            .focusTarget(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (state.isNew) R.string.new_alarm else R.string.edit_alarm)) },
                navigationIcon = {
                    IconButton(onClick = actions.onClose) {
                        Icon(Icons.Filled.Close, stringResource(R.string.close))
                    }
                },
                actions = {
                    if (!state.isNew) {
                        IconButton(onClick = actions.onDelete) {
                            Icon(Icons.Filled.Delete, stringResource(R.string.delete_alarm))
                        }
                    }
                    TextButton(onClick = actions.onSave, enabled = !state.loading) {
                        Text(stringResource(R.string.save))
                    }
                }
            )
        }
    ) { padding ->
        if (state.loading) {
            Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag(ALARM_EDITOR_TAG),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                Modifier.widthIn(max = 640.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                TimeHeader(state, actions.onTimeChange)
                OutlinedTextField(
                    value = state.alarm.label,
                    onValueChange = { actions.onLabelChange(it.take(MAX_LABEL_LENGTH)) },
                    label = { Text(stringResource(R.string.label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider()
                RepeatSection(state, actions)
                HorizontalDivider()
                PuzzleSection(state.alarm, actions)
                HorizontalDivider()
                RingingSection(state.alarm, volumeScale, actions)
                Spacer(Modifier.padding(bottom = 16.dp))
            }
        }
    }
}

@Composable
private fun TimeHeader(state: AlarmEditorUiState, onTimeChange: (LocalTime) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val time = formatTime(state.alarm.time)
    val changeTime = stringResource(R.string.change_time, time)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = { picking = true },
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.semantics { contentDescription = changeTime }
        ) {
            Text(
                time,
                style = MaterialTheme.typography.displayLarge,
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 12.dp)
            )
        }
        val next = state.next
        val timeUntil = state.timeUntil
        val today = state.today
        Text(
            if (next != null && timeUntil != null && today != null) {
                stringResource(R.string.rings_at, formatWhen(next, today), formatCountdown(timeUntil))
            } else {
                stringResource(R.string.wont_ring)
            },
            style = MaterialTheme.typography.bodyLarge,
            color = if (next == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
    if (picking) {
        TimeDialog(
            initial = state.alarm.time,
            onConfirm = {
                picking = false
                onTimeChange(it)
            },
            onDismiss = { picking = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(initial: LocalTime, onConfirm: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(initial.hour, initial.minute, DateFormat.is24HourFormat(LocalContext.current))
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    var displayMode by remember {
        mutableStateOf(
            if (windowHeight < TimePickerDialogDefaults.MinHeightForTimePicker) {
                TimePickerDisplayMode.Input
            } else {
                TimePickerDisplayMode.Picker
            }
        )
    }
    TimePickerDialog(
        onDismissRequest = onDismiss,
        title = { TimePickerDialogDefaults.Title(displayMode) },
        confirmButton = {
            TextButton(onClick = { onConfirm(LocalTime.of(state.hour, state.minute)) }) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } },
        modeToggleButton = {
            TimePickerDialogDefaults.DisplayModeToggle(
                onDisplayModeChange = {
                    displayMode = if (displayMode == TimePickerDisplayMode.Picker) {
                        TimePickerDisplayMode.Input
                    } else {
                        TimePickerDisplayMode.Picker
                    }
                },
                displayMode = displayMode
            )
        }
    ) {
        if (displayMode == TimePickerDisplayMode.Picker) TimePicker(state) else TimeInput(state)
    }
}

@Composable
private fun RepeatSection(state: AlarmEditorUiState, actions: AlarmEditorActions) {
    val alarm = state.alarm
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.repeat),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() }
        )
        DayToggles(alarm.repeatDays, actions.onToggleDay)
        if (alarm.repeats) {
            PausesRow(alarm.pauses, state.today, actions)
            SkipNextRow(state.skippedDate, actions.onSkipNextChange)
        } else {
            DateRow(alarm.date, state.today, state.next?.toLocalDate(), actions.onDateChange)
        }
    }
}

/** Round day buttons; with large text they become pills and wrap onto more lines. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayToggles(selected: Set<DayOfWeek>, onToggle: (DayOfWeek) -> Unit) {
    val locale = currentLocale()
    val colors = MaterialTheme.colorScheme
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        orderedWeek(firstDayOfWeek()).forEach { day ->
            val checked = day in selected
            val name = day.getDisplayName(TextStyle.FULL, locale)
            Surface(
                checked = checked,
                onCheckedChange = { onToggle(day) },
                shape = RoundedCornerShape(percent = 50),
                color = if (checked) colors.primary else colors.surfaceContainerHighest,
                contentColor = if (checked) colors.onPrimary else colors.onSurfaceVariant,
                modifier = Modifier.defaultMinSize(40.dp, 40.dp).semantics { contentDescription = name }
            ) {
                Box(Modifier.padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
                    Text(formatDayName(day), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateRow(date: LocalDate?, today: LocalDate?, nextDate: LocalDate?, onDateChange: (LocalDate?) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = { picking = true }) {
            Icon(Icons.Filled.DateRange, contentDescription = null)
            Text(
                if (date == null) stringResource(R.string.pick_date) else formatDate(date),
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        if (date != null) {
            IconButton(onClick = { onDateChange(null) }) {
                Icon(Icons.Filled.Clear, stringResource(R.string.clear_date))
            }
        }
    }
    if (picking && today != null) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = (date ?: nextDate ?: today).toUtcMillis(),
            selectableDates = fromDay(today)
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        picking = false
                        onDateChange(state.selectedDateMillis?.toLocalDate())
                    }
                ) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { picking = false }) { Text(stringResource(android.R.string.cancel)) }
            }
        ) {
            DatePicker(state)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PausesRow(pauses: List<DateRange>, today: LocalDate?, actions: AlarmEditorActions) {
    var picking by rememberSaveable { mutableStateOf(false) }
    Column {
        Text(stringResource(R.string.pauses), style = MaterialTheme.typography.titleSmall)
        Text(
            stringResource(R.string.pauses_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pauses.forEach { pause ->
                val text = stringResource(R.string.date_range, formatDate(pause.start), formatDate(pause.end))
                val remove = stringResource(R.string.remove_pause, text)
                InputChip(
                    selected = false,
                    onClick = { actions.onRemovePause(pause) },
                    label = { Text(text) },
                    trailingIcon = { Icon(Icons.Filled.Close, contentDescription = null, Modifier.size(18.dp)) },
                    modifier = Modifier.semantics { contentDescription = remove }
                )
            }
            TextButton(onClick = { picking = true }) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text(stringResource(R.string.add_pause), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
    if (picking && today != null) {
        val state = rememberDateRangePickerState(selectableDates = fromDay(today))
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        picking = false
                        val start = state.selectedStartDateMillis?.toLocalDate()
                        if (start != null) {
                            actions.onAddPause(DateRange(start, state.selectedEndDateMillis?.toLocalDate() ?: start))
                        }
                    },
                    enabled = state.selectedStartDateMillis != null
                ) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { picking = false }) { Text(stringResource(android.R.string.cancel)) }
            }
        ) {
            DateRangePicker(
                state,
                title = { Text(stringResource(R.string.add_pause), Modifier.padding(start = 24.dp, top = 16.dp)) },
                showModeToggle = false,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SkipNextRow(skippedDate: LocalDate?, onSkipNextChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.skip_next), style = MaterialTheme.typography.titleSmall)
            if (skippedDate != null) {
                Text(
                    stringResource(R.string.skipping_on, formatDate(skippedDate)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        val description = stringResource(R.string.skip_next)
        Switch(
            checked = skippedDate != null,
            onCheckedChange = onSkipNextChange,
            modifier = Modifier.semantics { contentDescription = description }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PuzzleSection(alarm: Alarm, actions: AlarmEditorActions) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.puzzles_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() }
        )
        Text(stringResource(R.string.difficulty), style = MaterialTheme.typography.titleSmall)
        DifficultyChips(alarm.difficulty, actions.onDifficultyChange)
        PuzzleCountRow(alarm.puzzleCount, Alarm.MAX_PUZZLES, actions.onPuzzleCountChange)
        OutlinedButton(onClick = { actions.onTryPuzzle(alarm.difficulty) }) {
            Icon(painterResource(R.drawable.ic_puzzle), contentDescription = null, Modifier.size(18.dp))
            Text(stringResource(R.string.try_puzzle), modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
private fun RingingSection(alarm: Alarm, scale: AlarmVolumeScale, actions: AlarmEditorActions) {
    var picking by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.ringing_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() }
        )
        ValueRow(stringResource(R.string.sound), soundTitle(alarm.sound), onClick = { picking = true })
        SwitchRow(
            title = stringResource(R.string.own_volume),
            description = stringResource(if (alarm.volume == null) R.string.own_volume_off else R.string.own_volume_on),
            checked = alarm.volume != null,
            onCheckedChange = { on ->
                actions.onVolumeChange(if (on) AlarmVolume.percentOf(scale.deviceLevel, scale.min, scale.max) else null)
            }
        )
        alarm.volume?.let { percent ->
            VolumeSlider(
                VolumeState(AlarmVolume.levelOf(percent, scale.min, scale.max), scale.min, scale.max),
                scale.testing,
                onLevelChange = { actions.onVolumeChange(AlarmVolume.percentOf(it, scale.min, scale.max)) },
                onTest = actions.onTestVolume
            )
        }
        SwitchRow(stringResource(R.string.vibrate), alarm.vibrate, actions.onVibrateChange)
        ChoiceField(
            label = stringResource(R.string.auto_silence),
            value = alarm.autoSilence,
            choices = AutoSilence.CHOICES,
            text = { autoSilenceText(it) },
            onChange = actions.onAutoSilenceChange,
            supportingText = stringResource(R.string.auto_silence_hint),
            modifier = Modifier.fillMaxWidth().testTag(AUTO_SILENCE_TAG)
        )
        OutlinedButton(onClick = actions.onTest) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, Modifier.size(18.dp))
            Text(stringResource(R.string.test_alarm_action), modifier = Modifier.padding(start = 8.dp))
        }
    }
    if (picking) {
        SoundPickerDialog(
            current = alarm.sound,
            onDismiss = { picking = false },
            onPick = {
                picking = false
                actions.onSoundChange(it)
            }
        )
    }
}

private fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

/** Date pickers work with UTC midnight; only [today] and later can be picked. */
@OptIn(ExperimentalMaterial3Api::class)
private fun fromDay(today: LocalDate) = object : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long) = !utcTimeMillis.toLocalDate().isBefore(today)

    override fun isSelectableYear(year: Int) = year >= today.year
}

private const val MAX_LABEL_LENGTH = 60
internal const val ALARM_EDITOR_TAG = "alarmEditor"
internal const val AUTO_SILENCE_TAG = "autoSilence"
