package tech.sharko.vpn.ui.matrix

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import dev.chrisbanes.haze.HazeState
import tech.sharko.vpn.ui.components.LocalHazeState
import tech.sharko.vpn.ui.components.hazeBackdrop
import tech.sharko.vpn.ui.theme.SharkoTheme

const val MATRIX_MAX_BURSTS = 24

const val MATRIX_BURST_LIFETIME_MILLIS = 2_000L

private const val MATRIX_TAP_VIBRATION_MILLIS = 32L

private val MATRIX_HOLD_WAVEFORM = longArrayOf(0L, 40L, 60L)

@Composable
fun rememberMatrixTapVibrator(): android.os.Vibrator? {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 31) {
                (context.getSystemService(android.content.Context.VIBRATOR_MANAGER_SERVICE)
                    as android.os.VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as android.os.Vibrator
            }
        }.getOrNull()
    }
}

fun Modifier.matrixTapBursts(
    matrixEnabled: Boolean,
    bursts: MutableList<MatrixBurst>,
    vibrator: android.os.Vibrator?,
    maxBursts: Int = MATRIX_MAX_BURSTS
): Modifier = pointerInput(matrixEnabled) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (!matrixEnabled) return@awaitEachGesture
        val now = System.currentTimeMillis()
        bursts.removeAll { now - it.startMillis > MATRIX_BURST_LIFETIME_MILLIS }
        while (bursts.size >= maxBursts) bursts.removeAt(0)
        bursts.add(
            MatrixBurst(
                x = down.position.x,
                y = down.position.y,
                startMillis = System.currentTimeMillis(),
                seed = (down.position.x.toInt() * 31 + down.position.y.toInt()) xor 0x2F6A
            )
        )
        vibrator?.let { vibe ->
            runCatching {
                vibe.vibrate(
                    android.os.VibrationEffect.createOneShot(MATRIX_TAP_VIBRATION_MILLIS, 255)
                )
            }
            val hold = awaitLongPressOrCancellation(down.id)
            if (hold != null) {
                runCatching {
                    vibe.vibrate(
                        android.os.VibrationEffect.createWaveform(MATRIX_HOLD_WAVEFORM, 1)
                    )
                }
                waitForUpOrCancellation()
            }
            runCatching { vibe.cancel() }
        }
    }
}

@Composable
fun MatrixRainBox(
    matrixEnabled: Boolean = true,
    modifier: Modifier = Modifier,
    seed: Int = MatrixSimulation.DEFAULT_SEED,
    botWords: List<String> = emptyList(),
    content: @Composable () -> Unit
) {
    val colors = SharkoTheme.colors
    val hazeState = remember { HazeState() }
    val bursts = remember { mutableStateListOf<MatrixBurst>() }
    val tapVibrator = rememberMatrixTapVibrator()
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .matrixTapBursts(matrixEnabled, bursts, tapVibrator)
    ) {
        if (matrixEnabled) {
            MatrixBackground(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeBackdrop(hazeState),
                bursts = bursts,
                seed = seed,
                botWords = botWords
            )
        }
        CompositionLocalProvider(LocalHazeState provides hazeState.takeIf { matrixEnabled }) {
            content()
        }
    }
}
