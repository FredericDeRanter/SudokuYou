package com.galaxyrio.sudokusolver.domain.solver

import com.galaxyrio.sudokusolver.domain.model.Sudoku

class HumanSolver(
    private val detectors: List<TechniqueDetector> = defaultDetectors(),
) {
    init {
        require(detectors.isNotEmpty())
    }

    fun nextStep(state: SolverState): SolveStep? {
        if (!state.isValid() || state.isSolved()) return null
        return detectors.firstNotNullOfOrNull { detector -> detector.find(state) }
    }

    fun solveTrace(
        sudoku: Sudoku,
        maxSteps: Int = DEFAULT_MAX_STEPS,
    ): SolveTrace = solveTrace(SolverState.fromSudoku(sudoku), maxSteps)

    fun solveTrace(
        initialState: SolverState,
        maxSteps: Int = DEFAULT_MAX_STEPS,
    ): SolveTrace {
        require(maxSteps > 0)

        val steps = mutableListOf<SolveStep>()
        val states = mutableListOf(initialState)
        var currentState = initialState

        if (!currentState.isValid()) {
            return SolveTrace(initialState, steps, states, SolveTraceStatus.INVALID)
        }
        if (currentState.isSolved()) {
            return SolveTrace(initialState, steps, states, SolveTraceStatus.SOLVED)
        }

        repeat(maxSteps) {
            val step = nextStep(currentState)
                ?: return SolveTrace(initialState, steps, states, SolveTraceStatus.STALLED)
            val nextState = currentState.apply(step)
            if (nextState == currentState || !nextState.isValid()) {
                return SolveTrace(initialState, steps, states, SolveTraceStatus.INVALID)
            }

            steps += step
            states += nextState
            currentState = nextState
            if (currentState.isSolved()) {
                return SolveTrace(initialState, steps, states, SolveTraceStatus.SOLVED)
            }
        }

        return SolveTrace(initialState, steps, states, SolveTraceStatus.STALLED)
    }

    companion object {
        private const val DEFAULT_MAX_STEPS = 1_000

        /**
         * Deterministic, easiest-first order. The same trace rates generated puzzles, so the
         * order must never try a technique before one of a lower level; the levels are listed in
         * `StepDifficulty.kt`, and a test checks this list against them.
         */
        fun defaultDetectors(): List<TechniqueDetector> = listOf(
            // Simple
            LastDigitDetector(),
            HiddenSingleDetector(houseTypes = setOf(HouseType.BOX)),
            // Easy
            HiddenSingleDetector(houseTypes = setOf(HouseType.ROW, HouseType.COLUMN)),
            // Moderate
            NakedSingleDetector(),
            PointingCandidatesDetector(directOnly = true),
            // Intricate
            PointingCandidatesDetector(),
            ClaimingCandidatesDetector(),
            NakedSubsetDetector(subsetSize = 2),
            // Difficult
            HiddenSubsetDetector(subsetSize = 2),
            NakedSubsetDetector(subsetSize = 3),
            BasicFishDetector(size = 2),
            RemotePairDetector(),
            UniqueRectangleDetector(UniqueRectangleDetector.BASIC_TYPES),
            BugPlusOneDetector(),
            // Annoying
            HiddenSubsetDetector(subsetSize = 3),
            SkyscraperDetector(),
            TwoStringKiteDetector(),
            TurbotCraneDetector(),
            FinnedFishDetector(size = 2),
            BasicFishDetector(size = 3),
            WWingDetector(compact = true),
            EmptyRectangleDetector(),
            FinnedFishDetector(size = 3),
            // Devious. A spread-out W-Wing reports the W_WING technique, whose base level is
            // Annoying, so it goes first here to keep the list sorted by base level.
            WWingDetector(compact = false),
            XYWingDetector(),
            XYZWingDetector(),
            BasicFishDetector(size = 4),
            WXYZWingDetector(),
            ChuteRemotePairDetector(),
            UniqueRectangleDetector(UniqueRectangleDetector.EXTENDED_TYPES),
            // Fiendish
            NakedSubsetDetector(subsetSize = 4),
            HiddenSubsetDetector(subsetSize = 4),
            SimpleColoringDetector(),
            FinnedFishDetector(size = 4),
            XChainDetector(),
            GroupedXChainDetector(),
            NYWingDetector(size = 5),
            NYWingDetector(size = 6),
            NYWingDetector(size = 7),
            NYWingDetector(size = 8),
            NYWingDetector(size = 9),
            XYChainDetector(),
            // Diabolical
            SueDeCoqDetector(subsetSize = 2),
            SueDeCoqDetector(subsetSize = 3),
            BasicFishDetector(size = 5),
            BasicFishDetector(size = 6),
            BasicFishDetector(size = 7),
            ThreeDMedusaDetector(),
            AicDetector(),
            ForcingChainDetector(),
        )
    }
}
