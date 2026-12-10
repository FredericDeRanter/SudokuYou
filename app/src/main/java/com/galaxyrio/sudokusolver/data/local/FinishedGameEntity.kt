package com.galaxyrio.sudokusolver.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.galaxyrio.sudokusolver.domain.model.Difficulty
import com.galaxyrio.sudokusolver.domain.model.FinishedGame

/**
 * One row per solved game, kept even when the saved game is deleted. [gameId] points at the saved
 * game it came from, if that still exists; it is informational only.
 */
@Entity(
    tableName = "finished_games",
    indices = [Index(value = ["puzzleKey"])],
)
data class FinishedGameEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val puzzleKey: String,
    val difficulty: Difficulty,
    val finishedAt: Long,
    val solvingTimeSeconds: Long,
    val gameId: Long? = null,
) {
    fun asExternalModel(): FinishedGame = FinishedGame(
        puzzleKey = puzzleKey,
        difficulty = difficulty,
        finishedAtEpochMillis = finishedAt,
        solvingTimeSeconds = solvingTimeSeconds,
    )
}
