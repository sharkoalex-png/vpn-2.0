package tech.sharko.vpn.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tech.sharko.vpn.ui.components.NavChrome
import tech.sharko.vpn.ui.components.PlateShape
import tech.sharko.vpn.ui.components.SharkoHaptics
import java.io.File

class ButtonSurfaceTest {

    @Test
    fun `button plate reuses the bottom bar geometry`() {
        assertEquals(RoundedCornerShape(14.dp), NavChrome.shape)
        assertEquals(NavChrome.shape, PlateShape)
        assertEquals(44.dp, NavChrome.buttonSize)
        assertEquals(44.dp, NavChrome.minHeight)
        assertEquals(24.dp, NavChrome.iconSize)
        assertEquals(20.dp, NavChrome.compactIconSize)
        assertEquals(0.14f, NavChrome.outline.alpha, 0.005f)
    }

    @Test
    fun `haptic tick stays a short pulse`() {
        assertTrue(SharkoHaptics.TICK_MILLIS in 10L..30L)
    }

    @Test
    fun `vibrator fallback kicks in only when the view ignored the haptic`() {
        assertTrue(SharkoHaptics.needsVibratorFallback(handled = false))
        assertTrue(!SharkoHaptics.needsVibratorFallback(handled = true))
    }

    @Test
    fun `manifest declares the vibrate permission used by the fallback`() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("android.permission.VIBRATE"))
    }
}
