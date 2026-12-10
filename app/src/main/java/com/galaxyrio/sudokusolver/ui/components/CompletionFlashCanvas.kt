package com.galaxyrio.sudokusolver.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.galaxyrio.sudokusolver.domain.solver.CellRef
import kotlin.math.min

/**
 * Briefly lights up [cells] whenever [flashId] changes: a quick fade in, then a slower fade out,
 * about a second in all. The last played id survives recreation, so rotating the screen does not
 * replay an old flash.
 */
@Composable
internal fun CompletionFlashCanvas(
    cells: Set<Int>,
    flashId: Long,
    modifier: Modifier = Modifier,
) {
    val color = MaterialTheme.colorScheme.primary
    val density = LocalDensity.current
    val outerInset = with(density) { 2.dp.toPx() }
    val blockGap = with(density) { 2.dp.toPx() }
    val cellGap = with(density) { 0.6.dp.toPx() }
    val intensity = remember { Animatable(0f) }
    var playedId by rememberSaveable { mutableLongStateOf(flashId) }

    LaunchedEffect(flashId) {
        if (flashId == playedId) return@LaunchedEffect
        playedId = flashId
        intensity.snapTo(0f)
        intensity.animateTo(1f, tween(durationMillis = 150))
        intensity.animateTo(0f, tween(durationMillis = 850, easing = FastOutSlowInEasing))
    }

    if (cells.isEmpty()) return
    Canvas(modifier = modifier) {
        val alpha = intensity.value * MAX_ALPHA
        if (alpha <= 0f) return@Canvas
        val geometry = BoardGeometry(
            boardSize = min(size.width, size.height),
            outerInset = outerInset,
            blockGap = blockGap,
            cellGap = cellGap,
            candidateInset = 0f,
        )
        cells.forEach { index ->
            val bounds = geometry.cellBounds(CellRef.fromIndex(index))
            drawRoundRect(
                color = color.copy(alpha = alpha),
                topLeft = bounds.topLeft,
                size = bounds.size,
                cornerRadius = CornerRadius(geometry.cellSize * 0.08f),
            )
        }
    }
}

private const val MAX_ALPHA = 0.55f
