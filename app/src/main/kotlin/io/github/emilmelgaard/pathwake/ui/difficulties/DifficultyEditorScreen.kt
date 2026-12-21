package io.github.emilmelgaard.pathwake.ui.difficulties

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.emilmelgaard.pathwake.R
import io.github.emilmelgaard.pathwake.appContainer
import io.github.emilmelgaard.pathwake.puzzle.Generator
import io.github.emilmelgaard.pathwake.puzzle.Mechanic
import io.github.emilmelgaard.pathwake.puzzle.Preset
import io.github.emilmelgaard.pathwake.puzzle.PuzzleRecipe
import io.github.emilmelgaard.pathwake.settings.Difficulty
import io.github.emilmelgaard.pathwake.ui.common.LocalUnsavedChangesGuard
import io.github.emilmelgaard.pathwake.ui.common.currentLocale
import io.github.emilmelgaard.pathwake.ui.common.difficultyName
import io.github.emilmelgaard.pathwake.ui.common.mechanicName
import io.github.emilmelgaard.pathwake.ui.puzzle.MechanicIcon
import io.github.emilmelgaard.pathwake.ui.puzzle.PuzzlePanel
import io.github.emilmelgaard.pathwake.ui.settings.SectionTitle
import io.github.emilmelgaard.pathwake.ui.theme.PathwakeTheme
import kotlin.math.roundToInt

/** Callbacks of the difficulty editor. */
data class DifficultyEditorActions(
    val onClose: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onEdit: ((PuzzleRecipe.Generated) -> PuzzleRecipe.Generated) -> Unit = {},
    val onResetToBuiltIn: () -> Unit = {},
    val onNewPuzzle: () -> Unit = {}
)

@Composable
fun DifficultyEditorScreen(id: String, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val container = LocalContext.current.appContainer
    val viewModel: DifficultyEditorViewModel = viewModel {
        DifficultyEditorViewModel(id, container.settings.settings, container.settings::update, container.scope)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by container.settings.current.collectAsStateWithLifecycle()
    val guard = LocalUnsavedChangesGuard.current

    LaunchedEffect(state.isDirty) { guard.hasUnsavedChanges = state.isDirty }
    DisposableEffect(guard) { onDispose { guard.hasUnsavedChanges = false } }
    LaunchedEffect(state.missing) { if (state.missing) onClose() }
    BackHandler(enabled = state.isDirty) { guard.runOrConfirm(onClose) }

    DifficultyEditorContent(
        state,
        DifficultyEditorActions(
            onClose = { guard.runOrConfirm(onClose) },
            onSave = {
                viewModel.save {}
                guard.hasUnsavedChanges = false
                onClose()
            },
            onEdit = viewModel::edit,
            onResetToBuiltIn = viewModel::resetToBuiltIn,
            onNewPuzzle = viewModel::newPuzzle
        ),
        modifier,
        colorMarks = settings.colorMarks
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DifficultyEditorContent(
    state: DifficultyEditorUiState,
    actions: DifficultyEditorActions,
    modifier: Modifier = Modifier,
    colorMarks: Boolean = false
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        state.difficulty?.let {
                            stringResource(R.string.edit_difficulty, difficultyName(it))
                        }.orEmpty()
                    )
                },
                navigationIcon = {
                    IconButton(onClick = actions.onClose) {
                        Icon(Icons.Filled.Close, stringResource(R.string.close))
                    }
                },
                actions = {
                    TextButton(onClick = actions.onSave, enabled = state.isDirty) {
                        Text(stringResource(R.string.save))
                    }
                    if (state.difficulty?.preset != null) {
                        Menu(stringResource(R.string.more_options)) { close ->
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.reset_to_built_in)) },
                                onClick = {
                                    close()
                                    actions.onResetToBuiltIn()
                                },
                                enabled = state.builtIn != null
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        val recipe = state.recipe ?: return@Scaffold
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
            if (maxWidth > maxHeight && maxWidth >= 600.dp) {
                Row(Modifier.fillMaxSize()) {
                    RecipeSettings(
                        recipe,
                        state.disabledMechanics,
                        actions.onEdit,
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                            .testTag(RECIPE_TAG)
                    )
                    SamplePuzzle(state, colorMarks, actions.onNewPuzzle, Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag(RECIPE_TAG),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SamplePuzzle(state, colorMarks, actions.onNewPuzzle, Modifier.fillMaxWidth().height(380.dp))
                    RecipeSettings(
                        recipe,
                        state.disabledMechanics,
                        actions.onEdit,
                        Modifier.widthIn(max = 640.dp).fillMaxWidth()
                    )
                }
            }
        }
    }
}

/** A puzzle made from the recipe, which can be solved, and what sample puzzles showed. */
@Composable
private fun SamplePuzzle(
    state: DifficultyEditorUiState,
    colorMarks: Boolean,
    onNewPuzzle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(stringResource(R.string.sample_puzzle), style = MaterialTheme.typography.titleSmall)
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val generated = state.preview
            if (generated == null) {
                CircularProgressIndicator()
            } else {
                key(generated) {
                    PuzzlePanel(
                        puzzle = generated.puzzle,
                        onSolved = {},
                        colorMarks = colorMarks,
                        modifier = Modifier.fillMaxSize().testTag(SAMPLE_TAG)
                    )
                }
            }
        }
        CheckText(state.check)
        OutlinedButton(onClick = onNewPuzzle) { Text(stringResource(R.string.new_puzzle)) }
    }
}

@Composable
private fun CheckText(check: RecipeCheck?) {
    val seconds = check?.let { String.format(currentLocale(), "%.1f", it.slowestMillis / 1000.0) }
    val (text, warning) = when {
        check == null -> stringResource(R.string.checking_recipe) to false
        check.fallbacks > 0 -> stringResource(R.string.check_fallback) to true
        check.slowestMillis > SLOW_MILLIS -> stringResource(R.string.check_slow, seconds.orEmpty()) to true
        else -> stringResource(R.string.check_ok, seconds.orEmpty()) to false
    }
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = if (warning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.testTag(CHECK_TAG)
    )
}

@Composable
private fun RecipeSettings(
    recipe: PuzzleRecipe.Generated,
    disabled: Set<Mechanic>,
    onEdit: ((PuzzleRecipe.Generated) -> PuzzleRecipe.Generated) -> Unit,
    modifier: Modifier = Modifier
) {
    var more by rememberSaveable { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionTitle(stringResource(R.string.difficulty_size_title))
        RangeRow(stringResource(R.string.width), recipe.minWidth..recipe.maxWidth, RecipeLimits.SIZE) { r ->
            onEdit { it.copy(minWidth = r.first, maxWidth = r.last) }
        }
        RangeRow(stringResource(R.string.height), recipe.minHeight..recipe.maxHeight, RecipeLimits.SIZE) { r ->
            onEdit { it.copy(minHeight = r.first, maxHeight = r.last) }
        }

        SectionTitle(stringResource(R.string.puzzle_symbols_basic))
        val basicOn = recipe.basicKinds()
        Generator.BASIC_MECHANICS.forEach { mechanic ->
            LevelRow(
                mechanic,
                recipe.level(mechanic),
                offEnabled = basicOn != listOf(mechanic),
                turnedOff = mechanic in disabled
            ) { level -> onEdit { it.withLevel(mechanic, level) } }
        }
        RangeRow(stringResource(R.string.kinds_per_puzzle), recipe.minKinds..recipe.maxKinds, RecipeLimits.KINDS) { r ->
            onEdit { it.copy(minKinds = r.first, maxKinds = r.last) }
        }

        SectionTitle(stringResource(R.string.puzzle_symbols_advanced))
        Generator.ADVANCED_MECHANICS.forEach { mechanic ->
            LevelRow(mechanic, recipe.level(mechanic), offEnabled = true, turnedOff = mechanic in disabled) { level ->
                onEdit { it.withLevel(mechanic, level) }
            }
        }
        val anyAdvanced = Generator.ADVANCED_MECHANICS.any { recipe.level(it) != KindLevel.OFF }
        PercentRow(stringResource(R.string.puzzles_with_them), recipe.advancedChance, enabled = anyAdvanced) { p ->
            onEdit { it.copy(advancedChance = p) }
        }
        RangeRow(
            stringResource(R.string.kinds_per_puzzle),
            recipe.minAdvanced..recipe.maxAdvanced,
            RecipeLimits.ADVANCED_KINDS,
            enabled = anyAdvanced && recipe.advancedChance > 0f
        ) { r -> onEdit { it.copy(minAdvanced = r.first, maxAdvanced = r.last) } }

        SectionTitle(stringResource(R.string.solutions_title))
        NumberRow(
            stringResource(R.string.max_solutions),
            recipe.maxSolutions,
            RecipeLimits.SOLUTIONS,
            valueText = { pluralStringResource(R.plurals.solution_count, it, it) }
        ) { n -> onEdit { it.copy(maxSolutions = n) } }

        TextButton(onClick = { more = !more }, modifier = Modifier.padding(top = 8.dp)) {
            Text(stringResource(if (more) R.string.fewer_settings else R.string.more_settings))
            Icon(if (more) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null)
        }
        if (more) MoreSettings(recipe, onEdit)
    }
}

@Composable
private fun MoreSettings(
    recipe: PuzzleRecipe.Generated,
    onEdit: ((PuzzleRecipe.Generated) -> PuzzleRecipe.Generated) -> Unit
) {
    SectionTitle(stringResource(R.string.puzzle_symbols_layout))
    PercentRow(stringResource(R.string.gap_chance), recipe.gapChance) { p -> onEdit { it.copy(gapChance = p) } }
    PercentRow(stringResource(R.string.multiple_starts_chance), recipe.multipleStartsChance) { p ->
        onEdit { it.copy(multipleStartsChance = p) }
    }
    PercentRow(stringResource(R.string.symmetry_chance), recipe.symmetryChance) { p ->
        onEdit { it.copy(symmetryChance = p) }
    }
    NumberRow(
        stringResource(R.string.line_length),
        (recipe.minPathFraction * 100).roundToInt(),
        RecipeLimits.LINE_LENGTH,
        step = 5,
        description = stringResource(R.string.line_length_hint),
        valueText = { stringResource(R.string.percent, it) }
    ) { n -> onEdit { it.copy(minPathFraction = n / 100f) } }

    SectionTitle(stringResource(R.string.limits))
    NumberRow(
        stringResource(R.string.initial_symbols),
        recipe.initialSymbols,
        0..recipe.maxSymbols,
        description = stringResource(R.string.initial_symbols_hint)
    ) { n -> onEdit { it.copy(initialSymbols = n) } }
    NumberRow(stringResource(R.string.max_symbols), recipe.maxSymbols, RecipeLimits.MAX_SYMBOLS) { n ->
        onEdit { it.copy(maxSymbols = n) }
    }
    NumberRow(stringResource(R.string.max_dots), recipe.maxDots, RecipeLimits.MAX_DOTS) { n ->
        onEdit { it.copy(maxDots = n) }
    }
    NumberRow(stringResource(R.string.max_gaps), recipe.maxGaps, RecipeLimits.MAX_GAPS) { n ->
        onEdit { it.copy(maxGaps = n) }
    }
    RangeRow(
        stringResource(R.string.square_colors),
        recipe.minSquareColors..recipe.maxSquareColors,
        RecipeLimits.SQUARE_COLORS
    ) { r -> onEdit { it.copy(minSquareColors = r.first, maxSquareColors = r.last) } }
    PercentRow(stringResource(R.string.rotatable_blocks), recipe.rotatableChance) { p ->
        onEdit { it.copy(rotatableChance = p) }
    }
    NumberRow(
        stringResource(R.string.largest_block_area),
        recipe.maxTetrisRegion,
        RecipeLimits.TETRIS_REGION,
        valueText = { pluralStringResource(R.plurals.cells, it, it) }
    ) { n -> onEdit { it.copy(maxTetrisRegion = n) } }
}

/** A kind of symbol with buttons for how often puzzles have it. */
@Composable
private fun LevelRow(
    mechanic: Mechanic,
    level: KindLevel,
    offEnabled: Boolean,
    turnedOff: Boolean,
    onLevel: (KindLevel) -> Unit
) {
    val name = mechanicName(mechanic)
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        MechanicIcon(mechanic, Modifier.size(40.dp))
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(name, style = MaterialTheme.typography.bodyLarge)
            if (turnedOff) {
                Text(
                    stringResource(R.string.turned_off_in_settings),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            LevelChoice(stringResource(R.string.how_often, name), level, offEnabled, onLevel)
        }
    }
}

/** Segmented buttons for the levels, or chips that wrap onto more lines when large text doesn't fit in them. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LevelChoice(description: String, level: KindLevel, offEnabled: Boolean, onLevel: (KindLevel) -> Unit) {
    val labels = KindLevel.entries.map { levelName(it) }
    val style = MaterialTheme.typography.labelLarge
    val measurer = rememberTextMeasurer()
    val widest = remember(labels, style, measurer) { labels.maxOf { measurer.measure(it, style).size.width } }
    val widestDp = with(LocalDensity.current) { widest.toDp() }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val described = Modifier.fillMaxWidth().semantics { contentDescription = description }
        // The buttons share the width, overlapping by their borders.
        val buttonWidth = (maxWidth + SegmentedButtonDefaults.BorderWidth * (labels.size - 1)) / labels.size
        if (widestDp + SEGMENT_PADDING * 2 + SegmentedButtonDefaults.BorderWidth * 2 <= buttonWidth) {
            SingleChoiceSegmentedButtonRow(described) {
                KindLevel.entries.forEachIndexed { index, option ->
                    SegmentedButton(
                        selected = option == level,
                        onClick = { onLevel(option) },
                        shape = SegmentedButtonDefaults.itemShape(index, KindLevel.entries.size),
                        enabled = option != KindLevel.OFF || offEnabled,
                        contentPadding = PaddingValues(horizontal = SEGMENT_PADDING),
                        icon = {},
                        label = { Text(labels[index], maxLines = 1) }
                    )
                }
            }
        } else {
            FlowRow(described.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KindLevel.entries.forEachIndexed { index, option ->
                    FilterChip(
                        selected = option == level,
                        onClick = { onLevel(option) },
                        label = { Text(labels[index]) },
                        enabled = option != KindLevel.OFF || offEnabled,
                        modifier = Modifier.semantics { role = Role.RadioButton }
                    )
                }
            }
        }
    }
}

@Composable
private fun levelName(level: KindLevel) = stringResource(
    when (level) {
        KindLevel.OFF -> R.string.level_off
        KindLevel.RARELY -> R.string.level_rarely
        KindLevel.NORMALLY -> R.string.level_normally
        KindLevel.OFTEN -> R.string.level_often
    }
)

@Composable
private fun PercentRow(label: String, chance: Float, enabled: Boolean = true, onChange: (Float) -> Unit) = NumberRow(
    label,
    (chance * 100).roundToInt(),
    0..100,
    step = 10,
    enabled = enabled,
    valueText = { stringResource(R.string.percent, it) }
) { onChange(it / 100f) }

@Composable
private fun NumberRow(
    label: String,
    value: Int,
    limits: IntRange,
    step: Int = 1,
    enabled: Boolean = true,
    description: String? = null,
    valueText: @Composable (Int) -> String = { "$it" },
    onChange: (Int) -> Unit
) {
    val text = valueText(value)
    SettingRow(label, text, description) {
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(snap(it, limits, step)) },
            valueRange = limits.first.toFloat()..limits.last.toFloat().coerceAtLeast(limits.first + 1f),
            steps = ticks((limits.last - limits.first) / step),
            enabled = enabled && limits.last > limits.first,
            modifier = Modifier.semantics {
                contentDescription = label
                stateDescription = text
            }
        )
    }
}

@Composable
private fun RangeRow(
    label: String,
    range: IntRange,
    limits: IntRange,
    enabled: Boolean = true,
    onChange: (IntRange) -> Unit
) {
    val text = if (range.first == range.last) {
        "${range.first}"
    } else {
        stringResource(R.string.number_range, range.first, range.last)
    }
    SettingRow(label, text) {
        RangeSlider(
            value = range.first.toFloat()..range.last.toFloat(),
            onValueChange = { onChange(snap(it.start, limits, 1)..snap(it.endInclusive, limits, 1)) },
            valueRange = limits.first.toFloat()..limits.last.toFloat(),
            steps = ticks(limits.last - limits.first),
            enabled = enabled,
            modifier = Modifier.semantics {
                contentDescription = label
                stateDescription = text
            }
        )
    }
}

@Composable
private fun SettingRow(label: String, value: String, description: String? = null, control: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
        }
        if (description != null) {
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        control()
    }
}

/** Tick marks between the ends of a slider with [values] + 1 values; none if there would be too many to see. */
private fun ticks(values: Int) = if (values > MAX_TICKS) 0 else (values - 1).coerceAtLeast(0)

private fun snap(value: Float, limits: IntRange, step: Int): Int =
    (limits.first + ((value - limits.first) / step).roundToInt() * step).coerceIn(limits)

/** Making a puzzle takes long enough that a ringing alarm noticeably waits for it. */
private const val SLOW_MILLIS = 2_000L

/** Space on each side of a level's label, less than segmented buttons have by default to fit more text. */
private val SEGMENT_PADDING = 8.dp
private const val MAX_TICKS = 12
internal const val RECIPE_TAG = "recipe"
internal const val SAMPLE_TAG = "samplePuzzle"
internal const val CHECK_TAG = "recipeCheck"

@Preview(showBackground = true, widthDp = 411, heightDp = 1400)
@Composable
private fun DifficultyEditorPreview() {
    PathwakeTheme {
        val recipe = (Preset.HARD.recipe as PuzzleRecipe.Generated).sanitized()
        DifficultyEditorContent(
            DifficultyEditorUiState(
                difficulty = Difficulty(Preset.HARD.name),
                recipe = recipe,
                saved = recipe,
                check = RecipeCheck(5, 400, 0)
            ),
            DifficultyEditorActions()
        )
    }
}
