package com.galaxyrio.sudokusolver.data

import com.galaxyrio.sudokusolver.data.local.PuzzleRatingDao
import com.galaxyrio.sudokusolver.data.local.PuzzleRatingEntity
import com.galaxyrio.sudokusolver.domain.game.PuzzleDifficultyEvaluator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** The rating runs in `backgroundScope`, which `advanceUntilIdle` skips; `runCurrent` runs it. */
@OptIn(ExperimentalCoroutinesApi::class)
class LocalPuzzleRatingsTest {

    @Test
    fun ratesEachNewPuzzleOnceInTheGivenOrder() = runTest {
        val keys = MutableStateFlow(linkedSetOf(KEY_A, KEY_B))
        val rated = mutableListOf<String>()
        val ratings = LocalPuzzleRatings(
            ratingDao = FakePuzzleRatingDao(),
            puzzleKeys = keys,
            applicationScope = backgroundScope,
            ratingDispatcher = UnconfinedTestDispatcher(testScheduler),
            ratePuzzle = { sudoku ->
                val key = sudoku.cells.joinToString("") { it.value.toString() }
                rated += key
                key.count { it != '0' }
            },
        )
        runCurrent()

        keys.value = linkedSetOf(KEY_C, KEY_A, KEY_B)
        runCurrent()

        assertEquals(listOf(KEY_A, KEY_B, KEY_C), rated)
        assertEquals(mapOf(KEY_A to 1, KEY_B to 2, KEY_C to 3), ratings.pathScores.first())
    }

    @Test
    fun scoresOfAnOlderRatingVersionAreRedone() = runTest {
        val dao = FakePuzzleRatingDao()
        dao.upsert(PuzzleRatingEntity(KEY_A, pathScore = 99, ratingVersion = OLD_VERSION))
        val ratings = LocalPuzzleRatings(
            ratingDao = dao,
            puzzleKeys = MutableStateFlow(setOf(KEY_A)),
            applicationScope = backgroundScope,
            ratingDispatcher = UnconfinedTestDispatcher(testScheduler),
            ratePuzzle = { 7 },
        )
        runCurrent()

        assertEquals(mapOf(KEY_A to 7), ratings.pathScores.first())
        assertEquals(emptyList<String>(), dao.ratedPuzzleKeys(OLD_VERSION))
    }

    @Test
    fun anUnratablePuzzleIsStoredWithoutScoreAndNotRetried() = runTest {
        var attempts = 0
        val keys = MutableStateFlow(setOf(KEY_A))
        val ratings = LocalPuzzleRatings(
            ratingDao = FakePuzzleRatingDao(),
            puzzleKeys = keys,
            applicationScope = backgroundScope,
            ratingDispatcher = UnconfinedTestDispatcher(testScheduler),
            ratePuzzle = { attempts++; null },
        )
        runCurrent()
        keys.value = setOf(KEY_A, KEY_B)
        runCurrent()

        assertEquals(2, attempts)
        assertEquals(emptyMap<String, Int>(), ratings.pathScores.first())
    }

    private class FakePuzzleRatingDao : PuzzleRatingDao {
        private val rows = MutableStateFlow<Map<String, PuzzleRatingEntity>>(emptyMap())

        override fun observeRatings(ratingVersion: Int): Flow<List<PuzzleRatingEntity>> =
            rows.map { all -> all.values.filter { it.ratingVersion == ratingVersion } }

        override suspend fun ratedPuzzleKeys(ratingVersion: Int): List<String> =
            rows.value.values.filter { it.ratingVersion == ratingVersion }.map { it.puzzleKey }

        override suspend fun upsert(rating: PuzzleRatingEntity) {
            rows.value += rating.puzzleKey to rating
        }

        override suspend fun deleteStale(ratingVersion: Int) {
            rows.value = rows.value.filterValues { it.ratingVersion == ratingVersion }
        }
    }

    private companion object {
        val KEY_A = "1".padEnd(81, '0')
        val KEY_B = "12".padEnd(81, '0')
        val KEY_C = "123".padEnd(81, '0')
        val OLD_VERSION = PuzzleDifficultyEvaluator.RATING_VERSION - 1
    }
}
