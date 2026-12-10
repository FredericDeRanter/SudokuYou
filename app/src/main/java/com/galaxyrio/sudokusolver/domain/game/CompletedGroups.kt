package com.galaxyrio.sudokusolver.domain.game

import com.galaxyrio.sudokusolver.domain.model.Sudoku
import com.galaxyrio.sudokusolver.domain.solver.HouseRef
import com.galaxyrio.sudokusolver.domain.solver.HouseType

/**
 * Cell indices of every row, column, box and digit that [after] completes and [before] did not.
 * A house is complete when it holds nine different digits; a digit is complete when it is placed
 * nine times without two of them sharing a house. Whether the digits are correct is not checked.
 */
fun newlyCompletedCells(before: Sudoku, after: Sudoku): Set<Int> = buildSet {
    for (type in HouseType.entries) {
        repeat(Sudoku.GRID_SIZE) { index ->
            val cells = HouseRef(type, index).cells().map { it.index }
            if (after.isCompleteHouse(cells) && !before.isCompleteHouse(cells)) addAll(cells)
        }
    }
    for (digit in 1..Sudoku.GRID_SIZE) {
        val cells = after.digitCellsIfComplete(digit) ?: continue
        if (before.digitCellsIfComplete(digit) == null) addAll(cells)
    }
}

private fun Sudoku.isCompleteHouse(cells: List<Int>): Boolean {
    val values = cells.map { this.cells[it].value }
    return values.all { it != 0 } && values.toSet().size == Sudoku.GRID_SIZE
}

private fun Sudoku.digitCellsIfComplete(digit: Int): List<Int>? {
    val positions = cells.indices.filter { cells[it].value == digit }
    if (positions.size != Sudoku.GRID_SIZE) return null
    val rows = positions.map { it / Sudoku.GRID_SIZE }.toSet()
    val columns = positions.map { it % Sudoku.GRID_SIZE }.toSet()
    val boxes = positions.map { index ->
        val row = index / Sudoku.GRID_SIZE
        val column = index % Sudoku.GRID_SIZE
        (row / Sudoku.BOX_SIZE) * Sudoku.BOX_SIZE + column / Sudoku.BOX_SIZE
    }.toSet()
    val spreadOut = listOf(rows, columns, boxes).all { it.size == Sudoku.GRID_SIZE }
    return positions.takeIf { spreadOut }
}
