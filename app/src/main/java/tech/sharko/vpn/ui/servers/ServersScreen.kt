package tech.sharko.vpn.ui.servers

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.chrisbanes.haze.HazeState
import tech.sharko.vpn.ui.components.LocalHazeState
import tech.sharko.vpn.ui.components.hazeBackdrop
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tech.sharko.vpn.R
import tech.sharko.vpn.domain.model.ServerProfile
import tech.sharko.vpn.ui.components.EmptyState
import tech.sharko.vpn.ui.components.GridSearchField
import tech.sharko.vpn.ui.components.ModuleLabel
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.QrCode
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Speed
import tech.sharko.vpn.ui.components.NavChrome
import tech.sharko.vpn.ui.components.SharkoIconButton
import tech.sharko.vpn.ui.components.SharkoOutlineButton
import tech.sharko.vpn.ui.components.StructuralRule
import tech.sharko.vpn.ui.theme.SharkoTheme
import tech.sharko.vpn.ui.matrix.MatrixBackground
import tech.sharko.vpn.ui.matrix.MatrixBurst
import androidx.compose.ui.platform.LocalContext
import tech.sharko.vpn.ui.theme.SharkoType
import tech.sharko.vpn.ui.util.Formatters

@Composable
fun ServersScreen(
    state: ServersUiState,
    onQueryChange: (String) -> Unit,
    onSelect: (ServerProfile) -> Unit,
    onPing: (ServerProfile) -> Unit,
    onPingAll: () -> Unit,
    onImportClipboard: () -> Unit,
    onImportManual: () -> Unit,
    onImportQr: () -> Unit,
    onEdit: (ServerProfile) -> Unit,
    onExportQr: (ServerProfile) -> Unit,
    onDelete: (ServerProfile) -> Unit,
    modifier: Modifier = Modifier,
    matrixEnabled: Boolean = false
) {
    val colors = SharkoTheme.colors
    val hazeState = remember { HazeState() }
    val bursts = remember { mutableStateListOf<MatrixBurst>() }
    val context = LocalContext.current
    val tapVibrator = remember(context) {
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 31) {
                (context.getSystemService(android.content.Context.VIBRATOR_MANAGER_SERVICE)
                    as android.os.VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as android.os.Vibrator
            }
        }.getOrNull()
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .pointerInput(matrixEnabled) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!matrixEnabled) return@awaitEachGesture
                    bursts.removeAll { System.currentTimeMillis() - it.startMillis > 2_000L }
                    if (bursts.size >= 24) bursts.removeAt(0)
                    bursts.add(
                        MatrixBurst(
                            x = down.position.x,
                            y = down.position.y,
                            startMillis = System.currentTimeMillis(),
                            seed = (down.position.x.toInt() * 31 + down.position.y.toInt()) xor 0x2F6A
                        )
                    )
                    tapVibrator?.let { vibe ->
                        runCatching {
                            vibe.vibrate(
                                android.os.VibrationEffect.createOneShot(
                                    32L,
                                    255
                                )
                            )
                        }
                        val hold = awaitLongPressOrCancellation(down.id)
                        if (hold != null) {
                            runCatching {
                                vibe.vibrate(
                                    android.os.VibrationEffect.createWaveform(
                                        longArrayOf(0L, 40L, 60L),
                                        1
                                    )
                                )
                            }
                            waitForUpOrCancellation()
                        }
                        runCatching { vibe.cancel() }
                    }
                }
            }    ) {
        if (matrixEnabled) {
            MatrixBackground(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeBackdrop(hazeState),
                bursts = bursts
            )
        }
        CompositionLocalProvider(LocalHazeState provides hazeState.takeIf { matrixEnabled }) {
            Column(Modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.section_servers).uppercase(),
            style = SharkoType.heroSmall,
            color = colors.ink,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)
        )
        StructuralRule(thickness = 2.dp, color = colors.lineStrong)
        Column(Modifier.padding(20.dp)) {
            GridSearchField(
                value = state.query,
                onValueChange = onQueryChange,
                placeholder = stringResource(R.string.servers_search_hint)
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SharkoOutlineButton(
                    label = stringResource(R.string.servers_import_clipboard),
                    icon = Icons.Rounded.ContentPaste,
                    onClick = onImportClipboard,
                    modifier = Modifier.weight(1f)
                )
                SharkoOutlineButton(
                    label = stringResource(R.string.servers_import_manual),
                    icon = Icons.Rounded.EditNote,
                    onClick = onImportManual,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SharkoOutlineButton(
                    label = stringResource(R.string.servers_import_qr),
                    icon = Icons.Rounded.QrCodeScanner,
                    onClick = onImportQr,
                    modifier = Modifier.weight(1f)
                )
                SharkoOutlineButton(
                    label = stringResource(R.string.servers_ping_all),
                    icon = Icons.Rounded.Speed,
                    onClick = onPingAll,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        StructuralRule(thickness = 2.dp, color = colors.lineStrong)

        if (state.filtered.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.servers_empty_title),
                body = stringResource(R.string.servers_empty_body)
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                itemsIndexed(state.filtered, key = { _, item -> item.id }) { index, profile ->
                    ServerRow(
                        index = index + 1,
                        profile = profile,
                        selected = profile.id == state.selectedId,
                        measuring = state.measuringId == profile.id,
                        onSelect = { onSelect(profile) },
                        onPing = { onPing(profile) },
                        onEdit = { onEdit(profile) },
                        onExportQr = { onExportQr(profile) },
                        onDelete = { onDelete(profile) }
                    )
                    StructuralRule()
                }
            }
        }
    }
}
        }
}

@Composable
private fun ServerRow(
    index: Int,
    profile: ServerProfile,
    selected: Boolean,
    measuring: Boolean,
    onSelect: () -> Unit,
    onPing: () -> Unit,
    onEdit: () -> Unit,
    onExportQr: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = SharkoTheme.colors
    var expanded by remember(profile.id) { mutableStateOf(true) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) colors.surfaceAlt else colors.canvas)
            .clickable(role = Role.RadioButton, onClick = onSelect)
            .semantics { contentDescription = "${profile.name} ${profile.protocol.display}" }
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = String.format("%02d", index),
                style = SharkoType.monoIndex,
                color = if (selected) colors.signal else colors.inkMuted
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "/ ${profile.protocol.display}",
                style = SharkoType.monoIndex,
                color = colors.inkSecondary
            )
            Spacer(Modifier.weight(1f))
            ModuleLabel(text = if (measuring) stringResource(R.string.servers_pinging) else Formatters.latency(profile.latencyMs))
            Spacer(Modifier.width(8.dp))
            val toggleDescription = stringResource(
                if (expanded) R.string.servers_collapse else R.string.servers_expand
            )
            SharkoIconButton(
                icon = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = "${profile.name} $toggleDescription",
                onClick = { expanded = !expanded },
                iconSize = NavChrome.compactIconSize
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(text = profile.name.uppercase(), style = SharkoType.bodyStrong, color = colors.ink)
        if (!expanded) return@Column
        Spacer(Modifier.height(4.dp))
        Text(text = "${profile.endpoint} · ${profile.securityLine}", style = SharkoType.mono, color = colors.inkSecondary)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SharkoOutlineButton(
                label = stringResource(R.string.servers_ping),
                icon = Icons.Rounded.NetworkCheck,
                onClick = onPing,
                modifier = Modifier.weight(1f)
            )
            SharkoOutlineButton(
                label = stringResource(R.string.servers_export),
                icon = Icons.Rounded.QrCode,
                onClick = onExportQr,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SharkoOutlineButton(
                label = stringResource(R.string.servers_edit),
                icon = Icons.Rounded.Edit,
                onClick = onEdit,
                modifier = Modifier.weight(1f)
            )
            SharkoOutlineButton(
                label = stringResource(R.string.servers_delete),
                icon = Icons.Rounded.Delete,
                onClick = onDelete,
                modifier = Modifier.weight(1f)
            )
        }
    
            }
        }

