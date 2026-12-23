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
    val context = LocalContext.current
    val tapVibrator = remember(context) {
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
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .pointerInput(matrixEnabled) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!matrixEnabled) return@awaitEachGesture
                    bursts.removeAll { System.currentTimeMillis() - it.startMillis > 2_000L }
                    if (bursts.size >= 24) bursts.removeAt(0)
                    bursts.add(
                        MatrixBurst(
                            x = down.position.x,
                            y = down.position.y,
                            startMillis = System.currentTimeMillis(),
                            seed = (down.position.x.toInt() * 31 + down.position.y.toInt()) xor 0x2F6A
                        )
                    )
                    tapVibrator?.let { vibe ->
                        runCatching {
                            vibe.vibrate(
                                android.os.VibrationEffect.createOneShot(
                                    32L,
                                    255
                                )
                            )
                        }
                        val hold = awaitLongPressOrCancellation(down.id)
                        if (hold != null) {
                            runCatching {
                                vibe.vibrate(
                                    android.os.VibrationEffect.createWaveform(
                                        longArrayOf(0L, 40L, 60L),
                                        1
                                    )
                                )
                            }
                            waitForUpOrCancellation()
                        }
                        runCatching { vibe.cancel() }
                    }
                }
            }    ) {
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
