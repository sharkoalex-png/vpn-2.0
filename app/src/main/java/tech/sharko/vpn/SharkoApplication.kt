package tech.sharko.vpn

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tech.sharko.vpn.domain.model.LogLevel
import tech.sharko.vpn.service.VpnController

class SharkoApplication : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        Graph.init(this)
        VpnController.reset()
        scope.launch {
            runCatching {
                Graph.logRepository.log(LogLevel.INFO, "APP_STARTED", "sharko tech runtime initialized")
                val restored = Graph.settings.sessionActiveNow()
                if (restored && !VpnController.status.value.isConnected) {
                    Graph.settings.markSession(false, null)
                    Graph.logRepository.log(
                        LogLevel.WARN,
                        "SESSION_RECOVERED",
                        "previous tunnel session ended while the process was not running"
                    )
                }
            }
        }
        scope.launch {
            while (true) {
                delay(AUTO_SUBSCRIPTION_REFRESH_MS)
                runCatching { Graph.subscriptionRepository.refreshIfDue() }
            }
        }
    }

    private companion object {
        const val AUTO_SUBSCRIPTION_REFRESH_MS = 15 * 60_000L
    }
}
