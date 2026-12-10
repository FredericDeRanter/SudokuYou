package com.galaxyrio.sudokusolver.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.galaxyrio.sudokusolver.R
import com.galaxyrio.sudokusolver.domain.game.SudokuValidator
import com.galaxyrio.sudokusolver.domain.model.AdvancedNoteColor
import com.galaxyrio.sudokusolver.domain.model.AdvancedNoteEndpoint
import com.galaxyrio.sudokusolver.domain.model.AdvancedNotes
import com.galaxyrio.sudokusolver.domain.model.Sudoku
import com.galaxyrio.sudokusolver.domain.solver.CandidateRef
import com.galaxyrio.sudokusolver.domain.solver.CellRef
import com.galaxyrio.sudokusolver.domain.solver.SolveStep
import com.galaxyrio.sudokusolver.ui.theme.LocalNumberColorSchemes
import com.galaxyrio.sudokusolver.ui.theme.LocalSelectionColors
import com.galaxyrio.sudokusolver.ui.theme.numberColorScheme

data class BoardConfig(
    val useHighContrastColors: Boolean = false,
    val useHighContrastFont: Boolean = false,
    val highlightCross: Boolean = true,
    val highlightBlock: Boolean = true,
    val useAltErrorColor: Boolean = false,
    val highlightConflictingNumbers: Boolean = true,
)

@Composable
fun SudokuBoard(
    sudoku: Sudoku,
    onCellClick: (row: Int, col: Int) -> Unit,
    modifier: Modifier = Modifier,
    selectedRow: Int? = null,
    selectedCol: Int? = null,
    highlightNumbers: Set<Int> = emptySet(),
    advancedNotes: AdvancedNotes? = null,
    showAdvancedHighlights: Boolean = false,
    showBivalueHighlights: Boolean = showAdvancedHighlights &&
        advancedNotes?.highlightBivalueCandidates == true,
    pendingLineStart: AdvancedNoteEndpoint? = null,
    overlayStep: SolveStep? = null,
    correctionCells: Set<CellRef> = emptySet(),
    correctionCandidates: Set<CandidateRef> = emptySet(),
    onBoardBoundsChanged: ((Rect) -> Unit)? = null,
    config: BoardConfig = BoardConfig(),
    readOnly: Boolean = false,
    onCellLongClick: ((row: Int, col: Int) -> Unit)? = null,
    /** Cells lit up for a moment when [flashId] changes; see [CompletionFlashCanvas]. */
    flashCells: Set<Int> = emptySet(),
    flashId: Long = 0,
) {
    val thickLine = 2.dp
    val thinLine = 0.6.dp
    val cornerRadius = 12.dp
    val colorScheme = MaterialTheme.colorScheme
    val boardColor = colorScheme.onSurface
    val lineColor = lerp(boardColor, colorScheme.surface, 0.5f)
    val conflictingCells = remember(sudoku, config.highlightConflictingNumbers) {
        buildSet {
            if (config.highlightConflictingNumbers) {
                repeat(Sudoku.GRID_SIZE) { row ->
                    repeat(Sudoku.GRID_SIZE) { col ->
                        if (SudokuValidator.hasConflict(sudoku, row, col)) {
                            add(row * Sudoku.GRID_SIZE + col)
                        }
                    }
                }
            }
        }
    }
    val invalidCandidates = remember(sudoku, config.highlightConflictingNumbers) {
        List(Sudoku.CELL_COUNT) { index ->
            if (config.highlightConflictingNumbers) {
                val row = index / Sudoku.GRID_SIZE
                val col = index % Sudoku.GRID_SIZE
                sudoku.cells[index].candidates.filterTo(mutableSetOf()) { candidate ->
                    SudokuValidator.hasConflict(sudoku, row, col, candidate)
                }
            } else {
                emptySet<Int>()
            }
        }
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .onGloballyPositioned { coordinates ->
                onBoardBoundsChanged?.invoke(coordinates.boundsInWindow())
            }
            .background(boardColor, RoundedCornerShape(cornerRadius))
            .border(thickLine, boardColor, RoundedCornerShape(cornerRadius))
            .clip(RoundedCornerShape(cornerRadius)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(thickLine),
            verticalArrangement = Arrangement.spacedBy(thickLine),
        ) {
            repeat(3) { blockRow ->
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(thickLine),
                ) {
                    repeat(3) { blockCol ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(lineColor),
                            verticalArrangement = Arrangement.spacedBy(thinLine),
                        ) {
                            repeat(3) { cellRowInBlock ->
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(thinLine),
                                ) {
                                    repeat(3) { cellColInBlock ->
                                        val row = blockRow * 3 + cellRowInBlock
                                        val col = blockCol * 3 + cellColInBlock
                                        val index = row * Sudoku.GRID_SIZE + col
                                        val cell = sudoku.cells[index]
                                        val isSelected = row == selectedRow && col == selectedCol
                                        val hasSelection = selectedRow != null && selectedCol != null
                                        val isSelectedCross = hasSelection &&
                                            (row == selectedRow || col == selectedCol)
                                        val isSelectedBlock =
                                            selectedRow != null && selectedCol != null &&
                                            row / 3 == selectedRow / 3 &&
                                            col / 3 == selectedCol / 3
                                        val isValueHighlighted = cell.value in highlightNumbers
                                        val highlightAllCandidates = showBivalueHighlights &&
                                            !cell.isSolved() && cell.candidates.size == 2
                                        val cellDescription = if (cell.isSolved()) {
                                            stringResource(
                                                R.string.game_cell_value,
                                                row + 1,
                                                col + 1,
                                                cell.value,
                                            )
                                        } else {
                                            stringResource(
                                                R.string.game_cell_empty,
                                                row + 1,
                                                col + 1,
                                            )
                                        } + ", " + stringResource(
                                            if (readOnly) {
                                                R.string.tutorial_board_read_only
                                            } else if (cell.isFixed) {
                                                R.string.game_cell_fixed
                                            } else {
                                                R.string.game_cell_editable
                                            }
                                        )

                                        SudokuCell(
                                            value = cell.value.takeIf { it != 0 },
                                            candidates = cell.candidates,
                                            errorCandidates = invalidCandidates[index],
                                            isFixed = cell.isFixed,
                                            isSelected = isSelected,
                                            isError = !cell.isFixed && index in conflictingCells,
                                            highlightNumbers = highlightNumbers,
                                            highlightAllCandidates = highlightAllCandidates,
                                            annotationColor = advancedNotes?.cellColors?.get(index),
                                            candidateAnnotationColors = cell.candidates.associateWith { digit ->
                                                advancedNotes?.candidateColor(index, digit)
                                            }.filterValues { it != null }.mapValues { it.value!! },
                                            isValueHighlighted = isValueHighlighted,
                                            isSelectedCross = isSelectedCross,
                                            isSelectedBlock = isSelectedBlock,
                                            contentDescription = cellDescription,
                                            onClick = { onCellClick(row, col) },
                                            onLongClick = onCellLongClick?.takeUnless { readOnly }
                                                ?.let { action -> { action(row, col) } },
                                            config = config,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight(),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        CompletionFlashCanvas(
            cells = flashCells,
            flashId = flashId,
            modifier = Modifier.fillMaxSize(),
        )

        if (advancedNotes != null) {
            AdvancedNotesOverlayCanvas(
                sudoku = sudoku,
                notes = advancedNotes,
                showDynamicHighlights = showAdvancedHighlights,
                pendingLineStart = pendingLineStart,
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (overlayStep != null) {
            StepOverlayCanvas(
                step = overlayStep,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (correctionCells.isNotEmpty() || correctionCandidates.isNotEmpty()) {
            CorrectionOverlayCanvas(
                cells = correctionCells,
                candidates = correctionCandidates,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** One cell of [SudokuBoardSample]; `isCross` marks the selected cell's row or column. */
private data class SampleCell(
    val value: Int? = null,
    val candidates: Set<Int> = emptySet(),
    val isFixed: Boolean = false,
    val isError: Boolean = false,
    val isSelected: Boolean = false,
    val isCross: Boolean = false,
)

/**
 * Fixed 3×3 cells from a game, selected on an entered 7, drawn with the board's own cell rendering
 * so appearance settings can be judged without opening a game. It shows given and entered digits,
 * the selection with its row/column highlight, matching digits, notes with a matching note, and an
 * error. Cells are drawn at [cellSize] because digits and notes use fixed text sizes.
 */
@Composable
internal fun SudokuBoardSample(
    config: BoardConfig,
    cellSize: Dp,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val boardColor = colorScheme.onSurface
    val lineColor = lerp(boardColor, colorScheme.surface, 0.5f)
    val thickLine = 2.dp
    val thinLine = 0.6.dp
    val shape = RoundedCornerShape(8.dp)
    val highlightNumbers = setOf(SAMPLE_SELECTED_DIGIT)

    Column(
        modifier = modifier
            .background(boardColor, shape)
            .clip(shape)
            .padding(thickLine)
            .background(lineColor),
        verticalArrangement = Arrangement.spacedBy(thinLine),
    ) {
        sampleCells.forEach { rowCells ->
            Row(horizontalArrangement = Arrangement.spacedBy(thinLine)) {
                rowCells.forEach { cell ->
                    SudokuCell(
                        value = cell.value,
                        candidates = cell.candidates,
                        errorCandidates = emptySet(),
                        isFixed = cell.isFixed,
                        isSelected = cell.isSelected,
                        isError = cell.isError,
                        highlightNumbers = highlightNumbers,
                        highlightAllCandidates = false,
                        annotationColor = null,
                        candidateAnnotationColors = emptyMap(),
                        isValueHighlighted = cell.value == SAMPLE_SELECTED_DIGIT,
                        isSelectedCross = cell.isCross,
                        isSelectedBlock = false,
                        contentDescription = "",
                        onClick = {},
                        onLongClick = null,
                        config = config,
                        modifier = Modifier.size(cellSize),
                    )
                }
            }
        }
    }
}

private const val SAMPLE_SELECTED_DIGIT = 7

private val sampleCells = listOf(
    listOf(
        SampleCell(value = 5, isFixed = true, isCross = true),
        SampleCell(candidates = setOf(1, 2, 4)),
        SampleCell(value = 7, isFixed = true),
    ),
    listOf(
        SampleCell(value = 7, isSelected = true, isCross = true),
        SampleCell(value = 3, isFixed = true, isCross = true),
        SampleCell(candidates = setOf(2, 7, 9), isCross = true),
    ),
    listOf(
        SampleCell(value = 8, isCross = true),
        SampleCell(value = 6, isError = true),
        SampleCell(candidates = setOf(3, 7, 8)),
    ),
)

@Composable
private fun SudokuCell(
    value: Int?,
    candidates: Set<Int>,
    errorCandidates: Set<Int>,
    isFixed: Boolean,
    isSelected: Boolean,
    isError: Boolean,
    highlightNumbers: Set<Int>,
    highlightAllCandidates: Boolean,
    annotationColor: AdvancedNoteColor?,
    candidateAnnotationColors: Map<Int, AdvancedNoteColor>,
    isValueHighlighted: Boolean,
    isSelectedCross: Boolean,
    isSelectedBlock: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    config: BoardConfig,
    modifier: Modifier = Modifier,
) {
    val colors = resolveCellColors(
        theme = MaterialTheme.colorScheme,
        digit = numberColorScheme(value),
        config = config,
        isFixed = isFixed,
        isSelected = isSelected,
        isError = isError,
        isValueHighlighted = isValueHighlighted,
        isSelectedCross = isSelectedCross,
        isSelectedBlock = isSelectedBlock,
        useColorfulNumbers = LocalNumberColorSchemes.current.isNotEmpty(),
        selection = LocalSelectionColors.current,
    )

    Box(
        modifier = modifier
            .background(colors.background)
            .semantics {
                this.contentDescription = contentDescription
                this.selected = isSelected
                role = Role.Button
            }
            .onLongPressAction(onLongClick)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (annotationColor != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(annotationColor.toComposeColor().copy(alpha = 0.30f)),
            )
        }
        if (value != null) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = when {
                    isFixed -> FontWeight.Bold
                    config.useHighContrastFont -> FontWeight.Light
                    else -> FontWeight.Medium
                },
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Clip,
            )
        } else if (candidates.isNotEmpty()) {
            CandidateGrid(
                candidates = candidates,
                errorCandidates = errorCandidates,
                highlightNumbers = highlightNumbers,
                highlightAllCandidates = highlightAllCandidates,
                annotationColors = candidateAnnotationColors,
                isSelected = isSelected,
                config = config,
                cellTextColor = colors.text,
            )
        }
    }
}

@Composable
private fun CandidateGrid(
    candidates: Set<Int>,
    errorCandidates: Set<Int>,
    highlightNumbers: Set<Int>,
    highlightAllCandidates: Boolean,
    annotationColors: Map<Int, AdvancedNoteColor>,
    isSelected: Boolean,
    config: BoardConfig,
    cellTextColor: Color,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .padding(1.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        repeat(3) { row ->
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                repeat(3) { col ->
                    val candidate = row * 3 + col + 1
                    val isHighlighted = candidate in candidates &&
                        (candidate in highlightNumbers || highlightAllCandidates)
                    val colors = resolveCandidateColors(
                        theme = MaterialTheme.colorScheme,
                        digit = numberColorScheme(candidate),
                        config = config,
                        cellTextColor = cellTextColor,
                        isSelected = isSelected,
                        isError = candidate in errorCandidates,
                        isHighlighted = isHighlighted,
                        selection = LocalSelectionColors.current,
                    )
                    val annotationColor = annotationColors[candidate]
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .background(colors.background, CircleShape)
                            .then(
                                if (annotationColor != null) {
                                    Modifier.background(
                                        color = annotationColor.toComposeColor().copy(alpha = 0.48f),
                                        shape = CircleShape,
                                    )
                                } else {
                                    Modifier
                                }
                            ),
                    ) {
                        if (candidate in candidates) {
                            Text(
                                text = candidate.toString(),
                                // labelSmall has a 16sp line height. In these tiny grid slots that
                                // makes the glyph's visual baseline sit too low. Keep the compact
                                // 10sp metrics used by the original board.
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 10.sp,
                                    lineHeight = 10.sp,
                                    fontWeight = FontWeight.Normal,
                                ),
                                color = colors.text,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
