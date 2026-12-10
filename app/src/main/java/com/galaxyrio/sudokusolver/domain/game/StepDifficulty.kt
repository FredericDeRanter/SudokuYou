package com.galaxyrio.sudokusolver.domain.game

import com.galaxyrio.sudokusolver.domain.model.Difficulty
import com.galaxyrio.sudokusolver.domain.solver.HouseType
import com.galaxyrio.sudokusolver.domain.solver.SolveStep
import com.galaxyrio.sudokusolver.domain.solver.SolveTrace
import com.galaxyrio.sudokusolver.domain.solver.TechniqueId
import com.galaxyrio.sudokusolver.domain.solver.isCompactWWing

/**
 * The level of step [stepIndex] in this trace. Two techniques depend on how they are used:
 * a hidden single is easier to see in a box than in a row or column, a pointing move that
 * immediately gives a digit ("direct pointing") is easier than one that only clears candidates,
 * and a W-Wing within one band or stack is easier than a spread-out one.
 */
fun SolveTrace.stepDifficulty(stepIndex: Int): Difficulty {
    val step = steps[stepIndex]
    return when (step.technique) {
        TechniqueId.HIDDEN_SINGLE ->
            if (step.isInBox()) Difficulty.SIMPLE else Difficulty.EASY
        TechniqueId.POINTING_PAIR, TechniqueId.POINTING_TRIPLE -> {
            // Singles are always tried first, so a single right after this step was enabled by it.
            val givesDigit = steps.getOrNull(stepIndex + 1)?.placements?.isNotEmpty() == true
            if (givesDigit) Difficulty.MODERATE else Difficulty.INTRICATE
        }
        TechniqueId.W_WING -> {
            val bridgeCells = step.evidence.causeCells - step.evidence.wingCells
            if (isCompactWWing(step.evidence.wingCells, bridgeCells)) {
                Difficulty.ANNOYING
            } else {
                Difficulty.DEVIOUS
            }
        }
        else -> step.technique.baseDifficulty
    }
}

private fun SolveStep.isInBox(): Boolean = evidence.houses.firstOrNull()?.type == HouseType.BOX

/**
 * The level at which a technique is first needed. The table follows the level list published by
 * Enjoy Sudoku (Simple … Fiendish); techniques that list does not name are placed by judgement,
 * and everything beyond its Fiendish level is [Difficulty.DIABOLICAL].
 *
 * `HumanSolver.defaultDetectors()` must try techniques in this order, or puzzles are over-rated.
 */
val TechniqueId.baseDifficulty: Difficulty
    get() = when (this) {
        TechniqueId.LAST_DIGIT -> Difficulty.SIMPLE

        // In a box this is SIMPLE; see stepDifficulty.
        TechniqueId.HIDDEN_SINGLE -> Difficulty.EASY

        TechniqueId.NAKED_SINGLE -> Difficulty.MODERATE

        // Direct pointing is MODERATE; see stepDifficulty.
        TechniqueId.POINTING_PAIR,
        TechniqueId.POINTING_TRIPLE,
        TechniqueId.CLAIMING_PAIR,
        TechniqueId.CLAIMING_TRIPLE,
        TechniqueId.NAKED_PAIR,
        TechniqueId.LOCKED_PAIR -> Difficulty.INTRICATE

        TechniqueId.NAKED_TRIPLE,
        TechniqueId.LOCKED_TRIPLE,
        TechniqueId.HIDDEN_PAIR,
        TechniqueId.X_WING,
        TechniqueId.REMOTE_PAIR,
        TechniqueId.UNIQUE_RECTANGLE_TYPE_1,
        TechniqueId.UNIQUE_RECTANGLE_TYPE_1M,
        TechniqueId.UNIQUE_RECTANGLE_TYPE_2,
        TechniqueId.UNIQUE_RECTANGLE_TYPE_3,
        TechniqueId.UNIQUE_RECTANGLE_TYPE_4,
        TechniqueId.UNIQUE_RECTANGLE_TYPE_4M,
        TechniqueId.BUG_PLUS_ONE -> Difficulty.DIFFICULT

        TechniqueId.HIDDEN_TRIPLE,
        TechniqueId.FINNED_X_WING,
        TechniqueId.SWORDFISH,
        TechniqueId.FINNED_SWORDFISH,
        // Spread-out W-Wings are DEVIOUS; see stepDifficulty.
        TechniqueId.W_WING,
        TechniqueId.SKYSCRAPER,
        TechniqueId.TWO_STRING_KITE,
        TechniqueId.TURBOT_CRANE,
        TechniqueId.EMPTY_RECTANGLE -> Difficulty.ANNOYING

        TechniqueId.JELLYFISH,
        TechniqueId.XY_WING,
        TechniqueId.XYZ_WING,
        TechniqueId.WXYZ_WING,
        TechniqueId.UNIQUE_RECTANGLE_TYPE_5,
        TechniqueId.UNIQUE_RECTANGLE_TYPE_5P,
        TechniqueId.UNIQUE_RECTANGLE_TYPE_6,
        TechniqueId.UNIQUE_RECTANGLE_TYPE_7,
        TechniqueId.CHUTE_REMOTE_PAIR_SINGLE,
        TechniqueId.CHUTE_REMOTE_PAIR_DOUBLE,
        TechniqueId.CHUTE_REMOTE_PAIR_BONUS -> Difficulty.DEVIOUS

        TechniqueId.NAKED_QUAD,
        TechniqueId.HIDDEN_QUAD,
        TechniqueId.SIMPLE_COLORING_TYPE_1,
        TechniqueId.SIMPLE_COLORING_TYPE_2,
        TechniqueId.FINNED_JELLYFISH,
        TechniqueId.X_CHAIN,
        TechniqueId.X_CHAIN_LOOP,
        TechniqueId.X_CHAIN_ONE_ENDPOINT,
        TechniqueId.GROUPED_X_CHAIN,
        TechniqueId.XY_CHAIN,
        TechniqueId.XY_CHAIN_LOOP,
        TechniqueId.FIVE_Y_WING,
        TechniqueId.SIX_Y_WING,
        TechniqueId.SEVEN_Y_WING,
        TechniqueId.EIGHT_Y_WING,
        TechniqueId.NINE_Y_WING -> Difficulty.FIENDISH

        TechniqueId.SUE_DE_COQ_TYPE_1,
        TechniqueId.SUE_DE_COQ_TYPE_2,
        TechniqueId.STARFISH,
        TechniqueId.WHALE,
        TechniqueId.LEVIATHAN,
        TechniqueId.THREE_D_MEDUSA,
        TechniqueId.AIC,
        TechniqueId.NISHIO_FORCING_CHAIN,
        TechniqueId.NISHIO_FORCING_NET,
        TechniqueId.DIGIT_FORCING_CHAIN,
        TechniqueId.DIGIT_FORCING_NET,
        TechniqueId.CELL_FORCING_CHAIN,
        TechniqueId.CELL_FORCING_NET,
        TechniqueId.REGION_FORCING_CHAIN,
        TechniqueId.REGION_FORCING_NET -> Difficulty.DIABOLICAL
    }
