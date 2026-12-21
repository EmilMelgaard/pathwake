package io.github.emilmelgaard.pathwake.puzzle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SolverTest {
    private val oneByOne = Puzzle(1, 1, setOf(node(0, 0)), listOf(Exit(node(1, 1), Direction.RIGHT)))

    @Test
    fun findsAllSolutionsOfOpenGrid() {
        val result = Solver.solve(oneByOne, maxSolutions = 10)
        assertTrue(result.exhaustive)
        assertEquals(2, result.solutions.size)
    }

    @Test
    fun countsCornerToCornerPathsOn3x3() {
        // Known count of self-avoiding corner-to-corner paths on a 4x4 node grid.
        val puzzle = Puzzle(3, 3, setOf(node(0, 0)), listOf(Exit(node(3, 3), Direction.RIGHT)))
        val result = Solver.solve(puzzle, maxSolutions = 1000)
        assertTrue(result.exhaustive)
        assertEquals(184, result.solutions.size)
    }

    @Test
    fun dotsRestrictSolutions() {
        val result = Solver.solve(oneByOne.copy(dots = setOf(Pos(1, 0))), maxSolutions = 10)
        assertEquals(listOf(line(0 to 0, 1 to 0, 1 to 1)), result.solutions)
    }

    @Test
    fun everySolutionIsValid() {
        val puzzle = twoByTwo(
            dots = setOf(node(1, 1)),
            symbols = mapOf(cell(0, 0) to Square(SymbolColor.BLACK), cell(1, 1) to Square(SymbolColor.WHITE))
        )
        val result = Solver.solve(puzzle, maxSolutions = 100)
        assertTrue(result.exhaustive)
        assertTrue(STAIRCASE in result.solutions)
        result.solutions.forEach { assertTrue(Validator.validate(puzzle, it).isValid) }
    }

    @Test
    fun stopsAtMaxSolutions() {
        val puzzle = Puzzle(3, 3, setOf(node(0, 0)), listOf(Exit(node(3, 3), Direction.RIGHT)))
        val result = Solver.solve(puzzle, maxSolutions = 5)
        assertEquals(5, result.solutions.size)
        assertFalse(result.exhaustive)
    }

    @Test
    fun fittingTetrisPieces_countsTowardsTheSteps() {
        // Gaps leave a single line, along the left and top border; then four S pieces, a block and a subtractive
        // block have to fill the 4 x 4 cells, which S pieces never can. Trying every way to fit them takes far more
        // work than following the line, and that work counts.
        val line = line(0 to 4, 0 to 3, 0 to 2, 0 to 1, 0 to 0, 1 to 0, 2 to 0, 3 to 0, 4 to 0)
        val lineEdges = line.zipWithNext { a, b -> Pos((a.x + b.x) / 2, (a.y + b.y) / 2) }.toSet()
        val s = Polyomino.parse(".XX", "XX.")
        val puzzle = Puzzle(
            4,
            4,
            setOf(node(0, 4)),
            listOf(Exit(node(4, 0), Direction.RIGHT)),
            gaps = (0..8).flatMap { y ->
                (0..8).map { x -> Pos(x, y) }
            }.filter { it.isEdge && it !in lineEdges }.toSet(),
            symbols = mapOf(
                cell(0, 0) to Tetris(s, rotatable = true),
                cell(1, 0) to Tetris(s, rotatable = true),
                cell(2, 0) to Tetris(s, rotatable = true),
                cell(3, 0) to Tetris(s, rotatable = true),
                cell(0, 1) to Tetris(Polyomino.parse("X")),
                cell(1, 1) to Tetris(Polyomino.parse("X"), negative = true)
            )
        )
        val full = Solver.solve(puzzle, maxSteps = 10_000_000)
        assertTrue(full.exhaustive)
        assertTrue(full.solutions.isEmpty())

        val limited = Solver.solve(puzzle, maxSteps = 100)
        assertFalse(limited.exhaustive)
        assertTrue("${limited.steps} steps", limited.steps <= 101)
    }

    @Test
    fun unsolvablePuzzleHasNoSolutions() {
        val puzzle = oneByOne.copy(gaps = setOf(Pos(1, 0), Pos(0, 1)))
        val result = Solver.solve(puzzle, maxSolutions = 10)
        assertTrue(result.exhaustive)
        assertTrue(result.solutions.isEmpty())
    }
}
