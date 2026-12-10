package com.galaxyrio.sudokusolver.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.galaxyrio.sudokusolver.domain.game.SudokuValidator
import com.galaxyrio.sudokusolver.domain.model.puzzleKey

@Database(
    entities = [
        GameEntity::class,
        PuzzleInventoryEntity::class,
        GameStatisticsEntity::class,
        StatisticsMetadataEntity::class,
        FinishedGameEntity::class,
        PuzzleRatingEntity::class,
    ],
    version = 9,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao
    abstract fun puzzleInventoryDao(): PuzzleInventoryDao
    abstract fun puzzleRatingDao(): PuzzleRatingDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sudoku_database",
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                    )
                    .build()
                    .also { instance = it }
            }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS games_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        difficulty TEXT NOT NULL,
                        sudoku TEXT NOT NULL,
                        timeSpent INTEGER NOT NULL,
                        lastPlayed INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO games_new (difficulty, sudoku, timeSpent, lastPlayed)
                    SELECT difficulty, sudoku, 0, lastPlayed FROM games
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE games")
                db.execSQL("ALTER TABLE games_new RENAME TO games")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS puzzle_inventory (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        difficulty TEXT NOT NULL,
                        sudoku TEXT NOT NULL,
                        fingerprint TEXT NOT NULL,
                        generatorVersion INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS index_puzzle_inventory_difficulty_generatorVersion
                    ON puzzle_inventory (difficulty, generatorVersion)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE UNIQUE INDEX IF NOT EXISTS index_puzzle_inventory_fingerprint
                    ON puzzle_inventory (fingerprint)
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE games ADD COLUMN solution TEXT")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE games ADD COLUMN advancedNotes TEXT")
            }
        }

        /** Adds path scores per puzzle; they are filled in the background after start-up. */
        internal val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `puzzle_ratings` (" +
                        "`puzzleKey` TEXT NOT NULL, " +
                        "`pathScore` INTEGER, " +
                        "`ratingVersion` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`puzzleKey`))"
                )
            }
        }

        /**
         * Adds one row per solved game. Solved games still in the games table, and counted in the
         * current statistics (not cleared since), are copied in, using their last-played time as
         * the finishing time. Solved games that were deleted earlier can't be recovered.
         */
        internal val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `finished_games` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`puzzleKey` TEXT NOT NULL, " +
                        "`difficulty` TEXT NOT NULL, " +
                        "`finishedAt` INTEGER NOT NULL, " +
                        "`solvingTimeSeconds` INTEGER NOT NULL, " +
                        "`gameId` INTEGER)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_finished_games_puzzleKey` " +
                        "ON `finished_games` (`puzzleKey`)"
                )

                val converters = Converters()
                db.query(
                    "SELECT id, difficulty, sudoku, timeSpent, lastPlayed FROM games " +
                        "WHERE statisticsGeneration = " +
                        "(SELECT COALESCE(MAX(generation), 0) FROM statistics_metadata) " +
                        "ORDER BY lastPlayed"
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        val sudoku = converters.toSudoku(cursor.getString(2))
                        if (!SudokuValidator.isSolved(sudoku)) continue
                        db.execSQL(
                            "INSERT INTO finished_games " +
                                "(puzzleKey, difficulty, finishedAt, solvingTimeSeconds, gameId) " +
                                "VALUES (?, ?, ?, ?, ?)",
                            arrayOf<Any>(
                                sudoku.puzzleKey(),
                                cursor.getString(1),
                                cursor.getLong(4),
                                cursor.getLong(3),
                                cursor.getLong(0),
                            ),
                        )
                    }
                }
            }
        }

        /**
         * The four difficulty levels became nine. Old games and statistics keep their place on
         * the new scale by name; nothing is re-rated, so started and completed counts stay in
         * step. Stocked puzzles were rated on the old scale and are generated again.
         */
        internal val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // No new name equals an old one that is still to be renamed, so order is free.
                val renames = listOf(
                    "EASY" to "MODERATE",
                    "MEDIUM" to "ANNOYING",
                    "HARD" to "FIENDISH",
                    "BRUTAL" to "DIABOLICAL",
                )
                for ((old, new) in renames) {
                    db.execSQL("UPDATE games SET difficulty = '$new' WHERE difficulty = '$old'")
                    db.execSQL(
                        "UPDATE game_statistics SET difficulty = '$new' WHERE difficulty = '$old'"
                    )
                }
                db.execSQL("DELETE FROM puzzle_inventory")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE games ADD COLUMN statisticsGeneration " +
                        "INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS game_statistics (
                        difficulty TEXT NOT NULL PRIMARY KEY,
                        totalPlayTimeSeconds INTEGER NOT NULL,
                        gamesStarted INTEGER NOT NULL,
                        gamesCompleted INTEGER NOT NULL,
                        totalCompletionTimeSeconds INTEGER NOT NULL,
                        bestCompletionTimeSeconds INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS statistics_metadata (
                        id INTEGER NOT NULL PRIMARY KEY,
                        generation INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "INSERT OR REPLACE INTO statistics_metadata (id, generation) VALUES (0, 0)"
                )
                db.execSQL(
                    """
                    INSERT OR REPLACE INTO game_statistics (
                        difficulty,
                        totalPlayTimeSeconds,
                        gamesStarted,
                        gamesCompleted,
                        totalCompletionTimeSeconds,
                        bestCompletionTimeSeconds
                    )
                    SELECT
                        difficulty,
                        COALESCE(SUM(timeSpent), 0),
                        COUNT(*),
                        SUM(CASE WHEN sudoku NOT LIKE '%0|%' THEN 1 ELSE 0 END),
                        COALESCE(SUM(
                            CASE WHEN sudoku NOT LIKE '%0|%' THEN timeSpent ELSE 0 END
                        ), 0),
                        MIN(CASE WHEN sudoku NOT LIKE '%0|%' THEN timeSpent ELSE NULL END)
                    FROM games
                    GROUP BY difficulty
                    """.trimIndent()
                )
            }
        }
    }
}
