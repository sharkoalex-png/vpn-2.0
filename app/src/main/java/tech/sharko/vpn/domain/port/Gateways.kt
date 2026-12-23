package tech.sharko.vpn.domain.port

import kotlinx.coroutines.flow.Flow
import tech.sharko.vpn.domain.model.AppLanguage
import tech.sharko.vpn.domain.model.AppSettings
import tech.sharko.vpn.domain.model.ConnectionMode
import tech.sharko.vpn.domain.model.DomainStrategy
import tech.sharko.vpn.domain.model.ImportReport
import tech.sharko.vpn.domain.model.LogLevel
import tech.sharko.vpn.domain.model.LogRecord
import tech.sharko.vpn.domain.model.ServerProfile
import tech.sharko.vpn.domain.model.RoutingRule
import tech.sharko.vpn.domain.model.SubscriptionInfo
import tech.sharko.vpn.domain.model.SubscriptionOutcome

interface ServerGateway {
    fun observeServers(): Flow<List<ServerProfile>>

    suspend fun find(id: String?): ServerProfile?

    suspend fun save(profile: ServerProfile)

    suspend fun delete(id: String)

    suspend fun updateLatency(id: String, latencyMs: Int?)

    suspend fun import(text: String): ImportReport
}

interface SettingsGateway {
    val settings: Flow<AppSettings>

    suspend fun current(): AppSettings

    suspend fun setDnsPrimary(value: String)

    suspend fun setDnsSecondary(value: String)

    suspend fun setIpv6(enabled: Boolean)

    suspend fun setAutoStart(enabled: Boolean)

    suspend fun setMatrixBackground(enabled: Boolean)

    suspend fun setLanguage(language: AppLanguage)

    suspend fun setMode(mode: ConnectionMode)

    suspend fun setSelectedServer(id: String?)

    suspend fun setDomainStrategy(strategy: DomainStrategy)

    suspend fun setRoutingRules(rules: List<RoutingRule>)

    suspend fun setSplitTunnelingEnabled(enabled: Boolean)

    suspend fun setSplitBypassMode(enabled: Boolean)

    suspend fun setSelectedApplications(packages: Set<String>)
}

interface SubscriptionGateway {
    val subscription: Flow<SubscriptionInfo?>

    suspend fun current(): SubscriptionInfo?

    suspend fun subscribe(url: String): SubscriptionOutcome

    suspend fun refresh(): SubscriptionOutcome

    suspend fun refreshIfDue()

    suspend fun clear()
}

interface LogGateway {
    fun observe(): Flow<List<LogRecord>>

    suspend fun log(level: LogLevel, code: String, message: String)

    suspend fun clear()

    suspend fun exportSnapshot(): String
}

interface ConnectionCommands {
    fun connect()

    fun disconnect()
}
