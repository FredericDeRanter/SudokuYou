package com.galaxyrio.sudokusolver.domain.game

import com.galaxyrio.sudokusolver.domain.model.Difficulty
import com.galaxyrio.sudokusolver.domain.model.Sudoku
import com.galaxyrio.sudokusolver.domain.solver.HiddenSingleDetector
import com.galaxyrio.sudokusolver.domain.solver.HouseType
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
    fun singlesOnlyPuzzleIsAtMostModerate() {
        val rating = requireNotNull(evaluator.evaluate(Sudoku.fromGridString(SINGLES_ONLY_PUZZLE)))

        assertTrue(rating.difficulty <= Difficulty.MODERATE)
        assertTrue(rating.hardestTechnique in SINGLES)
        assertTrue(rating.trace.steps.all { it.technique in SINGLES })
        assertEquals(SolveTraceStatus.SOLVED, rating.trace.status)
        // Only a naked single makes a puzzle Moderate; anything less needs none.
        assertEquals(
            rating.difficulty == Difficulty.MODERATE,
            rating.trace.steps.any { it.technique == TechniqueId.NAKED_SINGLE },
        )
    }

    @Test
    fun hiddenSingleIsSimpleInABoxAndEasyInALine() {
        repeat(SAMPLE_COUNT) { seed ->
            val puzzle = SudokuGenerator(Random(seed)).generateWithClueCount(clues = 34)
            val trace = evaluator.evaluate(puzzle)?.trace ?: return@repeat
            trace.steps.forEachIndexed { index, step ->
                if (step.technique != TechniqueId.HIDDEN_SINGLE) return@forEachIndexed
                val inBox = step.evidence.houses.single().type == HouseType.BOX
                assertEquals(
                    if (inBox) Difficulty.SIMPLE else Difficulty.EASY,
                    trace.stepDifficulty(index),
                )
            }
        }
    }

    @Test
    fun pointingIsModerateOnlyWhenItImmediatelyGivesADigit() {
        var seen = 0
        repeat(POINTING_SAMPLE_COUNT) { seed ->
            val puzzle = SudokuGenerator(Random(seed)).generateWithClueCount(clues = 27)
            val trace = evaluator.evaluate(puzzle)?.trace ?: return@repeat
            trace.steps.forEachIndexed { index, step ->
                if (step.technique !in POINTING) return@forEachIndexed
                seen++
                val givesDigit = trace.steps[index + 1].placements.isNotEmpty()
                assertEquals(
                    if (givesDigit) Difficulty.MODERATE else Difficulty.INTRICATE,
                    trace.stepDifficulty(index),
                )
            }
        }
        assertTrue("No pointing step in the sample", seen > 0)
    }

    @Test
    fun solverTriesTechniquesInLevelOrder() {
        val levels = HumanSolver.defaultDetectors().map { it.technique.baseDifficulty }

        assertEquals(levels.sorted(), levels)
        assertEquals(Difficulty.entries, levels.distinct())
    }

    @Test
    fun everyLevelHasATechnique() {
        val levels = TechniqueId.entries.map { it.baseDifficulty }.toSet() + Difficulty.SIMPLE

        assertEquals(Difficulty.entries.toSet(), levels)
        assertEquals(Difficulty.SIMPLE, TechniqueId.LAST_DIGIT.baseDifficulty)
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
        val hard = SudokuGenerator(Random(HARD_SEED)).generate(Difficulty.DIFFICULT)

        assertNotNull(evaluator.evaluate(hard))
        assertNull(singlesOnly.evaluate(hard))
    }

    @Test
    fun ratingIsTheLevelOfTheHardestStepAndScoreGrowsWithTheTrace() {
        repeat(SAMPLE_COUNT) { seed ->
            val puzzle = SudokuGenerator(Random(seed)).generateWithClueCount(clues = 28)
            val rating = evaluator.evaluate(puzzle) ?: return@repeat
            val steps = rating.trace.steps
            val levels = steps.indices.map(rating.trace::stepDifficulty)

            assertEquals(levels.max(), rating.difficulty)
            assertEquals(
                rating.hardestTechnique,
                steps[levels.indexOf(rating.difficulty)].technique,
            )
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
        const val POINTING_SAMPLE_COUNT = 30
        val POINTING = setOf(TechniqueId.POINTING_PAIR, TechniqueId.POINTING_TRIPLE)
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
