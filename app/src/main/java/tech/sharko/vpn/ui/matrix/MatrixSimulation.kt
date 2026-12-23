package tech.sharko.vpn.ui.matrix

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

enum class GlitchAxis { VERTICAL, HORIZONTAL }

enum class GlitchTone { RED, AMBER }

enum class WordAxis { HORIZONTAL, VERTICAL }

enum class WordPhase { ASSEMBLING, HOLD, DISSOLVING }

data class MatrixColumn(
    val index: Int,
    val xFraction: Float,
    val speedRowsPerSecond: Float,
    val trailRows: Int,
    val phaseRows: Float,
    val gapRows: Int,
    val seed: Int
)

data class MatrixColumnFrame(
    val column: MatrixColumn,
    val headRow: Float,
    val cycleIndex: Int
)

data class MatrixGlitch(
    val columnIndex: Int,
    val axis: GlitchAxis,
    val tone: GlitchTone,
    val text: String,
    val progress: Float,
    val alpha: Float,
    val startRowFraction: Float,
    val speedRowsPerSecond: Float
)

data class MatrixWord(
    val text: String,
    val axis: WordAxis,
    val startColumn: Int,
    val startRow: Int,
    val phase: WordPhase,
    val progress: Float,
    val settledLetters: Int,
    val alpha: Float,
    val cells: List<String> = emptyList()
) {
    fun letter(index: Int): String =
        cells.getOrNull(index)?.takeIf { it.isNotEmpty() } ?: text[index].toString()

    fun columnOf(index: Int): Int =
        if (axis == WordAxis.HORIZONTAL) startColumn + index else startColumn

    fun rowOf(index: Int): Int =
        if (axis == WordAxis.HORIZONTAL) startRow else startRow + index

    fun covers(column: Int, row: Int): Boolean =
        (0 until settledLetters).any { index -> columnOf(index) == column && rowOf(index) == row }

    fun letterAt(column: Int, row: Int): Char? {
        val index = (0 until settledLetters).firstOrNull { position ->
            columnOf(position) == column && rowOf(position) == row
        } ?: return null
        return text[index]
    }
}

data class MatrixFrame(
    val columns: List<MatrixColumnFrame>,
    val glitch: MatrixGlitch?,
    val word: MatrixWord? = null
)

class MatrixSimulation(
    val columnCount: Int = DEFAULT_COLUMNS,
    val glitchMinMillis: Long = DEFAULT_GLITCH_MIN_MILLIS,
    val glitchMaxMillis: Long = DEFAULT_GLITCH_MAX_MILLIS,
    val glitchDurationMillis: Long = DEFAULT_GLITCH_DURATION_MILLIS,
    val wordMinMillis: Long = DEFAULT_WORD_MIN_MILLIS,
    val wordMaxMillis: Long = DEFAULT_WORD_MAX_MILLIS,
    val wordAssembleMillis: Long = DEFAULT_WORD_ASSEMBLE_MILLIS,
    val wordHoldMillis: Long = DEFAULT_WORD_HOLD_MILLIS,
    val wordDissolveMillis: Long = DEFAULT_WORD_DISSOLVE_MILLIS,
    seed: Int = DEFAULT_SEED,
    extraPhrases: List<String> = emptyList()
) {
    init {
        require(columnCount > 0) { "at least one column is required" }
        require(glitchMinMillis > 0L) { "glitch interval must be positive" }
        require(glitchMaxMillis >= glitchMinMillis) { "glitch interval range is inverted" }
        require(glitchDurationMillis > 0L) { "glitch duration must be positive" }
        require(wordMinMillis > 0L) { "word interval must be positive" }
        require(wordMaxMillis >= wordMinMillis) { "word interval range is inverted" }
        require(wordAssembleMillis > 0L && wordHoldMillis > 0L && wordDissolveMillis > 0L) {
            "word phases must be positive"
        }
    }

    private val layoutRandom = Random(seed)
    private val glitchRandom = Random(seed * 31 + 7)

    val columns: List<MatrixColumn> = List(columnCount) { index ->
        MatrixColumn(
            index = index,
            xFraction = (index + 0.5f) / columnCount,
            speedRowsPerSecond = MIN_SPEED + layoutRandom.nextFloat() * (MAX_SPEED - MIN_SPEED),
            trailRows = layoutRandom.nextInt(MIN_TRAIL, MAX_TRAIL + 1),
            phaseRows = layoutRandom.nextFloat() * MAX_PHASE_ROWS,
            gapRows = layoutRandom.nextInt(MIN_GAP, MAX_GAP + 1),
            seed = layoutRandom.nextInt()
        )
    }

    private class GlitchEvent(
        val startMillis: Long,
        val columnIndex: Int,
        val axis: GlitchAxis,
        val tone: GlitchTone,
        val text: String,
        val startRowFraction: Float
    )

    private val glitchEvents: List<GlitchEvent> = buildList {
        var start = 0L
        repeat(GLITCH_EVENTS_PER_CYCLE) {
            start += nextInterval()
            add(
                GlitchEvent(
                    startMillis = start,
                    columnIndex = glitchRandom.nextInt(columnCount),
                    axis = if (glitchRandom.nextBoolean()) GlitchAxis.VERTICAL else GlitchAxis.HORIZONTAL,
                    tone = if (glitchRandom.nextBoolean()) GlitchTone.RED else GlitchTone.AMBER,
                    text = MatrixGlyphs.glitchPhrases[glitchRandom.nextInt(MatrixGlyphs.glitchPhrases.size)],
                    startRowFraction = glitchRandom.nextFloat() * MAX_GLITCH_START_FRACTION
                )
            )
        }
    }

    val glitchCycleMillis: Long = glitchEvents.last().startMillis + glitchDurationMillis

    val phraseDeck: List<String> = (MatrixGlyphs.wordPhrases + extraPhrases)
        .filter { MatrixGlyphs.cellCount(it) > 0 }
        .distinct()

    private val wordRandom = Random(seed * 53 + 11)

    private class WordEvent(
        val startMillis: Long,
        val phraseIndex: Int,
        val axis: WordAxis,
        val columnFraction: Float,
        val rowFraction: Float
    )

    private val wordEvents: List<WordEvent> = buildList {
        var start = 0L
        repeat(WORD_EVENTS_PER_CYCLE) {
            start += nextWordInterval()
            add(
                WordEvent(
                    startMillis = start,
                    phraseIndex = wordRandom.nextInt(phraseDeck.size),
                    axis = if (wordRandom.nextBoolean()) WordAxis.HORIZONTAL else WordAxis.VERTICAL,
                    columnFraction = wordRandom.nextFloat(),
                    rowFraction = wordRandom.nextFloat()
                )
            )
        }
    }

    val wordTotalMillis: Long = wordAssembleMillis + wordHoldMillis + wordDissolveMillis

    val wordCycleMillis: Long = wordEvents.last().startMillis + wordTotalMillis

    fun frameAt(elapsedMillis: Long, rows: Int): MatrixFrame = MatrixFrame(
        columns = columns.map { columnFrame(it, elapsedMillis, rows) },
        glitch = glitchAt(elapsedMillis),
        word = wordAt(elapsedMillis, rows)
    )

    fun wordAt(elapsedMillis: Long, rows: Int): MatrixWord? {
        val position = elapsedMillis.coerceAtLeast(0L) % wordCycleMillis
        val event = wordEvents.firstOrNull {
            position >= it.startMillis && position < it.startMillis + wordTotalMillis
        } ?: return null
        val inWord = position - event.startMillis
        val text = phraseDeck[event.phraseIndex % phraseDeck.size]
        val cellCount = MatrixGlyphs.cellCount(text)
        val safeRows = rows.coerceAtLeast(1)
        val horizontal = event.axis == WordAxis.HORIZONTAL && cellCount <= columnCount
        val lastColumn = if (horizontal) {
            (columnCount - cellCount).coerceAtLeast(0)
        } else {
            (columnCount - 1).coerceAtLeast(0)
        }
        val lastRow = if (horizontal) {
            (safeRows - 1).coerceAtLeast(0)
        } else {
            (safeRows - cellCount).coerceAtLeast(0)
        }
        val phase = when {
            inWord < wordAssembleMillis -> WordPhase.ASSEMBLING
            inWord < wordAssembleMillis + wordHoldMillis -> WordPhase.HOLD
            else -> WordPhase.DISSOLVING
        }
        val progress = when (phase) {
            WordPhase.ASSEMBLING -> inWord.toFloat() / wordAssembleMillis
            WordPhase.HOLD -> (inWord - wordAssembleMillis).toFloat() / wordHoldMillis
            WordPhase.DISSOLVING -> (inWord - wordAssembleMillis - wordHoldMillis).toFloat() / wordDissolveMillis
        }.coerceIn(0f, 1f)
        val settledLetters = when (phase) {
            WordPhase.ASSEMBLING -> ceil(progress * cellCount).toInt().coerceIn(0, cellCount)
            WordPhase.HOLD -> cellCount
            WordPhase.DISSOLVING -> floor((1f - progress) * cellCount).toInt().coerceIn(0, cellCount)
        }
        val alpha = when (phase) {
            WordPhase.ASSEMBLING -> WORD_MIN_ALPHA + (1f - WORD_MIN_ALPHA) * progress
            WordPhase.HOLD -> 1f
            WordPhase.DISSOLVING -> (1f - progress).coerceIn(0f, 1f)
        }
        return MatrixWord(
            text = text,
            axis = if (horizontal) WordAxis.HORIZONTAL else WordAxis.VERTICAL,
            startColumn = (event.columnFraction * lastColumn).toInt().coerceIn(0, lastColumn),
            startRow = (event.rowFraction * lastRow).toInt().coerceIn(0, lastRow),
            phase = phase,
            progress = progress,
            settledLetters = settledLetters,
            alpha = alpha,
            cells = MatrixGlyphs.cells(text)
        )
    }

    fun columnFrame(column: MatrixColumn, elapsedMillis: Long, rows: Int): MatrixColumnFrame {
        val safeRows = rows.coerceAtLeast(1)
        val cycleRows = (safeRows + column.trailRows + column.gapRows).toFloat()
        val travelled = column.phaseRows + column.speedRowsPerSecond * (elapsedMillis.coerceAtLeast(0L) / 1000f)
        val cycleIndex = (travelled / cycleRows).toInt()
        return MatrixColumnFrame(
            column = column,
            headRow = travelled - cycleIndex * cycleRows,
            cycleIndex = cycleIndex
        )
    }

    fun glitchAt(elapsedMillis: Long): MatrixGlitch? {
        val position = elapsedMillis.coerceAtLeast(0L) % glitchCycleMillis
        val event = glitchEvents.firstOrNull {
            position >= it.startMillis && position < it.startMillis + glitchDurationMillis
        } ?: return null
        val progress = ((position - event.startMillis).toFloat() / glitchDurationMillis).coerceIn(0f, 1f)
        val stream = columns[event.columnIndex].speedRowsPerSecond
        return MatrixGlitch(
            columnIndex = event.columnIndex,
            axis = event.axis,
            tone = event.tone,
            text = event.text,
            progress = progress,
            alpha = glitchAlpha(progress),
            startRowFraction = event.startRowFraction,
            speedRowsPerSecond = stream * GLITCH_SLOW_FACTOR
        )
    }

    fun glitchRowAt(glitch: MatrixGlitch, rows: Int): Float {
        val seconds = glitch.progress * glitchDurationMillis / 1000f
        return glitch.startRowFraction * rows.coerceAtLeast(1) + glitch.speedRowsPerSecond * seconds
    }

    fun fadeAlpha(distanceRows: Float, trailRows: Int): Float {
        if (trailRows <= 0) return 0f
        val remaining = 1f - (distanceRows / trailRows).coerceIn(0f, 1f)
        return remaining * kotlin.math.sqrt(remaining)
    }

    fun visibleRows(frame: MatrixColumnFrame, rows: Int): IntRange {
        val safeRows = rows.coerceAtLeast(1)
        val first = max(ceil(frame.headRow - frame.column.trailRows).toInt(), 0)
        val last = min(floor(frame.headRow).toInt(), safeRows - 1)
        return first..last
    }

    private fun nextWordInterval(): Long {
        if (wordMaxMillis == wordMinMillis) return wordMinMillis
        return wordMinMillis + wordRandom.nextLong(wordMaxMillis - wordMinMillis + 1)
    }

    private fun nextInterval(): Long {
        if (glitchMaxMillis == glitchMinMillis) return glitchMinMillis
        return glitchMinMillis + glitchRandom.nextLong(glitchMaxMillis - glitchMinMillis + 1)
    }

    companion object {
        const val DEFAULT_COLUMNS = 18
        const val DEFAULT_SEED = 0x5A4B
        const val DEFAULT_GLITCH_MIN_MILLIS = 15_000L
        const val DEFAULT_GLITCH_MAX_MILLIS = 30_000L
        const val DEFAULT_GLITCH_DURATION_MILLIS = 2_600L

        const val MIN_SPEED = 14f
        const val MAX_SPEED = 34f
        const val MIN_TRAIL = 36
        const val MAX_TRAIL = 80
        const val MIN_GAP = 0
        const val MAX_GAP = 2
        const val MAX_PHASE_ROWS = 96f

        const val GLITCH_SLOW_FACTOR = 0.4f
        const val MAX_GLITCH_START_FRACTION = 0.55f

        const val DEFAULT_WORD_MIN_MILLIS = 12_000L
        const val DEFAULT_WORD_MAX_MILLIS = 24_000L
        const val DEFAULT_WORD_ASSEMBLE_MILLIS = 1_500L
        const val DEFAULT_WORD_HOLD_MILLIS = 1_000L
        const val DEFAULT_WORD_DISSOLVE_MILLIS = 1_300L
        const val WORD_MIN_ALPHA = 0.45f

        private const val WORD_EVENTS_PER_CYCLE = 96

        private const val GLITCH_EVENTS_PER_CYCLE = 128

        fun glitchAlpha(progress: Float): Float = when {
            progress < 0.15f -> 0.2f + progress * 4f
            progress > 0.85f -> ((1f - progress) * 6f).coerceIn(0f, 1f)
            else -> if (((progress * 100f).toInt() % 17) < 4) 0.35f else 0.92f
        }
    }
}
