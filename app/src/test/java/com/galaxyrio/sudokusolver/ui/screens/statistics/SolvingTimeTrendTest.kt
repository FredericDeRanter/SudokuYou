package com.galaxyrio.sudokusolver.ui.screens.statistics

import com.galaxyrio.sudokusolver.domain.model.Difficulty
import com.galaxyrio.sudokusolver.domain.model.FinishedGame
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class SolvingTimeTrendTest {

    private val zone = ZoneOffset.UTC

    @Test
    fun unitGrowsWithTheSpanOfTheSolves() {
        assertEquals(TrendUnit.DAY, chooseTrendUnit(emptyList(), zone))
        assertEquals(TrendUnit.DAY, chooseTrendUnit(listOf(game("2026-12-01"), game("2026-12-20")), zone))
        assertEquals(TrendUnit.WEEK, chooseTrendUnit(listOf(game("2026-09-01"), game("2026-12-20")), zone))
        assertEquals(TrendUnit.MONTH, chooseTrendUnit(listOf(game("2025-12-01"), game("2026-12-20")), zone))
    }

    @Test
    fun averagesArePerUnitAndOldestFirst() {
        val games = listOf(
            game("2026-12-09", seconds = 600), // Wednesday
            game("2026-12-07", seconds = 400), // Monday, same week
            game("2026-12-14", seconds = 300), // next Monday
        )

        val weekly = solvingTimeTrend(games, TrendUnit.WEEK, zone)

        assertEquals(
            listOf(
                TrendPoint(LocalDate.parse("2026-12-07"), averageSeconds = 500, gameCount = 2),
                TrendPoint(LocalDate.parse("2026-12-14"), averageSeconds = 300, gameCount = 1),
            ),
            weekly,
        )
        assertEquals(1, solvingTimeTrend(games, TrendUnit.MONTH, zone).size)
        assertEquals(3, solvingTimeTrend(games, TrendUnit.DAY, zone).size)
    }

    @Test
    fun timeAxisUsesRoundMinutesJustAboveTheSlowestGame() {
        // 19 minutes plus a tenth needs 21; steps of 5 give 0, 5 … 25.
        assertEquals(MinuteAxis(25, listOf(0, 5, 10, 15, 20, 25)), minuteAxis(19 * 60L))
        assertEquals(MinuteAxis(4, listOf(0, 1, 2, 3, 4)), minuteAxis(200))
        assertEquals(MinuteAxis(1, listOf(0, 1)), minuteAxis(0))
        // Very long games switch to whole hours.
        assertEquals(60, minuteAxis(4 * 3600L).gridMinutes[1])
    }

    private fun game(date: String, seconds: Long = 300) = FinishedGame(
        puzzleKey = date,
        difficulty = Difficulty.MODERATE,
        finishedAtEpochMillis = LocalDate.parse(date).atTime(12, 0).toInstant(zone).toEpochMilli(),
        solvingTimeSeconds = seconds,
    )
}
