package com.galaxyrio.sudokusolver.data

import com.galaxyrio.sudokusolver.domain.model.Difficulty
import com.galaxyrio.sudokusolver.domain.model.FinishedGame
import com.galaxyrio.sudokusolver.domain.model.GameStatistics
import com.galaxyrio.sudokusolver.domain.model.SavedGame
import com.galaxyrio.sudokusolver.domain.model.Sudoku
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface GameRepository {
    val savedGames: Flow<List<SavedGame>>
    val statistics: Flow<List<GameStatistics>>

    /** Every solved game since statistics were last cleared, oldest first. */
    val finishedGames: Flow<List<FinishedGame>>
        get() = flowOf(emptyList())

    /**
     * Path score per puzzle key: how much work the solve path takes. Puzzles appear once they
     * have been rated in the background; unratable puzzles never do.
     */
    val pathScores: Flow<Map<String, Int>>
        get() = flowOf(emptyMap())

    /** Earlier solves of the puzzle with this [puzzleKey], oldest first. */
    suspend fun finishedGames(puzzleKey: String): List<FinishedGame> = emptyList()

    suspend fun getGame(id: Long): SavedGame?

    suspend fun createGame(difficulty: Difficulty): SavedGame

    /** Returns null when the imported grid is invalid or does not have exactly one solution. */
    suspend fun createImportedGame(sudoku: Sudoku): SavedGame?

    suspend fun saveGame(game: SavedGame): Long

    suspend fun deleteGame(id: Long)

    suspend fun deleteGames(ids: Set<Long>)

    suspend fun clearStatistics()
}
