package com.galaxyrio.sudokusolver.ui.screens.settings

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.galaxyrio.sudokusolver.data.settings.KEYPAD_SIDE_LANDSCAPE_ONLY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.galaxyrio.sudokusolver.data.settings.AppSettings
import com.galaxyrio.sudokusolver.data.settings.CoordinateNotation
import com.galaxyrio.sudokusolver.data.settings.PaletteStyleOption
import com.galaxyrio.sudokusolver.data.settings.SettingsRepository
import com.galaxyrio.sudokusolver.data.settings.ThemeMode
import com.galaxyrio.sudokusolver.data.settings.ToolbarConfiguration
import com.galaxyrio.sudokusolver.data.settings.ToolbarTool
import com.galaxyrio.sudokusolver.domain.model.SudokuExportFormat
import com.materialkolor.PaletteStyle
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themeColor: Color = Color(AppSettings.DEFAULT_THEME_COLOR),
    val paletteStyle: PaletteStyle = PaletteStyle.TonalSpot,
    val useDynamicColors: Boolean = true,
    val isAmoled: Boolean = false,
    val highVisibilityTheme: Boolean = false,
    val highContrastColors: Boolean = false,
    val highContrastFont: Boolean = false,
    val colorfulNumbers: Boolean = false,
    val positionLines: Boolean = true,
    val positionBlock: Boolean = true,
    val alternativeErrorColor: Boolean = false,
    val showT9CandidateDots: Boolean = false,
    val t9ShapeHighlight: Boolean = true,
    val t9OutlineHighlight: Boolean = false,
    val t9RemainingCounts: Boolean = false,
    val t9CompletedColor: Boolean = false,
    val keypadSideMinWidthDp: Int = KEYPAD_SIDE_LANDSCAPE_ONLY,
    val longPressSwapsNoteMode: Boolean = true,
    val quickWriteInput: Boolean = false,
    val showHintDetails: Boolean = true,
    val showErrorDetails: Boolean = true,
    val highlightConflictingNumbers: Boolean = true,
    val showErrorsImmediately: Boolean = false,
    val coordinateNotation: CoordinateNotation = CoordinateNotation.LOCALIZED,
    val toolbar: ToolbarConfiguration = ToolbarConfiguration(),
    val exportFormat: SudokuExportFormat = SudokuExportFormat.SUSSER,
    val includeCandidatesInCurrentExport: Boolean = true,
)

class SettingsViewModel(
    private val repository: SettingsRepository,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = repository.settings
        .map(AppSettings::asUiState)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
            initialValue = repository.settings.value.asUiState(),
        )

    fun setThemeMode(mode: ThemeMode) = repository.setThemeMode(mode)

    fun selectThemeColor(color: Color) = repository.selectThemeColorArgb(color.toArgb())

    fun setPaletteStyle(style: PaletteStyle) =
        repository.setPaletteStyle(style.asDataOption())

    fun setUseDynamicColors(enabled: Boolean) = repository.setUseDynamicColors(enabled)

    fun setIsAmoled(enabled: Boolean) = repository.setIsAmoled(enabled)

    fun setHighVisibilityTheme(enabled: Boolean) = repository.setHighVisibilityTheme(enabled)

    fun setHighContrastColors(enabled: Boolean) = repository.setHighContrastColors(enabled)

    fun setHighContrastFont(enabled: Boolean) = repository.setHighContrastFont(enabled)

    fun setColorfulNumbers(enabled: Boolean) = repository.setColorfulNumbers(enabled)

    fun setPositionLines(enabled: Boolean) = repository.setPositionLines(enabled)

    fun setPositionBlock(enabled: Boolean) = repository.setPositionBlock(enabled)

    fun setAlternativeErrorColor(enabled: Boolean) =
        repository.setAlternativeErrorColor(enabled)

    fun setShowT9CandidateDots(enabled: Boolean) = repository.setShowT9CandidateDots(enabled)

    fun setT9ShapeHighlight(enabled: Boolean) = repository.setT9ShapeHighlight(enabled)

    fun setT9OutlineHighlight(enabled: Boolean) = repository.setT9OutlineHighlight(enabled)

    fun setT9RemainingCounts(enabled: Boolean) = repository.setT9RemainingCounts(enabled)

    fun setT9CompletedColor(enabled: Boolean) = repository.setT9CompletedColor(enabled)

    fun setKeypadSideMinWidthDp(widthDp: Int) = repository.setKeypadSideMinWidthDp(widthDp)

    fun setLongPressSwapsNoteMode(enabled: Boolean) = repository.setLongPressSwapsNoteMode(enabled)

    fun setQuickWriteInput(enabled: Boolean) = repository.setQuickWriteInput(enabled)

    fun setShowHintDetails(enabled: Boolean) = repository.setShowHintDetails(enabled)

    fun setShowErrorDetails(enabled: Boolean) = repository.setShowErrorDetails(enabled)

    fun setHighlightConflictingNumbers(enabled: Boolean) =
        repository.setHighlightConflictingNumbers(enabled)

    fun setShowErrorsImmediately(enabled: Boolean) =
        repository.setShowErrorsImmediately(enabled)

    fun setCoordinateNotation(notation: CoordinateNotation) =
        repository.setCoordinateNotation(notation)

    fun setToolbarToolCount(count: Int) = repository.setToolbarToolCount(count)

    fun setToolbarToolOrder(order: List<ToolbarTool>) = repository.setToolbarToolOrder(order)

    fun setExportFormat(format: SudokuExportFormat) = repository.setExportFormat(format)

    fun setIncludeCandidatesInCurrentExport(enabled: Boolean) =
        repository.setIncludeCandidatesInCurrentExport(enabled)

    companion object {
        fun factory(repository: SettingsRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                SettingsViewModel(repository)
            }
        }
    }
}

private fun AppSettings.asUiState(): SettingsUiState = SettingsUiState(
    themeMode = themeMode,
    themeColor = Color(themeColorArgb),
    paletteStyle = paletteStyle.asUiStyle(),
    useDynamicColors = useDynamicColors,
    isAmoled = isAmoled,
    highVisibilityTheme = highVisibilityTheme,
    highContrastColors = highContrastColors,
    highContrastFont = highContrastFont,
    colorfulNumbers = colorfulNumbers,
    positionLines = positionLines,
    positionBlock = positionBlock,
    alternativeErrorColor = alternativeErrorColor,
    showT9CandidateDots = showT9CandidateDots,
    t9ShapeHighlight = t9ShapeHighlight,
    t9OutlineHighlight = t9OutlineHighlight,
    t9RemainingCounts = t9RemainingCounts,
    t9CompletedColor = t9CompletedColor,
    keypadSideMinWidthDp = keypadSideMinWidthDp,
    longPressSwapsNoteMode = longPressSwapsNoteMode,
    quickWriteInput = quickWriteInput,
    showHintDetails = showHintDetails,
    showErrorDetails = showErrorDetails,
    highlightConflictingNumbers = highlightConflictingNumbers,
    showErrorsImmediately = showErrorsImmediately,
    coordinateNotation = coordinateNotation,
    toolbar = toolbar,
    exportFormat = exportFormat,
    includeCandidatesInCurrentExport = includeCandidatesInCurrentExport,
)

private fun PaletteStyleOption.asUiStyle(): PaletteStyle = when (this) {
    PaletteStyleOption.TONAL_SPOT -> PaletteStyle.TonalSpot
    PaletteStyleOption.NEUTRAL -> PaletteStyle.Neutral
    PaletteStyleOption.VIBRANT -> PaletteStyle.Vibrant
    PaletteStyleOption.EXPRESSIVE -> PaletteStyle.Expressive
    PaletteStyleOption.RAINBOW -> PaletteStyle.Rainbow
    PaletteStyleOption.FRUIT_SALAD -> PaletteStyle.FruitSalad
    // Monochrome is no longer offered; a stored choice falls back to the default style.
    PaletteStyleOption.MONOCHROME -> PaletteStyle.TonalSpot
    PaletteStyleOption.FIDELITY -> PaletteStyle.Fidelity
    PaletteStyleOption.CONTENT -> PaletteStyle.Content
}

private fun PaletteStyle.asDataOption(): PaletteStyleOption = when (this) {
    PaletteStyle.TonalSpot -> PaletteStyleOption.TONAL_SPOT
    PaletteStyle.Neutral -> PaletteStyleOption.NEUTRAL
    PaletteStyle.Vibrant -> PaletteStyleOption.VIBRANT
    PaletteStyle.Expressive -> PaletteStyleOption.EXPRESSIVE
    PaletteStyle.Rainbow -> PaletteStyleOption.RAINBOW
    PaletteStyle.FruitSalad -> PaletteStyleOption.FRUIT_SALAD
    PaletteStyle.Monochrome -> PaletteStyleOption.MONOCHROME
    PaletteStyle.Fidelity -> PaletteStyleOption.FIDELITY
    PaletteStyle.Content -> PaletteStyleOption.CONTENT
}
