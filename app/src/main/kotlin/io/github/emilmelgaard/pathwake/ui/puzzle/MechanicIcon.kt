package io.github.emilmelgaard.pathwake.ui.puzzle

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import io.github.emilmelgaard.pathwake.puzzle.Direction
import io.github.emilmelgaard.pathwake.puzzle.Elimination
import io.github.emilmelgaard.pathwake.puzzle.Exit
import io.github.emilmelgaard.pathwake.puzzle.Mechanic
import io.github.emilmelgaard.pathwake.puzzle.Polyomino
import io.github.emilmelgaard.pathwake.puzzle.Pos
import io.github.emilmelgaard.pathwake.puzzle.Puzzle
import io.github.emilmelgaard.pathwake.puzzle.Square
import io.github.emilmelgaard.pathwake.puzzle.Star
import io.github.emilmelgaard.pathwake.puzzle.Symbol
import io.github.emilmelgaard.pathwake.puzzle.SymbolColor
import io.github.emilmelgaard.pathwake.puzzle.Symmetry
import io.github.emilmelgaard.pathwake.puzzle.Tetris
import io.github.emilmelgaard.pathwake.puzzle.Triangles

/**
 * A one-cell puzzle that shows [mechanic], drawn like the real puzzles but with larger symbols, so they can be told
 * apart at icon size. Decorative: it has no description.
 */
@Composable
fun MechanicIcon(mechanic: Mechanic, modifier: Modifier = Modifier) {
    val (puzzle, line) = remember(mechanic) { iconPuzzle(mechanic) }
    PuzzleImage(puzzle, modifier, line, margin = 0.5f, symbolScale = 1.5f)
}

private val bottomLeft = Pos(0, 2)
private val bottomRight = Pos(2, 2)
private val topLeft = Pos(0, 0)
private val topRight = Pos(2, 0)

private fun cell(
    symbol: Symbol? = null,
    starts: Set<Pos> = setOf(bottomLeft),
    exits: List<Exit> = listOf(Exit(topRight, Direction.UP)),
    dots: Set<Pos> = emptySet(),
    gaps: Set<Pos> = emptySet(),
    symmetry: Symmetry = Symmetry.NONE
) = Puzzle(
    width = 1,
    height = 1,
    starts = starts,
    exits = exits,
    gaps = gaps,
    dots = dots,
    symbols = symbol?.let { mapOf(Pos(1, 1) to it) }.orEmpty(),
    symmetry = symmetry
)

private val blocks = Polyomino.parse("X.", "XX")

private fun iconPuzzle(mechanic: Mechanic): Pair<Puzzle, List<Pos>?> = when (mechanic) {
    Mechanic.DOTS -> cell(dots = setOf(Pos(1, 2), Pos(2, 1))) to null

    Mechanic.GAPS -> cell(gaps = setOf(Pos(1, 0), Pos(0, 1))) to null

    Mechanic.SQUARES -> cell(Square(SymbolColor.WHITE)) to null

    Mechanic.STARS -> cell(Star(SymbolColor.MAGENTA)) to null

    Mechanic.TRIANGLES -> cell(Triangles(2)) to null

    Mechanic.TETRIS -> cell(Tetris(blocks)) to null

    Mechanic.NEGATIVE_TETRIS -> cell(Tetris(blocks, negative = true)) to null

    Mechanic.ELIMINATION -> cell(Elimination()) to null

    // Both lines, in their two colors.
    Mechanic.SYMMETRY -> cell(
        starts = setOf(bottomLeft, bottomRight),
        exits = listOf(Exit(topLeft, Direction.UP), Exit(topRight, Direction.UP)),
        symmetry = Symmetry.HORIZONTAL
    ) to listOf(bottomLeft, topLeft)

    Mechanic.MULTIPLE_STARTS_AND_EXITS -> cell(
        starts = setOf(bottomLeft, topRight),
        exits = listOf(Exit(topLeft, Direction.UP), Exit(bottomRight, Direction.RIGHT))
    ) to null
}
