package tech.sharko.vpn.service

import android.util.Base64
import libv2ray.CoreCallbackHandler
import libv2ray.CoreController
import libv2ray.Libv2ray
import tech.sharko.vpn.domain.model.LogLevel
import java.io.File
import java.security.SecureRandom

class XrayCore(
    private val filesDir: File,
    private val onEvent: suspend (LogLevel, String, String) -> Unit
) {
    private var controller: CoreController? = null

    @Volatile
    private var running = false

    val isRunning: Boolean get() = running && controller?.isRunning == true

    fun version(): String = runCatching { Libv2ray.checkVersionX() }.getOrDefault("unavailable")

    suspend fun start(configJson: String, tunFd: Int) {
        stop()
        val baseKeyBytes = ByteArray(32).also(SecureRandom()::nextBytes)
        val baseKey = Base64.encodeToString(
            baseKeyBytes,
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
        Libv2ray.initCoreEnv(filesDir.absolutePath, baseKey)
        val handler = object : CoreCallbackHandler {
            override fun onEmitStatus(code: Long, message: String?): Long {
                return 0L
            }

            override fun shutdown(): Long = 0L

            override fun startup(): Long = 0L
        }
        val created = Libv2ray.newCoreController(handler)
        controller = created
        try {
            created.startLoop(configJson, tunFd)
            created.isRunning = true
            running = true
            onEvent(LogLevel.INFO, "CORE_STARTED", "xray-core ${version()} tunFd=$tunFd")
        } catch (error: Throwable) {
            running = false
            controller = null
            throw IllegalStateException("xray core rejected the configuration: ${error.message}", error)
        }
    }

    suspend fun stop() {
        val current = controller ?: return
        controller = null
        running = false
        runCatching { current.stopLoop() }
        runCatching { current.isRunning = false }
        onEvent(LogLevel.INFO, "CORE_STOPPED", "xray-core loop terminated")
    }
}
