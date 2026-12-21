package io.github.emilmelgaard.pathwake.ui.difficulties

import android.content.res.Resources
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.emilmelgaard.pathwake.R
import io.github.emilmelgaard.pathwake.appContainer
import io.github.emilmelgaard.pathwake.puzzle.Generator
import io.github.emilmelgaard.pathwake.puzzle.Preset
import io.github.emilmelgaard.pathwake.puzzle.PuzzleRecipe
import io.github.emilmelgaard.pathwake.settings.Difficulty
import io.github.emilmelgaard.pathwake.settings.missingPresets
import io.github.emilmelgaard.pathwake.settings.replacementFor
import io.github.emilmelgaard.pathwake.ui.common.bleed
import io.github.emilmelgaard.pathwake.ui.common.difficultyName
import io.github.emilmelgaard.pathwake.ui.common.presetName
import io.github.emilmelgaard.pathwake.ui.theme.PathwakeTheme

/** Callbacks of the difficulties screen. Difficulties are given by id. */
data class DifficultiesActions(
    val onBack: () -> Unit = {},
    val onMove: (String, Int) -> Unit = { _, _ -> },
    /** A new name; null gives a built-in difficulty its own name back. */
    val onRename: (String, String?) -> Unit = { _, _ -> },
    /** Copies a difficulty under the given name. */
    val onCopy: (String, String) -> Unit = { _, _ -> },
    val onDelete: (String) -> Unit = {},
    val onAddBack: (Preset) -> Unit = {},
    val onRestoreDefaults: () -> Unit = {},
    val onTryPuzzle: (String) -> Unit = {},
    val onEdit: (String) -> Unit = {}
)

@Composable
fun DifficultiesScreen(
    onBack: () -> Unit,
    onTryPuzzle: (String) -> Unit,
    onEdit: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val container = LocalContext.current.appContainer
    val viewModel: DifficultiesViewModel = viewModel {
        DifficultiesViewModel(
            container.settings.settings,
            container.settings::update,
            container.alarmRepository,
            container.scope
        )
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DifficultiesContent(
        state,
        DifficultiesActions(
            onBack = onBack,
            onMove = viewModel::move,
            onRename = viewModel::rename,
            onCopy = viewModel::copy,
            onDelete = viewModel::delete,
            onAddBack = viewModel::addBack,
            onRestoreDefaults = viewModel::restoreDefaults,
            onTryPuzzle = onTryPuzzle,
            onEdit = onEdit
        ),
        modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DifficultiesContent(state: DifficultiesUiState, actions: DifficultiesActions, modifier: Modifier = Modifier) {
    var renaming by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    var restoring by rememberSaveable { mutableStateOf(false) }
    val difficulties = state.difficulties
    val names = difficulties.associate { it.id to difficultyName(it) }
    val resources = LocalResources.current

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.difficulties)) },
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = {
                    Menu(stringResource(R.string.more_options)) { close ->
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.restore_defaults)) },
                            onClick = {
                                close()
                                restoring = true
                            }
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag(DIFFICULTIES_TAG),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.difficulties_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                difficulties.forEachIndexed { index, difficulty ->
                    DifficultyRow(
                        name = names.getValue(difficulty.id),
                        summary = summary(
                            difficulty.recipe,
                            state.alarmCounts[difficulty.id] ?: 0,
                            changed = difficulty.preset != null && difficulty.customRecipe != null
                        ),
                        canMoveUp = index > 0,
                        canMoveDown = index < difficulties.lastIndex,
                        canDelete = difficulties.size > 1,
                        onMove = { actions.onMove(difficulty.id, it) },
                        onTryPuzzle = { actions.onTryPuzzle(difficulty.id) },
                        onEdit = if (difficulty.isStraightLine) null else ({ actions.onEdit(difficulty.id) }),
                        onRename = { renaming = difficulty.id },
                        onCopy = {
                            actions.onCopy(
                                difficulty.id,
                                copyName(resources, names.getValue(difficulty.id), names.values)
                            )
                        },
                        onDelete = { deleting = difficulty.id }
                    )
                }
                val missing = difficulties.missingPresets()
                if (missing.isNotEmpty()) {
                    Text(
                        stringResource(R.string.deleted_difficulties),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 16.dp).semantics { heading() }
                    )
                    missing.forEach { preset ->
                        ListItem(
                            headlineContent = { Text(presetName(preset)) },
                            supportingContent = { Text(summary(preset.recipe, 0)) },
                            trailingContent = {
                                TextButton(onClick = { actions.onAddBack(preset) }) {
                                    Text(stringResource(R.string.add_back))
                                }
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.bleed()
                        )
                    }
                }
            }
        }
    }

    renaming?.let { id ->
        val difficulty = difficulties.firstOrNull { it.id == id }
        if (difficulty == null) {
            renaming = null
        } else {
            val ownName = difficulty.preset?.let { presetName(it) }
            RenameDialog(
                current = names.getValue(id),
                taken = names.filterKeys { it != id }.values.map { it.lowercase() }.toSet(),
                onRename = { name ->
                    renaming = null
                    actions.onRename(id, name.takeIf { it != ownName })
                },
                onDismiss = { renaming = null }
            )
        }
    }
    deleting?.let { id ->
        val replacement = difficulties.replacementFor(id)
        if (replacement == null) {
            deleting = null
        } else {
            DeleteDialog(
                name = names.getValue(id),
                replacement = names.getValue(replacement.id),
                alarms = state.alarmCounts[id] ?: 0,
                isDefault = state.defaultDifficulty == id,
                onDelete = {
                    deleting = null
                    actions.onDelete(id)
                },
                onDismiss = { deleting = null }
            )
        }
    }
    if (restoring) {
        AlertDialog(
            onDismissRequest = { restoring = false },
            title = { Text(stringResource(R.string.restore_defaults_title)) },
            text = { Text(stringResource(R.string.restore_defaults_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        restoring = false
                        actions.onRestoreDefaults()
                    }
                ) { Text(stringResource(R.string.restore)) }
            },
            dismissButton = { TextButton(onClick = { restoring = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

@Composable
private fun DifficultyRow(
    name: String,
    summary: String,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canDelete: Boolean,
    onMove: (Int) -> Unit,
    onTryPuzzle: () -> Unit,
    /** Null for difficulties that can't be edited (a straight line). */
    onEdit: (() -> Unit)?,
    onRename: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    ListItem(
        headlineContent = { Text(name) },
        supportingContent = { Text(summary) },
        trailingContent = {
            Row {
                IconButton(onClick = { onMove(-1) }, enabled = canMoveUp) {
                    Icon(Icons.Filled.KeyboardArrowUp, stringResource(R.string.move_up, name))
                }
                IconButton(onClick = { onMove(1) }, enabled = canMoveDown) {
                    Icon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.move_down, name))
                }
                Menu(stringResource(R.string.difficulty_options, name)) { close ->
                    if (onEdit != null) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.edit)) }, onClick = {
                            close()
                            onEdit()
                        })
                    }
                    DropdownMenuItem(text = { Text(stringResource(R.string.try_puzzle)) }, onClick = {
                        close()
                        onTryPuzzle()
                    })
                    DropdownMenuItem(text = { Text(stringResource(R.string.rename)) }, onClick = {
                        close()
                        onRename()
                    })
                    DropdownMenuItem(text = { Text(stringResource(R.string.copy)) }, onClick = {
                        close()
                        onCopy()
                    })
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.delete)) },
                        onClick = {
                            close()
                            onDelete()
                        },
                        enabled = canDelete
                    )
                }
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.bleed().then(if (onEdit != null) Modifier.clickable(onClick = onEdit) else Modifier)
    )
}

/** A "more" button with a menu; [items] get a function that closes it. */
@Composable
internal fun Menu(description: String, items: @Composable (close: () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Filled.MoreVert, description) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) { items { open = false } }
    }
}

@Composable
private fun RenameDialog(current: String, taken: Set<String>, onRename: (String) -> Unit, onDismiss: () -> Unit) {
    // Starts with the name selected, so typing replaces it.
    var name by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(current, TextRange(0, current.length)))
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(focus) { focus.requestFocus() }
    val trimmed = name.text.trim()
    val isTaken = trimmed.lowercase() in taken
    val valid = trimmed.isNotEmpty() && !isTaken
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rename_difficulty)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.text.length <= MAX_NAME_LENGTH) name = it },
                label = { Text(stringResource(R.string.name)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { if (valid) onRename(trimmed) }),
                isError = isTaken,
                supportingText = if (isTaken) {
                    { Text(stringResource(R.string.name_taken)) }
                } else {
                    null
                },
                modifier = Modifier.focusRequester(focus).testTag(NAME_FIELD_TAG)
            )
        },
        confirmButton = {
            TextButton(onClick = { onRename(trimmed) }, enabled = valid) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun DeleteDialog(
    name: String,
    replacement: String,
    alarms: Int,
    isDefault: Boolean,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val usage = if (alarms > 0) {
        pluralStringResource(R.plurals.delete_difficulty_alarms, alarms, alarms, replacement)
    } else {
        stringResource(R.string.delete_difficulty_unused)
    }
    val default = if (isDefault) " " + stringResource(R.string.delete_difficulty_default, replacement) else ""
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_difficulty_title, name)) },
        text = { Text(usage + default) },
        confirmButton = { TextButton(onClick = onDelete) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

/** "Changed · 5 × 4–5 · 2 kinds of symbols · 3 alarms". */
@Composable
private fun summary(recipe: PuzzleRecipe, alarms: Int, changed: Boolean = false): String {
    val description = when (recipe) {
        PuzzleRecipe.StraightLine -> stringResource(R.string.difficulty_straight_line)

        is PuzzleRecipe.Generated -> {
            val size = stringResource(
                R.string.difficulty_size,
                range(recipe.minWidth, recipe.maxWidth),
                range(recipe.minHeight, recipe.maxHeight)
            )
            val count = range(recipe.minKinds, recipe.maxKinds)
            val kinds = pluralStringResource(R.plurals.difficulty_kinds, recipe.maxKinds, count)
            val anyAdvanced = Generator.ADVANCED_MECHANICS.any { (recipe.kinds[it] ?: 0f) > 0f }
            val withAdvanced = when {
                !anyAdvanced || recipe.maxAdvanced <= 0 || recipe.advancedChance <= 0f -> kinds
                recipe.advancedChance >= 1f -> stringResource(R.string.difficulty_with_advanced, kinds)
                else -> stringResource(R.string.difficulty_sometimes_advanced, kinds)
            }
            stringResource(R.string.difficulty_summary, size, withAdvanced)
        }
    }
    val parts = listOfNotNull(
        stringResource(R.string.difficulty_changed).takeIf { changed },
        description,
        pluralStringResource(R.plurals.alarm_count, alarms, alarms).takeIf { alarms > 0 }
    )
    return parts.reduce { a, b -> stringResource(R.string.difficulty_summary, a, b) }
}

private fun range(min: Int, max: Int) = if (min >= max) "$max" else "$min–$max"

/** "Hard (copy)", or "Hard (copy 2)" and so on if that name is taken. */
private fun copyName(resources: Resources, name: String, taken: Collection<String>): String {
    val lowercase = taken.map { it.lowercase() }.toSet()
    return (1..taken.size + 1).asSequence()
        .map { n ->
            if (n == 1) {
                resources.getString(R.string.copy_name, name)
            } else {
                resources.getString(R.string.copy_name_numbered, name, n)
            }
        }
        .first { it.lowercase() !in lowercase }
}

private const val MAX_NAME_LENGTH = 40
internal const val DIFFICULTIES_TAG = "difficulties"
internal const val NAME_FIELD_TAG = "difficultyName"

@Preview(showBackground = true, widthDp = 411, heightDp = 891)
@Composable
private fun DifficultiesPreview() {
    PathwakeTheme {
        val difficulties = listOf(
            Difficulty(Preset.EASY.name),
            Difficulty(Preset.MEDIUM.name, name = "Morning"),
            Difficulty(Preset.HARD.name)
        )
        DifficultiesContent(
            DifficultiesUiState(difficulties, alarmCounts = mapOf(Preset.MEDIUM.name to 2)),
            DifficultiesActions()
        )
    }
}
