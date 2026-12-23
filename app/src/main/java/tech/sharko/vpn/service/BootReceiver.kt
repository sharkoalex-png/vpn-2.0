package tech.sharko.vpn.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import tech.sharko.vpn.Graph
import tech.sharko.vpn.domain.model.LogLevel

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != "android.intent.action.QUICKBOOT_POWERON"
        ) {
            return
        }
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val settings = Graph.settings.current()
                if (!settings.autoStart) {
                    Graph.logRepository.log(LogLevel.INFO, "BOOT_SKIPPED", "autostart is disabled in settings")
                    return@launch
                }
                if (settings.selectedServerId == null) {
                    Graph.logRepository.log(LogLevel.WARN, "BOOT_SKIPPED", "no node selected for autostart")
                    return@launch
                }
                Graph.logRepository.log(LogLevel.INFO, "BOOT_AUTOSTART", "starting tunnel after system boot")
                SharkoVpnService.connect(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
