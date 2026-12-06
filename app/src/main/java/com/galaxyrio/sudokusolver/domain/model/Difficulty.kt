package com.galaxyrio.sudokusolver.domain.model

import androidx.annotation.Keep
import kotlinx.serialization.Serializable

/**
 * Puzzle levels, easiest first. A puzzle's level is the level of the hardest step its solve path
 * needs; see `StepDifficulty.kt` for the techniques behind each level. Stored by name, and
 * compared by ordinal, so keep the order and never rename a value without a database migration.
 */
@Keep
@Serializable
enum class Difficulty {
    SIMPLE,
    EASY,
    MODERATE,
    INTRICATE,
    DIFFICULT,
    ANNOYING,
    DEVIOUS,
    FIENDISH,
    DIABOLICAL,
}
