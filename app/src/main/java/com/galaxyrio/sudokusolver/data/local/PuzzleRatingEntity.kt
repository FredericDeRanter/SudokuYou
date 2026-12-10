package com.galaxyrio.sudokusolver.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * The path score of one puzzle, keyed by its givens (see `Sudoku.puzzleKey`), so all games and
 * replays of a puzzle share it. [pathScore] is null when the solver can't finish the puzzle.
 */
@Entity(tableName = "puzzle_ratings")
data class PuzzleRatingEntity(
    @PrimaryKey
    val puzzleKey: String,
    val pathScore: Int?,
    val ratingVersion: Int,
)
