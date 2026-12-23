package tech.sharko.vpn.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import tech.sharko.vpn.Graph
import tech.sharko.vpn.domain.port.ConnectionCommands

@Composable
fun HomeRoute(
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onOpenServers: () -> Unit,
    onImportClipboard: () -> Unit,
    onImportManual: () -> Unit,
    onImportQr: () -> Unit,
    onOpenLog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val commands = remember(onConnect, onDisconnect) {
        object : ConnectionCommands {
            override fun connect() = onConnect()

            override fun disconnect() = onDisconnect()
        }
    }
    val viewModel: HomeViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                HomeViewModel(
                    Graph.settings,
                    Graph.serverRepository,
                    Graph.subscriptionRepository,
                    commands,
                    latencyProbe = Graph.latencyProbe
                )
            }
        }
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    HomeScreen(
        state = state,
        onToggle = viewModel::toggleConnection,
        onChangeNode = onOpenServers,
        onSelectServer = viewModel::selectServer,
        onRefreshSubscription = viewModel::refreshSubscription,
        onImportClipboard = onImportClipboard,
        onImportManual = onImportManual,
        onImportQr = onImportQr,
        onOpenLog = onOpenLog,
        onDismissSubscriptionMessage = viewModel::consumeSubscriptionMessage,
        modifier = modifier
    )
}
