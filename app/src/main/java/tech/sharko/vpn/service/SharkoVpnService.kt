package tech.sharko.vpn.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkRequest
import android.net.TrafficStats
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.Process
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import tech.sharko.vpn.Graph
import tech.sharko.vpn.R
import tech.sharko.vpn.domain.config.RoutingPresets
import tech.sharko.vpn.domain.config.XrayConfigBuilder
import tech.sharko.vpn.domain.model.AppSettings
import tech.sharko.vpn.domain.model.ConnectionMode
import tech.sharko.vpn.domain.model.ConnectionPhase
import tech.sharko.vpn.domain.model.LogLevel
import tech.sharko.vpn.domain.model.ServerProfile
import tech.sharko.vpn.domain.model.VpnStatus

class SharkoVpnService : VpnService() {

    companion object {
        const val ACTION_CONNECT = "tech.sharko.vpn.action.CONNECT"
        const val ACTION_DISCONNECT = "tech.sharko.vpn.action.DISCONNECT"

        private const val MTU = 1500
        private const val MAX_RECONNECT_ATTEMPTS = 3

        fun connect(context: Context) {
            val intent = Intent(context, SharkoVpnService::class.java).setAction(ACTION_CONNECT)
            ContextCompat.startForegroundService(context, intent)
        }

        fun disconnect(context: Context) {
            val intent = Intent(context, SharkoVpnService::class.java).setAction(ACTION_DISCONNECT)
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var core: XrayCore
    private var tunInterface: ParcelFileDescriptor? = null
    private var trafficJob: Job? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var activeServer: ServerProfile? = null
    private var activeSettings: AppSettings = AppSettings()
    private var connected = false

    override fun onCreate() {
        super.onCreate()
        core = XrayCore(filesDir) { level, code, message ->
            Graph.logRepository.log(level, code, message)
        }
        VpnNotifications.ensureChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DISCONNECT -> {
                scope.launch { shutdown(reason = "requested by the user", level = LogLevel.INFO) }
                return START_NOT_STICKY
            }
            else -> {
                startAsForeground(getString(R.string.notification_connecting))
                scope.launch { connect() }
                return START_STICKY
            }
        }
    }

    private fun startAsForeground(text: String) {
        val notification = VpnNotifications.build(
            context = this,
            title = getString(R.string.app_name),
            text = text,
            ongoing = true
        )
        ServiceCompat.startForeground(
            this,
            VpnNotifications.NOTIFICATION_ID,
            notification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }
        )
    }

    private suspend fun connect() {
        if (connected) return
        VpnController.publish { it.copy(phase = ConnectionPhase.CONNECTING, message = null) }
        val settings = Graph.settings.current()
        activeSettings = settings
        val profile = Graph.serverRepository.find(settings.selectedServerId)
        if (profile == null) {
            fail("NO_SERVER_SELECTED", "there is no active node to connect to")
            return
        }
        activeServer = profile
        Graph.logRepository.log(
            LogLevel.INFO,
            "CONNECT_REQUESTED",
            "node=${profile.name} protocol=${profile.protocol.id} endpoint=${profile.endpoint}"
        )
        var mode = settings.mode
        if (mode == ConnectionMode.VPN && prepare(this) != null) {
            fail("VPN_PERMISSION_MISSING", "system tunnel permission is required before connecting")
            return
        }
        if (mode == ConnectionMode.VPN &&
            settings.splitTunnelingEnabled &&
            !settings.splitBypassMode &&
            settings.selectedApplications.isEmpty()
        ) {
            fail("SPLIT_APP_SELECTION_REQUIRED", "select at least one app to use allowlist mode")
            return
        }
        val geoDownloadStatus = scope.launch {
            Graph.geoResources.state.collect { resources ->
                val downloading = listOf(resources.geosite, resources.geoip).firstOrNull { it.isDownloading }
                if (downloading != null) {
                    updateNotification(getString(R.string.notification_geo_downloading, downloading.fileName))
                }
            }
        }
        try {
            Graph.geoResources.ensureAvailable()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            fail("GEO_RESOURCES_FAILED", error.message ?: "geo resource download failed")
            return
        } finally {
            geoDownloadStatus.cancel()
        }
        var tunFd: ParcelFileDescriptor? = null
        if (mode == ConnectionMode.VPN) {
            tunFd = try {
                establishTun(settings)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                fail("TUN_ESTABLISH_FAILED", error.message ?: "cannot create system tunnel")
                return
            }
            tunInterface = tunFd
        }
        try {
            val config = XrayConfigBuilder.build(
                profile,
                settings,
                tunMtu = if (mode == ConnectionMode.VPN) MTU else null,
                extraRules = RoutingPresets.complementaryRules(settings, geoAssetsAvailable = geoAssetsPresent())
            )
            core.start(config, tunFd?.fd ?: 0)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            fail("CORE_START_FAILED", error.message ?: "unknown core failure")
            return
        }
        tunInterface = tunFd
        connected = true
        Graph.settings.markSession(true, profile.id, System.currentTimeMillis())
        VpnController.set(
            VpnStatus(
                phase = ConnectionPhase.CONNECTED,
                mode = mode,
                nodeLabel = profile.name,
                protocolLabel = "${profile.protocolLabel} / ${profile.securityLabel}",
                connectedAt = System.currentTimeMillis(),
                socksPort = settings.socksPort,
                message = if (mode == ConnectionMode.PROXY) getString(R.string.status_proxy_notice) else null
            )
        )
        startTrafficLoop()
        registerNetworkWatcher()
        updateNotification(getString(R.string.notification_connected, profile.name))
        Graph.logRepository.log(
            LogLevel.INFO,
            "SESSION_ACTIVE",
            "mode=${mode.id} socks=127.0.0.1:${settings.socksPort}"
        )
    }

    private fun geoAssetsPresent(): Boolean =
        java.io.File(filesDir, "geosite.dat").exists() && java.io.File(filesDir, "geoip.dat").exists()

    private fun establishTun(settings: AppSettings): ParcelFileDescriptor {
        val builder = Builder()
            .setSession("SHARKO TECH")
            .setMtu(MTU)
            .addAddress("10.0.0.2", 32)
            .addRoute("0.0.0.0", 0)
            .addDnsServer(settings.dnsPrimary)
            .addDnsServer(settings.dnsSecondary)
        if (settings.ipv6Enabled) {
            builder.addRoute("::", 0)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            builder.setMetered(false)
        }
        // allowlist mode may not be mixed with disallowed apps: Android throws
        // "addDisallowedApplication already called" if both are used in one builder
        val allowlistMode = settings.splitTunnelingEnabled && !settings.splitBypassMode
        if (!allowlistMode) {
            builder.addDisallowedApplication(packageName)
        }
        if (settings.splitTunnelingEnabled) {
            settings.selectedApplications.forEach { app ->
                if (settings.splitBypassMode) builder.addDisallowedApplication(app)
                else builder.addAllowedApplication(app)
            }
        }
        return builder.establish()
            ?: throw IllegalStateException("VpnService.prepare() consent was revoked")
    }

    private fun startTrafficLoop() {
        trafficJob?.cancel()
        trafficJob = scope.launch {
            val uid = Process.myUid()
            var lastRx = TrafficStats.getUidRxBytes(uid)
            var lastTx = TrafficStats.getUidTxBytes(uid)
            while (isActive && connected) {
                delay(1000)
                val rx = TrafficStats.getUidRxBytes(uid)
                val tx = TrafficStats.getUidTxBytes(uid)
                if (rx >= 0 && lastRx >= 0 && rx >= lastRx) {
                    val delta = rx - lastRx
                    VpnController.publish { it.copy(bytesDown = it.bytesDown + delta) }
                    lastRx = rx
                }
                if (tx >= 0 && lastTx >= 0 && tx >= lastTx) {
                    val delta = tx - lastTx
                    VpnController.publish { it.copy(bytesUp = it.bytesUp + delta) }
                    lastTx = tx
                }
            }
        }
    }

    private fun registerNetworkWatcher() {
        val manager = getSystemService(ConnectivityManager::class.java) ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onLost(network: Network) {
                scope.launch {
                    Graph.logRepository.log(LogLevel.WARN, "NETWORK_LOST", "default network disappeared")
                    VpnController.publish { it.copy(message = getString(R.string.status_network_lost)) }
                    reconnect()
                }
            }

            override fun onAvailable(network: Network) {
                scope.launch {
                    Graph.logRepository.log(LogLevel.INFO, "NETWORK_AVAILABLE", "network path restored")
                    VpnController.publish { it.copy(message = null) }
                }
            }
        }
        runCatching {
            manager.registerNetworkCallback(
                NetworkRequest.Builder().build(),
                callback
            )
        }
        networkCallback = callback
    }

    private suspend fun reconnect() {
        val profile = activeServer ?: return
        if (!connected) return
        repeat(MAX_RECONNECT_ATTEMPTS) { attempt ->
            delay(1500L * (attempt + 1))
            val reconnected = runCatching {
                core.start(
                    XrayConfigBuilder.build(
                        profile,
                        activeSettings,
                        tunMtu = if (activeSettings.mode == ConnectionMode.VPN) MTU else null
                    ),
                    tunInterface?.fd ?: 0
                )
            }.isSuccess
            if (reconnected) {
                Graph.logRepository.log(LogLevel.INFO, "RECONNECTED", "core restarted after network loss")
                return
            }
            Graph.logRepository.log(
                LogLevel.WARN,
                "RECONNECT_ATTEMPT_FAILED",
                "attempt=${attempt + 1} of $MAX_RECONNECT_ATTEMPTS"
            )
        }
        fail("RECONNECT_EXHAUSTED", "core could not recover after network loss")
    }

    private fun fail(code: String, message: String) {
        scope.launch {
            Graph.logRepository.log(LogLevel.ERROR, code, message)
            VpnController.set(
                VpnStatus(
                    phase = ConnectionPhase.ERROR,
                    mode = activeSettings.mode,
                    nodeLabel = activeServer?.name,
                    message = message
                )
            )
        }
        stopEverything()
    }

    private suspend fun shutdown(reason: String, level: LogLevel) {
        Graph.logRepository.log(level, "SESSION_ENDING", reason)
        stopEverything()
        VpnController.set(VpnStatus())
        Graph.settings.markSession(false, null)
    }

    private fun stopEverything() {
        connected = false
        trafficJob?.cancel()
        trafficJob = null
        networkCallback?.let { callback ->
            runCatching {
                getSystemService(ConnectivityManager::class.java)?.unregisterNetworkCallback(callback)
            }
        }
        networkCallback = null
        tunInterface?.let { descriptor -> runCatching { descriptor.close() } }
        tunInterface = null
        scope.launch { runCatching { core.stop() } }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun updateNotification(text: String) {
        val notification = VpnNotifications.build(this, getString(R.string.app_name), text, ongoing = true)
        ServiceCompat.startForeground(
            this,
            VpnNotifications.NOTIFICATION_ID,
            notification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }
        )
    }

    override fun onRevoke() {
        scope.launch {
            Graph.logRepository.log(LogLevel.WARN, "VPN_REVOKED", "system revoked the tunnel permission")
            shutdown("tunnel permission revoked", LogLevel.WARN)
        }
        super.onRevoke()
    }

    override fun onDestroy() {
        connected = false
        trafficJob?.cancel()
        tunInterface?.let { runCatching { it.close() } }
        tunInterface = null
        scope.launch { runCatching { core.stop() } }
        if (VpnController.status.value.isConnected) {
            VpnController.set(VpnStatus())
        }
        super.onDestroy()
    }
}
