package com.galaxyrio.sudokusolver.ui.screens.statistics

import com.galaxyrio.sudokusolver.domain.model.FinishedGame
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** The unit the trend line averages over; picked from how long the solves span. */
enum class TrendUnit { DAY, WEEK, MONTH }

/** Average solving time of the games finished in one [unit] starting at [start]. */
data class TrendPoint(
    val start: LocalDate,
    val averageSeconds: Long,
    val gameCount: Int,
)

/** Up to a month of solves: per day; up to half a year: per week; longer: per month. */
fun chooseTrendUnit(games: List<FinishedGame>, zone: ZoneId): TrendUnit {
    if (games.isEmpty()) return TrendUnit.DAY
    val first = games.minOf { it.finishedAtEpochMillis }.toLocalDate(zone)
    val last = games.maxOf { it.finishedAtEpochMillis }.toLocalDate(zone)
    val days = ChronoUnit.DAYS.between(first, last)
    return when {
        days <= MAX_DAYS_PER_DAY -> TrendUnit.DAY
        days <= MAX_DAYS_PER_WEEK -> TrendUnit.WEEK
        else -> TrendUnit.MONTH
    }
}

/** One point per day, week or month that has solves, oldest first. Weeks start on Monday. */
fun solvingTimeTrend(
    games: List<FinishedGame>,
    unit: TrendUnit,
    zone: ZoneId,
): List<TrendPoint> = games
    .groupBy { it.finishedAtEpochMillis.toLocalDate(zone).startOf(unit) }
    .toSortedMap()
    .map { (start, group) ->
        TrendPoint(
            start = start,
            averageSeconds = group.sumOf { it.solvingTimeSeconds } / group.size,
            gameCount = group.size,
        )
    }

fun LocalDate.startOf(unit: TrendUnit): LocalDate = when (unit) {
    TrendUnit.DAY -> this
    TrendUnit.WEEK -> with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    TrendUnit.MONTH -> withDayOfMonth(1)
}

fun LocalDate.endOf(unit: TrendUnit): LocalDate = when (unit) {
    TrendUnit.DAY -> plusDays(1)
    TrendUnit.WEEK -> plusWeeks(1)
    TrendUnit.MONTH -> plusMonths(1)
}

fun Long.toLocalDate(zone: ZoneId): LocalDate = Instant.ofEpochMilli(this).atZone(zone).toLocalDate()

private const val MAX_DAYS_PER_DAY = 31L
private const val MAX_DAYS_PER_WEEK = 183L
