package tech.sharko.vpn.data.net

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdate(
    val version: String,
    val apkUrl: String,
    val notes: String? = null
)

class AppUpdateChecker(
    private val owner: String = "sharkoalex-png",
    private val repo: String = "vpn-releases"
) {
    fun fetchLatest(): AppUpdate? {
        var connection: HttpURLConnection? = null
        return try {
            connection = URL("https://api.github.com/repos/$owner/$repo/releases/latest")
                .openConnection() as HttpURLConnection
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            if (connection.responseCode !in 200..299) return null
            val body = connection.inputStream.use { stream ->
                stream.readBytes().toString(Charsets.UTF_8)
            }
            val json = JSONObject(body)
            val tag = json.optString("tag_name").trim()
            if (tag.isEmpty()) return null
            val apkUrl = json.optJSONArray("assets")?.let { assets ->
                (0 until assets.length()).mapNotNull { index ->
                    val asset = assets.optJSONObject(index) ?: return@mapNotNull null
                    if (asset.optString("name") == APK_ASSET_NAME) {
                        asset.optString("browser_download_url")
                    } else {
                        null
                    }
                }.firstOrNull()
            }.orEmpty()
            AppUpdate(
                version = tag.removePrefix("v"),
                apkUrl = apkUrl,
                notes = json.optString("body").takeIf { it.isNotBlank() }
            )
        } catch (error: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    companion object {
        private const val APK_ASSET_NAME = "app-debug.apk"
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 15_000
    }
}
