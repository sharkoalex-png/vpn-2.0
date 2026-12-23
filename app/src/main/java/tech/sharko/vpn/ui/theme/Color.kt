package tech.sharko.vpn.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val DarkCanvas = Color(0xFF0A0B0E)
val DarkCard = Color(0xFF14161B)
val DarkCardAlt = Color(0xFF191C22)
val DarkNavBar = Color(0xFF0E1014)
val DarkBorder = Color(0xFF232730)
val DarkDivider = Color(0xFF1F232C)
val DarkBadge = Color(0xFF161920)
val DarkBadgeBorder = Color(0xFF262B36)
val DarkInk = Color(0xFFF2F4F8)
val DarkInkSecondary = Color(0xFF9AA3B2)
val DarkInkMuted = Color(0xFF6B7280)
val DarkSignal = Color(0xFFFF3333)
val DarkSuccess = Color(0xFF3DDC84)

@Immutable
data class SharkoColors(
    val canvas: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val ink: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val signal: Color,
    val lineInner: Color,
    val lineStrong: Color,
    val onSignal: Color,
    val onInk: Color,
    val card: Color,
    val cardBorder: Color,
    val divider: Color,
    val navBar: Color,
    val badge: Color,
    val badgeBorder: Color,
    val success: Color
)

val ArchitecturalDarkColors = SharkoColors(
    canvas = DarkCanvas,
    surface = DarkCard,
    surfaceAlt = DarkCardAlt,
    ink = DarkInk,
    inkSecondary = DarkInkSecondary,
    inkMuted = DarkInkMuted,
    signal = DarkSignal,
    lineInner = DarkDivider,
    lineStrong = DarkBorder,
    onSignal = Color.White,
    onInk = DarkCanvas,
    card = DarkCard,
    cardBorder = DarkBorder,
    divider = DarkDivider,
    navBar = DarkNavBar,
    badge = DarkBadge,
    badgeBorder = DarkBadgeBorder,
    success = DarkSuccess
)

val LocalSharkoColors = staticCompositionLocalOf { ArchitecturalDarkColors }
