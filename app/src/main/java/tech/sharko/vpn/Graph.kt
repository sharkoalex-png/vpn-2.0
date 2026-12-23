package tech.sharko.vpn

import android.content.Context
import tech.sharko.vpn.data.db.SharkoDatabase
import tech.sharko.vpn.data.net.SubscriptionClient
import tech.sharko.vpn.data.prefs.DeviceHwid
import tech.sharko.vpn.data.prefs.SettingsStore
import tech.sharko.vpn.data.prefs.SubscriptionStore
import tech.sharko.vpn.data.repo.GeoResourcesRepository
import tech.sharko.vpn.data.repo.LogRepository
import tech.sharko.vpn.data.repo.ServerRepository
import tech.sharko.vpn.data.repo.SubscriptionRepository
import tech.sharko.vpn.data.repo.TcpLatencyProbe
import tech.sharko.vpn.domain.port.LatencyProbe

object Graph {
    private lateinit var applicationContext: Context

    val settings: SettingsStore by lazy { SettingsStore(applicationContext) }

    private val database: SharkoDatabase by lazy { SharkoDatabase.get(applicationContext) }

    val logRepository: LogRepository by lazy { LogRepository(database.logDao()) }

    val geoResources: GeoResourcesRepository by lazy {
        GeoResourcesRepository(applicationContext.filesDir) { level, code, message ->
            logRepository.log(level, code, message)
        }
    }

    val serverRepository: ServerRepository by lazy { ServerRepository(database.serverDao(), logRepository) }

    val subscriptionRepository: SubscriptionRepository by lazy {
        SubscriptionRepository(
            store = SubscriptionStore(applicationContext),
            dao = database.serverDao(),
            client = SubscriptionClient(hwidProvider = { DeviceHwid.of(applicationContext) }),
            serverGateway = serverRepository,
            eventLog = logRepository
        )
    }

    val latencyProbe: LatencyProbe by lazy { TcpLatencyProbe() }

    fun init(context: Context) {
        applicationContext = context.applicationContext
    }

    fun context(): Context = applicationContext
}
