package com.galaxyrio.sudokusolver.domain.game

import com.galaxyrio.sudokusolver.domain.model.Sudoku
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CompletedGroupsTest {

    private val solved = Sudoku.fromGridString(SOLUTION)

    @Test
    fun placingTheLastDigitOfARowLightsUpThatRow() {
        // Clear r1c1 (5) and r2c2 (7): the last 5 also completes nothing else.
        val before = solved.cleared(0, 0).cleared(1, 1)
        val after = before.setCell(0, 0, value = 5)

        // Row 1, column 1 and digit 5 are complete; box 1 still misses r2c2.
        val expected = rowCells(0) + columnCells(0) + digitCells(5)
        assertEquals(expected, newlyCompletedCells(before, after))
    }

    @Test
    fun theLastCellOfABoxLightsUpTheBox() {
        val before = solved.cleared(0, 0).cleared(0, 3)
        val after = before.setCell(0, 0, value = 5)

        val completed = newlyCompletedCells(before, after)
        assertTrue((0..2).flatMap { row -> (0..2).map { row * 9 + it } }.all { it in completed })
        // Row 1 still misses r1c4, so it doesn't light up beyond the column and box.
        assertTrue(3 !in completed)
    }

    @Test
    fun groupsThatWereAlreadyCompleteDoNotLightUpAgain() {
        val before = solved.cleared(8, 8)
        val noteOnly = before.toggleCandidate(8, 8, 9)

        assertEquals(emptySet<Int>(), newlyCompletedCells(before, noteOnly))
        assertEquals(emptySet<Int>(), newlyCompletedCells(solved, solved))
    }

    @Test
    fun aRowWithARepeatedDigitIsNotComplete() {
        // r1c1 should be 5; writing 3 fills the row but repeats the 3 in r1c2.
        val before = solved.cleared(0, 0)
        val after = before.setCell(0, 0, value = 3)

        assertEquals(emptySet<Int>(), newlyCompletedCells(before, after))
    }

    /** The same grid with this cell empty; givens can't be edited, so rebuild it from text. */
    private fun Sudoku.cleared(row: Int, column: Int): Sudoku {
        val text = cells.joinToString("") { it.value.toString() }
        val index = row * Sudoku.GRID_SIZE + column
        return Sudoku.fromGridString(text.replaceRange(index, index + 1, "0"))
    }

    private fun rowCells(row: Int) = (0 until 9).map { row * 9 + it }.toSet()

    private fun columnCells(column: Int) = (0 until 9).map { it * 9 + column }.toSet()

    private fun digitCells(digit: Int) =
        SOLUTION.indices.filter { SOLUTION[it].digitToInt() == digit }.toSet()

    private companion object {
        const val SOLUTION =
            "534678912" +
                "672195348" +
                "198342567" +
                "859761423" +
                "426853791" +
                "713924856" +
                "961537284" +
                "287419635" +
                "345286179"
    }
}
