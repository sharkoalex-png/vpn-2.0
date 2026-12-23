package tech.sharko.vpn.ui.servers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import tech.sharko.vpn.Graph
import tech.sharko.vpn.R
import tech.sharko.vpn.domain.model.AppSettings
import tech.sharko.vpn.domain.model.ServerProfile
import tech.sharko.vpn.ui.util.FileIo

@Composable
fun ServersRoute(initialAction: String? = null, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val viewModel: ServersViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                ServersViewModel(
                    Graph.serverRepository,
                    Graph.settings,
                    Graph.subscriptionRepository,
                    Graph.latencyProbe
                )
            }
        }
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by Graph.settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    var scanning by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<ServerProfile?>(null) }
    var manualEntry by remember { mutableStateOf(false) }

    LaunchedEffect(initialAction) {
        when (initialAction) {
            "clipboard" -> viewModel.importText(FileIo.readClipboard(context).orEmpty())
            "manual" -> manualEntry = true
            "qr" -> scanning = true
        }
    }

    if (scanning) {
        QrScannerScreen(
            onDecoded = { value ->
                viewModel.importText(value)
                scanning = false
            },
            onCancel = { scanning = false },
            modifier = modifier
        )
        return
    }

    ServersScreen(
        state = state,
        onQueryChange = viewModel::setQuery,
        onSelect = viewModel::select,
        onPing = viewModel::measure,
        onPingAll = viewModel::measureAll,
        onImportClipboard = {
            val text = FileIo.readClipboard(context)
            viewModel.importText(text.orEmpty())
        },
        onImportManual = { manualEntry = true },
        onImportQr = { scanning = true },
        onEdit = viewModel::beginEdit,
        onExportQr = viewModel::showQr,
        onDelete = { pendingDelete = it },
        matrixEnabled = settings.matrixBackground,
        modifier = modifier
    )

    if (manualEntry) {
        ImportTextDialog(
            title = stringResource(R.string.servers_import_manual),
            hint = stringResource(R.string.servers_import_manual_hint),
            onDismiss = { manualEntry = false },
            onImport = { text ->
                manualEntry = false
                viewModel.importText(text)
            }
        )
    }

    state.editing?.let { profile ->
        EditServerDialog(
            profile = profile,
            onDismiss = viewModel::cancelEdit,
            onSave = viewModel::saveEdit
        )
    }

    state.qrProfile?.let { profile ->
        QrExportDialog(
            profile = profile,
            link = viewModel.exportedLink(profile),
            onDismiss = viewModel::hideQr,
            onCopy = {
                FileIo.copyToClipboard(context, profile.name, viewModel.exportedLink(profile))
                viewModel.hideQr()
            }
        )
    }

    pendingDelete?.let { profile ->
        DeleteServerDialog(
            profile = profile,
            onDismiss = { pendingDelete = null },
            onConfirm = {
                viewModel.delete(profile)
                pendingDelete = null
            }
        )
    }

    MessageText(state.message)?.let { text ->
        MessageDialog(message = text, onDismiss = viewModel::consumeMessage)
    }
}

@Composable
private fun MessageText(code: String?): String? {
    if (code == null) return null
    return when {
        code.startsWith("IMPORTED:") -> stringResource(
            R.string.message_imported,
            code.substringAfter(':').substringBefore(':').toIntOrNull() ?: 0
        )
        code.startsWith("IMPORTED_PARTIAL:") -> {
            val parts = code.split(':')
            stringResource(
                R.string.message_import_partial,
                parts.getOrNull(1)?.toIntOrNull() ?: 0,
                parts.getOrNull(2)?.toIntOrNull() ?: 0
            )
        }
        code.startsWith("IMPORT_REJECTED:") -> stringResource(
            R.string.message_import_rejected,
            code.substringAfter(':')
        )
        code == "IMPORT_EMPTY" -> stringResource(R.string.message_import_empty)
        code == "SUBSCRIPTION_LOADING" -> stringResource(R.string.subscription_refreshing)
        code.startsWith("SUBSCRIPTION_IMPORTED:") -> stringResource(
            R.string.message_subscription_imported,
            code.substringAfter(':').toIntOrNull() ?: 0
        )
        code.startsWith("SUBSCRIPTION_FAILED:") -> stringResource(
            R.string.subscription_error,
            code.substringAfter(':')
        )
        code.startsWith("PING_OK:") -> stringResource(
            R.string.message_ping_ok,
            code.substringAfter(':').toIntOrNull() ?: 0
        )
        code == "PING_FAILED" -> stringResource(R.string.message_ping_failed)
        code == "PING_ALL_DONE" -> stringResource(R.string.message_ping_all)
        code == "SAVED" -> stringResource(R.string.message_saved)
        code == "DELETED" -> stringResource(R.string.message_deleted)
        code == "EDIT_INVALID" -> stringResource(R.string.message_edit_invalid)
        else -> code
    }
}
