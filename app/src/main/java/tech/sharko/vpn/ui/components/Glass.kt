package tech.sharko.vpn.ui.components

import android.os.Build
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

fun Modifier.hazeBackdrop(state: HazeState): Modifier = hazeSource(state)

fun Modifier.glassSurface(
    state: HazeState,
    tint: Color,
    blurRadius: Dp = 20.dp,
    noiseFactor: Float = 0.03f
): Modifier = hazeEffect(
    state = state,
    style = HazeStyle(
        backgroundColor = Color.Transparent,
        tint = HazeTint(tint),
        blurRadius = blurRadius,
        noiseFactor = noiseFactor
    )
)

const val GLASS_TINT_ALPHA = 0.72f
const val GLASS_TINT_ALPHA_NO_BLUR = 0.92f

val glassTintAlpha: Float
    get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) GLASS_TINT_ALPHA else GLASS_TINT_ALPHA_NO_BLUR
