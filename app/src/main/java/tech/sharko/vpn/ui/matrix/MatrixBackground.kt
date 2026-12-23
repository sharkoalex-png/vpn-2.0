package tech.sharko.vpn.ui.matrix

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import kotlinx.coroutines.isActive

private val HeadGlyphColor = Color(0xFFB6FFC6)
private val HeadGlowColor = Color(0xFF39FF70)
private val BodyGlyphColor = Color(0xFF3EC455)
private val GlitchRed = Color(0xFFC95C5C)
private val GlitchAmber = Color(0xFFD6A343)
private val BurstHeadColor = Color(0xFFCCFFDF)
private val BurstBodyColor = Color(0xFF6EE99A)

data class MatrixBurst(
    val x: Float,
    val y: Float,
    val startMillis: Long,
    val seed: Int,
    val alpha: Float = 1f
)

@Composable
fun MatrixBackground(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    columnWidth: Dp = 6.dp,
    rowHeight: Dp = 9.dp,
    glyphSize: TextUnit = 12.sp,
    dim: Float = 0.7f,
    seed: Int = MatrixSimulation.DEFAULT_SEED,
    bursts: List<MatrixBurst> = emptyList(),
    botWords: List<String> = emptyList()
) {
    if (!enabled) return

    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val running = lifecycle.isAtLeast(Lifecycle.State.RESUMED)
    var elapsed by remember { mutableLongStateOf(0L) }

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var previous = withFrameNanos { it }
        var pending = 0L
        while (isActive) {
            val frame = withFrameNanos { it }
            pending += ((frame - previous) / 1_000_000L).coerceIn(0L, MAX_FRAME_STEP_MILLIS)
            previous = frame
            if (pending >= FRAME_INTERVAL_MILLIS) {
                elapsed += pending
                pending = 0L
            }
        }
    }

    val density = LocalDensity.current
    val glitchPaint = remember(density, glyphSize) {
        Paint().apply {
            isAntiAlias = true
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.LEFT
            textSize = with(density) { glyphSize.toPx() } * GLITCH_TEXT_SCALE
            isFakeBoldText = true
        }
    }
    val headGlowPaint = remember(density, glyphSize) {
        Paint().apply {
            isAntiAlias = true
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
            textSize = with(density) { glyphSize.toPx() } * FRONT_LAYER_SCALES.last()
            isFakeBoldText = true
            maskFilter = BlurMaskFilter(
                with(density) { glyphSize.toPx() } * FRONT_LAYER_SCALES.last() * 0.6f,
                BlurMaskFilter.Blur.NORMAL
            )
        }
    }
    val backPaints = remember(density, glyphSize) {
        (0 until BACK_LAYER_COUNT).map { layer ->
            val scale = BACK_GLYPH_MIN_SCALE +
                (BACK_GLYPH_MAX_SCALE - BACK_GLYPH_MIN_SCALE) * layer /
                (BACK_LAYER_COUNT - 1).coerceAtLeast(1)
            Paint().apply {
                isAntiAlias = true
                typeface = Typeface.MONOSPACE
                textAlign = Paint.Align.CENTER
                textSize = with(density) { glyphSize.toPx() } * scale
            }
        }
    }
    val frontPaints = remember(density, glyphSize) {
        FRONT_LAYER_SCALES.map { scale ->
            Paint().apply {
                isAntiAlias = true
                typeface = Typeface.MONOSPACE
                textAlign = Paint.Align.CENTER
                textSize = with(density) { glyphSize.toPx() } * scale
            }
        }
    }
    val singleGlyph = remember { CharArray(1) }

    BoxWithConstraints(modifier) {
        val columns = (maxWidth / columnWidth).toInt().coerceAtLeast(1)
        val rows = (maxHeight / rowHeight).toInt().coerceAtLeast(1)
        val simulation = remember(columns, seed, botWords) { MatrixSimulation(columnCount = (columns + 1) / 2, seed = seed, extraPhrases = botWords) }
        val rowHeightPx = with(density) { rowHeight.toPx() }
        val columnWidthPx = with(density) { columnWidth.toPx() }
        val frontBaselines = frontPaints.map { paint ->
            (rowHeightPx - (paint.descent() - paint.ascent())) / 2f - paint.ascent()
        }
        val baselineOffset = frontBaselines.last()
        val frontSimulations = remember(seed, columns) {
            (0 until FRONT_MID_LAYERS).map { layer ->
                MatrixSimulation(columnCount = (columns + 1) / 2, seed = seed + 0x51F7 + layer * 104_729)
            }
        }
        val backSimulations = remember(seed) {
            (0 until BACK_LAYER_COUNT).map { layer ->
                MatrixSimulation(columnCount = BACK_STREAM_COUNT, seed = seed + 0x9E37 + layer * 7919)
            }
        }
        val backBaselines = backPaints.map { paint ->
            (rowHeightPx - (paint.descent() - paint.ascent())) / 2f - paint.ascent()
        }

        Canvas(modifier = Modifier.fillMaxSize().clearAndSetSemantics {}) {
            val frame = simulation.frameAt(elapsed, rows)
            val word = frame.word
            val headTick = (elapsed / HEAD_TICK_MILLIS).toInt()
            val canvas = drawContext.canvas.nativeCanvas
            val mainPaint = frontPaints.last()

            backSimulations.forEachIndexed { layerIndex, backSimulation ->
                val backPaint = backPaints[layerIndex]
                val backBaselineOffset = backBaselines[layerIndex]
                val layerDim = BACK_DIM_NEAR - (BACK_DIM_NEAR - BACK_DIM_FAR) *
                    layerIndex / (BACK_LAYER_COUNT - 1).coerceAtLeast(1)
                val backFrame = backSimulation.frameAt(elapsed / (BACK_TIME_SCALE + layerIndex), rows)
                backFrame.columns.forEach { columnFrame ->
                    val column = columnFrame.column
                    val x = column.xFraction * size.width
                    for (row in backSimulation.visibleRows(columnFrame, rows)) {
                        val distance = columnFrame.headRow - row
                        val alpha = backSimulation.fadeAlpha(distance, column.trailRows) * dim * layerDim
                        if (alpha < MIN_VISIBLE_ALPHA) continue
                        singleGlyph[0] = MatrixGlyphs.glyph(column.seed, columnFrame.cycleIndex, row)
                        backPaint.color = BodyGlyphColor.copy(alpha = alpha.coerceIn(0f, 1f)).toArgb()
                        canvas.drawText(
                            singleGlyph,
                            0,
                            1,
                            x,
                            row * rowHeightPx + backBaselineOffset,
                            backPaint
                        )
                    }
                }
            }

            frontSimulations.forEachIndexed { layerIndex, frontSimulation ->
                val frontPaint = frontPaints[layerIndex]
                val frontBaseline = frontBaselines[layerIndex]
                val layerDim = FRONT_DIM_NEAR - (FRONT_DIM_NEAR - FRONT_DIM_FAR) *
                    layerIndex / (FRONT_MID_LAYERS - 1).coerceAtLeast(1)
                val frontFrame = frontSimulation.frameAt(
                    elapsed * 100L / (FRONT_TIME_SCALES[layerIndex] * 100f).toLong(), rows
                )
                frontFrame.columns.forEach { columnFrame ->
                    val column = columnFrame.column
                    val x = column.xFraction * size.width
                    for (row in frontSimulation.visibleRows(columnFrame, rows)) {
                        val distance = columnFrame.headRow - row
                        val alpha = frontSimulation.fadeAlpha(distance, column.trailRows) * dim * layerDim
                        if (alpha < MIN_VISIBLE_ALPHA) continue
                        singleGlyph[0] = MatrixGlyphs.glyph(column.seed, columnFrame.cycleIndex, row)
                        frontPaint.color = BodyGlyphColor.copy(alpha = alpha.coerceIn(0f, 1f)).toArgb()
                        canvas.drawText(singleGlyph, 0, 1, x, row * rowHeightPx + frontBaseline, frontPaint)
                    }
                }
            }

            frame.columns.forEach { columnFrame ->
                val column = columnFrame.column
                val x = column.xFraction * size.width
                for (row in simulation.visibleRows(columnFrame, rows)) {
                    if (word?.covers(column.index, row) == true) continue
                    val distance = columnFrame.headRow - row
                    val isHead = distance < HEAD_THRESHOLD_ROWS
                    val alpha = simulation.fadeAlpha(distance, column.trailRows) * dim * if (isHead) HEAD_BOOST else 1f
                    if (alpha < MIN_VISIBLE_ALPHA) continue
                    singleGlyph[0] = if (isHead) {
                        MatrixGlyphs.headGlyph(column.seed, columnFrame.cycleIndex, row, headTick)
                    } else {
                        MatrixGlyphs.glyph(column.seed, columnFrame.cycleIndex, row)
                    }
                    if (isHead) {
                        headGlowPaint.color = HeadGlowColor
                            .copy(alpha = alpha.coerceAtMost(1f) * 0.85f)
                            .toArgb()
                        canvas.drawText(
                            singleGlyph,
                            0,
                            1,
                            x,
                            row * rowHeightPx + baselineOffset,
                            headGlowPaint
                        )
                    }
                    mainPaint.color = (if (isHead) HeadGlyphColor else BodyGlyphColor)
                        .copy(alpha = alpha.coerceAtMost(1f))
                        .toArgb()
                    canvas.drawText(
                        singleGlyph,
                        0,
                        1,
                        x,
                        row * rowHeightPx + baselineOffset,
                        mainPaint
                    )
                }
            }

            word?.let { assembled ->
                val wordAlpha = (assembled.alpha * dim * WORD_BRIGHTNESS).coerceIn(0f, 1f)
                if (wordAlpha >= MIN_VISIBLE_ALPHA) {
                    mainPaint.color = BodyGlyphColor.copy(alpha = wordAlpha).toArgb()
                    for (index in 0 until assembled.settledLetters) {
                        val column = assembled.columnOf(index)
                        val row = assembled.rowOf(index)
                        if (column !in 0 until simulation.columns.size || row !in 0 until rows) continue
                        canvas.drawText(
                            assembled.letter(index),
                            simulation.columns[column].xFraction * size.width,
                            row * rowHeightPx + baselineOffset,
                            mainPaint
                        )
                    }
                }
            }

            drawBursts(bursts, canvas, mainPaint, rowHeightPx, singleGlyph, elapsed)

            frame.glitch?.let { glitch ->
                val color = if (glitch.tone == GlitchTone.RED) GlitchRed else GlitchAmber
                val glowAlpha = (glitch.alpha * 0.16f).coerceIn(0f, 1f)
                val row = simulation.glitchRowAt(glitch, rows)
                val x = simulation.columns[glitch.columnIndex].xFraction * size.width

                when (glitch.axis) {
                    GlitchAxis.HORIZONTAL -> {
                        val top = row * rowHeightPx
                        drawRect(
                            color = color.copy(alpha = glowAlpha),
                            topLeft = Offset(0f, top),
                            size = Size(size.width, rowHeightPx)
                        )
                        glitchPaint.color = color.copy(alpha = glitch.alpha).toArgb()
                        clipRect(left = 0f, top = 0f, right = size.width, bottom = size.height) {
                            canvas.drawText(
                                glitch.text,
                                x - columnWidthPx,
                                top + baselineOffset,
                                glitchPaint
                            )
                        }
                    }

                    GlitchAxis.VERTICAL -> {
                        drawRect(
                            color = color.copy(alpha = glowAlpha),
                            topLeft = Offset(x - columnWidthPx / 2f, 0f),
                            size = Size(columnWidthPx, size.height)
                        )
                        glitchPaint.color = color.copy(alpha = glitch.alpha).toArgb()
                        glitch.text.forEachIndexed { index, char ->
                            val glyphRow = row.toInt() + index
                            if (glyphRow > rows - 1) return@forEachIndexed
                            singleGlyph[0] = char
                            mainPaint.color = color
                                .copy(alpha = (glitch.alpha * (1f - index / 48f)).coerceIn(0.25f, 1f))
                                .toArgb()
                            canvas.drawText(
                                singleGlyph,
                                0,
                                1,
                                x,
                                glyphRow * rowHeightPx + baselineOffset,
                                mainPaint
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun drawBursts(
    bursts: List<MatrixBurst>,
    canvas: android.graphics.Canvas,
    paint: Paint,
    rowHeightPx: Float,
    singleGlyph: CharArray,
    elapsed: Long
) {
    val now = System.currentTimeMillis()
    val tick = (elapsed / BURST_GLYPH_TICK_MILLIS).toInt()
    bursts.forEach { burst ->
        val age = (now - burst.startMillis).coerceIn(0L, BURST_LIFETIME_MILLIS)
        if (age >= BURST_LIFETIME_MILLIS) return@forEach
        val progress = age / BURST_LIFETIME_MILLIS.toFloat()
        val seconds = age / 1000f
        val alpha = (1f - progress * progress).coerceIn(0f, 1f)
        for (glyphIndex in 0 until BURST_GLYPH_COUNT) {
            val hash = MatrixGlyphs.mix(burst.seed, glyphIndex, 7)
            val angle = ((hash ushr 16) and 0xFFFF) / 65535f * (2f * Math.PI.toFloat())
            val speed = rowHeightPx * (6f + ((hash ushr 8) and 0xFF) / 255f * 12f)
            val dx = (Math.cos(angle.toDouble()) * speed * seconds).toFloat()
            val dy = (Math.sin(angle.toDouble()) * speed * seconds +
                0.5f * BURST_GRAVITY_ROWS * rowHeightPx * seconds * seconds).toFloat()
            val isHead = glyphIndex % 6 == 0
            singleGlyph[0] = if (isHead) {
                MatrixGlyphs.headGlyph(burst.seed, glyphIndex, tick, tick)
            } else {
                MatrixGlyphs.glyph(burst.seed, glyphIndex, tick)
            }
            paint.color = (if (isHead) BurstHeadColor else BurstBodyColor)
                .copy(alpha = (alpha * burst.alpha * (if (isHead) 1f else 0.9f)).coerceIn(0f, 1f))
                .toArgb()
            canvas.drawText(singleGlyph, 0, 1, burst.x + dx, burst.y + dy, paint)
        }
    }
}

private const val BURST_LIFETIME_MILLIS = 900L
private const val BURST_GLYPH_COUNT = 60
private const val BURST_GRAVITY_ROWS = 30f
private const val BURST_GLYPH_TICK_MILLIS = 90L
private const val BACK_LAYER_COUNT = 12
private const val BACK_STREAM_COUNT = 4
private const val BACK_GLYPH_MIN_SCALE = 0.30f
private const val BACK_GLYPH_MAX_SCALE = 0.85f
private const val BACK_DIM_NEAR = 0.68f
private const val BACK_DIM_FAR = 0.10f
private const val BACK_TIME_SCALE = 2L
private const val MAX_FRAME_STEP_MILLIS = 64L
private const val FRAME_INTERVAL_MILLIS = 33L
private const val HEAD_TICK_MILLIS = 120L
private const val HEAD_THRESHOLD_ROWS = 0.9f
private const val HEAD_BOOST = 2.1f
private val FRONT_LAYER_SCALES = listOf(0.70f, 0.92f, 1.14f, 1.38f)
private val FRONT_TIME_SCALES = listOf(1.85f, 1.5f, 1.2f)
private const val FRONT_MID_LAYERS = 3
private const val FRONT_DIM_NEAR = 0.62f
private const val FRONT_DIM_FAR = 0.40f
private const val MIN_VISIBLE_ALPHA = 0.02f
private const val GLITCH_TEXT_SCALE = 0.92f
private const val WORD_BRIGHTNESS = 1.45f
