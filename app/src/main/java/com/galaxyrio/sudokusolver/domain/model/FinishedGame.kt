package com.galaxyrio.sudokusolver.domain.model

/**
 * One solved game. [puzzleKey] identifies the puzzle itself (see [Sudoku.puzzleKey]), so playing
 * the same puzzle again can be compared with earlier attempts.
 */
data class FinishedGame(
    val puzzleKey: String,
    val difficulty: Difficulty,
    val finishedAtEpochMillis: Long,
    val solvingTimeSeconds: Long,
)

/**
 * The givens as 81 digits, 0 for an empty cell. Entered digits and notes are ignored, so every
 * attempt at the same puzzle has the same key.
 */
fun Sudoku.puzzleKey(): String =
    cells.joinToString(separator = "") { cell -> if (cell.isFixed) cell.value.toString() else "0" }
