package com.galaxyrio.sudokusolver.domain.game

import com.galaxyrio.sudokusolver.domain.model.Difficulty
import java.io.File
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.random.Random
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Baseline tool, not a regular test: generates puzzles for every [Difficulty] with fixed seeds and
 * reports how they spread across levels, hardest techniques, path scores, clue counts and time.
 *
 * Skipped unless `DIFFICULTY_REPORT_COUNT` (puzzles per difficulty) is set:
 * ```
 * DIFFICULTY_REPORT_COUNT=50 ./gradlew testDebugUnitTest \
 *     --tests '*DifficultyDistributionReport' --rerun
 * ```
 * Writes `app/build/reports/difficulty/puzzles.csv` and `summary.txt`.
 * `DIFFICULTY_REPORT_THREADS` overrides the worker count (default: all cores). Times are per
 * puzzle under that parallelism, so compare runs made with the same thread count.
 */
class DifficultyDistributionReport {

    @Test
    fun report() {
        val perDifficulty = System.getenv("DIFFICULTY_REPORT_COUNT")?.toIntOrNull()
        assumeTrue("Set DIFFICULTY_REPORT_COUNT to run", perDifficulty != null && perDifficulty > 0)
        val threads = System.getenv("DIFFICULTY_REPORT_THREADS")?.toIntOrNull()
            ?: Runtime.getRuntime().availableProcessors()

        val jobs = Difficulty.entries.flatMap { difficulty ->
            (0 until perDifficulty!!).map { sample -> difficulty to difficulty.ordinal * 10_000 + sample }
        }
        val pool = Executors.newFixedThreadPool(threads)
        val rows = try {
            pool.invokeAll(jobs.map { (difficulty, seed) -> Callable { measure(difficulty, seed) } })
                .map { it.get() }
        } finally {
            pool.shutdown()
        }

        val outputDir = File("build/reports/difficulty").apply { mkdirs() }
        File(outputDir, "puzzles.csv").writeText(
            buildString {
                appendLine(
                    "requested,seed,rated,meetsQuality,hardest,pathScore,clues,steps," +
                        Difficulty.entries.joinToString(",") { "${it.name.lowercase()}Steps" } +
                        ",millis,puzzle"
                )
                rows.forEach { appendLine(it.toCsv()) }
            }
        )
        val summary = summarize(rows, threads)
        File(outputDir, "summary.txt").writeText(summary)
        println(summary)
    }

    private fun measure(requested: Difficulty, seed: Int): Row {
        val start = System.nanoTime()
        val result = runCatching { SudokuGenerator(Random(seed)).generate(requested) }
        val millis = (System.nanoTime() - start) / 1_000_000
        val puzzle = result.getOrNull()
            ?: return Row(requested, seed, millis, failure = result.exceptionOrNull()?.message)
        val rating = PuzzleDifficultyEvaluator().evaluate(puzzle)
        val levels = rating?.stepsByLevel.orEmpty()
        return Row(
            requested = requested,
            seed = seed,
            millis = millis,
            rated = rating?.difficulty,
            hardest = rating?.hardestTechnique?.name,
            pathScore = rating?.pathScore,
            clues = puzzle.cells.count { it.value != 0 },
            steps = rating?.trace?.steps?.size,
            stepsByLevel = Difficulty.entries.map { levels[it] ?: 0 },
            missingLevels = rating?.let(GenerationQuality::missingLevels),
            meetsQuality = rating?.let(GenerationQuality.forDifficulty(requested)::accepts),
            grid = puzzle.toGridString(),
        )
    }

    private fun summarize(rows: List<Row>, threads: Int): String = buildString {
        appendLine("Difficulty baseline: ${rows.size} puzzles, $threads threads")
        appendLine()
        rows.groupBy { it.requested }.toSortedMap().forEach { (requested, group) ->
            val ok = group.filter { it.failure == null }
            val mismatched = ok.count { it.rated != requested }
            val belowQuality = ok.count { it.meetsQuality == false }
            appendLine(
                "== $requested (${group.size} requested, ${group.size - ok.size} failed, " +
                    "$mismatched mis-rated, $belowQuality below quality)"
            )
            appendLine("  time ms     ${stats(group.map { it.millis.toInt() })}")
            appendLine("  clues       ${stats(ok.mapNotNull { it.clues })}")
            appendLine("  steps       ${stats(ok.mapNotNull { it.steps })}")
            appendLine("  pathScore   ${stats(ok.mapNotNull { it.pathScore })}")
            appendLine("  at level    ${stats(ok.map { it.stepsByLevel[requested.ordinal] })}")
            appendLine("  missing lvl ${stats(ok.mapNotNull { it.missingLevels })}")
            appendLine("  first technique at the puzzle's level:")
            ok.groupingBy { it.hardest }.eachCount().entries
                .sortedByDescending { it.value }
                .forEach { (technique, count) ->
                    appendLine("    %-28s %3d  %5.1f%%".format(technique, count, 100.0 * count / ok.size))
                }
            group.filter { it.failure != null }.forEach {
                appendLine("  FAILED seed ${it.seed}: ${it.failure}")
            }
            appendLine()
        }
    }

    /** min / p25 / median / p75 / max. */
    private fun stats(values: List<Int>): String {
        if (values.isEmpty()) return "n/a"
        val sorted = values.sorted()
        fun pct(p: Double) = sorted[((sorted.size - 1) * p).toInt()]
        return "min %5d  p25 %5d  med %5d  p75 %5d  max %5d".format(
            sorted.first(), pct(0.25), pct(0.5), pct(0.75), sorted.last(),
        )
    }

    private data class Row(
        val requested: Difficulty,
        val seed: Int,
        val millis: Long,
        val rated: Difficulty? = null,
        val hardest: String? = null,
        val pathScore: Int? = null,
        val clues: Int? = null,
        val steps: Int? = null,
        val stepsByLevel: List<Int> = List(Difficulty.entries.size) { 0 },
        val missingLevels: Int? = null,
        val meetsQuality: Boolean? = null,
        val grid: String = "",
        val failure: String? = null,
    ) {
        fun toCsv(): String = listOf(
            requested, seed, rated ?: "", meetsQuality ?: "", hardest ?: "", pathScore ?: "",
            clues ?: "", steps ?: "",
            *stepsByLevel.toTypedArray(), millis, grid,
        ).joinToString(",")
    }
}
