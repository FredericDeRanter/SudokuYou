package com.galaxyrio.sudokusolver.ui.components

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ButtonGroupScope
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.galaxyrio.sudokusolver.R
import com.galaxyrio.sudokusolver.domain.model.AdvancedNoteLineStyle
import com.galaxyrio.sudokusolver.ui.guide.GuideTarget
import com.galaxyrio.sudokusolver.ui.guide.guideTarget
import com.galaxyrio.sudokusolver.ui.theme.LocalSelectionColors
import com.galaxyrio.sudokusolver.ui.theme.numberColorScheme

@Composable
fun NumberPad(
    selectedNumber: Int?,
    onNumberClick: (Int) -> Unit,
    onBackgroundClick: () -> Unit,
    modifier: Modifier = Modifier,
    onPadBoundsChanged: ((Rect) -> Unit)? = null,
    candidateNumbers: Set<Int> = emptySet(),
    shapeHighlight: Boolean = true,
    outlineHighlight: Boolean = false,
    onButtonLongClick: ((() -> Unit) -> Unit)? = null,
    remainingCounts: Map<Int, Int>? = null,
    completedNumbers: Set<Int> = emptySet(),
) {
    val backgroundInteraction = remember { MutableInteractionSource() }
    val clearSelectionLabel = stringResource(R.string.game_clear_selection)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = backgroundInteraction,
                indication = null,
                onClickLabel = clearSelectionLabel,
                onClick = onBackgroundClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Match the button group's spacing so a square pad has circular resting buttons.
        // Shorter windows keep room for the digits and press animation horizontally.
        val padHeight = minOf(maxWidth, maxHeight, 360.dp)
        val padWidth = padHeight.coerceAtLeast(264.dp).coerceAtMost(maxWidth)
        val padSpacing = ButtonGroupDefaults.HorizontalArrangement.spacing

        Column(
            modifier = Modifier
                .size(width = padWidth, height = padHeight)
                .guideTarget(GuideTarget.NUMBERS)
                .onGloballyPositioned { coordinates ->
                    onPadBoundsChanged?.invoke(coordinates.boundsInWindow())
                },
            verticalArrangement = Arrangement.spacedBy(padSpacing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            (1..9).chunked(3).forEach { rowNumbers ->
                NumberButtonGroup(
                    numbers = rowNumbers,
                    selectedNumber = selectedNumber,
                    candidateNumbers = candidateNumbers,
                    shapeHighlight = shapeHighlight,
                    outlineHighlight = outlineHighlight,
                    onButtonLongClick = onButtonLongClick,
                    onNumberClick = onNumberClick,
                    remainingCounts = remainingCounts,
                    completedNumbers = completedNumbers,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun NumberButtonGroup(
    numbers: List<Int>,
    selectedNumber: Int?,
    candidateNumbers: Set<Int>,
    shapeHighlight: Boolean,
    outlineHighlight: Boolean,
    onButtonLongClick: ((() -> Unit) -> Unit)?,
    onNumberClick: (Int) -> Unit,
    remainingCounts: Map<Int, Int>?,
    completedNumbers: Set<Int>,
    modifier: Modifier = Modifier,
) {
    val interactionSources = remember(numbers) {
        List(numbers.size) { MutableInteractionSource() }
    }
    val layoutDirection = LocalLayoutDirection.current
    val compressionLimit = ButtonDefaults.ContentPadding.calculateEndPadding(layoutDirection)
    // Retain horizontal padding for the group's compression without squeezing the digit vertically.
    val contentPadding = PaddingValues(horizontal = compressionLimit)

    ButtonGroup(
        overflowIndicator = { menuState ->
            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
        },
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        numbers.forEachIndexed { index, number ->
            val interactionSource = interactionSources[index]
            customItem(
                buttonGroupContent = {
                    NumberButton(
                        number = number,
                        isSelected = selectedNumber == number,
                        showCandidateDot = number in candidateNumbers,
                        remaining = remainingCounts?.get(number),
                        isCompleted = number in completedNumbers,
                        shapeHighlight = shapeHighlight,
                        outlineHighlight = outlineHighlight,
                        onButtonLongClick = onButtonLongClick,
                        onClick = { onNumberClick(number) },
                        interactionSource = interactionSource,
                        contentPadding = contentPadding,
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(
                                interactionSource = interactionSource,
                                compressionLimit = compressionLimit,
                            )
                            .fillMaxHeight(),
                    )
                },
                menuContent = { menuState ->
                    val onClick = {
                        onNumberClick(number)
                        menuState.dismiss()
                    }
                    DropdownMenuItem(
                        modifier = Modifier.onLongPressAction(
                            onButtonLongClick?.let { perform -> { perform(onClick) } }
                        ),
                        text = {
                            Text(number.toString(), color = numberColorScheme(number).onSurface)
                        },
                        onClick = onClick,
                    )
                },
            )
        }
    }
}

@Composable
fun AdvancedNumberPad(
    isAdvancedNoteMode: Boolean,
    selectedNumber: Int?,
    highlightedNumbers: Set<Int>,
    showBivalueHighlights: Boolean,
    frameHighlights: Boolean,
    isPaintSelected: Boolean,
    isSolidLineSelected: Boolean,
    isDashedLineSelected: Boolean,
    onNumberClick: (Int) -> Unit,
    onAdvancedNoteModeClick: () -> Unit,
    onBivalueClick: () -> Unit,
    onPaintClick: () -> Unit,
    onFrameClick: () -> Unit,
    onSolidLineClick: () -> Unit,
    onDashedLineClick: () -> Unit,
    onBackgroundClick: () -> Unit,
    modifier: Modifier = Modifier,
    onPadBoundsChanged: ((Rect) -> Unit)? = null,
    candidateNumbers: Set<Int> = emptySet(),
    shapeHighlight: Boolean = true,
    outlineHighlight: Boolean = false,
    onButtonLongClick: ((() -> Unit) -> Unit)? = null,
    remainingCounts: Map<Int, Int>? = null,
    completedNumbers: Set<Int> = emptySet(),
) {
    val backgroundInteraction = remember { MutableInteractionSource() }
    val clearSelectionLabel = stringResource(R.string.game_clear_selection)
    val digitSelection = if (isAdvancedNoteMode) {
        highlightedNumbers
    } else {
        setOfNotNull(selectedNumber)
    }
    val advancedNoteModeDescription = stringResource(R.string.game_advanced_note_mode)
    val bivalueDescription = stringResource(R.string.game_advanced_bivalue)
    val paintDescription = stringResource(R.string.game_advanced_paint)
    val frameDescription = stringResource(R.string.game_advanced_frame)
    val solidLineDescription = stringResource(R.string.game_advanced_solid_line)
    val dashedLineDescription = stringResource(R.string.game_advanced_dashed_line)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = backgroundInteraction,
                indication = null,
                onClickLabel = clearSelectionLabel,
                onClick = onBackgroundClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val padWidth = minOf(maxWidth, 480.dp)
        val padHeight = minOf(maxHeight, padWidth * 0.60f, 264.dp)
        // Outward focus rings need enough separation when adjacent rows are selected.
        val rowSpacing = if (outlineHighlight) 12.dp else 8.dp

        Column(
            modifier = Modifier
                .width(padWidth)
                .height(padHeight)
                .onGloballyPositioned { coordinates ->
                    onPadBoundsChanged?.invoke(coordinates.boundsInWindow())
                },
            verticalArrangement = Arrangement.spacedBy(rowSpacing),
        ) {
            AdvancedPadRow(
                modifier = Modifier.weight(1f),
            ) {
                (1..5).forEach { number ->
                    advancedPadItem(
                        number = number,
                        isSelected = number in digitSelection,
                        isCompleted = number in completedNumbers,
                        shapeHighlight = shapeHighlight,
                        outlineHighlight = outlineHighlight,
                        onButtonLongClick = onButtonLongClick,
                        contentDescription = number.toString(),
                        onClick = { onNumberClick(number) },
                    ) {
                        NumberPadDigit(
                            number = number,
                            showCandidateDot = number in candidateNumbers,
                            style = MaterialTheme.typography.titleLarge,
                            remaining = remainingCounts?.get(number),
                        )
                    }
                }
            }
            AdvancedPadRow(
                modifier = Modifier.weight(1f),
            ) {
                (6..9).forEach { number ->
                    advancedPadItem(
                        number = number,
                        isSelected = number in digitSelection,
                        isCompleted = number in completedNumbers,
                        shapeHighlight = shapeHighlight,
                        outlineHighlight = outlineHighlight,
                        onButtonLongClick = onButtonLongClick,
                        contentDescription = number.toString(),
                        onClick = { onNumberClick(number) },
                    ) {
                        NumberPadDigit(
                            number = number,
                            showCandidateDot = number in candidateNumbers,
                            style = MaterialTheme.typography.titleLarge,
                            remaining = remainingCounts?.get(number),
                        )
                    }
                }
                advancedPadItem(
                    isSelected = isAdvancedNoteMode,
                    shapeHighlight = shapeHighlight,
                    outlineHighlight = outlineHighlight,
                    contentDescription = advancedNoteModeDescription,
                    onButtonLongClick = onButtonLongClick,
                    guideTarget = GuideTarget.ADVANCED_NOTES,
                    onClick = onAdvancedNoteModeClick,
                ) {
                    Text("AN", style = MaterialTheme.typography.titleMedium)
                }
            }
            AdvancedPadRow(
                modifier = Modifier.weight(1f),
            ) {
                advancedPadItem(
                    isSelected = showBivalueHighlights,
                    shapeHighlight = shapeHighlight,
                    outlineHighlight = outlineHighlight,
                    contentDescription = bivalueDescription,
                    onButtonLongClick = onButtonLongClick,
                    guideTarget = GuideTarget.BIVALUE,
                    onClick = onBivalueClick,
                ) {
                    Text("XY", style = MaterialTheme.typography.titleMedium)
                }
                advancedPadItem(
                    isSelected = isPaintSelected,
                    shapeHighlight = shapeHighlight,
                    outlineHighlight = outlineHighlight,
                    contentDescription = paintDescription,
                    onButtonLongClick = onButtonLongClick,
                    guideTarget = GuideTarget.PAINT,
                    onClick = onPaintClick,
                ) {
                    Icon(
                        imageVector = Icons.Default.FormatColorFill,
                        contentDescription = null,
                    )
                }
                advancedPadItem(
                    isSelected = frameHighlights,
                    shapeHighlight = shapeHighlight,
                    outlineHighlight = outlineHighlight,
                    contentDescription = frameDescription,
                    onButtonLongClick = onButtonLongClick,
                    guideTarget = GuideTarget.FRAME,
                    onClick = onFrameClick,
                ) {
                    FrameToolGlyph()
                }
                advancedPadItem(
                    isSelected = isSolidLineSelected,
                    shapeHighlight = shapeHighlight,
                    outlineHighlight = outlineHighlight,
                    contentDescription = solidLineDescription,
                    onButtonLongClick = onButtonLongClick,
                    guideTarget = GuideTarget.SOLID_LINE,
                    onClick = onSolidLineClick,
                ) {
                    LineToolGlyph(style = AdvancedNoteLineStyle.SOLID)
                }
                advancedPadItem(
                    isSelected = isDashedLineSelected,
                    shapeHighlight = shapeHighlight,
                    outlineHighlight = outlineHighlight,
                    contentDescription = dashedLineDescription,
                    onButtonLongClick = onButtonLongClick,
                    guideTarget = GuideTarget.DASHED_LINE,
                    onClick = onDashedLineClick,
                ) {
                    LineToolGlyph(style = AdvancedNoteLineStyle.DASHED)
                }
            }
        }
    }
}

@Composable
private fun AdvancedPadRow(
    modifier: Modifier = Modifier,
    content: ButtonGroupScope.() -> Unit,
) {
    ButtonGroup(
        overflowIndicator = { menuState ->
            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
        },
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

private fun ButtonGroupScope.advancedPadItem(
    isSelected: Boolean,
    shapeHighlight: Boolean,
    outlineHighlight: Boolean,
    onButtonLongClick: ((() -> Unit) -> Unit)?,
    contentDescription: String,
    onClick: () -> Unit,
    guideTarget: GuideTarget? = null,
    number: Int? = null,
    isCompleted: Boolean = false,
    content: @Composable () -> Unit,
) {
    customItem(
        buttonGroupContent = {
            val interactionSource = remember { MutableInteractionSource() }
            AdvancedPadButton(
                number = number,
                isSelected = isSelected,
                isCompleted = isCompleted,
                shapeHighlight = shapeHighlight,
                outlineHighlight = outlineHighlight,
                onButtonLongClick = onButtonLongClick,
                contentDescription = contentDescription,
                onClick = onClick,
                interactionSource = interactionSource,
                modifier = Modifier
                    .weight(1f)
                    .then(if (guideTarget != null) Modifier.guideTarget(guideTarget) else Modifier)
                    .animateWidth(
                        interactionSource = interactionSource,
                        compressionLimit = AdvancedPadButtonCompressionLimit,
                    )
                    .fillMaxHeight(),
                content = content,
            )
        },
        menuContent = { menuState ->
            val onMenuClick = {
                onClick()
                menuState.dismiss()
            }
            DropdownMenuItem(
                modifier = Modifier.onLongPressAction(
                    onButtonLongClick?.let { perform -> { perform(onMenuClick) } }
                ),
                text = {
                    Text(contentDescription, color = numberColorScheme(number).onSurface)
                },
                onClick = onMenuClick,
            )
        },
    )
}

@Composable
private fun AdvancedPadButton(
    number: Int?,
    isSelected: Boolean,
    isCompleted: Boolean,
    shapeHighlight: Boolean,
    outlineHighlight: Boolean,
    onButtonLongClick: ((() -> Unit) -> Unit)?,
    contentDescription: String,
    onClick: () -> Unit,
    interactionSource: MutableInteractionSource,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colorScheme = numberColorScheme(number)
    val colors = resolveNumberButtonColors(
        colorScheme, isSelected, isCompleted, LocalSelectionColors.current,
    )
    val cornerPercent by animateIntAsState(
        targetValue = if (isSelected && shapeHighlight) 24 else 50,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "advanced_pad_shape",
    )

    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxHeight()
            .numberPadFocusRing(isSelected && outlineHighlight, cornerPercent, colorScheme.secondary)
            .onLongPressAction(onButtonLongClick?.let { perform -> { perform(onClick) } })
            .semantics {
                selected = isSelected
                this.contentDescription = contentDescription
            },
        shape = RoundedCornerShape(percent = cornerPercent),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.background,
            contentColor = colors.text,
        ),
        interactionSource = interactionSource,
        contentPadding = PaddingValues(horizontal = AdvancedPadButtonCompressionLimit),
    ) {
        content()
    }
}

private val AdvancedPadButtonCompressionLimit = 12.dp

private fun Modifier.numberPadFocusRing(
    visible: Boolean,
    cornerPercent: Int,
    color: Color,
): Modifier = if (!visible) {
    this
} else {
    // Material focus indicator: a 3 dp secondary-color ring, separated from the button by 2 dp.
    // Draw before the Button's own clipping so the ring stays outside and preserves its size.
    drawBehind {
        val strokeWidth = 3.dp.toPx()
        val outset = 2.dp.toPx() + strokeWidth / 2f
        val radius = size.minDimension * cornerPercent / 100f + outset
        drawRoundRect(
            color = color,
            topLeft = Offset(-outset, -outset),
            size = Size(size.width + 2f * outset, size.height + 2f * outset),
            cornerRadius = CornerRadius(radius),
            style = Stroke(width = strokeWidth),
        )
    }
}

@Composable
private fun NumberPadDigit(
    number: Int,
    showCandidateDot: Boolean,
    style: TextStyle,
    remaining: Int? = null,
) {
    val color = LocalContentColor.current
    val candidatePresentDescription = stringResource(R.string.game_candidate_present)
    val remainingDescription = remaining?.let {
        stringResource(R.string.game_digit_remaining, it)
    }
    val textMeasurer = rememberTextMeasurer()
    val countStyle = MaterialTheme.typography.labelMedium
    Text(
        text = number.toString(),
        style = style,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier
            .drawBehind {
                // Overlay the mark without adding padding or changing the digit's measured size.
                if (showCandidateDot) {
                    drawCircle(
                        color = color,
                        radius = 2.dp.toPx(),
                        center = Offset(size.width / 2f, 0f),
                    )
                }
                // Subscript-style count beside the digit, drawn so the digit stays centered.
                if (remaining != null) {
                    val layout = textMeasurer.measure(remaining.toString(), countStyle)
                    drawText(
                        textLayoutResult = layout,
                        color = color.copy(alpha = 0.8f),
                        topLeft = Offset(
                            x = size.width + 1.dp.toPx(),
                            y = size.height - layout.size.height * 0.85f,
                        ),
                    )
                }
            }
            .semantics {
                val states = listOfNotNull(
                    candidatePresentDescription.takeIf { showCandidateDot },
                    remainingDescription,
                )
                if (states.isNotEmpty()) stateDescription = states.joinToString(", ")
            },
    )
}

@Composable
private fun FrameToolGlyph(modifier: Modifier = Modifier) {
    val color = androidx.compose.material3.LocalContentColor.current
    Canvas(modifier = modifier.size(24.dp)) {
        val stroke = 2.4.dp.toPx()
        val short = size.minDimension * 0.30f
        val far = size.minDimension
        drawLine(color, Offset.Zero, Offset(short, 0f), stroke, StrokeCap.Square)
        drawLine(color, Offset.Zero, Offset(0f, short), stroke, StrokeCap.Square)
        drawLine(color, Offset(far, 0f), Offset(far - short, 0f), stroke, StrokeCap.Square)
        drawLine(color, Offset(far, 0f), Offset(far, short), stroke, StrokeCap.Square)
        drawLine(color, Offset(0f, far), Offset(short, far), stroke, StrokeCap.Square)
        drawLine(color, Offset(0f, far), Offset(0f, far - short), stroke, StrokeCap.Square)
        drawLine(color, Offset(far, far), Offset(far - short, far), stroke, StrokeCap.Square)
        drawLine(color, Offset(far, far), Offset(far, far - short), stroke, StrokeCap.Square)
    }
}

@Composable
private fun LineToolGlyph(
    style: AdvancedNoteLineStyle,
    modifier: Modifier = Modifier,
) {
    val color = androidx.compose.material3.LocalContentColor.current
    Canvas(modifier = modifier.size(26.dp)) {
        drawLine(
            color = color,
            start = Offset(size.width * 0.12f, size.height * 0.76f),
            end = Offset(size.width * 0.88f, size.height * 0.24f),
            strokeWidth = 2.8.dp.toPx(),
            cap = StrokeCap.Round,
            pathEffect = if (style == AdvancedNoteLineStyle.DASHED) {
                PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
            } else {
                null
            },
        )
    }
}

/**
 * Three keypad buttons drawn with the real [NumberButton]: a normal digit, the selected digit and a
 * completed digit, following the keypad appearance settings. Used as a preview in settings.
 */
@Composable
internal fun NumberPadSample(
    shapeHighlight: Boolean,
    outlineHighlight: Boolean,
    showRemainingCounts: Boolean,
    showCompletedColor: Boolean,
    modifier: Modifier = Modifier,
) {
    val samples = listOf(
        SampleButton(number = 1, remaining = 5),
        SampleButton(number = 7, remaining = 2, isSelected = true),
        SampleButton(number = 9, remaining = 0, isCompleted = true),
    )
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.HorizontalArrangement.spacing),
    ) {
        samples.forEach { sample ->
            NumberButton(
                number = sample.number,
                isSelected = sample.isSelected,
                showCandidateDot = false,
                remaining = sample.remaining.takeIf { showRemainingCounts },
                isCompleted = sample.isCompleted && showCompletedColor,
                shapeHighlight = shapeHighlight,
                outlineHighlight = outlineHighlight,
                onButtonLongClick = null,
                onClick = {},
                interactionSource = remember { MutableInteractionSource() },
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
    }
}

private data class SampleButton(
    val number: Int,
    val remaining: Int,
    val isSelected: Boolean = false,
    val isCompleted: Boolean = false,
)

@Composable
private fun NumberButton(
    number: Int,
    isSelected: Boolean,
    showCandidateDot: Boolean,
    remaining: Int?,
    isCompleted: Boolean,
    shapeHighlight: Boolean,
    outlineHighlight: Boolean,
    onButtonLongClick: ((() -> Unit) -> Unit)?,
    onClick: () -> Unit,
    interactionSource: MutableInteractionSource,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val colorScheme = numberColorScheme(number)
    val colors = resolveNumberButtonColors(
        colorScheme, isSelected, isCompleted, LocalSelectionColors.current,
    )
    val motionScheme = MaterialTheme.motionScheme
    val cornerPercent by animateIntAsState(
        targetValue = if (isSelected && shapeHighlight) 24 else 50,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "number_pad_shape",
    )

    Button(
        onClick = onClick,
        modifier = modifier
            .numberPadFocusRing(isSelected && outlineHighlight, cornerPercent, colorScheme.secondary)
            .onLongPressAction(onButtonLongClick?.let { perform -> { perform(onClick) } })
            .semantics { selected = isSelected },
        shape = RoundedCornerShape(percent = cornerPercent),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.background,
            contentColor = colors.text,
        ),
        interactionSource = interactionSource,
        contentPadding = contentPadding,
    ) {
        NumberPadDigit(
            number = number,
            showCandidateDot = showCandidateDot,
            style = MaterialTheme.typography.headlineSmall,
            remaining = remaining,
        )
    }
}
