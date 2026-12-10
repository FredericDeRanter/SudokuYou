package com.galaxyrio.sudokusolver.ui.screens.play

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import com.galaxyrio.sudokusolver.data.GameRepository
import com.galaxyrio.sudokusolver.domain.model.Difficulty
import com.galaxyrio.sudokusolver.domain.model.FinishedGame
import com.galaxyrio.sudokusolver.domain.model.puzzleKey
import com.galaxyrio.sudokusolver.domain.model.GameStatistics
import com.galaxyrio.sudokusolver.domain.model.SavedGame
import com.galaxyrio.sudokusolver.domain.model.Sudoku
import com.galaxyrio.sudokusolver.domain.model.SudokuExportFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlayViewModelTest {

    @Test
    fun savedGamesAreMappedToUiSummaries() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var collectionJob: Job? = null
        val owner = TestViewModelStoreOwner()
        try {
            val game = SavedGame(
                id = 3,
                difficulty = Difficulty.DIFFICULT,
                sudoku = Sudoku().setCell(0, 0, 5),
                timeSpentSeconds = 42,
            )
            val repository = FakeGameRepository(game)
            val viewModel = ViewModelProvider(
                owner,
                PlayViewModel.factory(repository),
            )[PlayViewModel::class.java]
            collectionJob = backgroundScope.launch {
                viewModel.uiState.collect()
            }
            advanceUntilIdle()
            assertEquals(null, viewModel.uiState.value.savedGames.single().pathScore)

            // The score shows up once the background rating has stored it.
            repository.scores.value = mapOf(game.sudoku.puzzleKey() to 151)
            advanceUntilIdle()

            val summary = viewModel.uiState.value.savedGames.single()
            assertEquals(151, summary.pathScore)
            assertFalse(viewModel.uiState.value.isLoading)
            assertEquals(game.id, summary.id)
            assertEquals(Difficulty.DIFFICULT, summary.difficulty)
            assertEquals(80, summary.emptyCells)
            assertEquals(42, summary.timeSpentSeconds)
            assertFalse(summary.isComplete)
        } finally {
            collectionJob?.cancelAndJoin()
            owner.viewModelStore.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun suggestsTheLevelOfTheLatestSolveAndShowsAveragesAndPuzzleBests() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var collectionJob: Job? = null
        val owner = TestViewModelStoreOwner()
        try {
            val game = SavedGame(
                id = 4,
                difficulty = Difficulty.EASY,
                sudoku = Sudoku.fromGridString(PUZZLE),
                lastPlayedEpochMillis = 9_000,
            )
            val key = game.sudoku.puzzleKey()
            val repository = FakeGameRepository(game)
            repository.finished.value = listOf(
                FinishedGame(key, Difficulty.EASY, finishedAtEpochMillis = 1_000, solvingTimeSeconds = 500),
                FinishedGame(key, Difficulty.EASY, finishedAtEpochMillis = 2_000, solvingTimeSeconds = 420),
                FinishedGame("x", Difficulty.DEVIOUS, finishedAtEpochMillis = 3_000, solvingTimeSeconds = 900),
            )
            repository.stats.value = listOf(
                GameStatistics(Difficulty.EASY, gamesCompleted = 2, totalCompletionTimeSeconds = 920),
            )
            val viewModel = ViewModelProvider(
                owner,
                PlayViewModel.factory(repository),
            )[PlayViewModel::class.java]
            collectionJob = backgroundScope.launch { viewModel.uiState.collect() }
            advanceUntilIdle()

            val state = viewModel.uiState.value
            // The Devious solve is the latest, even though the saved game is Easy.
            assertEquals(Difficulty.DEVIOUS, state.suggestedDifficulty)
            assertEquals(mapOf(Difficulty.EASY to 460L), state.averageSeconds)
            assertEquals(2, state.savedGames.single().solveCount)
            assertEquals(420L, state.savedGames.single().bestSolveSeconds)

            // Without any solve, the latest game started decides; with no games at all, Moderate.
            repository.finished.value = emptyList()
            advanceUntilIdle()
            assertEquals(Difficulty.EASY, viewModel.uiState.value.suggestedDifficulty)
            repository.deleteGames(setOf(4))
            advanceUntilIdle()
            assertEquals(Difficulty.MODERATE, viewModel.uiState.value.suggestedDifficulty)
        } finally {
            collectionJob?.cancelAndJoin()
            owner.viewModelStore.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun completedGamesAreMarkedAndImportedGamesEmitNavigationId() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var collectionJob: Job? = null
        val owner = TestViewModelStoreOwner()
        try {
            val repository = FakeGameRepository(
                SavedGame(
                    id = 8,
                    difficulty = Difficulty.EASY,
                    sudoku = Sudoku.fromGridString(SOLUTION),
                )
            )
            val viewModel = ViewModelProvider(
                owner,
                PlayViewModel.factory(repository),
            )[PlayViewModel::class.java]
            collectionJob = backgroundScope.launch { viewModel.uiState.collect() }
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.savedGames.single().isComplete)

            viewModel.importGame(SudokuExportFormat.SUSSER, PUZZLE)
            advanceUntilIdle()

            assertEquals(2L, viewModel.uiState.value.importedGameId)
            assertNull(viewModel.uiState.value.importError)
            viewModel.consumeImportedGame()
            advanceUntilIdle()
            assertNull(viewModel.uiState.value.importedGameId)
        } finally {
            collectionJob?.cancelAndJoin()
            owner.viewModelStore.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun deleteFailureIsExposedAsActionError() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var collectionJob: Job? = null
        val owner = TestViewModelStoreOwner()
        try {
            val repository = FakeGameRepository(
                SavedGame(id = 9, difficulty = Difficulty.EASY, sudoku = Sudoku())
            ).apply {
                failDeletes = true
            }
            val viewModel = ViewModelProvider(
                owner,
                PlayViewModel.factory(repository),
            )[PlayViewModel::class.java]
            collectionJob = backgroundScope.launch {
                viewModel.uiState.collect()
            }
            advanceUntilIdle()

            viewModel.deleteGames(setOf(9))
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.hasActionError)
            viewModel.clearActionError()
            advanceUntilIdle()
            assertFalse(viewModel.uiState.value.hasActionError)
        } finally {
            collectionJob?.cancelAndJoin()
            owner.viewModelStore.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    private class FakeGameRepository(
        initialGame: SavedGame? = null,
    ) : GameRepository {
        private val games = MutableStateFlow(listOfNotNull(initialGame))
        override val savedGames: Flow<List<SavedGame>> = games
        val stats = MutableStateFlow(emptyList<GameStatistics>())
        override val statistics: Flow<List<GameStatistics>> = stats
        val finished = MutableStateFlow(emptyList<FinishedGame>())
        override val finishedGames: Flow<List<FinishedGame>> = finished
        val scores = MutableStateFlow(emptyMap<String, Int>())
        override val pathScores: Flow<Map<String, Int>> = scores
        var failDeletes = false

        override suspend fun getGame(id: Long): SavedGame? =
            games.value.firstOrNull { it.id == id }

        override suspend fun createGame(difficulty: Difficulty): SavedGame =
            SavedGame(id = 1, difficulty = difficulty, sudoku = Sudoku())

        override suspend fun createImportedGame(sudoku: Sudoku): SavedGame =
            SavedGame(id = 2, difficulty = Difficulty.MODERATE, sudoku = sudoku).also { game ->
                games.value = games.value + game
            }

        override suspend fun saveGame(game: SavedGame): Long {
            games.value = games.value.filterNot { it.id == game.id } + game
            return game.id
        }

        override suspend fun deleteGame(id: Long) {
            deleteGames(setOf(id))
        }

        override suspend fun deleteGames(ids: Set<Long>) {
            if (failDeletes) error("Simulated delete failure")
            games.value = games.value.filterNot { it.id in ids }
        }

        override suspend fun clearStatistics() = Unit
    }

    private class TestViewModelStoreOwner : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }

    private companion object {
        const val PUZZLE =
            "53..7...." +
                "6..195..." +
                ".98....6." +
                "8...6...3" +
                "4..8.3..1" +
                "7...2...6" +
                ".6....28." +
                "...419..5" +
                "....8..79"

        const val SOLUTION =
            "534678912" +
                "672195348" +
                "198342567" +
                "859761423" +
                "426853791" +
                "713924856" +
                "961537284" +
                "287419635" +
                "345286179"
    }
}
