package tech.sharko.vpn.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay
import androidx.compose.ui.res.stringResource
import tech.sharko.vpn.R
import tech.sharko.vpn.domain.model.ConnectionPhase
import tech.sharko.vpn.domain.model.ServerProfile
import tech.sharko.vpn.domain.model.SubscriptionInfo
import tech.sharko.vpn.ui.components.CardDivider
import tech.sharko.vpn.ui.components.CardShape
import tech.sharko.vpn.ui.components.ModuleLabel
import tech.sharko.vpn.ui.components.NavChrome
import tech.sharko.vpn.ui.components.SharkoIconButton
import tech.sharko.vpn.ui.components.navContainer
import tech.sharko.vpn.ui.components.navSurface
import tech.sharko.vpn.ui.components.PillShape
import tech.sharko.vpn.ui.components.SectionHeader
import tech.sharko.vpn.ui.components.SharkoCard
import tech.sharko.vpn.ui.components.SharkoMonogram
import tech.sharko.vpn.ui.components.SmallCardShape
import tech.sharko.vpn.ui.components.StatusDot
import tech.sharko.vpn.ui.components.LocalHazeState
import tech.sharko.vpn.ui.components.SwissDialog
import tech.sharko.vpn.ui.components.hazeBackdrop
import tech.sharko.vpn.ui.matrix.MatrixBackground
import tech.sharko.vpn.ui.matrix.MatrixBurst
import tech.sharko.vpn.ui.theme.SharkoTheme
import tech.sharko.vpn.ui.theme.SharkoType
import tech.sharko.vpn.ui.util.Formatters

@Composable
fun HomeScreen(
    state: HomeUiState,
    onToggle: () -> Unit,
    onChangeNode: () -> Unit,
    onSelectServer: (ServerProfile) -> Unit = {},
    onRefreshSubscription: () -> Unit = {},
    onImportClipboard: () -> Unit = {},
    onImportManual: () -> Unit = {},
    onImportQr: () -> Unit = {},
    onOpenLog: () -> Unit = {},
    onDismissSubscriptionMessage: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = SharkoTheme.colors
    val status = state.status
    var addMenuExpanded by remember { mutableStateOf(false) }
    var moreMenuExpanded by remember { mutableStateOf(false) }
    var configurationsExpanded by remember { mutableStateOf(false) }
    var errorExpanded by remember { mutableStateOf(true) }
    var paramsVisible by remember { mutableStateOf(false) }
    val now by produceState(initialValue = System.currentTimeMillis(), status.connectedAt) {
        while (true) {
            value = System.currentTimeMillis()
            delay(500)
        }
    }
    val powerDescription = stringResource(
        if (status.isConnected) R.string.disconnect else R.string.connect
    )

    val hazeState = remember { HazeState() }
    val matrixEnabled = state.settings.matrixBackground
    val matrixBursts = remember { mutableStateListOf<MatrixBurst>() }
    val appContext = androidx.compose.ui.platform.LocalContext.current
    val hwidSeed = remember(appContext) {
        tech.sharko.vpn.data.prefs.DeviceHwid.of(appContext).hashCode()
    }
    var updateAvailable by remember {
        mutableStateOf<tech.sharko.vpn.data.net.AppUpdate?>(null)
    }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        val latest = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            tech.sharko.vpn.data.net.AppUpdateChecker().fetchLatest()
        }
        val current = tech.sharko.vpn.BuildConfig.VERSION_NAME.removeSuffix("-debug")
        updateAvailable = latest?.takeIf { it.version.isNotBlank() && it.version != current }
    }
    val vibrator = remember(appContext) {
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 31) {
                (appContext.getSystemService(android.content.Context.VIBRATOR_MANAGER_SERVICE)
                    as android.os.VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(android.content.Context.VIBRATOR_SERVICE) as android.os.Vibrator
            }
        }.getOrNull()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .pointerInput(matrixEnabled) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!matrixEnabled) return@awaitEachGesture
                    matrixBursts.removeAll { System.currentTimeMillis() - it.startMillis > 2_000L }
                    if (matrixBursts.size >= 8) matrixBursts.removeAt(0)
                    matrixBursts.add(
                        MatrixBurst(
                            x = down.position.x,
                            y = down.position.y,
                            startMillis = System.currentTimeMillis(),
                            seed = (down.position.x.toInt() * 31 + down.position.y.toInt()) xor 0x2F6A
                        )
                    )
                    vibrator?.let { vibe ->
                        runCatching {
                            vibe.vibrate(
                                android.os.VibrationEffect.createOneShot(
                                    18L,
                                    android.os.VibrationEffect.DEFAULT_AMPLITUDE
                                )
                            )
                        }
                        var holdStarted = false
                        while (true) {
                            val event = awaitPointerEvent(50L)
                            if (event != null && event.changes.all { !it.pressed }) break
                            if (!holdStarted &&
                                android.os.SystemClock.uptimeMillis() - down.uptimeMillis >= 180L
                            ) {
                                holdStarted = true
                                runCatching {
                                    vibe.vibrate(
                                        android.os.VibrationEffect.createWaveform(
                                            longArrayOf(0L, 40L, 60L),
                                            1
                                        )
                                    )
                                }
                            }
                        }
                        runCatching { vibe.cancel() }
                    }
                }
            }
    ) {
        if (matrixEnabled) {
            MatrixBackground(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeBackdrop(hazeState),
                bursts = matrixBursts,
                seed = hwidSeed,
                botWords = state.subscription?.botWords ?: emptyList()
            )
        }
        CompositionLocalProvider(
            LocalHazeState provides hazeState.takeIf { matrixEnabled }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SharkoMonogram(
                        size = 44.dp,
                        frameWidth = 1.dp,
                        contentDescription = stringResource(R.string.logo_content_description)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.brand_name), style = SharkoType.heroSmall, color = colors.ink)
                        Text(
                            stringResource(R.string.automation_bureau),
                            style = SharkoType.navLabel,
                            color = Color.White
                        )
                        Text(
                            stringResource(R.string.slogan),
                            style = SharkoType.navLabel,
                            color = Color(0xFFE53935)
                        )
                    }
                    Box {
                        HeaderAction(
                            icon = Icons.Rounded.Add,
                            description = stringResource(R.string.add_configuration),
                            onClick = { addMenuExpanded = true }
                        )
                        DropdownMenu(
                            expanded = addMenuExpanded,
                            onDismissRequest = { addMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.servers_import_clipboard)) },
                                onClick = {
                                    addMenuExpanded = false
                                    onImportClipboard()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.servers_import_manual)) },
                                onClick = {
                                    addMenuExpanded = false
                                    onImportManual()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.servers_import_qr)) },
                                onClick = {
                                    addMenuExpanded = false
                                    onImportQr()
                                }
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Box {
                        HeaderAction(
                            icon = Icons.Rounded.MoreVert,
                            description = stringResource(R.string.more_actions),
                            onClick = { moreMenuExpanded = true }
                        )
                        DropdownMenu(
                            expanded = moreMenuExpanded,
                            onDismissRequest = { moreMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.nav_log)) },
                                onClick = {
                                    moreMenuExpanded = false
                                    onOpenLog()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.manage_configurations)) },
                                onClick = {
                                    moreMenuExpanded = false
                                    onChangeNode()
                                }
                            )
                        }
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = updateAvailable != null,
                    enter = androidx.compose.animation.slideInVertically(
                        animationSpec = androidx.compose.animation.core.tween(320)
                    ) { fullHeight -> -fullHeight } +
                        androidx.compose.animation.fadeIn(
                            androidx.compose.animation.core.tween(240)
                        )
                ) {
                    updateAvailable?.let { update ->
                        SharkoCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.update_available),
                                        style = SharkoType.navLabel,
                                        color = colors.signal
                                    )
                                    Text(
                                        text = "st_V" + update.version,
                                        style = SharkoType.monoIndex,
                                        color = colors.inkSecondary
                                    )
                                }
                                HeaderAction(
                                    icon = Icons.Rounded.Refresh,
                                    description = stringResource(R.string.update_button),
                                    onClick = {
                                        runCatching {
                                            appContext.startActivity(
                                                android.content.Intent(
                                                    android.content.Intent.ACTION_VIEW,
                                                    android.net.Uri.parse(update.apkUrl)
                                                )
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    ModuleLabel(stringResource(R.string.telemetry_session))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        Formatters.sessionDuration(status.elapsedSeconds(now)),
                        style = SharkoType.monoLarge.copy(fontSize = 30.sp),
                        color = colors.ink
                    )
                    Spacer(Modifier.height(10.dp))
                    NeonPowerButton(
                        connected = status.isConnected,
                        connecting = status.phase == ConnectionPhase.CONNECTING ||
                            status.phase == ConnectionPhase.DISCONNECTING,
                        enabled = !status.isBusy && state.hasServers,
                        description = powerDescription,
                        onClick = onToggle
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = NavChrome.minHeight)
                            .navSurface(container = navContainer())
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = statusBadgeText(status.phase),
                            style = SharkoType.navLabel,
                            color = when (status.phase) {
                                ConnectionPhase.CONNECTED -> colors.success
                                ConnectionPhase.ERROR -> colors.signal
                                ConnectionPhase.CONNECTING, ConnectionPhase.DISCONNECTING -> colors.ink
                                ConnectionPhase.DISCONNECTED -> colors.inkSecondary
                            }
                        )
                    }
                    if (status.phase == ConnectionPhase.ERROR && status.message != null) {
                        Spacer(Modifier.height(12.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(SmallCardShape)
                                .background(colors.card)
                                .border(1.dp, colors.signal, SmallCardShape)
                                .clickable(role = Role.Button) { errorExpanded = !errorExpanded }
                                .padding(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StatusDot(colors.signal, size = 8.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.status_error),
                                    style = SharkoType.navLabel,
                                    color = colors.signal,
                                    modifier = Modifier.weight(1f)
                                )
                                Text("⌄", style = SharkoType.navLabel, color = colors.signal)
                            }
                            if (errorExpanded) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = status.message,
                                    style = SharkoType.navLabel,
                                    color = colors.inkSecondary
                                )
                            }
                        }
                    }
                }

                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Box {
                        SharkoCard(
                            shape = SmallCardShape,
                            modifier = Modifier.clickable(role = Role.Button) { configurationsExpanded = true }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    ModuleLabel(stringResource(R.string.configurations))
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        state.selectedServer?.name?.uppercase()
                                            ?: stringResource(R.string.no_node_title),
                                        style = SharkoType.navLabel,
                                        color = colors.ink
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = stringResource(R.string.manage_configurations),
                                    tint = colors.inkSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = configurationsExpanded,
                            onDismissRequest = { configurationsExpanded = false }
                        ) {
                            state.servers.forEach { server ->
                                DropdownMenuItem(
                                    text = { Text(server.name) },
                                    onClick = {
                                        configurationsExpanded = false
                                        onSelectServer(server)
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.manage_configurations)) },
                                onClick = {
                                    configurationsExpanded = false
                                    onChangeNode()
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    SubscriptionCard(
                        subscription = state.subscription,
                        selected = state.selectedServer,
                        refreshing = state.refreshingSubscription,
                        message = state.subscriptionMessage,
                        onRefresh = onRefreshSubscription,
                        onOpenParams = { paramsVisible = true },
                        onDismissMessage = onDismissSubscriptionMessage
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }

    if (paramsVisible) {
        ServerParamsDialog(
            profile = state.selectedServer,
            onDismiss = { paramsVisible = false }
        )
    }
}

@Composable
private fun SubscriptionCard(
    subscription: SubscriptionInfo?,
    selected: ServerProfile?,
    refreshing: Boolean,
    message: String?,
    onRefresh: () -> Unit,
    onOpenParams: () -> Unit,
    onDismissMessage: () -> Unit
) {
    val colors = SharkoTheme.colors
    SharkoCard(shape = CardShape) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    subscription?.title ?: stringResource(R.string.subscription_absent),
                    style = SharkoType.navLabel,
                    color = colors.ink
                )
                if (refreshing) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.subscription_refreshing),
                        style = SharkoType.navLabel,
                        color = colors.inkMuted
                    )
                }
            }
            HeaderAction(
                icon = Icons.Rounded.Refresh,
                description = stringResource(R.string.subscription_refresh),
                onClick = onRefresh
            )
            Spacer(Modifier.width(8.dp))
            HeaderAction(
                icon = Icons.Rounded.ChevronRight,
                description = stringResource(R.string.config_params_title),
                onClick = onOpenParams
            )
        }

        val userInfo = subscription?.userInfo
        val used = userInfo?.usedBytes ?: 0L
        val total = userInfo?.totalBytes ?: 0L
        val ratio = if (total > 0L) (used.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
        val trafficLabel = if (total > 0L) {
            "${Formatters.traffic(used)} / ${Formatters.traffic(total)}"
        } else {
            "${Formatters.traffic(used)} / ${stringResource(R.string.traffic_unlimited)}"
        }
        Spacer(Modifier.height(14.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(PillShape)
                .background(colors.surfaceAlt)
        ) {
            if (ratio > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio)
                        .height(4.dp)
                        .clip(PillShape)
                        .background(colors.signal.copy(alpha = 0.45f))
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = trafficLabel,
                style = SharkoType.navLabel,
                color = colors.ink,
                modifier = Modifier.weight(1f)
            )
            if (subscription != null) {
                Text(
                    text = stringResource(R.string.subscription_nodes, subscription.nodeCount),
                    style = SharkoType.navLabel,
                    color = colors.inkMuted
                )
            }
        }

        subscription?.announce?.takeIf { it.isNotBlank() }?.let { announce ->
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.Top) {
                Spacer(Modifier.height(6.dp))
                StatusDot(colors.success, size = 8.dp, modifier = Modifier.padding(top = 5.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = announce,
                    style = SharkoType.navLabel,
                    color = colors.inkSecondary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .basicMarquee(iterations = Int.MAX_VALUE)
                )
            }
        }

        subscription?.updatedAt?.let { updatedAt ->
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = colors.inkMuted,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.subscription_updated, Formatters.timestamp(updatedAt)),
                    style = SharkoType.navLabel,
                    color = colors.inkMuted
                )
            }
        }

        subscription?.userInfo?.expireAtMillis?.let { expiresAt ->
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.subscription_expires, Formatters.timestamp(expiresAt)),
                style = SharkoType.navLabel,
                color = colors.inkMuted
            )
        }

        message?.takeIf { it.startsWith("SUBSCRIPTION_FAILED") }?.let { code ->
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = subscriptionMessageText(code),
                    style = SharkoType.navLabel,
                    color = if (code.startsWith("SUBSCRIPTION_FAILED")) colors.signal else colors.inkMuted,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "×",
                    style = SharkoType.navLabel,
                    color = colors.inkSecondary,
                    modifier = Modifier
                        .clickable(role = Role.Button) { onDismissMessage() }
                        .padding(start = 12.dp)
                )
            }
        }

    }
}

@Composable
private fun ServerParamsDialog(profile: ServerProfile?, onDismiss: () -> Unit) {
    val colors = SharkoTheme.colors
    SwissDialog(
        title = stringResource(R.string.config_params_title),
        onDismiss = onDismiss,
        actions = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NeonDownButton(
                    description = stringResource(R.string.close),
                    onClick = onDismiss
                )
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    tech.sharko.vpn.ui.components.SharkoPrimaryButton(
                        label = stringResource(R.string.close),
                        onClick = onDismiss
                    )
                }
            }
        }
    ) {
        if (profile == null) {
            Text(
                text = stringResource(R.string.no_node_title),
                style = SharkoType.mono,
                color = colors.inkSecondary
            )
        } else {
            ParamRow(stringResource(R.string.field_address), profile.address)
            ParamRow(stringResource(R.string.field_port), profile.port.toString())
            ParamRow(stringResource(R.string.field_id), profile.identifier.orEmpty())
            ParamRow(stringResource(R.string.field_flow), profile.flow ?: "—")
            ParamRow(stringResource(R.string.field_transport), profile.transportLabel)
            ParamRow(stringResource(R.string.field_security), profile.securityLabel)
            ParamRow(stringResource(R.string.field_sni), profile.sni ?: "—")
            ParamRow(stringResource(R.string.field_fingerprint), profile.fingerprint ?: "—")
            ParamRow(
                stringResource(R.string.field_alpn),
                profile.alpn.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "—"
            )
        }
    }
}

@Composable
private fun ParamRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label.uppercase(),
            style = SharkoType.monoIndex,
            color = SharkoTheme.colors.inkMuted,
            modifier = Modifier.width(96.dp)
        )
        Text(
            text = value,
            style = SharkoType.mono,
            color = SharkoTheme.colors.ink
        )
    }
}

@Composable
private fun statusBadgeText(phase: ConnectionPhase): String = when (phase) {
    ConnectionPhase.CONNECTED -> stringResource(R.string.badge_connected)
    ConnectionPhase.CONNECTING -> stringResource(R.string.badge_connecting)
    ConnectionPhase.DISCONNECTING -> stringResource(R.string.badge_disconnecting)
    ConnectionPhase.ERROR -> stringResource(R.string.badge_error)
    ConnectionPhase.DISCONNECTED -> stringResource(R.string.badge_disconnected)
}

@Composable
private fun subscriptionMessageText(code: String): String = when {
    code.startsWith("SUBSCRIPTION_FAILED:") -> stringResource(
        R.string.subscription_error,
        code.substringAfter(':')
    )
    else -> code
}

@Composable
private fun NeonPowerButton(
    connected: Boolean,
    connecting: Boolean,
    enabled: Boolean,
    description: String,
    onClick: () -> Unit
) {
    val pulse = if (connecting) {
        rememberInfiniteTransition(label = "power-pulse").animateFloat(
            initialValue = 0.5f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900),
                repeatMode = RepeatMode.Reverse
            ),
            label = "power-pulse"
        ).value
    } else {
        1f
    }
    val glow = when {
        connected -> Color(0xFF0099FF)
        connecting -> Color(0xFF00B4FF)
        else -> Color(0xFF4A5568)
    }
    val ring = when {
        connected -> listOf(Color(0xFF0099FF), Color(0xFF00B4FF), Color(0xFF0099FF))
        connecting -> listOf(Color(0xFF0088FF), Color(0xFF00B4FF), Color(0xFF0088FF))
        else -> listOf(Color(0xFF4A5568), Color(0xFF64748B), Color(0xFF4A5568))
    }
    val iconColor = if (connected || connecting) Color(0xFF0099FF) else Color(0xFF64748B)

    val breath by rememberInfiniteTransition(label = "power-breath").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "power-breath"
    )
    val glowStrength by animateFloatAsState(
        targetValue = if (connected) 1f else 0f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "power-glow"
    )
    val neon = Color(0xFF0099FF)
    val neonBright = Color(0xFF00B4FF)

    Box(
        modifier = Modifier
            .size(124.dp)
            .drawBehind {
                if (glowStrength <= 0.01f) return@drawBehind
                val center = Offset(size.width / 2f, size.height / 2f)
                val ring = size.minDimension / 2f * 0.47f
                val radiusPulse = 0.94f + 0.12f * breath
                val alphaPulse = glowStrength * (0.55f + 0.35f * breath)
                val halo = ring * radiusPulse

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            neonBright.copy(alpha = 0.42f * alphaPulse),
                            neon.copy(alpha = 0.18f * alphaPulse),
                            Color.Transparent
                        ),
                        center = center,
                        radius = halo * 1.35f
                    ),
                    radius = halo * 1.35f,
                    center = center
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            neonBright.copy(alpha = 0.30f * alphaPulse),
                            neon.copy(alpha = 0.12f * alphaPulse),
                            Color.Transparent
                        ),
                        center = center,
                        radius = halo * 1.75f
                    ),
                    radius = halo * 1.75f,
                    center = center
                )
                drawCircle(
                    color = neonBright.copy(alpha = 0.22f * alphaPulse),
                    radius = halo * 1.02f,
                    center = center,
                    style = Stroke(width = 7.dp.toPx() * (0.8f + 0.4f * breath))
                )
                drawCircle(
                    color = neon.copy(alpha = 0.16f * alphaPulse),
                    radius = halo * 1.14f,
                    center = center,
                    style = Stroke(width = 12.dp.toPx() * (0.85f + 0.3f * breath))
                )
            }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f
            val glowStrength = if (connecting) pulse else 1f

            drawCircle(
                color = glow.copy(alpha = 0.20f * glowStrength),
                radius = radius * 0.44f,
                center = center,
                style = Stroke(width = radius * 0.22f)
            )
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color(0xFF4A4F55),
                        Color(0xFF121417),
                        Color(0xFF2C3035),
                        Color(0xFF4A4F55)
                    ),
                    center = center
                ),
                radius = radius * 0.43f,
                center = center
            )
            drawCircle(
                brush = Brush.sweepGradient(ring, center = center),
                radius = radius * 0.47f,
                center = center,
                style = Stroke(width = radius * 0.07f)
            )
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(Color(0xFF555B62), Color(0xFF17191C), Color(0xFF383D43)),
                    center = center
                ),
                radius = radius * 0.37f,
                center = center
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF181A1D), Color(0xFF08090A)),
                    center = center,
                    radius = radius * 0.38f
                ),
                radius = radius * 0.36f,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = radius * 0.36f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
        }
        Icon(
            imageVector = Icons.Rounded.PowerSettingsNew,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(44.dp)
        )
    }
}

@Composable
private fun HeaderAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit
) {
    SharkoIconButton(
        icon = icon,
        contentDescription = description,
        onClick = onClick
    )
}

@Composable
private fun NeonDownButton(
    description: String,
    onClick: () -> Unit
) {
    val neon = Color(0xFF00B4FF)
    val neonRing = listOf(Color(0xFF0099FF), Color(0xFF00B4FF), Color(0xFF0099FF))
    Box(
        modifier = Modifier
            .size(52.dp)
            .drawBehind {
                val center = Offset(size.width / 2f, size.height / 2f)
                val halo = size.minDimension / 2f * 0.60f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(neon.copy(alpha = 0.22f), Color.Transparent),
                        center = center,
                        radius = halo
                    ),
                    radius = halo,
                    center = center
                )
            }
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(Color(0xFF4A4F55), Color(0xFF121417), Color(0xFF2C3035), Color(0xFF4A4F55)),
                    center = center
                ),
                radius = radius * 0.96f,
                center = center
            )
            drawCircle(
                brush = Brush.sweepGradient(neonRing, center = center),
                radius = radius * 0.96f,
                center = center,
                style = Stroke(width = radius * 0.07f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF181A1D), Color(0xFF08090A)),
                    center = center,
                    radius = radius * 0.80f
                ),
                radius = radius * 0.78f,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = radius * 0.78f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
        }
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = neon,
            modifier = Modifier.size(24.dp)
        )
    }
}
