package tech.sharko.vpn.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tech.sharko.vpn.domain.model.AppSettings
import tech.sharko.vpn.domain.model.ServerProfile
import tech.sharko.vpn.domain.model.SubscriptionInfo
import tech.sharko.vpn.domain.model.VpnStatus
import tech.sharko.vpn.domain.port.ConnectionCommands
import tech.sharko.vpn.domain.port.LatencyProbe
import tech.sharko.vpn.domain.port.ServerGateway
import tech.sharko.vpn.domain.port.SettingsGateway
import tech.sharko.vpn.domain.port.SubscriptionGateway
import tech.sharko.vpn.service.VpnController

data class HomeUiState(
    val settings: AppSettings = AppSettings(),
    val status: VpnStatus = VpnStatus(),
    val servers: List<ServerProfile> = emptyList(),
    val selectedServer: ServerProfile? = null,
    val subscription: SubscriptionInfo? = null,
    val refreshingSubscription: Boolean = false,
    val subscriptionMessage: String? = null
) {
    val hasServers: Boolean get() = servers.isNotEmpty()
}

class HomeViewModel(
    private val settingsGateway: SettingsGateway,
    private val serverGateway: ServerGateway,
    private val subscriptionGateway: SubscriptionGateway,
    private val commands: ConnectionCommands,
    statusFlow: StateFlow<VpnStatus> = VpnController.status,
    private val latencyProbe: LatencyProbe
) : ViewModel() {

    private data class RefreshState(
        val refreshing: Boolean = false,
        val message: String? = null
    )

    private val profileSelection = MutableStateFlow<String?>(null)
    private val refreshState = MutableStateFlow(RefreshState())

    private val baseState = combine(
        settingsGateway.settings,
        serverGateway.observeServers(),
        statusFlow,
        profileSelection,
        subscriptionGateway.subscription
    ) { settings, servers, status, pendingSelection, subscription ->
        val preferredId = pendingSelection ?: settings.selectedServerId
        val selected = servers.firstOrNull { it.id == preferredId }
            ?: servers.firstOrNull { it.sourceUrl != null }
            ?: servers.firstOrNull()
        HomeUiState(
            settings = settings,
            status = status,
            servers = servers,
            selectedServer = selected,
            subscription = subscription
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(baseState, refreshState) { base, refresh ->
        base.copy(
            refreshingSubscription = refresh.refreshing,
            subscriptionMessage = refresh.message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun toggleConnection() {
        val current = uiState.value.status
        if (current.isConnected || current.phase.name == "CONNECTING") {
            commands.disconnect()
        } else {
            commands.connect()
        }
    }

    fun selectServer(server: ServerProfile) {
        profileSelection.value = server.id
        viewModelScope.launch { settingsGateway.setSelectedServer(server.id) }
    }

    fun refreshLatency() {
        val selected = uiState.value.selectedServer ?: return
        viewModelScope.launch {
            val latency = latencyProbe.measure(selected)
            serverGateway.updateLatency(selected.id, latency)
        }
    }

    fun refreshSubscription() {
        if (refreshState.value.refreshing) return
        refreshState.value = RefreshState(refreshing = true)
        viewModelScope.launch {
            val current = subscriptionGateway.current()
            val outcome = if (current == null) {
                null
            } else {
                subscriptionGateway.refresh()
            }
            refreshState.value = RefreshState(
                refreshing = false,
                message = when {
                    outcome == null -> "SUBSCRIPTION_NONE"
                    outcome.error != null -> "SUBSCRIPTION_FAILED:${outcome.error}"
                    else -> "SUBSCRIPTION_UPDATED:${outcome.imported.size}"
                }
            )
            if (outcome != null && outcome.imported.isNotEmpty()) {
                val first = outcome.imported.first()
                val preferred = uiState.value.selectedServer?.id
                if (preferred == null || outcome.imported.none { it.id == preferred }) {
                    profileSelection.value = first.id
                    settingsGateway.setSelectedServer(first.id)
                }
            }
        }
    }

    fun consumeSubscriptionMessage() {
        refreshState.value = refreshState.value.copy(message = null)
    }
}
