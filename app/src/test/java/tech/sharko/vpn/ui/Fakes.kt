package tech.sharko.vpn.ui

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import tech.sharko.vpn.domain.config.LinkParser
import tech.sharko.vpn.domain.model.AppLanguage
import tech.sharko.vpn.domain.model.AppSettings
import tech.sharko.vpn.domain.model.ConnectionMode
import tech.sharko.vpn.domain.model.DomainStrategy
import tech.sharko.vpn.domain.model.ImportReport
import tech.sharko.vpn.domain.model.LogLevel
import tech.sharko.vpn.domain.model.LogRecord
import tech.sharko.vpn.domain.model.ParseResult
import tech.sharko.vpn.domain.model.ServerProfile
import tech.sharko.vpn.domain.model.RoutingRule
import tech.sharko.vpn.domain.model.SubscriptionInfo
import tech.sharko.vpn.domain.model.SubscriptionOutcome
import tech.sharko.vpn.domain.port.ConnectionCommands
import tech.sharko.vpn.domain.port.CoreInfo
import tech.sharko.vpn.domain.port.LatencyProbe
import tech.sharko.vpn.domain.port.LogGateway
import tech.sharko.vpn.domain.port.ServerGateway
import tech.sharko.vpn.domain.port.SettingsGateway
import tech.sharko.vpn.domain.port.SubscriptionGateway

class FakeSettingsGateway(initial: AppSettings = AppSettings()) : SettingsGateway {
    val state = MutableStateFlow(initial)

    override val settings: Flow<AppSettings> = state

    override suspend fun current(): AppSettings = state.value

    override suspend fun setDnsPrimary(value: String) {
        state.value = state.value.copy(dnsPrimary = value)
    }

    override suspend fun setDnsSecondary(value: String) {
        state.value = state.value.copy(dnsSecondary = value)
    }

    override suspend fun setIpv6(enabled: Boolean) {
        state.value = state.value.copy(ipv6Enabled = enabled)
    }

    override suspend fun setAutoStart(enabled: Boolean) {
        state.value = state.value.copy(autoStart = enabled)
    }

    override suspend fun setMatrixBackground(enabled: Boolean) {
        state.value = state.value.copy(matrixBackground = enabled)
    }

    override suspend fun setLanguage(language: AppLanguage) {
        state.value = state.value.copy(language = language)
    }

    override suspend fun setMode(mode: ConnectionMode) {
        state.value = state.value.copy(mode = mode)
    }

    override suspend fun setSelectedServer(id: String?) {
        state.value = state.value.copy(selectedServerId = id)
    }

    override suspend fun setDomainStrategy(strategy: DomainStrategy) {
        state.value = state.value.copy(domainStrategy = strategy)
    }

    override suspend fun setRoutingRules(rules: List<RoutingRule>) {
        state.value = state.value.copy(routingRules = rules)
    }

    override suspend fun setSplitTunnelingEnabled(enabled: Boolean) {
        state.value = state.value.copy(splitTunnelingEnabled = enabled)
    }

    override suspend fun setSplitBypassMode(enabled: Boolean) {
        state.value = state.value.copy(splitBypassMode = enabled)
    }

    override suspend fun setSelectedApplications(packages: Set<String>) {
        state.value = state.value.copy(selectedApplications = packages)
    }
}

class FakeServerGateway(initial: List<ServerProfile> = emptyList()) : ServerGateway {
    val servers = MutableStateFlow(initial)

    override fun observeServers(): Flow<List<ServerProfile>> = servers

    override suspend fun find(id: String?): ServerProfile? = servers.value.firstOrNull { it.id == id }

    override suspend fun save(profile: ServerProfile) {
        servers.value = servers.value.filterNot { it.id == profile.id } + profile
    }

    override suspend fun delete(id: String) {
        servers.value = servers.value.filterNot { it.id == id }
    }

    override suspend fun updateLatency(id: String, latencyMs: Int?) {
        servers.value = servers.value.map {
            if (it.id == id) it.copy(latencyMs = latencyMs, latencyCheckedAt = 1L) else it
        }
    }

    override suspend fun import(text: String): ImportReport {
        val imported = ArrayList<ServerProfile>()
        val failures = ArrayList<ParseResult.Failure>()
        LinkParser.parseMany(text).forEach { result ->
            when (result) {
                is ParseResult.Success -> {
                    imported.add(result.profile)
                }
                is ParseResult.Failure -> failures.add(result)
            }
        }
        servers.value = servers.value + imported
        return ImportReport(imported, failures)
    }
}

class FakeLogGateway(initial: List<LogRecord> = emptyList()) : LogGateway {
    val records = MutableStateFlow(initial)

    override fun observe(): Flow<List<LogRecord>> = records

    override suspend fun log(level: LogLevel, code: String, message: String) {
        records.value = records.value + LogRecord(
            id = records.value.size.toLong() + 1,
            timestamp = 1_000L,
            level = level,
            code = code,
            message = message
        )
    }

    override suspend fun clear() {
        records.value = emptyList()
    }

    override suspend fun exportSnapshot(): String = records.value.joinToString("\n") { it.message }
}

class FakeCommands : ConnectionCommands {
    var connectCalls = 0
    var disconnectCalls = 0

    override fun connect() {
        connectCalls++
    }

    override fun disconnect() {
        disconnectCalls++
    }
}

class FakeProbe(private val latency: Int?) : LatencyProbe {
    var calls = 0

    override suspend fun measure(profile: ServerProfile): Int? {
        calls++
        return latency
    }
}

class FakeSubscriptionGateway(
    initial: SubscriptionInfo? = null,
    private val outcome: SubscriptionOutcome = SubscriptionOutcome()
) : SubscriptionGateway {
    val info = MutableStateFlow(initial)
    var refreshCalls = 0
    var subscribeCalls = 0
    val requestedUrls = mutableListOf<String>()

    override val subscription: Flow<SubscriptionInfo?> = info

    override suspend fun current(): SubscriptionInfo? = info.value

    override suspend fun subscribe(url: String): SubscriptionOutcome {
        subscribeCalls++
        requestedUrls.add(url)
        outcome.info?.let { info.value = it }
        return outcome
    }

    override suspend fun refresh(): SubscriptionOutcome {
        refreshCalls++
        outcome.info?.let { info.value = it }
        return outcome
    }

    override suspend fun refreshIfDue() = Unit

    override suspend fun clear() {
        info.value = null
    }
}

class FakeCoreInfo(
    private val version: String = "Xray 26.12.11"
) : CoreInfo {
    override fun version(): String = version
}

fun server(
    id: String = "s1",
    name: String = "ARCHIVE NODE",
    protocol: tech.sharko.vpn.domain.model.Protocol = tech.sharko.vpn.domain.model.Protocol.VLESS,
    address: String = "edge.sharko.tech",
    port: Int = 443
): ServerProfile = ServerProfile(
    id = id,
    name = name,
    protocol = protocol,
    address = address,
    port = port,
    identifier = "11111111-2222-3333-4444-555555555555"
)
