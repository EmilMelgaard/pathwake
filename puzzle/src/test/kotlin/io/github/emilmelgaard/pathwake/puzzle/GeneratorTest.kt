package io.github.emilmelgaard.pathwake.puzzle

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeneratorTest {
    private fun seeds(difficulty: Difficulty) = when (difficulty) {
        Difficulty.TRIVIAL -> 1L..3L
        Difficulty.EASY, Difficulty.MEDIUM -> 1L..40L
        Difficulty.HARD, Difficulty.EXPERT -> 1L..20L
        Difficulty.BRUTAL -> 1L..8L
    }

    @Test
    fun generatedPuzzlesAreSolvableAndMeetTheirSolutionTarget() {
        val stats = StringBuilder()
        for (difficulty in Difficulty.entries) {
            var totalMillis = 0L
            var maxMillis = 0L
            var unknownCounts = 0
            for (seed in seeds(difficulty)) {
                val started = System.nanoTime()
                val generated = Generator.generate(difficulty, seed)
                val millis = (System.nanoTime() - started) / 1_000_000
                totalMillis += millis
                maxMillis = maxOf(maxMillis, millis)

                val puzzle = generated.puzzle
                val validation = Validator.validate(puzzle, generated.solution)
                assertTrue("$difficulty seed $seed: $validation", validation.isValid)
                if (difficulty != Difficulty.TRIVIAL) {
                    assertTrue("$difficulty seed $seed has no symbols", puzzle.mechanics().isNotEmpty())
                }
                val squareColors = puzzle.symbols.values.filterIsInstance<Square>().map { it.color }.toSet()
                assertTrue("$difficulty seed $seed: squares of one color", squareColors.size != 1)
                val count = generated.solutionCount
                if (count == null) {
                    unknownCounts++
                } else {
                    val result = Solver.solve(puzzle, maxSolutions = 1000)
                    assertEquals("$difficulty seed $seed", count, result.solutions.size)
                    assertTrue(generated.solution in result.solutions)
                }
            }
            val n = seeds(difficulty).count()
            stats.appendLine(
                "$difficulty: avg ${totalMillis / n} ms, max $maxMillis ms, unknown solution count $unknownCounts/$n"
            )
        }
        println(stats)
    }

    private fun assertGeneratesWith(mechanic: Mechanic, spec: PuzzleSpec) {
        var found = 0
        for (seed in 1L..15L) {
            val generated = Generator.generate(spec, seed) ?: continue
            assertTrue("seed $seed", Validator.validate(generated.puzzle, generated.solution).isValid)
            if (mechanic in generated.mechanics) found++
        }
        assertTrue("$mechanic appeared in only $found of 15 puzzles", found >= 5)
    }

    @Test
    fun generatesTetrisPieces() = assertGeneratesWith(
        Mechanic.TETRIS,
        PuzzleSpec(4, 4, setOf(Mechanic.TETRIS), maxSolutions = 2, rotatableChance = 0.5f)
    )

    @Test
    fun generatesNegativeTetrisPieces() = assertGeneratesWith(
        Mechanic.NEGATIVE_TETRIS,
        PuzzleSpec(4, 4, setOf(Mechanic.TETRIS, Mechanic.NEGATIVE_TETRIS), maxSolutions = 2, initialSymbols = 4)
    )

    @Test
    fun generatesEliminationMarks() = assertGeneratesWith(
        Mechanic.ELIMINATION,
        PuzzleSpec(4, 4, setOf(Mechanic.SQUARES, Mechanic.ELIMINATION), maxSolutions = 2, initialSymbols = 4)
    )

    @Test
    fun generatesSymmetryPuzzles() {
        for (symmetry in listOf(Symmetry.HORIZONTAL, Symmetry.VERTICAL, Symmetry.ROTATIONAL)) {
            assertGeneratesWith(
                Mechanic.SYMMETRY,
                PuzzleSpec(4, 4, setOf(Mechanic.DOTS, Mechanic.SQUARES), symmetry = symmetry, maxSolutions = 2)
            )
        }
    }

    @Test
    fun sameSeedGivesSamePuzzle() {
        for (difficulty in Difficulty.entries) {
            assertEquals(Generator.generate(difficulty, 42), Generator.generate(difficulty, 42))
        }
    }

    @Test
    fun presetsUseTheirGridSizes() {
        assertEquals(3, Generator.generate(Difficulty.EASY, 7).puzzle.width)
        assertEquals(6, Generator.generate(Difficulty.BRUTAL, 7).puzzle.width)
    }

    @Test
    fun squaresAlwaysHaveTwoColors() {
        val spec = PuzzleSpec(4, 4, setOf(Mechanic.SQUARES), maxSolutions = 2, initialSymbols = 2)
        for (seed in 1L..40L) {
            val puzzle = Generator.generate(spec, seed)?.puzzle ?: continue
            val colors = puzzle.symbols.values.filterIsInstance<Square>().map { it.color }.toSet()
            assertTrue("seed $seed: ${colors.size} square colors", colors.size >= 2)
        }
    }

    @Test
    fun triangles_neverOnEasy_andRarerThanOtherMechanicsOnMedium() {
        fun picked(difficulty: Difficulty) = (1L..2000L).flatMap { Generator.spec(difficulty, Random(it)).mechanics }
            .groupingBy { it }
            .eachCount()
        assertEquals(null, picked(Difficulty.EASY)[Mechanic.TRIANGLES])
        val medium = picked(Difficulty.MEDIUM)
        val triangles = medium.getValue(Mechanic.TRIANGLES)
        for (other in listOf(Mechanic.DOTS, Mechanic.SQUARES, Mechanic.STARS, Mechanic.TETRIS)) {
            assertTrue("triangles $triangles, $other ${medium[other]}", triangles * 2 < medium.getValue(other))
        }
    }

    @Test
    fun excludedKinds_neverAppear() {
        val exclusions = listOf(
            setOf(Mechanic.TRIANGLES, Mechanic.SQUARES, Mechanic.GAPS, Mechanic.SYMMETRY),
            setOf(Mechanic.DOTS, Mechanic.STARS, Mechanic.TETRIS, Mechanic.MULTIPLE_STARTS_AND_EXITS)
        )
        for (excluded in exclusions) {
            for (difficulty in Difficulty.entries) {
                for (seed in 1L..6L) {
                    val generated = Generator.generate(difficulty, seed, excluded)
                    assertTrue(Validator.validate(generated.puzzle, generated.solution).isValid)
                    val found = generated.mechanics intersect excluded
                    assertTrue("$difficulty seed $seed without $excluded has $found", found.isEmpty())
                }
            }
        }
        // Subtractive blocks need blocks.
        assertTrue(
            (1L..200L).none {
                Mechanic.NEGATIVE_TETRIS in
                    Generator.spec(Difficulty.BRUTAL, Random(it), setOf(Mechanic.TETRIS)).mechanics
            }
        )
    }

    @Test
    fun eliminationMarks_onlyCancelKindsThatAreAllowed() {
        val excluded = setOf(Mechanic.SQUARES, Mechanic.STARS, Mechanic.DOTS)
        val spec = PuzzleSpec(
            4,
            4,
            setOf(Mechanic.TRIANGLES, Mechanic.ELIMINATION),
            maxSolutions = 2,
            initialSymbols = 4,
            excluded = excluded
        )
        var eliminations = 0
        for (seed in 1L..15L) {
            val generated = Generator.generate(spec, seed) ?: continue
            if (Mechanic.ELIMINATION in generated.mechanics) eliminations++
            assertTrue("seed $seed", (generated.mechanics intersect excluded).isEmpty())
        }
        assertTrue("only $eliminations puzzles with elimination marks", eliminations >= 5)
    }

    @Test
    fun withKindsExcluded_difficultiesStillPickAsManyKinds() {
        fun kinds(difficulty: Difficulty, excluded: Set<Mechanic>, seed: Long) =
            Generator.spec(difficulty, Random(seed), excluded).mechanics.count { it in Generator.BASIC_MECHANICS }
        for (seed in 1L..200L) {
            val noTriangles = setOf(Mechanic.TRIANGLES)
            assertEquals(kinds(Difficulty.MEDIUM, emptySet(), seed), kinds(Difficulty.MEDIUM, noTriangles, seed))
            // (Subtractive blocks would bring blocks along as a third kind.)
            val few = setOf(Mechanic.TRIANGLES, Mechanic.STARS, Mechanic.NEGATIVE_TETRIS)
            assertEquals(2, kinds(Difficulty.HARD, few, seed))
            // With a single kind left, every difficulty uses it, even Easy, which normally avoids triangles.
            val onlyTriangles = Generator.BASIC_MECHANICS.toSet() - Mechanic.TRIANGLES
            assertTrue(Mechanic.TRIANGLES in Generator.spec(Difficulty.EASY, Random(seed), onlyTriangles).mechanics)
        }
    }

    @Test
    fun trivialIsAStraightLine() {
        val generated = Generator.generate(Difficulty.TRIVIAL, 7)
        val puzzle = generated.puzzle
        assertEquals(0, puzzle.height)
        assertTrue(puzzle.mechanics().isEmpty())
        assertEquals(listOf(generated.solution), Solver.solve(puzzle, maxSolutions = 10).solutions)
        assertTrue(generated.solution.all { it.y == 0 })
        assertEquals(generated.solution, puzzle.trackLine())
    }

    @Test
    fun gridPuzzles_haveNoTrackLine() {
        assertEquals(null, Generator.generate(Difficulty.EASY, 7).puzzle.trackLine())
    }
}
