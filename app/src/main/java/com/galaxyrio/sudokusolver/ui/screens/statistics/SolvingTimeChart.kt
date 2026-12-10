package com.galaxyrio.sudokusolver.ui.screens.statistics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.galaxyrio.sudokusolver.R
import com.galaxyrio.sudokusolver.domain.model.Difficulty
import com.galaxyrio.sudokusolver.domain.model.FinishedGame
import com.galaxyrio.sudokusolver.ui.theme.SudokuYouTheme
import com.galaxyrio.sudokusolver.ui.util.formatElapsedTime
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.ceil

/**
 * Solving times of [games] (one level) over time: a dot per game at the moment it was finished,
 * and a line through the average of each day, week or month (see [chooseTrendUnit]).
 */
@Composable
internal fun SolvingTimeChart(
    games: List<FinishedGame>,
    modifier: Modifier = Modifier,
) {
    val zone = remember { ZoneId.systemDefault() }
    val unit = remember(games) { chooseTrendUnit(games, zone) }
    val trend = remember(games, unit) { solvingTimeTrend(games, unit, zone) }
    val dateFormat = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val firstDay = trend.first().start
    val lastDay = trend.last().start.endOf(unit)
    val textMeasurer = rememberTextMeasurer()
    val colors = MaterialTheme.colorScheme
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = colors.onSurfaceVariant)
    val axis = remember(games) { minuteAxis(games.maxOf { it.solvingTimeSeconds }) }
    val minuteLabels = axis.gridMinutes.map { stringResource(R.string.statistics_minutes, it) }
    val description = stringResource(
        R.string.statistics_trend_description,
        games.size,
        firstDay.format(dateFormat),
        trend.last().start.format(dateFormat),
        formatElapsedTime(trend.first().averageSeconds),
        formatElapsedTime(trend.last().averageSeconds),
    )

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .semantics { contentDescription = description },
        ) {
            val maxSeconds = axis.topMinutes * 60f
            val leftAxis = 48.dp.toPx()
            val bottomAxis = 20.dp.toPx()
            val plotWidth = size.width - leftAxis
            val plotHeight = size.height - bottomAxis
            val startMillis = firstDay.startMillis(zone)
            val spanMillis = (lastDay.startMillis(zone) - startMillis).coerceAtLeast(1L)

            fun x(millis: Long) = leftAxis + plotWidth * (millis - startMillis) / spanMillis
            fun y(seconds: Long) = plotHeight * (1f - seconds / maxSeconds)

            // Gridlines on round minutes, labelled "10 min" and so on.
            axis.gridMinutes.forEachIndexed { index, minutes ->
                val lineY = y(minutes * 60L)
                drawLine(
                    color = colors.outlineVariant,
                    start = Offset(leftAxis, lineY),
                    end = Offset(size.width, lineY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = if (minutes == 0) null else PathEffect.dashPathEffect(
                        floatArrayOf(4.dp.toPx(), 4.dp.toPx()),
                    ),
                )
                val label = textMeasurer.measure(minuteLabels[index], labelStyle)
                drawText(
                    textLayoutResult = label,
                    topLeft = Offset(
                        x = leftAxis - label.size.width - 6.dp.toPx(),
                        y = (lineY - label.size.height / 2f)
                            .coerceIn(0f, plotHeight - label.size.height),
                    ),
                )
            }

            // First and last date under the plot.
            val firstLabel = textMeasurer.measure(firstDay.format(dateFormat), labelStyle)
            val lastLabel = textMeasurer.measure(trend.last().start.format(dateFormat), labelStyle)
            drawText(firstLabel, topLeft = Offset(leftAxis, plotHeight + 4.dp.toPx()))
            if (trend.size > 1) {
                drawText(
                    lastLabel,
                    topLeft = Offset(size.width - lastLabel.size.width, plotHeight + 4.dp.toPx()),
                )
            }

            // One dot per game.
            games.forEach { game ->
                drawCircle(
                    color = colors.onSurfaceVariant.copy(alpha = 0.55f),
                    radius = 3.dp.toPx(),
                    center = Offset(x(game.finishedAtEpochMillis), y(game.solvingTimeSeconds)),
                )
            }

            // The average per unit, drawn at the middle of each day, week or month.
            val averagePoints = trend.map { point ->
                val middle = (point.start.startMillis(zone) +
                    point.start.endOf(unit).startMillis(zone)) / 2
                Offset(x(middle), y(point.averageSeconds))
            }
            if (averagePoints.size > 1) {
                val path = Path().apply {
                    moveTo(averagePoints.first().x, averagePoints.first().y)
                    averagePoints.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(
                    path = path,
                    color = colors.primary,
                    style = Stroke(
                        width = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
            averagePoints.forEach { center ->
                drawCircle(color = colors.primary, radius = 4.dp.toPx(), center = center)
            }
        }
        Text(
            text = stringResource(
                when (unit) {
                    TrendUnit.DAY -> R.string.statistics_trend_legend_day
                    TrendUnit.WEEK -> R.string.statistics_trend_legend_week
                    TrendUnit.MONTH -> R.string.statistics_trend_legend_month
                }
            ),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/** The top of the time axis and its gridlines, in whole minutes. */
internal data class MinuteAxis(val topMinutes: Int, val gridMinutes: List<Int>)

/**
 * A round step (1, 2, 5, 10 … minutes) giving at most five intervals, with the top gridline at or
 * above the slowest game plus a tenth, so the slowest dot never touches the top. Beyond five
 * hours the step is a whole number of hours.
 */
internal fun minuteAxis(slowestSeconds: Long): MinuteAxis {
    val neededMinutes = maxOf(1, ceil(slowestSeconds * 1.1 / 60).toInt())
    val step = NICE_MINUTE_STEPS.firstOrNull { neededMinutes <= it * MAX_INTERVALS }
        ?: (ceil(neededMinutes / (MAX_INTERVALS * 60.0)).toInt() * 60)
    val top = (neededMinutes + step - 1) / step * step
    return MinuteAxis(topMinutes = top, gridMinutes = (0..top step step).toList())
}

private val NICE_MINUTE_STEPS = listOf(1, 2, 5, 10, 15, 20, 30, 60)
private const val MAX_INTERVALS = 5

private fun LocalDate.startMillis(zone: ZoneId): Long =
    atStartOfDay(zone).toInstant().toEpochMilli()

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun SolvingTimeChartPreview() {
    val start = LocalDate.of(2026, 10, 1).atStartOfDay(ZoneId.systemDefault()).toInstant()
    // Eleven weeks of play, getting a little faster, with some slow outliers.
    val games = List(24) { index ->
        FinishedGame(
            puzzleKey = "p$index",
            difficulty = Difficulty.MODERATE,
            finishedAtEpochMillis = start.toEpochMilli() + index * 3L * 24 * 3600 * 1000,
            solvingTimeSeconds = 900L - index * 15 + if (index % 5 == 0) 240 else 0,
        )
    }
    SudokuYouTheme(dynamicColor = false) {
        Surface {
            SolvingTimeChart(games = games, modifier = Modifier.padding(16.dp))
        }
    }
}
