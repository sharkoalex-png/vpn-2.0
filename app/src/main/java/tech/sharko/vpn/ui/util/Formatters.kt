package tech.sharko.vpn.ui.util

import java.util.Locale

object Formatters {
    fun sessionDuration(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    fun traffic(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
        return String.format(Locale.US, "%.2f GB", mb / 1024.0)
    }

    fun latency(latencyMs: Int?): String = when {
        latencyMs == null -> "—"
        else -> "$latencyMs MS"
    }

    fun timestamp(millis: Long): String =
        java.text.SimpleDateFormat("MM-dd HH:mm:ss", Locale.US).format(java.util.Date(millis))
}
