package com.galaxyrio.sudokusolver.domain.game

import com.galaxyrio.sudokusolver.domain.model.Difficulty
import com.galaxyrio.sudokusolver.domain.model.Sudoku
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SudokuGeneratorTest {

    private val evaluator = PuzzleDifficultyEvaluator()

    @Test
    fun generatedPuzzleIsRatedAtTheRequestedDifficultyAndMeetsItsQuality() {
        Difficulty.entries.forEach { difficulty ->
            SEEDS.forEach { seed ->
                val puzzle = SudokuGenerator(Random(seed)).generate(difficulty)
                val rating = evaluator.evaluate(puzzle)

                assertEquals(
                    "seed $seed: ${puzzle.toGridString()}",
                    difficulty,
                    rating?.difficulty,
                )
                assertTrue(
                    "$difficulty seed $seed: ${puzzle.toGridString()}",
                    GenerationQuality.forDifficulty(difficulty).accepts(rating!!),
                )
            }
        }
    }

    @Test
    fun qualityRejectsAPathWithASingleHardStepAmongSingles() {
        // Played on a phone as Devious: one naked pair, then two wings among fifty singles.
        val rating = evaluator.evaluate(
            Sudoku.fromGridString(
                "003970010001005206065003004094000060050600000006040009000001603207000000030059000"
            )
        )!!

        assertEquals(Difficulty.DEVIOUS, rating.difficulty)
        assertTrue(!GenerationQuality.forDifficulty(Difficulty.DEVIOUS).accepts(rating))
    }

    @Test
    fun generatedPuzzleHasAUniqueSolutionAndOnlyFixedClues() {
        Difficulty.entries.forEach { difficulty ->
            val puzzle = SudokuGenerator(Random(SEEDS.first())).generate(difficulty)
            val grid = puzzle.toGrid()
            val solution = puzzle.toGrid()
            assertTrue(ValidSudokuGenerator(Random(0)).solve(solution))

            assertEquals(
                "$difficulty: ${puzzle.toGridString()}",
                UniquenessResult.Unique,
                UniqueSolutionChecker().check(grid, solution),
            )
            assertTrue(puzzle.cells.all { cell -> (cell.value != 0) == cell.isFixed })
            assertTrue(puzzle.cells.count { it.value != 0 } >= MINIMUM_CLUES)
        }
    }

    @Test
    fun sameSeedGivesSamePuzzle() {
        Difficulty.entries.forEach { difficulty ->
            assertEquals(
                difficulty.name,
                SudokuGenerator(Random(SEEDS.first())).generate(difficulty).toGridString(),
                SudokuGenerator(Random(SEEDS.first())).generate(difficulty).toGridString(),
            )
        }
    }

    private fun Sudoku.toGrid(): Array<IntArray> = Array(Sudoku.GRID_SIZE) { row ->
        IntArray(Sudoku.GRID_SIZE) { column -> cells[row * Sudoku.GRID_SIZE + column].value }
    }

    private companion object {
        val SEEDS = listOf(11, 42)
        const val MINIMUM_CLUES = 17
    }
}
