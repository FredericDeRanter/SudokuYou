package com.galaxyrio.sudokusolver.domain.game

import com.galaxyrio.sudokusolver.domain.model.Cell
import com.galaxyrio.sudokusolver.domain.model.Difficulty
import com.galaxyrio.sudokusolver.domain.model.Sudoku
import kotlin.math.abs
import kotlin.random.Random

class SudokuGenerator(
    private val random: Random = Random.Default,
    private val difficultyEvaluator: PuzzleDifficultyEvaluator = PuzzleDifficultyEvaluator(),
) {
    private val uniquenessChecker = UniqueSolutionChecker()

    /**
     * Generates a unique puzzle whose complete human-solver trace belongs to [difficulty].
     * Clue ranges only guide the digging search; they never decide the returned difficulty.
     * Puzzles that meet the level's [GenerationQuality] are preferred; when no attempt produces
     * one, the best puzzle at the right level is returned instead of failing.
     */
    fun generate(difficulty: Difficulty): Sudoku {
        val profile = GenerationProfile.forDifficulty(difficulty)
        val quality = GenerationQuality.forDifficulty(difficulty)
        var best: RatedCandidate? = null
        var solution = ValidSudokuGenerator(random).generateFullGrid()
        var hittingSetConstraints = HittingSetConstraints()

        repeat(profile.maxAttempts) { attempt ->
            if (attempt > 0 && attempt % DIG_PATHS_PER_SOLUTION == 0) {
                solution = ValidSudokuGenerator(random).generateFullGrid()
                hittingSetConstraints = HittingSetConstraints()
            }

            val grid = solution.deepCopy()
            val positions = (0 until Sudoku.CELL_COUNT).shuffled(random)
            var clueCount = Sudoku.CELL_COUNT
            var clueMask = CellMask81.FULL

            for (index in positions) {
                if (clueCount <= profile.minimumClues) break
                val row = index / Sudoku.GRID_SIZE
                val column = index % Sudoku.GRID_SIZE
                val removed = grid[row][column]
                if (removed == 0) continue

                val candidateClueMask = clueMask.without(index)
                if (!hittingSetConstraints.accepts(candidateClueMask)) continue

                grid[row][column] = 0
                when (val uniqueness = uniquenessChecker.check(grid, solution)) {
                    UniquenessResult.Unique -> {
                        clueMask = candidateClueMask
                    }
                    is UniquenessResult.Multiple -> {
                        hittingSetConstraints.add(uniqueness.differenceMask)
                        grid[row][column] = removed
                        continue
                    }
                    UniquenessResult.Invalid -> {
                        grid[row][column] = removed
                        continue
                    }
                }
                clueCount--

                if (clueCount > profile.startRatingAtClues) continue
                val puzzle = grid.toSudoku()
                val rating = difficultyEvaluator.evaluate(puzzle)
                if (rating?.difficulty == difficulty) {
                    val candidate = RatedCandidate(
                        sudoku = puzzle,
                        clueCount = clueCount,
                        pathScore = rating.pathScore,
                        meetsQuality = quality.accepts(rating),
                    )
                    val previousBest = best
                    if (previousBest == null || candidate.isBetterThan(previousBest, profile)) {
                        best = candidate
                    }
                    // A thin path at the right level keeps digging: removing clues usually adds
                    // work at the level rather than raising the level.
                    if (candidate.meetsQuality && clueCount <= profile.preferredClues) return puzzle
                } else if (rating == null || rating.difficulty.ordinal > difficulty.ordinal) {
                    // This removal left the requested logical envelope. Keep searching other clues
                    // from the last board that still had a complete in-range solve path.
                    grid[row][column] = removed
                    clueMask = clueMask.with(index)
                    clueCount++
                }
            }

            best?.takeIf { it.meetsQuality }?.let { return it.sudoku }
        }

        best?.let { return it.sudoku }
        error("Unable to generate a ${difficulty.name.lowercase()} puzzle with a complete trace.")
    }

    /**
     * Low-level unique-puzzle generator retained for tests and import tools. It deliberately does
     * not assign a difficulty; normal app code must call [generate] with a [Difficulty].
     */
    fun generateWithClueCount(clues: Int = 30): Sudoku {
        require(clues in 17 until Sudoku.CELL_COUNT) {
            "Clue count must be between 17 and 80."
        }

        val grid = ValidSudokuGenerator(random).generateFullGrid()
        val solution = grid.deepCopy()
        val hittingSetConstraints = HittingSetConstraints()
        val positions = (0 until Sudoku.CELL_COUNT).shuffled(random)
        var currentClues = Sudoku.CELL_COUNT
        var clueMask = CellMask81.FULL

        for (index in positions) {
            if (currentClues <= clues) break
            val row = index / Sudoku.GRID_SIZE
            val column = index % Sudoku.GRID_SIZE
            val removed = grid[row][column]
            val candidateClueMask = clueMask.without(index)
            if (!hittingSetConstraints.accepts(candidateClueMask)) continue

            grid[row][column] = 0
            when (val uniqueness = uniquenessChecker.check(grid, solution)) {
                UniquenessResult.Unique -> {
                    clueMask = candidateClueMask
                    currentClues--
                }
                is UniquenessResult.Multiple -> {
                    hittingSetConstraints.add(uniqueness.differenceMask)
                    grid[row][column] = removed
                }
                UniquenessResult.Invalid -> grid[row][column] = removed
            }
        }
        return grid.toSudoku()
    }

    private fun Array<IntArray>.deepCopy(): Array<IntArray> =
        Array(size) { row -> this[row].copyOf() }

    private fun Array<IntArray>.toSudoku(): Sudoku = Sudoku(
        flatMap { row ->
            row.map { value -> Cell(value = value, isFixed = value != 0) }
        }
    )

    private data class RatedCandidate(
        val sudoku: Sudoku,
        val clueCount: Int,
        val pathScore: Int,
        val meetsQuality: Boolean,
    ) {
        fun isBetterThan(other: RatedCandidate, profile: GenerationProfile): Boolean {
            if (meetsQuality != other.meetsQuality) return meetsQuality
            val distance = abs(clueCount - profile.preferredClues)
            val otherDistance = abs(other.clueCount - profile.preferredClues)
            return distance < otherDistance ||
                (distance == otherDistance && pathScore > other.pathScore)
        }
    }

    private data class GenerationProfile(
        val preferredClues: Int,
        val minimumClues: Int,
        val startRatingAtClues: Int,
        val maxAttempts: Int,
    ) {
        companion object {
            fun forDifficulty(difficulty: Difficulty): GenerationProfile = when (difficulty) {
                Difficulty.SIMPLE -> GenerationProfile(
                    preferredClues = 38,
                    minimumClues = 32,
                    startRatingAtClues = 50,
                    maxAttempts = 12,
                )
                Difficulty.EASY -> GenerationProfile(
                    preferredClues = 36,
                    minimumClues = 30,
                    startRatingAtClues = 46,
                    maxAttempts = 16,
                )
                Difficulty.MODERATE -> GenerationProfile(
                    preferredClues = 34,
                    minimumClues = 28,
                    startRatingAtClues = 42,
                    maxAttempts = 20,
                )
                Difficulty.INTRICATE -> GenerationProfile(
                    preferredClues = 32,
                    minimumClues = 26,
                    startRatingAtClues = 40,
                    maxAttempts = 40,
                )
                Difficulty.DIFFICULT -> GenerationProfile(
                    preferredClues = 30,
                    minimumClues = 25,
                    startRatingAtClues = 38,
                    maxAttempts = 80,
                )
                Difficulty.ANNOYING -> GenerationProfile(
                    preferredClues = 29,
                    minimumClues = 24,
                    startRatingAtClues = 36,
                    maxAttempts = 40,
                )
                Difficulty.DEVIOUS -> GenerationProfile(
                    preferredClues = 28,
                    minimumClues = 23,
                    startRatingAtClues = 34,
                    maxAttempts = 60,
                )
                Difficulty.FIENDISH -> GenerationProfile(
                    preferredClues = 26,
                    minimumClues = 21,
                    startRatingAtClues = 32,
                    maxAttempts = 60,
                )
                Difficulty.DIABOLICAL -> GenerationProfile(
                    preferredClues = 24,
                    minimumClues = 17,
                    startRatingAtClues = 30,
                    maxAttempts = 80,
                )
            }
        }
    }

    private companion object {
        const val DIG_PATHS_PER_SOLUTION = 4
    }
}
