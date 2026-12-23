package tech.sharko.vpn.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tech.sharko.vpn.ui.matrix.GlitchAxis
import tech.sharko.vpn.ui.matrix.GlitchTone
import tech.sharko.vpn.ui.matrix.MatrixGlyphs
import tech.sharko.vpn.ui.matrix.MatrixSimulation
import tech.sharko.vpn.ui.matrix.WordPhase

class MatrixSimulationTest {

    private val rows = 32

    @Test
    fun `columns differ in speed and trail length`() {
        val simulation = MatrixSimulation(columnCount = 18, seed = 7)
        val columns = simulation.columns

        assertEquals(18, columns.size)
        assertTrue(columns.all { it.speedRowsPerSecond in MatrixSimulation.MIN_SPEED..MatrixSimulation.MAX_SPEED })
        assertTrue(columns.all { it.trailRows in MatrixSimulation.MIN_TRAIL..MatrixSimulation.MAX_TRAIL })
        assertTrue(columns.map { it.speedRowsPerSecond }.distinct().size > columns.size / 2)
        assertTrue(columns.map { it.trailRows }.distinct().size > 3)
        assertTrue(columns.all { it.xFraction in 0f..1f })
    }

    @Test
    fun `head falls at the column speed`() {
        val simulation = MatrixSimulation(columnCount = 6, seed = 11)
        val column = simulation.columns.first()

        val start = simulation.columnFrame(column, 0L, rows)
        val afterSecond = simulation.columnFrame(column, 1_000L, rows)

        assertEquals(start.headRow + column.speedRowsPerSecond, afterSecond.headRow, 0.01f)
    }

    @Test
    fun `alpha fades from the bright head to the dark tail`() {
        val simulation = MatrixSimulation(seed = 3)
        val trail = 12

        assertEquals(1f, simulation.fadeAlpha(0f, trail), 0.0001f)
        val mid = simulation.fadeAlpha(trail / 2f, trail)
        val tail = simulation.fadeAlpha(trail.toFloat(), trail)

        assertTrue(mid in 0.01f..0.99f)
        assertTrue(tail < 0.05f)
        assertTrue(
            (0..trail).map { simulation.fadeAlpha(it.toFloat(), trail) }
                .zipWithNext()
                .all { (near, far) -> far <= near }
        )
        assertEquals(0f, simulation.fadeAlpha(1f, 0), 0.0001f)
    }

    @Test
    fun `only rows of the trail inside the viewport are drawn`() {
        val simulation = MatrixSimulation(columnCount = 4, seed = 5)
        val column = simulation.columns.first()
        val frame = simulation.columnFrame(column, 4_000L, rows)
        val visible = simulation.visibleRows(frame, rows)

        assertTrue(visible.first >= 0)
        assertTrue(visible.last <= rows - 1)
        assertTrue(visible.last - visible.first <= column.trailRows)
        assertTrue(visible.last <= frame.headRow)
    }

    @Test
    fun `glitch shows up once every fifteen to thirty seconds`() {
        val simulation = MatrixSimulation(columnCount = 10, seed = 21)
        val starts = glitchStarts(simulation, horizonMillis = 130_000L)

        assertTrue(starts.size >= 4)
        assertTrue(starts.first() in 15_000L..30_000L)
        assertTrue(
            starts.zipWithNext().all { (previous, next) ->
                next - previous in simulation.glitchMinMillis..simulation.glitchMaxMillis
            }
        )
    }

    @Test
    fun `glitch lasts briefly and the column returns to normal`() {
        val simulation = MatrixSimulation(columnCount = 10, seed = 21)
        val firstStart = glitchStarts(simulation, horizonMillis = 60_000L).first()

        assertTrue(simulation.glitchAt(firstStart + 10L) != null)
        var lastActive = firstStart
        while (simulation.glitchAt(lastActive + 10L) != null) lastActive += 10L

        assertTrue(lastActive - firstStart in simulation.glitchDurationMillis - 20L..simulation.glitchDurationMillis)
        assertNull(simulation.glitchAt(lastActive + 20L))
        assertTrue(simulation.glitchAt(lastActive)!!.alpha < 0.35f)
        assertTrue(simulation.glitchAt(firstStart + simulation.glitchDurationMillis / 2L)!!.alpha > 0.35f)
    }

    @Test
    fun `glitch carries an easter egg phrase and valid placement`() {
        val simulation = MatrixSimulation(columnCount = 10, seed = 21)
        val samples = (0..400).mapNotNull { step -> simulation.glitchAt(step * 500L) }

        assertTrue(samples.isNotEmpty())
        assertTrue(samples.all { it.text in MatrixGlyphs.glitchPhrases })
        assertTrue(samples.all { it.columnIndex in 0 until simulation.columnCount })
        assertTrue(samples.all { it.axis == GlitchAxis.VERTICAL || it.axis == GlitchAxis.HORIZONTAL })
        assertTrue(samples.all { it.tone == GlitchTone.RED || it.tone == GlitchTone.AMBER })
        assertTrue(samples.all { it.alpha in 0f..1f && it.progress in 0f..1f })
        assertTrue(samples.map { it.axis }.distinct().size == 2)
        assertTrue(samples.map { it.tone }.distinct().size == 2)
    }

    @Test
    fun `glitch lane moves much slower than the stream it replaces`() {
        val simulation = MatrixSimulation(columnCount = 12, seed = 33)
        val samples = (0..240).mapNotNull { step -> simulation.glitchAt(step * 700L) }

        assertTrue(samples.isNotEmpty())
        samples.forEach { glitch ->
            val stream = simulation.columns[glitch.columnIndex].speedRowsPerSecond
            assertTrue(glitch.speedRowsPerSecond * 2f <= stream)
            assertEquals(stream * MatrixSimulation.GLITCH_SLOW_FACTOR, glitch.speedRowsPerSecond, 0.0001f)
            assertTrue(glitch.startRowFraction in 0f..MatrixSimulation.MAX_GLITCH_START_FRACTION)
        }
    }

    @Test
    fun `glitch lane descends slowly through the viewport`() {
        val simulation = MatrixSimulation(columnCount = 12, seed = 33)
        val sample = requireNotNull((0..2_000).firstNotNullOfOrNull { step -> simulation.glitchAt(step * 20L) })

        val start = simulation.glitchRowAt(sample.copyQuiet(progress = 0f), rows)
        val end = simulation.glitchRowAt(sample.copyQuiet(progress = 1f), rows)
        val streamTravel = simulation.columns[sample.columnIndex].speedRowsPerSecond *
            simulation.glitchDurationMillis / 1000f

        assertTrue(end > start)
        assertTrue(end - start < streamTravel / 2f)
    }

    private fun tech.sharko.vpn.ui.matrix.MatrixGlitch.copyQuiet(progress: Float) = copy(progress = progress)

    @Test
    fun `words assemble from the stream every twelve to twenty four seconds`() {
        val simulation = MatrixSimulation(columnCount = 30, seed = 41)
        val starts = wordStarts(simulation, horizonMillis = 120_000L)

        assertTrue(starts.size >= 4)
        assertTrue(starts.first() in simulation.wordMinMillis..simulation.wordMaxMillis)
        assertTrue(
            starts.zipWithNext().all { (previous, next) ->
                next - previous in simulation.wordMinMillis..simulation.wordMaxMillis
            }
        )
        assertTrue(starts.all { simulation.wordAt(it + 10L, rows)?.text in MatrixGlyphs.wordPhrases })
    }

    @Test
    fun `word freezes for exactly one second`() {
        val simulation = MatrixSimulation(columnCount = 30, seed = 41)
        val firstStart = wordStarts(simulation, horizonMillis = 40_000L).first()

        val holdStart = firstStart + simulation.wordAssembleMillis
        val holdEnd = holdStart + simulation.wordHoldMillis

        assertEquals(WordPhase.HOLD, simulation.wordAt(holdStart, rows)?.phase)
        assertEquals(WordPhase.HOLD, simulation.wordAt(holdEnd - 10L, rows)?.phase)
        assertEquals(1_000L, simulation.wordHoldMillis)
        assertTrue(
            simulation.wordAt(holdStart - 20L, rows)?.phase == WordPhase.ASSEMBLING
        )
        assertTrue(
            simulation.wordAt(holdEnd + 20L, rows)?.phase == WordPhase.DISSOLVING
        )
    }

    @Test
    fun `word letters settle one by one and scatter back into the stream`() {
        val simulation = MatrixSimulation(columnCount = 30, seed = 41)
        val firstStart = wordStarts(simulation, horizonMillis = 40_000L).first()
        val hold = requireNotNull(simulation.wordAt(firstStart + simulation.wordAssembleMillis + 100L, rows))

        assertEquals(MatrixGlyphs.cellCount(hold.text), hold.settledLetters)
        assertTrue(hold.lettersSettledCount() == MatrixGlyphs.cellCount(hold.text))
        assertEquals(1f, hold.alpha, 0.0001f)

        val assembling = requireNotNull(simulation.wordAt(firstStart + 20L, rows))
        val dissolving = requireNotNull(
            simulation.wordAt(
                firstStart + simulation.wordAssembleMillis + simulation.wordHoldMillis + 400L,
                rows
            )
        )

        assertTrue(assembling.settledLetters < hold.settledLetters)
        assertTrue(dissolving.settledLetters < hold.settledLetters)
        assertTrue(dissolving.alpha < hold.alpha)
        assertTrue(assembling.alpha in 0f..1f)
    }

    @Test
    fun `word placement never leaves the glyph grid`() {
        val columnCount = 30
        val samples = (1..8).flatMap { seed ->
            val simulation = MatrixSimulation(columnCount = columnCount, seed = seed)
            (0..4_000).mapNotNull { step -> simulation.wordAt(step * 10L, rows) }
        }

        assertTrue(samples.isNotEmpty())
        samples.forEach { word ->
            assertTrue(word.startColumn >= 0)
            assertTrue(word.startRow >= 0)
            val lastColumn = word.columnOf(MatrixGlyphs.cellCount(word.text) - 1)
            val lastRow = word.rowOf(MatrixGlyphs.cellCount(word.text) - 1)
            assertTrue(lastColumn < columnCount)
            assertTrue(lastRow < rows)
            assertTrue(word.settledLetters in 0..MatrixGlyphs.cellCount(word.text))
        }
        assertEquals(2, samples.map { it.axis }.distinct().size)
    }

    @Test
    fun `word phrases carry rkn and network easter eggs`() {
        assertTrue(MatrixGlyphs.wordPhrases.size >= 6)
        assertTrue(MatrixGlyphs.wordPhrases.any { it.contains("РКН") })
        assertTrue(MatrixGlyphs.wordPhrases.any { it.contains("DPI") })
        assertTrue(MatrixGlyphs.wordPhrases.any { it.contains("ТСПУ") })
        assertTrue(MatrixGlyphs.wordPhrases.all { it.length <= 20 })
        assertTrue(MatrixGlyphs.wordPhrases.any { it.contains("РКН НЕ ПРОЙДЕТ") })
        assertTrue(MatrixGlyphs.wordPhrases.any { it.contains("🐶") })
        assertTrue(MatrixGlyphs.wordPhrases.any { it.contains("SOBAKA_ZLO") })
    }

    @Test
    fun `bot words join the phrase deck for the device`() {
        val simulation = MatrixSimulation(
            columnCount = 30,
            seed = 41,
            extraPhrases = listOf("ТЕСТ СЛОВО 🐶", "ТЕСТ СЛОВО 🐶")
        )

        assertTrue(simulation.phraseDeck.contains("ТЕСТ СЛОВО 🐶"))
        assertEquals(1, simulation.phraseDeck.count { it == "ТЕСТ СЛОВО 🐶" })
        assertTrue(simulation.phraseDeck.size >= MatrixGlyphs.wordPhrases.size)
    }

    @Test
    fun `the same seed replays the same animation`() {
        val first = MatrixSimulation(columnCount = 8, seed = 99)
        val second = MatrixSimulation(columnCount = 8, seed = 99)
        val other = MatrixSimulation(columnCount = 8, seed = 100)

        assertEquals(first.frameAt(7_300L, rows), second.frameAt(7_300L, rows))
        assertNotEquals(first.columns.map { it.speedRowsPerSecond }, other.columns.map { it.speedRowsPerSecond })
    }

    @Test
    fun `glyph pool covers digits latin cyrillic and specials`() {
        val pool = MatrixGlyphs.pool.toSet()

        assertTrue(MatrixGlyphs.DIGITS.all { it in pool })
        assertTrue(MatrixGlyphs.LATIN.all { it in pool })
        assertTrue(MatrixGlyphs.CYRILLIC.all { it in pool })
        assertTrue(MatrixGlyphs.SPECIALS.all { it in pool })
        assertTrue(MatrixGlyphs.glitchPhrases.contains("РКН НЕГОДУЕТ"))
        assertTrue(MatrixGlyphs.glitchPhrases.contains("ТСПУ В ШОКЕ"))
        assertTrue(MatrixGlyphs.glitchPhrases.contains("ПАКЕТЫ ПОТЕРЯНЫ"))
        assertTrue(MatrixGlyphs.glitchPhrases.contains("ДОСТУП ОГРАНИЧЕН? НЕ СЕГОДНЯ"))
        assertTrue(MatrixGlyphs.glitchPhrases.contains("DPI НЕ ПРОЙДЕТ"))

        val glyphs = (0..500).map { step -> MatrixGlyphs.glyph(step, step / 3, step * 7) }
        assertTrue(glyphs.all { it in pool })
        assertTrue(glyphs.distinct().size > 20)
    }

    private fun tech.sharko.vpn.ui.matrix.MatrixWord.lettersSettledCount(): Int = settledLetters

    private fun wordStarts(simulation: MatrixSimulation, horizonMillis: Long): List<Long> {
        val starts = mutableListOf<Long>()
        var wasActive = false
        var elapsed = 0L
        while (elapsed <= horizonMillis) {
            val active = simulation.wordAt(elapsed, rows) != null
            if (active && !wasActive) starts += elapsed
            wasActive = active
            elapsed += 10L
        }
        return starts
    }

    private fun glitchStarts(simulation: MatrixSimulation, horizonMillis: Long): List<Long> {
        val starts = mutableListOf<Long>()
        var wasActive = false
        var elapsed = 0L
        while (elapsed <= horizonMillis) {
            val active = simulation.glitchAt(elapsed) != null
            if (active && !wasActive) starts += elapsed
            wasActive = active
            elapsed += 10L
        }
        return starts
    }
}
