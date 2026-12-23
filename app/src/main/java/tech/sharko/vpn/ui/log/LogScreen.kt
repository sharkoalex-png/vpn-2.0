package tech.sharko.vpn.ui.log

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.chrisbanes.haze.HazeState
import tech.sharko.vpn.ui.components.LocalHazeState
import tech.sharko.vpn.ui.components.hazeBackdrop
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileDownload
import tech.sharko.vpn.R
import tech.sharko.vpn.domain.model.LogLevel
import tech.sharko.vpn.domain.model.LogRecord
import tech.sharko.vpn.ui.components.EmptyState
import tech.sharko.vpn.ui.components.FilterChip
import tech.sharko.vpn.ui.components.SharkoOutlineButton
import tech.sharko.vpn.ui.components.StructuralRule
import tech.sharko.vpn.ui.theme.SharkoTheme
import tech.sharko.vpn.ui.matrix.MatrixBackground
import tech.sharko.vpn.ui.matrix.MatrixBurst
import androidx.compose.ui.platform.LocalContext
import tech.sharko.vpn.ui.theme.SharkoType
import tech.sharko.vpn.ui.util.Formatters

@Composable
fun LogScreen(
    state: LogUiState,
    onLevelChange: (LogLevel?) -> Unit,
    onTodayChange: (Boolean) -> Unit,
    onClear: () -> Unit,
    onExport: () -> Unit,
    modifier: Modifier = Modifier,
    matrixEnabled: Boolean = false
) {
    val colors = SharkoTheme.colors
    val filtered = state.filtered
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
            text = stringResource(R.string.section_log).uppercase(),
            style = SharkoType.heroSmall,
            color = colors.ink,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)
        )
        StructuralRule(thickness = 2.dp, color = colors.lineStrong)
        Column(Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    label = stringResource(R.string.log_filter_all),
                    selected = state.level == null,
                    onClick = { onLevelChange(null) },
                    contentDescription = stringResource(R.string.log_filter_all)
                )
                LogLevel.entries.forEach { level ->
                    FilterChip(
                        label = level.name,
                        selected = state.level == level,
                        onClick = { onLevelChange(level) },
                        contentDescription = level.name
                    )
                }
                FilterChip(
                    label = stringResource(R.string.log_today),
                    selected = state.todayOnly,
                    onClick = { onTodayChange(!state.todayOnly) },
                    contentDescription = stringResource(R.string.log_today)
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SharkoOutlineButton(
                    label = stringResource(R.string.log_export),
                    icon = Icons.Rounded.FileDownload,
                    onClick = onExport,
                    modifier = Modifier.weight(1f)
                )
                SharkoOutlineButton(
                    label = stringResource(R.string.log_clear),
                    icon = Icons.Rounded.DeleteSweep,
                    onClick = onClear,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        StructuralRule(thickness = 2.dp, color = colors.lineStrong)
        if (filtered.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.log_empty_title),
                body = stringResource(R.string.log_empty_body)
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(filtered, key = { it.id }) { record ->
                    LogRow(record)
                    StructuralRule()
                }
            }
        }
    }
}
        }
}

@Composable
private fun LogRow(record: LogRecord) {
    val colors = SharkoTheme.colors
    val levelColor = when (record.level) {
        LogLevel.INFO -> colors.inkSecondary
        LogLevel.WARN -> colors.signal
        LogLevel.ERROR -> colors.signal
    }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = Formatters.timestamp(record.timestamp),
                style = SharkoType.monoIndex,
                color = colors.inkMuted
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = record.level.name,
                style = SharkoType.monoIndex,
                color = levelColor
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = record.code,
                style = SharkoType.monoIndex,
                color = colors.ink
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = record.message,
            style = SharkoType.mono,
            color = colors.inkSecondary
        )
    }
}
