package tech.sharko.vpn.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.provider.Settings
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.LocaleListCompat
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Settings
import tech.sharko.vpn.R
import tech.sharko.vpn.BuildConfig
import tech.sharko.vpn.data.prefs.DeviceHwid
import tech.sharko.vpn.domain.model.AppLanguage
import tech.sharko.vpn.domain.model.ConnectionMode
import tech.sharko.vpn.ui.components.CardDivider
import tech.sharko.vpn.ui.components.FilterChip
import tech.sharko.vpn.ui.components.GridTextField
import tech.sharko.vpn.ui.components.ModuleLabel
import tech.sharko.vpn.ui.components.SectionHeader
import tech.sharko.vpn.ui.components.SharkoCard
import tech.sharko.vpn.ui.components.SharkoOutlineButton
import tech.sharko.vpn.ui.components.SharkoToggle
import tech.sharko.vpn.ui.components.LocalHazeState
import tech.sharko.vpn.ui.components.SwissDialog
import tech.sharko.vpn.ui.components.hazeBackdrop
import tech.sharko.vpn.ui.matrix.MatrixBackground
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.input.pointer.pointerInput
import dev.chrisbanes.haze.HazeState
import tech.sharko.vpn.ui.theme.SharkoTheme
import tech.sharko.vpn.ui.theme.SharkoType

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onDnsPrimary: (String) -> Unit,
    onDnsSecondary: (String) -> Unit,
    onIpv6: (Boolean) -> Unit,
    onAutoStart: (Boolean) -> Unit,
    onLanguage: (AppLanguage) -> Unit,
    onMode: (ConnectionMode) -> Unit,
    onMatrixBackground: (Boolean) -> Unit = {},
    page: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = SharkoTheme.colors
    val context = LocalContext.current
    var showLicenses by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var dnsPrimary by remember(state.settings.dnsPrimary) { mutableStateOf(state.settings.dnsPrimary) }
    var dnsSecondary by remember(state.settings.dnsSecondary) { mutableStateOf(state.settings.dnsSecondary) }

    tech.sharko.vpn.ui.matrix.MatrixRainBox(
        matrixEnabled = state.settings.matrixBackground,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
        Text(
            text = stringResource(
                when (page) {
                    SettingsPages.TRAFFIC -> R.string.settings_traffic
                    SettingsPages.APP -> R.string.settings_app
                    else -> R.string.section_settings
                }
            ).uppercase(),
            style = SharkoType.heroSmall,
            color = colors.ink,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 20.dp)
        )

        if (page == null || page == SettingsPages.TRAFFIC) {
            SectionHeader(index = "01", title = stringResource(R.string.settings_net))
            SharkoCard {
                GridTextField(
                    value = dnsPrimary,
                    onValueChange = { dnsPrimary = it },
                    label = stringResource(R.string.dns_primary)
                )
                Spacer(Modifier.height(12.dp))
                GridTextField(
                    value = dnsSecondary,
                    onValueChange = { dnsSecondary = it },
                    label = stringResource(R.string.dns_secondary)
                )
                Spacer(Modifier.height(14.dp))
                SharkoOutlineButton(
                    label = stringResource(R.string.dns_save),
                    icon = Icons.Rounded.Check,
                    onClick = {
                        onDnsPrimary(dnsPrimary.trim())
                        onDnsSecondary(dnsSecondary.trim())
                    }
                )
                Spacer(Modifier.height(16.dp))
                CardDivider()
                Spacer(Modifier.height(14.dp))
                ToggleRow(
                    title = stringResource(R.string.ipv6_title),
                    subtitle = stringResource(R.string.ipv6_body),
                    checked = state.settings.ipv6Enabled,
                    onCheckedChange = onIpv6
                )
                Spacer(Modifier.height(16.dp))
                CardDivider()
                Spacer(Modifier.height(14.dp))
                ModuleLabel(text = stringResource(R.string.mode_title))
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        label = stringResource(R.string.mode_vpn),
                        selected = state.settings.mode == ConnectionMode.VPN,
                        onClick = { onMode(ConnectionMode.VPN) },
                        contentDescription = stringResource(R.string.mode_vpn)
                    )
                    FilterChip(
                        label = stringResource(R.string.mode_proxy),
                        selected = state.settings.mode == ConnectionMode.PROXY,
                        onClick = { onMode(ConnectionMode.PROXY) },
                        contentDescription = stringResource(R.string.mode_proxy)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (state.settings.mode == ConnectionMode.VPN) {
                        stringResource(R.string.mode_vpn_body)
                    } else {
                        stringResource(R.string.mode_proxy_body)
                    },
                    style = SharkoType.caption,
                    color = colors.inkSecondary
                )
                Spacer(Modifier.height(12.dp))
                CardDivider()
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "${stringResource(R.string.socks_port)}: ${state.settings.socksPort}",
                    style = SharkoType.mono,
                    color = colors.inkSecondary
                )
            }
            if (page == SettingsPages.TRAFFIC) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.settings_traffic_unavailable_features),
                    style = SharkoType.caption,
                    color = colors.inkSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                )
            }
        }

        if (page == null || page == SettingsPages.APP) {
            SectionHeader(index = "02", title = stringResource(R.string.settings_system))
            SharkoCard {
                ToggleRow(
                    title = stringResource(R.string.autostart_title),
                    subtitle = stringResource(R.string.autostart_body),
                    checked = state.settings.autoStart,
                    onCheckedChange = onAutoStart
                )
                Spacer(Modifier.height(16.dp))
                CardDivider()
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.blocking_title),
                    style = SharkoType.bodyStrong,
                    color = colors.ink
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.blocking_body),
                    style = SharkoType.caption,
                    color = colors.inkSecondary
                )
                Spacer(Modifier.height(12.dp))
                SharkoOutlineButton(
                    label = stringResource(R.string.blocking_action),
                    icon = Icons.Rounded.OpenInNew,
                    onClick = {
                        val intent = Intent(Settings.ACTION_VPN_SETTINGS)
                        runCatching { context.startActivity(intent) }
                            .onFailure {
                                runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                            }
                    }
                )
            }

            SectionHeader(index = "03", title = stringResource(R.string.settings_ui))
            SharkoCard {
                ModuleLabel(text = stringResource(R.string.language_title))
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { language ->
                        FilterChip(
                            label = language.id.uppercase(),
                            selected = state.settings.language == language,
                            onClick = {
                                onLanguage(language)
                                AppCompatDelegate.setApplicationLocales(
                                    LocaleListCompat.forLanguageTags(language.id)
                                )
                            },
                            contentDescription = "LANGUAGE ${language.id.uppercase()}"
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                CardDivider()
                Spacer(Modifier.height(14.dp))
                ToggleRow(
                    title = stringResource(R.string.matrix_title),
                    subtitle = stringResource(R.string.matrix_body),
                    checked = state.settings.matrixBackground,
                    onCheckedChange = onMatrixBackground
                )
            }
            if (page == SettingsPages.APP) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.settings_app_unavailable_features),
                    style = SharkoType.caption,
                    color = colors.inkSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                )
            }
        }

        if (page == null) {
            SectionHeader(index = "04", title = stringResource(R.string.settings_docs))
            SharkoCard {
                MonoRow(label = stringResource(R.string.core_version), value = state.coreVersion)
                Spacer(Modifier.height(16.dp))
                SharkoOutlineButton(
                    label = stringResource(R.string.licenses_title),
                    icon = Icons.Rounded.Article,
                    onClick = { showLicenses = true }
                )
                Spacer(Modifier.height(8.dp))
                SharkoOutlineButton(
                    label = stringResource(R.string.privacy_title),
                    icon = Icons.Rounded.PrivacyTip,
                    onClick = { showPrivacy = true }
                )
                Spacer(Modifier.height(16.dp))
                CardDivider()
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.about_body),
                    style = SharkoType.caption,
                    color = colors.inkSecondary
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.footer_bureau),
                    style = SharkoType.monoIndex,
                    color = colors.inkMuted
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
    }

    if (showLicenses) {
        SwissDialog(
            title = stringResource(R.string.licenses_title),
            onDismiss = { showLicenses = false },
            actions = {
                Box(Modifier.weight(1f)) {
                    SharkoOutlineButton(
                        label = stringResource(R.string.close),
                        icon = Icons.Rounded.Close,
                        onClick = { showLicenses = false }
                    )
                }
            }
        ) {
            Text(
                text = stringResource(R.string.licenses_body),
                style = SharkoType.mono,
                color = colors.inkSecondary
            )
        }
    }

    if (showPrivacy) {
        SwissDialog(
            title = stringResource(R.string.privacy_title),
            onDismiss = { showPrivacy = false },
            actions = {
                Box(Modifier.weight(1f)) {
                    SharkoOutlineButton(
                        label = stringResource(R.string.close),
                        icon = Icons.Rounded.Close,
                        onClick = { showPrivacy = false }
                    )
                }
            }
        ) {
            Text(
                text = stringResource(R.string.privacy_body),
                style = SharkoType.body,
                color = colors.inkSecondary
            )
        }
    }
}

object SettingsPages {
    const val URL_SCHEMES = "url-schemes"
    const val TRAFFIC_RULES = "traffic-rules"
    const val ROUTING = "routing"
    const val SPLIT_APPS = "routing-apps"
    const val GEO_RESOURCES = "geo-resources"
    const val SUBSCRIPTIONS = "subscriptions"
    const val TRAFFIC = "traffic"
    const val APP = "app"
}

@Composable
fun SettingsHubScreen(
    state: SettingsUiState,
    onOpenPage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SharkoTheme.colors
    val context = LocalContext.current
    val hwid = remember { DeviceHwid.of(context) }
    val copyHwidDescription = stringResource(R.string.copy_hwid)
    val botShareDescription = stringResource(R.string.bot_share)

    val hazeState = remember { HazeState() }
    val matrixEnabled = state.settings.matrixBackground
    val matrixDensity = androidx.compose.ui.platform.LocalDensity.current
    val matrixConfiguration = androidx.compose.ui.platform.LocalConfiguration.current
    val screenHPx = with(matrixDensity) { matrixConfiguration.screenHeightDp.dp.toPx() }
    val matrixBursts = remember {
        androidx.compose.runtime.mutableStateListOf<tech.sharko.vpn.ui.matrix.MatrixBurst>()
    }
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
    androidx.compose.runtime.LaunchedEffect(matrixEnabled) {
        if (!matrixEnabled) return@LaunchedEffect
        val sweepMillis = 420L
        val stepMillis = 30L
        var elapsed = 0L
        while (elapsed < sweepMillis) {
            matrixBursts.removeAll { System.currentTimeMillis() - it.startMillis > 900L }
            while (matrixBursts.size > 72) matrixBursts.removeAt(0)
            repeat(12) { i ->
                matrixBursts.add(
                    tech.sharko.vpn.ui.matrix.MatrixBurst(
                        x = kotlin.random.Random.nextFloat() * 56f,
                        y = kotlin.random.Random.nextFloat() * screenHPx,
                        startMillis = System.currentTimeMillis(),
                        seed = (elapsed.toInt() * 31 + i * 977) xor 0x2F6A,
                        alpha = 0.7f
                    )
                )
            }
            kotlinx.coroutines.delay(stepMillis)
            elapsed += stepMillis
        }
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .pointerInput(matrixEnabled) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!matrixEnabled) return@awaitEachGesture
                    matrixBursts.removeAll { System.currentTimeMillis() - it.startMillis > 2_000L }
                    if (matrixBursts.size >= 24) matrixBursts.removeAt(0)
                    matrixBursts.add(
                        tech.sharko.vpn.ui.matrix.MatrixBurst(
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
                bursts = matrixBursts
            )
        }
        CompositionLocalProvider(LocalHazeState provides hazeState.takeIf { matrixEnabled }) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
        Text(
            stringResource(R.string.section_settings),
            style = SharkoType.heroSmall,
            color = colors.ink,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 20.dp)
        )

        SharkoCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
            SettingsRow(stringResource(R.string.settings_split_tunneling)) {
                onOpenPage(SettingsPages.TRAFFIC_RULES)
            }
            CardDivider()
            SettingsRow(stringResource(R.string.settings_routing)) {
                onOpenPage(SettingsPages.ROUTING)
            }
        }
        Spacer(Modifier.height(12.dp))

        SharkoCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
            SettingsRow(stringResource(R.string.settings_subscriptions)) {
                onOpenPage(SettingsPages.SUBSCRIPTIONS)
            }
            CardDivider()
            SettingsRow(stringResource(R.string.settings_traffic)) {
                onOpenPage(SettingsPages.TRAFFIC)
            }
            CardDivider()
            SettingsRow(stringResource(R.string.settings_app)) {
                onOpenPage(SettingsPages.APP)
            }
            CardDivider()
            SettingsRow(stringResource(R.string.settings_journal)) {
                onOpenPage("log")
            }
        }
        Spacer(Modifier.height(12.dp))

        SectionHeader(index = "01", title = stringResource(R.string.settings_information))
        SharkoCard {
            InfoRow(
                stringResource(R.string.app_version),
                "ST.V" + BuildConfig.VERSION_NAME.removeSuffix("-debug")
            )
            Spacer(Modifier.height(10.dp))
            CardDivider()
            Spacer(Modifier.height(10.dp))
            InfoRow(stringResource(R.string.core_version), state.coreVersion)
            Spacer(Modifier.height(10.dp))
            CardDivider()
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    ModuleLabel(stringResource(R.string.hwid))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = hwid,
                        style = SharkoType.mono,
                        color = colors.ink
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clickable(role = Role.Button) {
                            val clipboard = context.getSystemService(ClipboardManager::class.java)
                            clipboard?.setPrimaryClip(ClipData.newPlainText("HWID", hwid))
                        }
                        .semantics { contentDescription = copyHwidDescription },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = colors.signal,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        SharkoCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    ModuleLabel(stringResource(R.string.bot_words))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.bot_handle),
                        style = SharkoType.mono,
                        color = colors.ink
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clickable(role = Role.Button) {
                            val shareText = context.getString(R.string.bot_share_text, hwid)
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        android.net.Uri.parse(
                                            "https://t.me/sobaka_zlo_bot?text=" +
                                                java.net.URLEncoder.encode(shareText, "UTF-8")
                                        )
                                    )
                                )
                            }
                        }
                        .semantics { contentDescription = botShareDescription },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Send,
                        contentDescription = null,
                        tint = colors.signal,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        SharkoCreditPlate()
        Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun SettingsInfoScreen(
    page: String,
    onOpenServers: () -> Unit,
    matrixEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val title = when (page) {
        SettingsPages.URL_SCHEMES -> stringResource(R.string.settings_url_schemes)
        SettingsPages.TRAFFIC_RULES -> stringResource(R.string.settings_traffic_rules)
        SettingsPages.ROUTING -> stringResource(R.string.settings_routing)
        else -> stringResource(R.string.settings_subscriptions)
    }
    val details = when (page) {
        SettingsPages.TRAFFIC_RULES -> stringResource(R.string.settings_traffic_rules_unavailable)
        SettingsPages.ROUTING -> stringResource(R.string.settings_routing_current)
        SettingsPages.URL_SCHEMES -> stringResource(R.string.settings_url_schemes_body)
        else -> stringResource(R.string.settings_subscriptions_unavailable)
    }
    tech.sharko.vpn.ui.matrix.MatrixRainBox(matrixEnabled = matrixEnabled, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
        Text(
            title.uppercase(),
            style = SharkoType.heroSmall,
            color = SharkoTheme.colors.ink,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 20.dp)
        )
        SharkoCard {
            Text(
                details,
                style = SharkoType.body,
                color = SharkoTheme.colors.inkSecondary
            )
            if (page == SettingsPages.URL_SCHEMES || page == SettingsPages.SUBSCRIPTIONS) {
                Spacer(Modifier.height(16.dp))
                SharkoOutlineButton(
                    label = stringResource(R.string.manage_configurations),
                    icon = Icons.Rounded.Settings,
                    onClick = onOpenServers
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
    }
}

@Composable
private fun SharkoCreditPlate() {
    SharkoCard {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = "DEVELOPED BY SHARKO.TECH",
                style = SharkoType.mono.copy(fontSize = 12.sp),
                color = NeonGreen,
                modifier = Modifier.blur(4.dp)
            )
            Text(
                text = "DEVELOPED BY SHARKO.TECH",
                style = SharkoType.mono.copy(fontSize = 12.sp),
                color = NeonBright
            )
        }
    }
}

private val NeonGreen = Color(0xFF35C46C)
private val NeonBright = Color(0xFF7BF7B0)

@Composable
private fun SettingsRow(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label.uppercase(), style = SharkoType.monoStrong, color = SharkoTheme.colors.ink)
        Spacer(Modifier.weight(1f))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = SharkoTheme.colors.signal,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = SharkoTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title.uppercase(), style = SharkoType.bodyStrong, color = colors.ink)
            Spacer(Modifier.height(4.dp))
            Text(text = subtitle, style = SharkoType.caption, color = colors.inkSecondary)
        }
        Spacer(Modifier.width(16.dp))
        SharkoToggle(
            checked = checked,
            onCheckedChange = onCheckedChange,
            contentDescription = "$title ${if (checked) "ON" else "OFF"}"
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text = label.uppercase(), style = SharkoType.monoIndex, color = SharkoTheme.colors.inkMuted)
        Spacer(Modifier.weight(1f))
        Text(text = value.uppercase(), style = SharkoType.mono, color = SharkoTheme.colors.ink)
    }
}

@Composable
private fun MonoRow(label: String, value: String) = InfoRow(label, value)
