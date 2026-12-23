package tech.sharko.vpn.ui.settings

import android.content.Context
import android.content.pm.PackageManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import tech.sharko.vpn.R
import tech.sharko.vpn.data.repo.GeoResourcesRepository
import tech.sharko.vpn.data.repo.GeoResourcesState
import tech.sharko.vpn.domain.model.AppSettings
import tech.sharko.vpn.domain.port.SettingsGateway

data class InstalledApplication(
    val packageName: String,
    val label: String
)

data class SplitTunnelingUiState(
    val settings: AppSettings = AppSettings(),
    val applications: List<InstalledApplication> = emptyList(),
    val isLoading: Boolean = true,
    val loadError: String? = null
)

class SplitTunnelingViewModel(
    private val context: Context,
    private val settingsGateway: SettingsGateway
) : ViewModel() {

    private val applications = MutableStateFlow<List<InstalledApplication>>(emptyList())
    private val isLoading = MutableStateFlow(true)
    private val loadError = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SplitTunnelingUiState> = combine(
        settingsGateway.settings,
        applications,
        isLoading,
        loadError
    ) { settings, installed, loading, error ->
        SplitTunnelingUiState(settings, installed, loading, error)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        SplitTunnelingUiState()
    )

    init {
        loadApplications()
    }

    fun loadApplications() {
        viewModelScope.launch {
            isLoading.value = true
            loadError.value = null
            try {
                applications.value = withContext(Dispatchers.IO) {
                    context.packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
                        .asSequence()
                        .filter { it.packageName != context.packageName }
                        .filter { context.packageManager.getLaunchIntentForPackage(it.packageName) != null }
                        .map { info ->
                            InstalledApplication(
                                packageName = info.packageName,
                                label = info.loadLabel(context.packageManager).toString()
                            )
                        }
                        .sortedBy { it.label.lowercase() }
                        .toList()
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                loadError.value = error.message ?: context.getString(R.string.applications_load_failed)
            } finally {
                isLoading.value = false
            }
        }
    }

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsGateway.setSplitTunnelingEnabled(enabled) }
    }

    fun setBypassMode(enabled: Boolean) {
        viewModelScope.launch { settingsGateway.setSplitBypassMode(enabled) }
    }

    fun toggleApplication(packageName: String) {
        viewModelScope.launch {
            val selected = settingsGateway.current().selectedApplications.toMutableSet()
            if (!selected.add(packageName)) selected.remove(packageName)
            settingsGateway.setSelectedApplications(selected)
        }
    }
}

class GeoResourcesViewModel(
    private val context: Context,
    private val repository: GeoResourcesRepository
) : ViewModel() {
    private val refreshing = MutableStateFlow(false)
    private val refreshError = MutableStateFlow<String?>(null)

    val uiState: StateFlow<GeoResourcesUiState> = combine(
        repository.state,
        refreshing,
        refreshError
    ) { resources, isRefreshing, error ->
        GeoResourcesUiState(resources, isRefreshing, error)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        GeoResourcesUiState(repository.state.value)
    )

    fun refresh() {
        viewModelScope.launch {
            refreshing.value = true
            refreshError.value = null
            try {
                repository.refresh()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                refreshError.value = error.message ?: context.getString(R.string.geo_update_failed)
            } finally {
                refreshing.value = false
            }
        }
    }
}

data class GeoResourcesUiState(
    val resources: GeoResourcesState,
    val isRefreshing: Boolean = false,
    val refreshError: String? = null
)
