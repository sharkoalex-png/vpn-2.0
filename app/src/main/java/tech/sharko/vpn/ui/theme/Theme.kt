package tech.sharko.vpn.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp

private val SharpShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(0.dp),
    large = RoundedCornerShape(0.dp),
    extraLarge = RoundedCornerShape(0.dp)
)

@Composable
fun SharkoTechTheme(content: @Composable () -> Unit) {
    val colors = ArchitecturalDarkColors
    val scheme = darkColorScheme(
        primary = colors.ink,
        onPrimary = colors.onInk,
        secondary = colors.signal,
        onSecondary = colors.onSignal,
        background = colors.canvas,
        onBackground = colors.ink,
        surface = colors.surface,
        onSurface = colors.ink,
        surfaceVariant = colors.surfaceAlt,
        onSurfaceVariant = colors.inkSecondary,
        outline = colors.lineInner,
        error = colors.signal
    )
    CompositionLocalProvider(LocalSharkoColors provides colors) {
        MaterialTheme(
            colorScheme = scheme,
            typography = SharkoTypography,
            shapes = SharpShapes,
            content = content
        )
    }
}

object SharkoTheme {
    val colors: SharkoColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSharkoColors.current
}
