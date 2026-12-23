package tech.sharko.vpn.ui.log

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import tech.sharko.vpn.Graph
import tech.sharko.vpn.domain.model.AppSettings
import tech.sharko.vpn.R
import tech.sharko.vpn.ui.components.SwissDialog
import tech.sharko.vpn.ui.components.SharkoOutlineButton
import tech.sharko.vpn.ui.util.FileIo
import androidx.compose.foundation.layout.Box

@Composable
fun LogRoute(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val viewModel: LogViewModel = viewModel(
        factory = viewModelFactory { initializer { LogViewModel(Graph.logRepository) } }
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by Graph.settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    var confirmingClear by remember { mutableStateOf(false) }
    val exportName = stringResource(R.string.log_export_name)

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        uri?.let { target ->
            scope.launch {
                val text = viewModel.exportText()
                FileIo.writeText(context, target, text)
            }
        }
    }

    LogScreen(
        state = state,
        onLevelChange = viewModel::setLevel,
        onTodayChange = viewModel::setTodayOnly,
        onClear = { confirmingClear = true },
        onExport = { exportLauncher.launch(exportName) },
        matrixEnabled = settings.matrixBackground,
        modifier = modifier
    )

    if (confirmingClear) {
        SwissDialog(
            title = stringResource(R.string.log_clear_title),
            onDismiss = { confirmingClear = false },
            actions = {
                SharkoOutlineButton(
                    label = stringResource(R.string.cancel),
                    icon = Icons.Rounded.Close,
                    onClick = { confirmingClear = false }
                )
                Box(Modifier.weight(1f)) {
                    SharkoOutlineButton(
                        label = stringResource(R.string.log_clear),
                        icon = Icons.Rounded.DeleteSweep,
                        onClick = {
                            viewModel.clear()
                            confirmingClear = false
                        }
                    )
                }
            }
        ) {
            androidx.compose.material3.Text(
                text = stringResource(R.string.log_clear_body),
                style = tech.sharko.vpn.ui.theme.SharkoType.body,
                color = tech.sharko.vpn.ui.theme.SharkoTheme.colors.inkSecondary
            )
        }
    }
}
