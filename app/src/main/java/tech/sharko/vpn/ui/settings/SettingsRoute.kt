package tech.sharko.vpn.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import tech.sharko.vpn.Graph
import tech.sharko.vpn.service.XrayCoreInfo

@Composable
fun SettingsRoute(
    page: String? = null,
    onOpenPage: (String) -> Unit = {},
    onOpenServers: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val viewModel: SettingsViewModel = viewModel(
        factory = viewModelFactory {
            initializer { SettingsViewModel(Graph.settings, XrayCoreInfo()) }
        }
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    when (page) {
        null -> SettingsHubScreen(state = state, onOpenPage = onOpenPage, modifier = modifier)
        SettingsPages.ROUTING -> RoutingScreen(
            state = state,
            matrixEnabled = state.settings.matrixBackground,
            onDomainStrategy = viewModel::setDomainStrategy,
            onOpenSplitTunneling = { onOpenPage(SettingsPages.SPLIT_APPS) },
            onOpenGeoResources = { onOpenPage(SettingsPages.GEO_RESOURCES) },
            onAddRule = viewModel::addRoutingRule,
            onRemoveRule = viewModel::removeRoutingRule,
            modifier = modifier
        )
        SettingsPages.TRAFFIC_RULES, SettingsPages.SPLIT_APPS -> {
            val context = LocalContext.current.applicationContext
            val splitViewModel: SplitTunnelingViewModel = viewModel(
                factory = viewModelFactory {
                    initializer { SplitTunnelingViewModel(context, Graph.settings) }
                }
            )
            val splitState by splitViewModel.uiState.collectAsStateWithLifecycle()
            SplitTunnelingScreen(
                state = splitState,
                matrixEnabled = state.settings.matrixBackground,
                onEnabled = splitViewModel::setEnabled,
                onBypassMode = splitViewModel::setBypassMode,
                onToggleApplication = splitViewModel::toggleApplication,
                modifier = modifier
            )
        }
        SettingsPages.GEO_RESOURCES -> {
            val context = LocalContext.current.applicationContext
            val resourcesViewModel: GeoResourcesViewModel = viewModel(
                factory = viewModelFactory {
                    initializer { GeoResourcesViewModel(context, Graph.geoResources) }
                }
            )
            val resourcesState by resourcesViewModel.uiState.collectAsStateWithLifecycle()
            GeoResourcesScreen(
                state = resourcesState,
                matrixEnabled = state.settings.matrixBackground,
                onRefresh = resourcesViewModel::refresh,
                modifier = modifier
            )
        }
        SettingsPages.TRAFFIC, SettingsPages.APP -> SettingsScreen(
            state = state,
            onDnsPrimary = viewModel::setDnsPrimary,
            onDnsSecondary = viewModel::setDnsSecondary,
            onIpv6 = viewModel::setIpv6,
            onAutoStart = viewModel::setAutoStart,
            onLanguage = viewModel::setLanguage,
            onMode = viewModel::setMode,
            onMatrixBackground = viewModel::setMatrixBackground,
            page = page,
            modifier = modifier
        )
        else -> SettingsInfoScreen(
            page = page,
            onOpenServers = onOpenServers,
            matrixEnabled = state.settings.matrixBackground,
            modifier = modifier
        )
    }
}
