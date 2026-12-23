package tech.sharko.vpn.ui.servers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tech.sharko.vpn.domain.config.LinkParser
import tech.sharko.vpn.domain.model.ParseResult
import tech.sharko.vpn.domain.model.ServerProfile
import tech.sharko.vpn.domain.port.LatencyProbe
import tech.sharko.vpn.domain.port.ServerGateway
import tech.sharko.vpn.domain.port.SettingsGateway
import tech.sharko.vpn.domain.port.SubscriptionGateway

data class ServersUiState(
    val servers: List<ServerProfile> = emptyList(),
    val query: String = "",
    val selectedId: String? = null,
    val measuringId: String? = null,
    val message: String? = null,
    val failures: List<ParseResult.Failure> = emptyList(),
    val editing: ServerProfile? = null,
    val qrProfileId: String? = null
) {
    val filtered: List<ServerProfile>
        get() {
            val needle = query.trim().lowercase()
            if (needle.isEmpty()) return servers
            return servers.filter { profile ->
                profile.name.lowercase().contains(needle) ||
                    profile.address.lowercase().contains(needle) ||
                    profile.protocol.display.lowercase().contains(needle)
            }
        }

    val qrProfile: ServerProfile? get() = servers.firstOrNull { it.id == qrProfileId }
}

class ServersViewModel(
    private val serverGateway: ServerGateway,
    private val settingsGateway: SettingsGateway,
    private val subscriptionGateway: SubscriptionGateway,
    private val latencyProbe: LatencyProbe
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val selection = MutableStateFlow<String?>(null)
    private val measuring = MutableStateFlow<String?>(null)
    private val message = MutableStateFlow<String?>(null)
    private val failures = MutableStateFlow<List<ParseResult.Failure>>(emptyList())
    private val editing = MutableStateFlow<ServerProfile?>(null)
    private val qrProfileId = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ServersUiState> = combine(
        serverGateway.observeServers(),
        query,
        combine(selection, measuring, message) { selected, measuringId, messageText -> Triple(selected, measuringId, messageText) },
        combine(editing, qrProfileId, failures) { editingProfile, qrId, failureList -> Triple(editingProfile, qrId, failureList) }
    ) { servers, queryText, selectionBundle, overlayBundle ->
        val (selected, measuringId, messageText) = selectionBundle
        val (editingProfile, qrId, failureList) = overlayBundle
        ServersUiState(
            servers = servers,
            query = queryText,
            selectedId = selected ?: servers.firstOrNull()?.id,
            measuringId = measuringId,
            message = messageText,
            failures = failureList,
            editing = editingProfile,
            qrProfileId = qrId
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ServersUiState()
    )

    fun setQuery(value: String) {
        query.value = value
    }

    fun select(profile: ServerProfile) {
        selection.value = profile.id
        viewModelScope.launch { settingsGateway.setSelectedServer(profile.id) }
    }

    fun importText(text: String) {
        val payload = text.trim()
        if (LinkParser.isSubscriptionUrl(payload)) {
            importSubscription(payload)
        } else {
            importLinks(payload)
        }
    }

    private fun importSubscription(url: String) {
        viewModelScope.launch {
            message.value = "SUBSCRIPTION_LOADING"
            val outcome = subscriptionGateway.subscribe(url)
            failures.value = outcome.failures
            message.value = when {
                outcome.error != null -> "SUBSCRIPTION_FAILED:${outcome.error}"
                else -> "SUBSCRIPTION_IMPORTED:${outcome.imported.size}"
            }
            adoptSelection(outcome.imported)
        }
    }

    private fun importLinks(text: String) {
        viewModelScope.launch {
            val report = serverGateway.import(text)
            failures.value = report.failures
            message.value = when {
                report.imported.isNotEmpty() && report.failures.isEmpty() -> "IMPORTED:${report.imported.size}"
                report.imported.isNotEmpty() -> "IMPORTED_PARTIAL:${report.imported.size}:${report.failures.size}"
                report.failures.isNotEmpty() -> "IMPORT_REJECTED:${report.failures.first().code}"
                else -> "IMPORT_EMPTY"
            }
            adoptSelection(report.imported)
        }
    }

    private suspend fun adoptSelection(imported: List<ServerProfile>) {
        if (imported.isEmpty()) return
        val current = selection.value
        if (current != null && imported.any { it.id == current }) return
        val first = imported.first()
        selection.value = first.id
        settingsGateway.setSelectedServer(first.id)
    }

    fun measure(profile: ServerProfile) {
        viewModelScope.launch {
            measuring.value = profile.id
            val latency = latencyProbe.measure(profile)
            serverGateway.updateLatency(profile.id, latency)
            measuring.value = null
            message.value = if (latency == null) "PING_FAILED" else "PING_OK:$latency"
        }
    }

    fun measureAll() {
        viewModelScope.launch {
            uiState.value.servers.forEach { profile ->
                measuring.value = profile.id
                val latency = latencyProbe.measure(profile)
                serverGateway.updateLatency(profile.id, latency)
            }
            measuring.value = null
            message.value = "PING_ALL_DONE"
        }
    }

    fun delete(profile: ServerProfile) {
        viewModelScope.launch {
            serverGateway.delete(profile.id)
            if (selection.value == profile.id) {
                selection.value = null
                settingsGateway.setSelectedServer(null)
            }
            message.value = "DELETED"
        }
    }

    fun beginEdit(profile: ServerProfile) {
        editing.value = profile
    }

    fun cancelEdit() {
        editing.value = null
    }

    fun saveEdit(name: String, address: String, portText: String, sni: String, path: String) {
        val current = editing.value ?: return
        val port = portText.toIntOrNull()
        if (port == null || port !in 1..65535 || address.isBlank() || name.isBlank()) {
            message.value = "EDIT_INVALID"
            return
        }
        val updated = current.copy(
            name = name.trim(),
            address = address.trim(),
            port = port,
            sni = sni.trim().takeIf { it.isNotEmpty() },
            path = path.trim().takeIf { it.isNotEmpty() }
        )
        viewModelScope.launch {
            serverGateway.save(updated)
            editing.value = null
            message.value = "SAVED"
        }
    }

    fun showQr(profile: ServerProfile) {
        qrProfileId.value = profile.id
    }

    fun hideQr() {
        qrProfileId.value = null
    }

    fun exportedLink(profile: ServerProfile): String = LinkParser.toLink(profile)

    fun consumeMessage() {
        message.value = null
    }

    fun clearFailures() {
        failures.value = emptyList()
    }
}
