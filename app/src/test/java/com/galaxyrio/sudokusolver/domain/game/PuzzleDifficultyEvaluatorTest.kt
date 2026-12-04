package com.galaxyrio.sudokusolver.domain.game

import com.galaxyrio.sudokusolver.domain.model.Difficulty
import com.galaxyrio.sudokusolver.domain.model.Sudoku
import com.galaxyrio.sudokusolver.domain.solver.HiddenSingleDetector
import com.galaxyrio.sudokusolver.domain.solver.HumanSolver
import com.galaxyrio.sudokusolver.domain.solver.LastDigitDetector
import com.galaxyrio.sudokusolver.domain.solver.NakedSingleDetector
import com.galaxyrio.sudokusolver.domain.solver.SolveTraceStatus
import com.galaxyrio.sudokusolver.domain.solver.TechniqueId
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PuzzleDifficultyEvaluatorTest {

    private val evaluator = PuzzleDifficultyEvaluator()

    @Test
    fun singlesOnlyPuzzleIsEasy() {
        val rating = requireNotNull(evaluator.evaluate(Sudoku.fromGridString(SINGLES_ONLY_PUZZLE)))

        assertEquals(Difficulty.EASY, rating.difficulty)
        assertTrue(rating.hardestTechnique in SINGLES)
        assertTrue(rating.trace.steps.all { it.technique in SINGLES })
        assertEquals(SolveTraceStatus.SOLVED, rating.trace.status)
        // Singles carry no inference graph, so every step weighs exactly 1.
        assertEquals(rating.trace.steps.size, rating.pathScore)
    }

    @Test
    fun emptyGridIsUnrated() {
        assertNull(evaluator.evaluate(Sudoku()))
    }

    @Test
    fun alreadySolvedGridIsUnrated() {
        val grid = ValidSudokuGenerator(Random(1)).generateFullGrid()
        val full = Sudoku.fromGridString(grid.joinToString("") { row -> row.joinToString("") })

        assertNull(evaluator.evaluate(full))
    }

    @Test
    fun puzzleBeyondTheSolversTechniquesIsUnrated() {
        val singlesOnly = PuzzleDifficultyEvaluator(
            HumanSolver(listOf(LastDigitDetector(), NakedSingleDetector(), HiddenSingleDetector()))
        )
        val hard = SudokuGenerator(Random(HARD_SEED)).generate(Difficulty.HARD)

        assertNotNull(evaluator.evaluate(hard))
        assertNull(singlesOnly.evaluate(hard))
    }

    @Test
    fun ratingIsTheTierOfTheHardestStepAndScoreGrowsWithTheTrace() {
        repeat(SAMPLE_COUNT) { seed ->
            val puzzle = SudokuGenerator(Random(seed)).generateWithClueCount(clues = 28)
            val rating = evaluator.evaluate(puzzle) ?: return@repeat
            val steps = rating.trace.steps
            val hardestLevel = steps.maxOf { it.technique.level.ordinal }

            assertEquals(hardestLevel, rating.hardestTechnique.level.ordinal)
            assertEquals(hardestLevel, rating.difficulty.ordinal)
            assertTrue(rating.pathScore >= steps.size)
        }
    }

    @Test
    fun evaluationIsDeterministic() {
        val puzzle = SudokuGenerator(Random(7)).generateWithClueCount(clues = 26)
        val first = evaluator.evaluate(puzzle)
        val second = PuzzleDifficultyEvaluator().evaluate(puzzle)

        assertEquals(first?.difficulty, second?.difficulty)
        assertEquals(first?.hardestTechnique, second?.hardestTechnique)
        assertEquals(first?.pathScore, second?.pathScore)
        assertEquals(first?.trace?.steps?.map { it.technique }, second?.trace?.steps?.map { it.technique })
    }

    private companion object {
        const val SAMPLE_COUNT = 12
        const val HARD_SEED = 3

        /** Well-known puzzle that is solvable with naked and hidden singles alone. */
        const val SINGLES_ONLY_PUZZLE =
            "53..7...." +
                "6..195..." +
                ".98....6." +
                "8...6...3" +
                "4..8.3..1" +
                "7...2...6" +
                ".6....28." +
                "...419..5" +
                "....8..79"

        val SINGLES = setOf(
            TechniqueId.LAST_DIGIT,
            TechniqueId.NAKED_SINGLE,
            TechniqueId.HIDDEN_SINGLE,
        )
    }
}
