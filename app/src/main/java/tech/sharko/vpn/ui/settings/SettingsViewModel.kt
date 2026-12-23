package tech.sharko.vpn.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tech.sharko.vpn.domain.model.AppLanguage
import tech.sharko.vpn.domain.model.AppSettings
import tech.sharko.vpn.domain.model.ConnectionMode
import tech.sharko.vpn.domain.model.DomainStrategy
import tech.sharko.vpn.domain.model.RoutingRule
import tech.sharko.vpn.domain.port.CoreInfo
import tech.sharko.vpn.domain.port.SettingsGateway

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val coreVersion: String = "—"
)

class SettingsViewModel(
    private val settingsGateway: SettingsGateway,
    private val coreInfo: CoreInfo
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = settingsGateway.settings
        .let { flow ->
            kotlinx.coroutines.flow.combine(flow, kotlinx.coroutines.flow.flowOf(Unit)) { settings, _ ->
                SettingsUiState(
                    settings = settings,
                    coreVersion = coreInfo.version()
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState(coreVersion = coreInfo.version())
        )

    fun setDnsPrimary(value: String) = update { settingsGateway.setDnsPrimary(value) }

    fun setDnsSecondary(value: String) = update { settingsGateway.setDnsSecondary(value) }

    fun setIpv6(enabled: Boolean) = update { settingsGateway.setIpv6(enabled) }

    fun setAutoStart(enabled: Boolean) = update { settingsGateway.setAutoStart(enabled) }

    fun setMatrixBackground(enabled: Boolean) = update { settingsGateway.setMatrixBackground(enabled) }

    fun setLanguage(language: AppLanguage) = update { settingsGateway.setLanguage(language) }

    fun setMode(mode: ConnectionMode) = update { settingsGateway.setMode(mode) }

    fun setDomainStrategy(strategy: DomainStrategy) =
        update { settingsGateway.setDomainStrategy(strategy) }

    fun addRoutingRule(rule: RoutingRule) = update {
        val rules = settingsGateway.current().routingRules
        if (rule !in rules) settingsGateway.setRoutingRules(rules + rule)
    }

    fun removeRoutingRule(rule: RoutingRule) = update {
        settingsGateway.setRoutingRules(settingsGateway.current().routingRules - rule)
    }

    private fun update(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
