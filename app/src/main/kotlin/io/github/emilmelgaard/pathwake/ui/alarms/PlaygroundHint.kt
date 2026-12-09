package io.github.emilmelgaard.pathwake.ui.alarms

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.emilmelgaard.pathwake.R
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * A faint hint right below the top bar, with an arrow up to the puzzle playground button.
 *
 * @param button the playground button's bounds in the root, or null until it's laid out. The arrow follows the
 *   button wherever it is, and the hint sits above any notices, so nothing comes between them.
 */
@Composable
internal fun PlaygroundHint(button: () -> Rect?, modifier: Modifier = Modifier) {
    var origin by remember { mutableStateOf<Offset?>(null) }
    var arrow by remember { mutableStateOf<HintArrow?>(null) }
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Layout(
        content = {
            Text(
                stringResource(R.string.playground_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = color,
                textAlign = TextAlign.End
            )
        },
        modifier = modifier
            .fillMaxWidth()
            .testTag(PLAYGROUND_HINT_TAG)
            .onGloballyPositioned { origin = it.positionInRoot() }
            .drawBehind { arrow?.let { drawArrow(it, color) } }
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val ltr = layoutDirection == LayoutDirection.Ltr
        val target = origin?.let { button()?.translate(-it) }
        // Until the button is laid out, assume where the top bar usually puts it.
        val targetX = target?.center?.x ?: if (ltr) width - FALLBACK_INSET.toPx() else FALLBACK_INSET.toPx()
        val gap = TEXT_GAP.toPx()
        val space = (if (ltr) targetX - gap else width - targetX - gap) - MARGIN.toPx()
        val text = measurables.single().measure(Constraints(maxWidth = space.roundToInt().coerceAtLeast(0)))
        // The top bar covers anything drawn above the hint, so the tip stays just below it.
        val tipY = max(target?.bottom ?: 0f, 0f) + TIP_GAP.toPx()
        val textTop = (tipY + ARROW_RISE.toPx()).roundToInt()
        val textX = if (ltr) (targetX - gap).roundToInt() - text.width else (targetX + gap).roundToInt()
        arrow = target?.let {
            // Level with the middle of the first line, which is about two thirds of the way down to its baseline.
            val baseline = text[FirstBaseline]
            val y = textTop + if (baseline == AlignmentLine.Unspecified) text.height / 2f else baseline * 2f / 3
            val startX = if (ltr) textX + text.width + ARROW_START_GAP.toPx() else textX - ARROW_START_GAP.toPx()
            HintArrow(start = Offset(startX, y), control = Offset(targetX, y), tip = Offset(targetX, tipY))
        }
        layout(width, textTop + text.height + BOTTOM_PADDING.roundToPx()) { text.place(textX, textTop) }
    }
}

/** A curve from [start] to [tip], bending through [control]; the tip ends in an arrowhead. */
private data class HintArrow(val start: Offset, val control: Offset, val tip: Offset)

private fun DrawScope.drawArrow(arrow: HintArrow, color: Color) {
    val path = Path().apply {
        moveTo(arrow.start.x, arrow.start.y)
        quadraticTo(arrow.control.x, arrow.control.y, arrow.tip.x, arrow.tip.y)
        // The curve arrives at the tip coming from the control point, so the head's barbs point back that way.
        val back = (arrow.control - arrow.tip).let { it / it.getDistance() }
        val length = HEAD_LENGTH.toPx()
        for (angle in listOf(HEAD_ANGLE, -HEAD_ANGLE)) {
            val barb = Offset(
                back.x * cos(angle) - back.y * sin(angle),
                back.x * sin(angle) + back.y * cos(angle)
            ) * length
            moveTo(arrow.tip.x + barb.x, arrow.tip.y + barb.y)
            lineTo(arrow.tip.x, arrow.tip.y)
        }
    }
    drawPath(path, color, style = Stroke(STROKE_WIDTH.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** The playground button's center from the top bar's end: its padding, the settings button and half a button. */
private val FALLBACK_INSET = 76.dp
private val MARGIN = 16.dp
private val TEXT_GAP = 32.dp
private val ARROW_START_GAP = 6.dp
private val TIP_GAP = 4.dp
private val ARROW_RISE = 14.dp
private val BOTTOM_PADDING = 4.dp
private val HEAD_LENGTH = 7.dp
private val STROKE_WIDTH = 1.5.dp
private const val HEAD_ANGLE = 0.6f

internal const val PLAYGROUND_HINT_TAG = "playgroundHint"
