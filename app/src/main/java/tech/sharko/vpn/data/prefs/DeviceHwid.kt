package tech.sharko.vpn.data.prefs

import android.content.Context
import android.provider.Settings

object DeviceHwid {
    const val UNAVAILABLE = "unavailable"

    fun of(context: Context): String =
        runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: UNAVAILABLE
}
