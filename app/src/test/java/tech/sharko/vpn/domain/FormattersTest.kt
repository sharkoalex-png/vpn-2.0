package tech.sharko.vpn.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import tech.sharko.vpn.ui.util.Formatters

class FormattersTest {

    @Test
    fun `formats session duration`() {
        assertEquals("00:00:00", Formatters.sessionDuration(0))
        assertEquals("01:01:01", Formatters.sessionDuration(3661))
        assertEquals("00:00:00", Formatters.sessionDuration(-5))
    }

    @Test
    fun `formats traffic units`() {
        assertEquals("512 B", Formatters.traffic(512))
        assertEquals("1.5 KB", Formatters.traffic(1536))
        assertEquals("2.0 MB", Formatters.traffic(2L * 1024 * 1024))
    }

    @Test
    fun `formats latency`() {
        assertEquals("—", Formatters.latency(null))
        assertEquals("42 MS", Formatters.latency(42))
    }
}
