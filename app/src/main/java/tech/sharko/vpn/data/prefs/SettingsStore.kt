package tech.sharko.vpn.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import android.util.Base64
import tech.sharko.vpn.domain.model.AppLanguage
import tech.sharko.vpn.domain.model.AppSettings
import tech.sharko.vpn.domain.model.ConnectionMode
import tech.sharko.vpn.domain.model.DomainStrategy
import tech.sharko.vpn.domain.model.RoutingOutbound
import tech.sharko.vpn.domain.model.RoutingRule
import tech.sharko.vpn.domain.port.SettingsGateway

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "sharko_settings")

class SettingsStore(private val context: Context) : SettingsGateway {

    private object Keys {
        val dnsPrimary = stringPreferencesKey("dns_primary")
        val dnsSecondary = stringPreferencesKey("dns_secondary")
        val ipv6 = booleanPreferencesKey("ipv6_enabled")
        val autoStart = booleanPreferencesKey("auto_start")
        val matrixBackground = booleanPreferencesKey("matrix_background")
        val language = stringPreferencesKey("language")
        val mode = stringPreferencesKey("mode")
        val socksPort = intPreferencesKey("socks_port")
        val selectedServer = stringPreferencesKey("selected_server")
        val sessionActive = booleanPreferencesKey("session_active")
        val sessionStartedAt = longPreferencesKey("session_started_at")
        val sessionServerId = stringPreferencesKey("session_server_id")
        val domainStrategy = stringPreferencesKey("routing_domain_strategy")
        val routingRules = stringPreferencesKey("routing_custom_rules")
        val splitTunnelingEnabled = booleanPreferencesKey("split_tunneling_enabled")
        val splitBypassMode = booleanPreferencesKey("split_bypass_mode")
        val selectedApplications = stringSetPreferencesKey("split_selected_applications")
    }

    override val settings: Flow<AppSettings> = context.settingsDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences ->
            AppSettings(
                dnsPrimary = preferences[Keys.dnsPrimary] ?: "1.1.1.1",
                dnsSecondary = preferences[Keys.dnsSecondary] ?: "8.8.8.8",
                ipv6Enabled = preferences[Keys.ipv6] ?: false,
                autoStart = preferences[Keys.autoStart] ?: false,
                matrixBackground = preferences[Keys.matrixBackground] ?: true,
                language = AppLanguage.fromId(preferences[Keys.language]),
                mode = ConnectionMode.fromId(preferences[Keys.mode]),
                socksPort = preferences[Keys.socksPort] ?: 10808,
                selectedServerId = preferences[Keys.selectedServer],
                domainStrategy = DomainStrategy.fromId(preferences[Keys.domainStrategy]),
                routingRules = decodeRules(preferences[Keys.routingRules].orEmpty()),
                splitTunnelingEnabled = preferences[Keys.splitTunnelingEnabled] ?: false,
                splitBypassMode = preferences[Keys.splitBypassMode] ?: false,
                selectedApplications = preferences[Keys.selectedApplications].orEmpty()
            )
        }

    override suspend fun current(): AppSettings = settings.first()

    override suspend fun setDnsPrimary(value: String) = edit { it[Keys.dnsPrimary] = value }

    override suspend fun setDnsSecondary(value: String) = edit { it[Keys.dnsSecondary] = value }

    override suspend fun setIpv6(enabled: Boolean) = edit { it[Keys.ipv6] = enabled }

    override suspend fun setAutoStart(enabled: Boolean) = edit { it[Keys.autoStart] = enabled }

    override suspend fun setMatrixBackground(enabled: Boolean) = edit { it[Keys.matrixBackground] = enabled }

    override suspend fun setLanguage(language: AppLanguage) = edit { it[Keys.language] = language.id }

    override suspend fun setMode(mode: ConnectionMode) = edit { it[Keys.mode] = mode.id }

    suspend fun setSocksPort(port: Int) = edit { it[Keys.socksPort] = port.coerceIn(1024, 65535) }

    override suspend fun setSelectedServer(id: String?) = edit { preferences ->
        if (id == null) preferences.remove(Keys.selectedServer) else preferences[Keys.selectedServer] = id
    }

    override suspend fun setDomainStrategy(strategy: DomainStrategy) =
        edit { it[Keys.domainStrategy] = strategy.id }

    override suspend fun setRoutingRules(rules: List<RoutingRule>) = edit { preferences ->
        preferences[Keys.routingRules] = rules.joinToString(",") { encodeRule(it) }
    }

    override suspend fun setSplitTunnelingEnabled(enabled: Boolean) =
        edit { it[Keys.splitTunnelingEnabled] = enabled }

    override suspend fun setSplitBypassMode(enabled: Boolean) =
        edit { it[Keys.splitBypassMode] = enabled }

    override suspend fun setSelectedApplications(packages: Set<String>) = edit { preferences ->
        preferences[Keys.selectedApplications] = packages
    }

    suspend fun markSession(active: Boolean, serverId: String?, startedAt: Long = 0L) = edit { preferences ->
        preferences[Keys.sessionActive] = active
        if (serverId == null) preferences.remove(Keys.sessionServerId) else preferences[Keys.sessionServerId] = serverId
        if (active) preferences[Keys.sessionStartedAt] = startedAt else preferences.remove(Keys.sessionStartedAt)
    }

    fun sessionActive(): Flow<Boolean> = context.settingsDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { it[Keys.sessionActive] ?: false }

    suspend fun sessionActiveNow(): Boolean = context.settingsDataStore.data.first()[Keys.sessionActive] ?: false

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.settingsDataStore.edit { block(it) }
    }

    private fun encodeRule(rule: RoutingRule): String {
        val value = "${rule.matcher}\n${rule.outbound.id}".toByteArray(Charsets.UTF_8)
        return Base64.encodeToString(value, Base64.URL_SAFE or Base64.NO_WRAP)
    }

    private fun decodeRules(encoded: String): List<RoutingRule> = encoded.split(',')
        .filter(String::isNotEmpty)
        .mapNotNull { item ->
        val decoded = runCatching {
            String(Base64.decode(item, Base64.URL_SAFE or Base64.NO_WRAP), Charsets.UTF_8)
        }.getOrNull() ?: return@mapNotNull null
        val separator = decoded.lastIndexOf('\n')
        if (separator <= 0) return@mapNotNull null
        val outbound = RoutingOutbound.entries.firstOrNull { it.id == decoded.substring(separator + 1) }
            ?: return@mapNotNull null
        RoutingRule(decoded.substring(0, separator), outbound)
    }
}
