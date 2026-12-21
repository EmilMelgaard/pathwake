package io.github.emilmelgaard.pathwake.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.emilmelgaard.pathwake.R
import io.github.emilmelgaard.pathwake.appContainer
import io.github.emilmelgaard.pathwake.puzzle.Generator
import io.github.emilmelgaard.pathwake.puzzle.Mechanic
import io.github.emilmelgaard.pathwake.settings.Settings
import io.github.emilmelgaard.pathwake.ui.common.LISTED_BASIC_MECHANICS
import io.github.emilmelgaard.pathwake.ui.common.SwitchRow
import io.github.emilmelgaard.pathwake.ui.common.mechanicName
import io.github.emilmelgaard.pathwake.ui.common.mechanicNames
import io.github.emilmelgaard.pathwake.ui.puzzle.MechanicIcon
import io.github.emilmelgaard.pathwake.ui.theme.PathwakeTheme
import kotlinx.coroutines.launch

/** Turns puzzle kinds on and off for all puzzles. */
@Composable
fun PuzzleSymbolsScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val container = LocalContext.current.appContainer
    val settings by container.settings.current.collectAsStateWithLifecycle()
    PuzzleSymbolsContent(
        disabled = settings.disabledMechanics,
        onBack = onBack,
        onToggle = { mechanic, on ->
            container.scope.launch { container.settings.update { it.withMechanic(mechanic, on) } }
        },
        modifier = modifier
    )
}

/** [mechanic] turned on or off, unless that would leave no basic symbol. */
internal fun Settings.withMechanic(mechanic: Mechanic, on: Boolean): Settings = copy(
    disabledMechanics = Settings.allowedDisabled(
        if (on) disabledMechanics - mechanic else disabledMechanics + mechanic
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PuzzleSymbolsContent(
    disabled: Set<Mechanic>,
    onBack: () -> Unit,
    onToggle: (Mechanic, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.puzzle_symbols)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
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
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.puzzle_symbols_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val basicOn = Generator.BASIC_MECHANICS.filter { it !in disabled }
                val advancedOn = Generator.ADVANCED_MECHANICS.filter { it !in disabled && it.isAvailable(disabled) }
                if (basicOn.size < 3 || advancedOn.size < 2) {
                    Text(
                        stringResource(R.string.puzzle_symbols_few),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                SectionTitle(stringResource(R.string.puzzle_symbols_basic))
                LISTED_BASIC_MECHANICS.forEach { mechanic ->
                    val last = basicOn == listOf(mechanic)
                    MechanicRow(
                        mechanic,
                        on = mechanic !in disabled,
                        onToggle = onToggle,
                        enabled = !last,
                        note = if (last) stringResource(R.string.puzzle_symbols_last) else null
                    )
                }
                SectionTitle(stringResource(R.string.puzzle_symbols_advanced))
                Generator.ADVANCED_MECHANICS.forEach { mechanic ->
                    val available = mechanic.isAvailable(disabled)
                    MechanicRow(
                        mechanic,
                        on = available && mechanic !in disabled,
                        onToggle = onToggle,
                        enabled = available,
                        note = if (available) null else stringResource(R.string.puzzle_symbols_needs_blocks)
                    )
                }
                SectionTitle(stringResource(R.string.puzzle_symbols_layout))
                Generator.LAYOUT_MECHANICS.forEach { mechanic ->
                    MechanicRow(mechanic, on = mechanic !in disabled, onToggle = onToggle)
                }
            }
        }
    }
}

/** Subtractive blocks only come with blocks. */
private fun Mechanic.isAvailable(disabled: Set<Mechanic>) =
    this != Mechanic.NEGATIVE_TETRIS || Mechanic.TETRIS !in disabled

@Composable
private fun MechanicRow(
    mechanic: Mechanic,
    on: Boolean,
    onToggle: (Mechanic, Boolean) -> Unit,
    enabled: Boolean = true,
    note: String? = null
) {
    SwitchRow(
        title = mechanicName(mechanic),
        checked = on,
        onCheckedChange = { onToggle(mechanic, it) },
        description = note,
        enabled = enabled,
        leadingContent = { MechanicIcon(mechanic, Modifier.size(48.dp)) }
    )
}

/** "All on", or which kinds are off: "Off: Triangles, Gaps". */
@Composable
fun puzzleSymbolsSummary(disabled: Set<Mechanic>): String = if (disabled.isEmpty()) {
    stringResource(R.string.puzzle_symbols_all_on)
} else {
    stringResource(R.string.puzzle_symbols_off, mechanicNames(disabled))
}

@Preview(showBackground = true, widthDp = 411, heightDp = 1100)
@Composable
private fun PuzzleSymbolsPreview() {
    PathwakeTheme {
        PuzzleSymbolsContent(setOf(Mechanic.TRIANGLES, Mechanic.TETRIS), onBack = {}, onToggle = { _, _ -> })
    }
}
