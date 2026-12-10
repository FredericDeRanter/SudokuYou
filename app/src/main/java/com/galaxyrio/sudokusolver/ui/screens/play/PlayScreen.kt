package com.galaxyrio.sudokusolver.ui.screens.play

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionScope.PlaceholderSize.Companion.AnimatedSize
import androidx.compose.animation.SharedTransitionScope.ResizeMode.Companion.RemeasureToBounds
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Input
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galaxyrio.sudokusolver.R
import com.galaxyrio.sudokusolver.domain.model.Difficulty
import com.galaxyrio.sudokusolver.domain.model.SudokuExportFormat
import com.galaxyrio.sudokusolver.ui.guide.GuideTarget
import com.galaxyrio.sudokusolver.ui.guide.GuideStep
import com.galaxyrio.sudokusolver.ui.guide.LocalUsageGuide
import com.galaxyrio.sudokusolver.ui.guide.guideTarget
import com.galaxyrio.sudokusolver.ui.util.formatElapsedTime
import com.galaxyrio.sudokusolver.ui.util.label
import com.galaxyrio.sudokusolver.ui.util.labelWithScore
import com.galaxyrio.sudokusolver.ui.util.titleResource
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun PlayMenuRoute(
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    viewModel: PlayViewModel,
    onOpenNavigation: () -> Unit,
    onOpenSettings: () -> Unit,
    onStartGame: (Difficulty) -> Unit,
    onContinueGame: (Long) -> Unit,
    onOpenImportedGame: (Long) -> Unit,
    modifier: Modifier = Modifier,
    mode: GameListMode = GameListMode.PLAY,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val actionErrorMessage = stringResource(R.string.play_action_error)

    LaunchedEffect(uiState.hasActionError) {
        if (uiState.hasActionError) {
            viewModel.clearActionError()
            snackbarHostState.showSnackbar(actionErrorMessage)
        }
    }

    LaunchedEffect(uiState.importedGameId) {
        val importedGameId = uiState.importedGameId ?: return@LaunchedEffect
        viewModel.consumeImportedGame()
        onOpenImportedGame(importedGameId)
    }

    PlayMenuScreen(
        uiState = uiState,
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
        onOpenNavigation = onOpenNavigation,
        onOpenSettings = onOpenSettings,
        onStartGame = onStartGame,
        onContinueGame = onContinueGame,
        onDeleteGames = viewModel::deleteGames,
        onImportGame = viewModel::importGame,
        onClearImportError = viewModel::clearImportError,
        snackbarHostState = snackbarHostState,
        mode = mode,
        modifier = modifier,
    )
}

/** The Play screen shows games in progress; History shows solved games. */
enum class GameListMode { PLAY, HISTORY }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun PlayMenuScreen(
    uiState: PlayUiState,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onOpenNavigation: () -> Unit,
    onOpenSettings: () -> Unit,
    onStartGame: (Difficulty) -> Unit,
    onContinueGame: (Long) -> Unit,
    onDeleteGames: (Set<Long>) -> Unit,
    onImportGame: (SudokuExportFormat, String) -> Unit,
    onClearImportError: () -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    mode: GameListMode = GameListMode.PLAY,
) {
    var selectedGameIds by rememberSaveable { mutableStateOf(emptyList<Long>()) }
    // Whether "Other level…" has unfolded the list of levels.
    var isFabMenuExpanded by rememberSaveable { mutableStateOf(false) }
    val usageGuide = LocalUsageGuide.current
    var isImportSheetVisible by rememberSaveable { mutableStateOf(false) }
    var playScreenOriginInWindow by remember { mutableStateOf(Offset.Zero) }
    var fabMenuBoundsInWindow by remember { mutableStateOf(Rect.Zero) }
    val currentPlayScreenOriginInWindow by rememberUpdatedState(playScreenOriginInWindow)
    val currentFabMenuBoundsInWindow by rememberUpdatedState(fabMenuBoundsInWindow)
    val isSelectionMode = selectedGameIds.isNotEmpty()
    val clearSelection = remember { { selectedGameIds = emptyList() } }
    val recentGames = remember(uiState.savedGames) {
        uiState.savedGames.filterNot(SavedGameSummary::isComplete)
    }
    val completedGames = remember(uiState.savedGames) {
        uiState.savedGames.filter(SavedGameSummary::isComplete)
    }

    LaunchedEffect(uiState.savedGames) {
        val availableIds = uiState.savedGames.mapTo(mutableSetOf()) { it.id }
        selectedGameIds = selectedGameIds.filter { it in availableIds }
    }
    LaunchedEffect(usageGuide?.runId) {
        if (mode == GameListMode.PLAY && usageGuide?.isHomeGuide == true) {
            selectedGameIds = emptyList()
            isFabMenuExpanded = usageGuide.step == GuideStep.DIFFICULTY
        }
    }
    LaunchedEffect(isSelectionMode) {
        if (isSelectionMode) isFabMenuExpanded = false
    }
    BackHandler(enabled = isSelectionMode) {
        clearSelection()
    }
    BackHandler(enabled = isFabMenuExpanded && !isSelectionMode) {
        isFabMenuExpanded = false
        usageGuide?.onFabExpanded(false)
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = modifier
            .onGloballyPositioned { coordinates ->
                playScreenOriginInWindow = coordinates.boundsInWindow().topLeft
            }
            .pointerInput(isFabMenuExpanded) {
                if (!isFabMenuExpanded) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(pass = PointerEventPass.Initial)
                    val positionInWindow = currentPlayScreenOriginInWindow + down.position
                    if (!currentFabMenuBoundsInWindow.contains(positionInWindow)) {
                        down.consume()
                        isFabMenuExpanded = false
                    }
                }
            }
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        topBar = {
            LargeFlexibleTopAppBar(
                title = {
                    Text(
                        text = if (isSelectionMode) {
                            pluralStringResource(
                                R.plurals.play_selected_count,
                                selectedGameIds.size,
                                selectedGameIds.size,
                            )
                        } else {
                            stringResource(
                                if (mode == GameListMode.PLAY) R.string.play_title else R.string.nav_history,
                            )
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                navigationIcon = {
                    if (isSelectionMode) {
                        IconButton(onClick = clearSelection) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(
                                    R.string.play_close_selection,
                                ),
                            )
                        }
                    } else {
                        IconButton(onClick = onOpenNavigation) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = stringResource(R.string.nav_open_menu),
                            )
                        }
                    }
                },
                actions = {
                    if (isSelectionMode) {
                        IconButton(
                            onClick = {
                                selectedGameIds = uiState.savedGames.map { game -> game.id }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.SelectAll,
                                contentDescription = stringResource(R.string.play_select_all_games),
                            )
                        }
                        IconButton(
                            onClick = {
                                onDeleteGames(selectedGameIds.toSet())
                                selectedGameIds = emptyList()
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.play_delete_selected),
                            )
                        }
                    } else {
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = stringResource(R.string.nav_open_settings),
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (mode == GameListMode.PLAY && !isSelectionMode && !uiState.isLoading) {
                NewGameBar(
                    suggestedDifficulty = uiState.suggestedDifficulty,
                    averageSeconds = uiState.averageSeconds,
                    expanded = isFabMenuExpanded,
                    onExpandedChange = {
                        isFabMenuExpanded = it
                        usageGuide?.onFabExpanded(it)
                    },
                    onCustomGame = {
                        isFabMenuExpanded = false
                        onClearImportError()
                        isImportSheetVisible = true
                    },
                    onStartGame = { difficulty ->
                        isFabMenuExpanded = false
                        usageGuide?.onGameStarted()
                        onStartGame(difficulty)
                    },
                    modifier = Modifier.onGloballyPositioned { coordinates ->
                        fabMenuBoundsInWindow = coordinates.boundsInWindow()
                    },
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }

            uiState.hasLoadError -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.play_load_error),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            else -> {
                SavedGamesList(
                    games = if (mode == GameListMode.PLAY) recentGames else completedGames,
                    mode = mode,
                    selectedGameIds = selectedGameIds.toSet(),
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    onEmptyStateClick = { isFabMenuExpanded = true },
                    onGameClick = { gameId ->
                        if (isSelectionMode) {
                            selectedGameIds = selectedGameIds.toggle(gameId)
                        } else {
                            onContinueGame(gameId)
                        }
                    },
                    onGameLongClick = { gameId ->
                        selectedGameIds = selectedGameIds.toggle(gameId)
                    },
                    contentPadding = innerPadding,
                )
            }
        }
    }

    if (isImportSheetVisible) {
        ImportPuzzleBottomSheet(
            isImporting = uiState.isImporting,
            importError = uiState.importError,
            onImport = onImportGame,
            onInputChanged = onClearImportError,
            onDismiss = {
                if (!uiState.isImporting) {
                    isImportSheetVisible = false
                    onClearImportError()
                }
            },
        )
    }
}

/**
 * The bottom of the Play screen: a button for a new game at [suggestedDifficulty], and "Other
 * level…", which unfolds every level (with your average time there) and a custom puzzle above
 * the buttons. The list stays in this window, unlike a bottom sheet, so the first-run guide can
 * point into it.
 */
@Composable
private fun NewGameBar(
    suggestedDifficulty: Difficulty,
    averageSeconds: Map<Difficulty, Long>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onCustomGame: () -> Unit,
    onStartGame: (Difficulty) -> Unit,
    modifier: Modifier = Modifier,
) {
    val otherLevelLabel = stringResource(
        if (expanded) R.string.play_other_level_close else R.string.play_other_level,
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AnimatedVisibility(visible = expanded) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceBright,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .guideTarget(GuideTarget.DIFFICULTIES),
            ) {
                Column(
                    modifier = Modifier
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 6.dp),
                ) {
                    Difficulty.entries.forEachIndexed { index, difficulty ->
                        LevelRow(
                            number = (index + 1).toString(),
                            label = difficulty.label(),
                            detail = averageSeconds[difficulty]?.let {
                                stringResource(R.string.play_level_average, compactTime(it))
                            },
                            onClick = { onStartGame(difficulty) },
                            modifier = Modifier.guideTarget(
                                target = GuideTarget.difficulty(difficulty),
                                label = difficulty.label(),
                                onClick = { onStartGame(difficulty) },
                            ),
                        )
                    }
                    LevelRow(
                        number = null,
                        label = stringResource(R.string.play_custom_game),
                        detail = stringResource(R.string.play_custom_game_detail),
                        onClick = onCustomGame,
                    )
                }
            }
        }
        Button(
            onClick = { onStartGame(suggestedDifficulty) },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
        ) {
            Text(
                text = stringResource(R.string.play_new_level_game, suggestedDifficulty.label()),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        OutlinedButton(
            onClick = { onExpandedChange(!expanded) },
            // Same size as the new-game button; only the outline style tells them apart.
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .guideTarget(
                    target = GuideTarget.NEW_GAME,
                    label = otherLevelLabel,
                    onClick = { onExpandedChange(!expanded) },
                ),
        ) {
            Text(
                text = otherLevelLabel,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

/** "4:05" or "1:02:30": shorter than the game clock's "00:04:05" for the level list. */
private fun compactTime(totalSeconds: Long): String {
    val hours = totalSeconds / 3600
    val minutes = totalSeconds % 3600 / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

@androidx.compose.ui.tooling.preview.Preview(widthDp = 360, heightDp = 640)
@Composable
private fun NewGameBarExpandedPreview() {
    com.galaxyrio.sudokusolver.ui.theme.SudokuYouTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            Box(contentAlignment = Alignment.BottomCenter) {
                NewGameBar(
                    suggestedDifficulty = Difficulty.DEVIOUS,
                    averageSeconds = mapOf(
                        Difficulty.EASY to 245L,
                        Difficulty.MODERATE to 380L,
                        Difficulty.DEVIOUS to 1_310L,
                    ),
                    expanded = true,
                    onExpandedChange = {},
                    onCustomGame = {},
                    onStartGame = {},
                )
            }
        }
    }
}

@Composable
private fun LevelRow(
    number: String?,
    label: String,
    detail: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Box(modifier = Modifier.width(32.dp), contentAlignment = Alignment.CenterStart) {
            if (number != null) {
                Text(
                    text = number,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Input,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        if (detail != null) {
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImportPuzzleBottomSheet(
    isImporting: Boolean,
    importError: PlayImportError?,
    onImport: (SudokuExportFormat, String) -> Unit,
    onInputChanged: () -> Unit,
    onDismiss: () -> Unit,
) {
    var format by rememberSaveable { mutableStateOf(SudokuExportFormat.SUSSER) }
    var puzzleText by rememberSaveable { mutableStateOf("") }
    var isFormatMenuExpanded by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        contentWindowInsets = {
            WindowInsets.safeDrawing.union(WindowInsets.ime)
        },
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.play_import_title),
                style = MaterialTheme.typography.headlineSmall,
            )

            ExposedDropdownMenuBox(
                expanded = isFormatMenuExpanded,
                onExpandedChange = { if (!isImporting) isFormatMenuExpanded = it },
            ) {
                OutlinedTextField(
                    value = stringResource(format.titleResource()),
                    onValueChange = {},
                    readOnly = true,
                    enabled = !isImporting,
                    label = { Text(stringResource(R.string.play_import_format)) },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(isFormatMenuExpanded)
                    },
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = isFormatMenuExpanded,
                    onDismissRequest = { isFormatMenuExpanded = false },
                ) {
                    SudokuExportFormat.entries.forEach { item ->
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(stringResource(item.titleResource())) },
                            onClick = {
                                format = item
                                isFormatMenuExpanded = false
                                onInputChanged()
                            },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = puzzleText,
                onValueChange = {
                    puzzleText = it
                    onInputChanged()
                },
                enabled = !isImporting,
                label = { Text(stringResource(R.string.play_import_puzzle)) },
                placeholder = { Text(stringResource(R.string.play_import_puzzle_placeholder)) },
                minLines = 7,
                maxLines = 12,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.Monospace,
                ),
                isError = importError != null,
                supportingText = importError?.let { error ->
                    { Text(stringResource(error.messageResource())) }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                modifier = Modifier.fillMaxWidth(),
            ) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !isImporting,
                ) {
                    Text(stringResource(R.string.common_cancel))
                }
                Button(
                    onClick = { onImport(format, puzzleText) },
                    enabled = puzzleText.isNotBlank() && !isImporting,
                ) {
                    if (isImporting) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(stringResource(R.string.play_import_action))
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SavedGamesList(
    games: List<SavedGameSummary>,
    mode: GameListMode,
    selectedGameIds: Set<Long>,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onEmptyStateClick: () -> Unit,
    onGameClick: (Long) -> Unit,
    onGameLongClick: (Long) -> Unit,
    contentPadding: PaddingValues,
) {
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    // History is grouped by month, newest first; Play is one "Continue" list.
    val sections: List<Pair<String, List<SavedGameSummary>>> = if (mode == GameListMode.PLAY) {
        listOf(stringResource(R.string.play_continue) to games)
    } else {
        val monthFormat = remember(locale) { SimpleDateFormat("LLLL yyyy", locale) }
        remember(games, monthFormat) {
            games.groupBy { monthFormat.format(Date(it.lastPlayedEpochMillis)) }.toList()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = contentPadding.calculateTopPadding(),
            end = 16.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        if (games.isEmpty()) {
            item(key = "empty") {
                EmptyGamesIllustration(
                    text = stringResource(
                        if (mode == GameListMode.PLAY) {
                            R.string.play_empty_instruction
                        } else {
                            R.string.history_empty
                        }
                    ),
                    onClick = onEmptyStateClick.takeIf { mode == GameListMode.PLAY },
                )
            }
        }
        sections.forEachIndexed { sectionIndex, (title, sectionGames) ->
            if (sectionGames.isEmpty()) return@forEachIndexed
            item(key = "heading_$title") {
                GamesSectionHeading(
                    text = title,
                    topPadding = if (sectionIndex == 0) 16.dp else 28.dp,
                )
            }
            savedGameItems(
                games = sectionGames,
                showSolveTime = mode == GameListMode.HISTORY,
                selectedGameIds = selectedGameIds,
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope,
                onGameClick = onGameClick,
                onGameLongClick = onGameLongClick,
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
private fun androidx.compose.foundation.lazy.LazyListScope.savedGameItems(
    games: List<SavedGameSummary>,
    showSolveTime: Boolean,
    selectedGameIds: Set<Long>,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onGameClick: (Long) -> Unit,
    onGameLongClick: (Long) -> Unit,
) {
    itemsIndexed(
        items = games,
        key = { _, game -> game.id },
    ) { index, game ->
        SavedGameItem(
            game = game,
            index = index,
            count = games.size,
            showSolveTime = showSolveTime,
            isSelected = game.id in selectedGameIds,
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
            onClick = { onGameClick(game.id) },
            onLongClick = { onGameLongClick(game.id) },
        )
    }
}

@Composable
private fun GamesSectionHeading(
    text: String,
    topPadding: Dp,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = topPadding, bottom = 8.dp),
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SavedGameItem(
    game: SavedGameSummary,
    index: Int,
    count: Int,
    showSolveTime: Boolean,
    isSelected: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val date = formatDate(game.lastPlayedEpochMillis)
    val selectionLabel = stringResource(R.string.play_select_game)
    // History: how long this solve took, and the best on the puzzle once it was solved twice.
    val details = if (showSolveTime) {
        val solved = stringResource(R.string.history_solved_in, formatElapsedTime(game.timeSpentSeconds))
        val best = game.bestSolveSeconds
        if (game.solveCount > 1 && best != null) {
            solved + " · " + stringResource(R.string.history_best_on_puzzle, formatElapsedTime(best))
        } else {
            solved
        }
    } else {
        formatElapsedTime(game.timeSpentSeconds) + " · " + pluralStringResource(
            R.plurals.play_numbers_left,
            game.emptyCells,
            game.emptyCells,
        )
    }

    with(sharedTransitionScope) {
        SegmentedListItem(
            selected = isSelected,
            onClick = onClick,
            onLongClick = onLongClick,
            onLongClickLabel = selectionLabel,
            shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
            colors = ListItemDefaults.segmentedColors(
                containerColor = MaterialTheme.colorScheme.surfaceBright,
                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            ),
            content = {
                Text(
                    text = date,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            supportingContent = {
                Text(
                    text = "${game.difficulty.labelWithScore(game.pathScore)}\n$details",
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingContent = {
                SudokuThumbnail(
                    board = game.board,
                    cornerRadius = if (isSelected) 12.dp else 4.dp,
                    modifier = Modifier
                        .size(64.dp)
                        .sharedBounds(
                            sharedContentState = rememberSharedContentState(
                                key = thumbnailKey(game.id)
                            ),
                            animatedVisibilityScope = animatedVisibilityScope,
                            resizeMode = RemeasureToBounds,
                        ),
                )
            },
            trailingContent = if (isSelected) {
                {
                    Box(
                        modifier = Modifier.height(64.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = stringResource(R.string.common_selected),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            } else {
                null
            },
            modifier = Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = gameContainerKey(game.id)),
                animatedVisibilityScope = animatedVisibilityScope,
                resizeMode = RemeasureToBounds,
                placeholderSize = AnimatedSize,
            ),
        )
    }
}

/** [onClick] is null when tapping the illustration has nothing to offer. */
@Composable
private fun EmptyGamesIllustration(
    text: String,
    onClick: (() -> Unit)?,
) {
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val secondaryContainer = MaterialTheme.colorScheme.secondaryContainer
    val tertiaryContainer = MaterialTheme.colorScheme.tertiaryContainer
    val surface = MaterialTheme.colorScheme.surfaceBright

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(onClickLabel = text, onClick = onClick) else Modifier
            )
            .padding(vertical = 20.dp),
    ) {
        Canvas(modifier = Modifier.size(width = 184.dp, height = 132.dp)) {
            drawCircle(
                color = secondaryContainer,
                radius = 30.dp.toPx(),
                center = Offset(35.dp.toPx(), 37.dp.toPx()),
            )
            drawRoundRect(
                color = tertiaryContainer,
                topLeft = Offset(126.dp.toPx(), 73.dp.toPx()),
                size = Size(49.dp.toPx(), 40.dp.toPx()),
                cornerRadius = CornerRadius(18.dp.toPx()),
            )

            val boardTopLeft = Offset(47.dp.toPx(), 15.dp.toPx())
            val boardSize = 96.dp.toPx()
            drawRoundRect(
                color = surface,
                topLeft = boardTopLeft,
                size = Size(boardSize, boardSize),
                cornerRadius = CornerRadius(20.dp.toPx()),
            )
            repeat(2) { offset ->
                val position = boardTopLeft.x + (offset + 1) * boardSize / 3
                drawLine(
                    color = primary.copy(alpha = 0.35f),
                    start = Offset(position, boardTopLeft.y + 12.dp.toPx()),
                    end = Offset(position, boardTopLeft.y + boardSize - 12.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                )
                val horizontalPosition = boardTopLeft.y + (offset + 1) * boardSize / 3
                drawLine(
                    color = primary.copy(alpha = 0.35f),
                    start = Offset(boardTopLeft.x + 12.dp.toPx(), horizontalPosition),
                    end = Offset(boardTopLeft.x + boardSize - 12.dp.toPx(), horizontalPosition),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            listOf(0 to 0, 0 to 2, 1 to 1, 2 to 0, 2 to 2).forEach { (row, column) ->
                drawCircle(
                    color = primary,
                    radius = 4.dp.toPx(),
                    center = Offset(
                        x = boardTopLeft.x + (column + 0.5f) * boardSize / 3,
                        y = boardTopLeft.y + (row + 0.5f) * boardSize / 3,
                    ),
                )
            }

            val plusCenter = Offset(145.dp.toPx(), 27.dp.toPx())
            drawCircle(color = primaryContainer, radius = 19.dp.toPx(), center = plusCenter)
            drawLine(
                color = primary,
                start = plusCenter - Offset(8.dp.toPx(), 0f),
                end = plusCenter + Offset(8.dp.toPx(), 0f),
                strokeWidth = 3.dp.toPx(),
            )
            drawLine(
                color = primary,
                start = plusCenter - Offset(0f, 8.dp.toPx()),
                end = plusCenter + Offset(0f, 8.dp.toPx()),
                strokeWidth = 3.dp.toPx(),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun SudokuThumbnail(
    board: List<Int>,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    cornerRadius: Dp = 4.dp,
    strokeWidth: Dp = 1.5.dp,
    cellHighlights: Map<Int, List<Color>> = emptyMap(),
) {
    Canvas(modifier = modifier.clip(RoundedCornerShape(cornerRadius))) {
        val boardSize = size.minDimension
        val cellSize = boardSize / SudokuGridSize
        val strokeWidthPx = strokeWidth.toPx()
        val halfStroke = strokeWidthPx / 2

        board.forEachIndexed { index, value ->
            val highlights = cellHighlights[index].orEmpty()
            val fills = highlights.ifEmpty { if (value != 0) listOf(color) else emptyList() }
            fills.forEachIndexed { stripe, fill ->
                val row = index / SudokuGridSize
                val col = index % SudokuGridSize
                // Multiple teaching roles share a cell without losing either color.
                val fillWidth = cellSize / fills.size
                drawRect(
                    color = fill.copy(alpha = 0.5f),
                    topLeft = Offset(col * cellSize + stripe * fillWidth, row * cellSize),
                    size = Size(fillWidth, cellSize),
                )
            }
        }

        for (index in 1..2) {
            val linePosition = index * 3 * cellSize
            drawLine(
                color = color,
                start = Offset(0f, linePosition),
                end = Offset(boardSize, linePosition),
                strokeWidth = strokeWidthPx,
            )
            drawLine(
                color = color,
                start = Offset(linePosition, 0f),
                end = Offset(linePosition, boardSize),
                strokeWidth = strokeWidthPx,
            )
        }

        drawRoundRect(
            color = color,
            topLeft = Offset(halfStroke, halfStroke),
            size = Size(boardSize - strokeWidthPx, boardSize - strokeWidthPx),
            cornerRadius = CornerRadius(cornerRadius.toPx() - halfStroke),
            style = Stroke(width = strokeWidthPx),
        )
    }
}

@Composable
private fun formatDate(epochMillis: Long): String {
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val formatter = remember(locale) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale)
    }
    return remember(epochMillis, formatter) {
        formatter.format(Date(epochMillis))
    }
}

private fun PlayImportError.messageResource(): Int = when (this) {
    PlayImportError.INVALID_FORMAT -> R.string.play_import_invalid_format
    PlayImportError.NO_UNIQUE_SOLUTION -> R.string.play_import_no_unique_solution
    PlayImportError.SAVE_FAILED -> R.string.play_import_save_failed
}

internal fun gameContainerKey(gameId: Long): String = "game_container_$gameId"

internal fun thumbnailKey(gameId: Long): String = "game_thumbnail_$gameId"

private fun List<Long>.toggle(value: Long): List<Long> =
    if (value in this) this - value else this + value

private const val SudokuGridSize = 9
