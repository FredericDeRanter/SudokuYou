package com.galaxyrio.sudokusolver.domain.game

import com.galaxyrio.sudokusolver.domain.model.Difficulty
import com.galaxyrio.sudokusolver.domain.model.Sudoku
import com.galaxyrio.sudokusolver.domain.solver.HumanSolver
import com.galaxyrio.sudokusolver.domain.solver.SolveTrace
import com.galaxyrio.sudokusolver.domain.solver.SolveTraceStatus
import com.galaxyrio.sudokusolver.domain.solver.TechniqueId

data class PuzzleRating(
    val difficulty: Difficulty,
    /** The technique of the first step at the puzzle's level. */
    val hardestTechnique: TechniqueId,
    val trace: SolveTrace,
    /** Used only to prefer richer puzzles within the same level, never to cross level boundaries. */
    val pathScore: Int,
)

/** Rates a puzzle with the exact same ordered human solver used by hints. */
class PuzzleDifficultyEvaluator(
    private val solver: HumanSolver = HumanSolver(),
) {
    fun evaluate(sudoku: Sudoku): PuzzleRating? {
        val trace = solver.solveTrace(sudoku)
        if (trace.status != SolveTraceStatus.SOLVED || trace.steps.isEmpty()) return null

        val stepLevels = trace.steps.indices.map(trace::stepDifficulty)
        val hardestIndex = stepLevels.indices.maxBy { stepLevels[it].ordinal }
        return PuzzleRating(
            difficulty = stepLevels[hardestIndex],
            hardestTechnique = trace.steps[hardestIndex].technique,
            trace = trace,
            pathScore = trace.steps.indices.sumOf { index ->
                LEVEL_WEIGHTS.getValue(stepLevels[index]) +
                    trace.steps[index].evidence.inferenceGraph.nodes.size
                        .coerceAtMost(MAX_GRAPH_BONUS)
            },
        )
    }

    private companion object {
        const val MAX_GRAPH_BONUS = 20
        val LEVEL_WEIGHTS = mapOf(
            Difficulty.SIMPLE to 1,
            Difficulty.EASY to 1,
            Difficulty.MODERATE to 2,
            Difficulty.INTRICATE to 4,
            Difficulty.DIFFICULT to 8,
            Difficulty.ANNOYING to 12,
            Difficulty.DEVIOUS to 16,
            Difficulty.FIENDISH to 32,
            Difficulty.DIABOLICAL to 64,
        )
    }
}
