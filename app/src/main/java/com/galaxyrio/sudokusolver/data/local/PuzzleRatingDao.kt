package com.galaxyrio.sudokusolver.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PuzzleRatingDao {
    @Query("SELECT * FROM puzzle_ratings WHERE ratingVersion = :ratingVersion")
    fun observeRatings(ratingVersion: Int): Flow<List<PuzzleRatingEntity>>

    @Query("SELECT puzzleKey FROM puzzle_ratings WHERE ratingVersion = :ratingVersion")
    suspend fun ratedPuzzleKeys(ratingVersion: Int): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rating: PuzzleRatingEntity)

    @Query("DELETE FROM puzzle_ratings WHERE ratingVersion != :ratingVersion")
    suspend fun deleteStale(ratingVersion: Int)
}
