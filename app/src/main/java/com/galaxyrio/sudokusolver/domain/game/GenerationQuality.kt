package com.galaxyrio.sudokusolver.domain.game

import com.galaxyrio.sudokusolver.domain.model.Difficulty

/**
 * What a generated puzzle needs beyond its hardest step to feel like its level. Without this a
 * puzzle with one Devious step among fifty singles counts as Devious.
 */
data class GenerationQuality(
    /** Steps the path needs at the puzzle's own level. */
    val minimumStepsAtLevel: Int,
    /** How many levels from Moderate up to just below the puzzle's level may be skipped. */
    val maximumMissingLevels: Int,
    val minimumPathScore: Int,
) {
    fun accepts(rating: PuzzleRating): Boolean =
        (rating.stepsByLevel[rating.difficulty] ?: 0) >= minimumStepsAtLevel &&
            missingLevels(rating) <= maximumMissingLevels &&
            rating.pathScore >= minimumPathScore

    companion object {
        private val NONE = GenerationQuality(
            minimumStepsAtLevel = 1,
            maximumMissingLevels = Int.MAX_VALUE,
            minimumPathScore = 0,
        )

        fun forDifficulty(difficulty: Difficulty): GenerationQuality = when (difficulty) {
            // The lowest levels are short by nature; their paths hardly vary.
            Difficulty.SIMPLE, Difficulty.EASY, Difficulty.MODERATE -> NONE
            // Floors sit near the lower quartile of puzzles that pass the step rule (difficulty
            // report, December 2026), cutting the lightest quarter of each level.
            Difficulty.INTRICATE -> stricter(minimumPathScore = 62)
            Difficulty.DIFFICULT -> stricter(minimumPathScore = 75)
            Difficulty.ANNOYING -> stricter(minimumPathScore = 95)
            Difficulty.DEVIOUS -> stricter(minimumPathScore = 125)
            Difficulty.FIENDISH -> stricter(minimumPathScore = 240)
            Difficulty.DIABOLICAL -> stricter(minimumPathScore = 450)
        }

        private fun stricter(minimumPathScore: Int) = GenerationQuality(
            minimumStepsAtLevel = 2,
            maximumMissingLevels = 1,
            minimumPathScore = minimumPathScore,
        )

        fun missingLevels(rating: PuzzleRating): Int = Difficulty.entries.count { level ->
            level.ordinal >= Difficulty.MODERATE.ordinal &&
                level.ordinal < rating.difficulty.ordinal &&
                level !in rating.stepsByLevel
        }
    }
}
