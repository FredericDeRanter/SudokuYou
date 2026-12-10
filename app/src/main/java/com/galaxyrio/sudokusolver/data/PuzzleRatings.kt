package com.galaxyrio.sudokusolver.data

import com.galaxyrio.sudokusolver.data.local.PuzzleRatingDao
import com.galaxyrio.sudokusolver.data.local.PuzzleRatingEntity
import com.galaxyrio.sudokusolver.domain.game.PuzzleDifficultyEvaluator
import com.galaxyrio.sudokusolver.domain.model.Sudoku
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Path scores of played puzzles, by puzzle key. */
interface PuzzleRatings {
    val pathScores: Flow<Map<String, Int>>
}

object EmptyPuzzleRatings : PuzzleRatings {
    override val pathScores: Flow<Map<String, Int>> = flowOf(emptyMap())
}

/**
 * Rates every puzzle in [puzzleKeys] once, in the background, and keeps the scores. Puzzles are
 * rated in the order given, so put the ones most likely on screen first. Scores of an older
 * [PuzzleDifficultyEvaluator.RATING_VERSION] are dropped and redone.
 */
class LocalPuzzleRatings(
    private val ratingDao: PuzzleRatingDao,
    puzzleKeys: Flow<Set<String>>,
    applicationScope: CoroutineScope,
    private val ratingDispatcher: CoroutineDispatcher = Dispatchers.Default.limitedParallelism(1),
    private val ratePuzzle: (Sudoku) -> Int? = { PuzzleDifficultyEvaluator().evaluate(it)?.pathScore },
) : PuzzleRatings {

    override val pathScores: Flow<Map<String, Int>> =
        ratingDao.observeRatings(RATING_VERSION).map { ratings ->
            buildMap {
                ratings.forEach { rating -> rating.pathScore?.let { put(rating.puzzleKey, it) } }
            }
        }

    init {
        applicationScope.launch {
            ratingDao.deleteStale(RATING_VERSION)
            // Saves happen on every move, but the set of puzzles rarely changes.
            puzzleKeys.distinctUntilChanged().conflate().collect { keys -> rateMissing(keys) }
        }
    }

    internal suspend fun rateMissing(puzzleKeys: Set<String>) {
        val rated = ratingDao.ratedPuzzleKeys(RATING_VERSION).toHashSet()
        for (key in puzzleKeys) {
            if (key in rated) continue
            val score = try {
                withContext(ratingDispatcher) { ratePuzzle(Sudoku.fromGridString(key)) }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                // A malformed key or a solver failure leaves the puzzle without a score.
                null
            }
            ratingDao.upsert(PuzzleRatingEntity(key, score, RATING_VERSION))
        }
    }

    private companion object {
        const val RATING_VERSION = PuzzleDifficultyEvaluator.RATING_VERSION
    }
}
