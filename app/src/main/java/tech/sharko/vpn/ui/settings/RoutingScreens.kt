package tech.sharko.vpn.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import tech.sharko.vpn.ui.components.CardDivider
import tech.sharko.vpn.ui.components.SharkoCard
import tech.sharko.vpn.ui.components.SharkoIconButton
import tech.sharko.vpn.ui.components.PillShape
import tech.sharko.vpn.R
import tech.sharko.vpn.data.repo.GeoAssetStatus
import tech.sharko.vpn.domain.model.DomainStrategy
import tech.sharko.vpn.domain.model.RoutingOutbound
import tech.sharko.vpn.domain.model.RoutingRule
import tech.sharko.vpn.ui.components.GridTextField
import tech.sharko.vpn.ui.components.ModuleLabel
import tech.sharko.vpn.ui.components.SectionHeader
import tech.sharko.vpn.ui.components.SharkoOutlineButton
import tech.sharko.vpn.ui.components.StructuralRule
import tech.sharko.vpn.ui.components.SwissDialog
import tech.sharko.vpn.ui.components.sharkoClickable
import tech.sharko.vpn.ui.theme.SharkoTheme
import tech.sharko.vpn.ui.theme.SharkoType
import java.text.DateFormat
import java.util.Date

@Composable
fun RoutingScreen(
    state: SettingsUiState,
    onDomainStrategy: (DomainStrategy) -> Unit,
    onOpenSplitTunneling: () -> Unit,
    onOpenGeoResources: () -> Unit,
    onAddRule: (RoutingRule) -> Unit,
    onRemoveRule: (RoutingRule) -> Unit,
    matrixEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = SharkoTheme.colors
    var showAddRule by remember { mutableStateOf(false) }
    tech.sharko.vpn.ui.matrix.MatrixRainBox(matrixEnabled = matrixEnabled, modifier = modifier) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ScreenTitle(title = androidx.compose.ui.res.stringResource(R.string.settings_routing))
        SharkoCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp), modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            SettingsLink(
                label = androidx.compose.ui.res.stringResource(R.string.split_apps_title),
                onClick = onOpenSplitTunneling
            )
            CardDivider()
            SettingsLink(
                label = androidx.compose.ui.res.stringResource(R.string.geo_resources_title),
                onClick = onOpenGeoResources
            )
        }
        Spacer(Modifier.height(12.dp))
        SectionHeader(index = "01", title = androidx.compose.ui.res.stringResource(R.string.domain_strategy))
        SharkoCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp), modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            Column(Modifier.padding(horizontal = 0.dp, vertical = 0.dp)) {
            DomainStrategy.entries.forEach { strategy ->
                ChoiceRow(
                    label = strategy.id,
                    selected = state.settings.domainStrategy == strategy,
                    onClick = { onDomainStrategy(strategy) }
                )
            }
        }
        }
        SectionHeader(
            index = "02",
            title = androidx.compose.ui.res.stringResource(R.string.custom_routing_rules),
            trailing = state.settings.routingRules.size.toString()
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                androidx.compose.ui.res.stringResource(R.string.user_rules),
                style = SharkoType.monoIndex,
                color = colors.inkMuted,
                modifier = Modifier.weight(1f)
            )
            HeaderAddButton(
                onClick = { showAddRule = true },
                description = androidx.compose.ui.res.stringResource(R.string.add_routing_rule)
            )
        }
        SharkoCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp), modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        if (state.settings.routingRules.isEmpty()) {
            Text(
                androidx.compose.ui.res.stringResource(R.string.routing_rules_empty),
                style = SharkoType.caption,
                color = colors.inkSecondary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        } else {
            state.settings.routingRules.forEach { rule ->
                val removeDescription = androidx.compose.ui.res.stringResource(
                    R.string.remove_routing_rule,
                    rule.matcher
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(rule.matcher, style = SharkoType.monoStrong, color = colors.ink)
                        Text(rule.outbound.id.uppercase(), style = SharkoType.monoIndex, color = colors.inkMuted)
                    }
                    SharkoIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = removeDescription,
                        onClick = { onRemoveRule(rule) },
                        iconSize = 20.dp,
                        tint = colors.signal
                    )
                }
                CardDivider()
            }
        }
        }
        Spacer(Modifier.height(20.dp))
    }
    }

    if (showAddRule) {
        AddRoutingRuleDialog(
            onDismiss = { showAddRule = false },
            onAdd = { rule ->
                onAddRule(rule)
                showAddRule = false
            }
        )
    }
}

@Composable
fun SplitTunnelingScreen(
    state: SplitTunnelingUiState,
    onEnabled: (Boolean) -> Unit,
    onBypassMode: (Boolean) -> Unit,
    onToggleApplication: (String) -> Unit,
    matrixEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = SharkoTheme.colors
    tech.sharko.vpn.ui.matrix.MatrixRainBox(matrixEnabled = matrixEnabled, modifier = modifier) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ScreenTitle(title = androidx.compose.ui.res.stringResource(R.string.split_apps_title))
        SectionHeader(index = "01", title = androidx.compose.ui.res.stringResource(R.string.split_tunneling))
        SharkoCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp), modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        ToggleGridRow(
            title = androidx.compose.ui.res.stringResource(R.string.split_apps_title),
            checked = state.settings.splitTunnelingEnabled,
            onCheckedChange = onEnabled
        )
        CardDivider()
        Text(
            androidx.compose.ui.res.stringResource(R.string.split_tunneling_explanation),
            style = SharkoType.body,
            color = colors.inkSecondary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        CardDivider()
        ToggleGridRow(
            title = androidx.compose.ui.res.stringResource(R.string.split_bypass_mode),
            checked = state.settings.splitBypassMode,
            onCheckedChange = onBypassMode,
            enabled = state.settings.splitTunnelingEnabled
        )
        Text(
            androidx.compose.ui.res.stringResource(
                if (state.settings.splitBypassMode) R.string.split_bypass_description
                else R.string.split_allow_description
            ),
            style = SharkoType.caption,
            color = colors.inkMuted,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        }
        Spacer(Modifier.height(12.dp))
        SectionHeader(
            index = "02",
            title = androidx.compose.ui.res.stringResource(R.string.installed_applications),
            trailing = if (state.isLoading) "…" else state.applications.size.toString()
        )
        SharkoCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp), modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        when {
            state.isLoading -> Text(
                androidx.compose.ui.res.stringResource(R.string.loading_applications),
                style = SharkoType.mono,
                color = colors.inkSecondary,
                modifier = Modifier.padding(20.dp)
            )
            state.loadError != null -> Text(
                androidx.compose.ui.res.stringResource(R.string.applications_load_error, state.loadError),
                style = SharkoType.body,
                color = colors.signal,
                modifier = Modifier.padding(20.dp)
            )
            state.applications.isEmpty() -> Text(
                androidx.compose.ui.res.stringResource(R.string.applications_empty),
                style = SharkoType.body,
                color = colors.inkSecondary,
                modifier = Modifier.padding(20.dp)
            )
            else -> state.applications.forEach { app ->
                val selected = app.packageName in state.settings.selectedApplications
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = selected,
                            role = Role.Checkbox,
                            onValueChange = { onToggleApplication(app.packageName) }
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(app.label, style = SharkoType.bodyStrong, color = colors.ink)
                        Text(app.packageName, style = SharkoType.mono, color = colors.inkMuted)
                    }
                    CheckSquare(selected)
                }
                CardDivider()
            }
        }
        }
        if (state.settings.splitTunnelingEnabled &&
            !state.settings.splitBypassMode &&
            state.settings.selectedApplications.isEmpty()
        ) {
            Text(
                androidx.compose.ui.res.stringResource(R.string.split_empty_selection_warning),
                style = SharkoType.caption,
                color = colors.signal,
                modifier = Modifier.padding(20.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
    }
    }
}

@Composable
fun GeoResourcesScreen(
    state: GeoResourcesUiState,
    onRefresh: () -> Unit,
    matrixEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = SharkoTheme.colors
    val busy = state.isRefreshing || state.resources.geosite.isDownloading || state.resources.geoip.isDownloading
    tech.sharko.vpn.ui.matrix.MatrixRainBox(matrixEnabled = matrixEnabled, modifier = modifier) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ScreenTitle(title = androidx.compose.ui.res.stringResource(R.string.geo_resources_title))
        Text(
            androidx.compose.ui.res.stringResource(R.string.geo_resources_description),
            style = SharkoType.body,
            color = colors.inkSecondary,
            modifier = Modifier.padding(20.dp)
        )
        SectionHeader(index = "01", title = androidx.compose.ui.res.stringResource(R.string.geo_files))
        SharkoCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp), modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            GeoAssetRow(state.resources.geosite)
            CardDivider()
            GeoAssetRow(state.resources.geoip)
        }
        Spacer(Modifier.height(12.dp))
        if (state.refreshError != null) {
            Text(
                androidx.compose.ui.res.stringResource(R.string.geo_update_error, state.refreshError),
                style = SharkoType.body,
                color = colors.signal,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )
        }
        SharkoCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            SharkoOutlineButton(
                label = androidx.compose.ui.res.stringResource(R.string.geo_force_update),
                onClick = onRefresh,
                enabled = !busy
            )
        }
    }
    }
}

@Composable
private fun GeoAssetRow(asset: GeoAssetStatus) {
    val colors = SharkoTheme.colors
    Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
        Text(asset.fileName.uppercase(), style = SharkoType.monoStrong, color = colors.ink)
        Spacer(Modifier.height(6.dp))
        Text(
            androidx.compose.ui.res.stringResource(R.string.geo_file_size, formatBytes(asset.sizeBytes)),
            style = SharkoType.mono,
            color = colors.inkSecondary
        )
        Text(
            androidx.compose.ui.res.stringResource(
                R.string.geo_file_updated,
                asset.updatedAt?.let {
                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it))
                } ?: androidx.compose.ui.res.stringResource(R.string.geo_not_downloaded)
            ),
            style = SharkoType.mono,
            color = colors.inkSecondary
        )
        if (asset.isDownloading) {
            val fraction = asset.totalBytes?.let { total ->
                (asset.downloadedBytes.toFloat() / total).coerceIn(0f, 1f)
            }
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(colors.surfaceAlt)
            ) {
                if (fraction != null) {
                    Box(
                        Modifier
                            .fillMaxWidth(fraction)
                            .height(4.dp)
                            .background(colors.signal)
                    )
                } else {
                    Box(Modifier.fillMaxWidth().height(4.dp).background(colors.signal))
                }
            }
            Text(
                androidx.compose.ui.res.stringResource(R.string.geo_downloading),
                style = SharkoType.monoIndex,
                color = colors.signal,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        asset.error?.let { error ->
            Text(error, style = SharkoType.caption, color = colors.signal)
        }
    }
}

@Composable
private fun AddRoutingRuleDialog(
    onDismiss: () -> Unit,
    onAdd: (RoutingRule) -> Unit
) {
    var matcher by remember { mutableStateOf("") }
    var outbound by remember { mutableStateOf(RoutingOutbound.PROXY) }
    val valid = matcher.trim().let {
        listOf("geosite:", "domain:", "geoip:").any { prefix ->
            it.startsWith(prefix) && it.substring(prefix.length).isNotBlank()
        }
    }
    SwissDialog(
        title = androidx.compose.ui.res.stringResource(R.string.add_routing_rule),
        onDismiss = onDismiss,
        actions = {
            Box(Modifier.weight(1f)) {
                SharkoOutlineButton(
                    label = androidx.compose.ui.res.stringResource(R.string.cancel),
                    onClick = onDismiss
                )
            }
            Box(Modifier.weight(1f)) {
                SharkoOutlineButton(
                    label = androidx.compose.ui.res.stringResource(R.string.save),
                    onClick = { onAdd(RoutingRule(matcher.trim(), outbound)) },
                    enabled = valid
                )
            }
        }
    ) {
        GridTextField(
            value = matcher,
            onValueChange = { matcher = it },
            label = androidx.compose.ui.res.stringResource(R.string.rule_matcher),
            placeholder = "geosite:category-ads-all"
        )
        Spacer(Modifier.height(16.dp))
        ModuleLabel(androidx.compose.ui.res.stringResource(R.string.rule_outbound))
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            RoutingOutbound.entries.forEach { value ->
                ChoiceRow(
                    label = value.id.uppercase(),
                    selected = outbound == value,
                    onClick = { outbound = value }
                )
            }
        }
        if (matcher.isNotBlank() && !valid) {
            Text(
                androidx.compose.ui.res.stringResource(R.string.rule_matcher_hint),
                style = SharkoType.caption,
                color = SharkoTheme.colors.signal,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun ScreenTitle(title: String) {
    Text(
        title.uppercase(),
        style = SharkoType.heroSmall,
        color = SharkoTheme.colors.ink,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)
    )
    StructuralRule(thickness = 2.dp, color = SharkoTheme.colors.lineStrong)
}

@Composable
private fun SettingsLink(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sharkoClickable(role = Role.Button, onClick = onClick)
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
private fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sharkoClickable(role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label.uppercase(), style = SharkoType.mono, color = SharkoTheme.colors.ink, modifier = Modifier.weight(1f))
        CheckSquare(selected)
    }
}

@Composable
private fun ToggleGridRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title.uppercase(),
            style = SharkoType.bodyStrong,
            color = if (enabled) SharkoTheme.colors.ink else SharkoTheme.colors.inkMuted,
            modifier = Modifier.weight(1f)
        )
        CheckSquare(checked)
    }
}

@Composable
private fun CheckSquare(checked: Boolean) {
    val colors = SharkoTheme.colors
    Box(
        modifier = Modifier
            .size(width = 44.dp, height = 26.dp)
            .clip(PillShape)
            .background(if (checked) colors.signal.copy(alpha = 0.22f) else colors.surfaceAlt)
            .border(1.dp, if (checked) colors.signal else colors.cardBorder, PillShape),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            Modifier
                .padding(horizontal = 3.dp)
                .size(18.dp)
                .clip(CircleShape)
                .background(if (checked) colors.signal else colors.inkMuted)
        )
    }
}

@Composable
private fun HeaderAddButton(onClick: () -> Unit, description: String) {
    SharkoIconButton(
        icon = Icons.Rounded.Add,
        contentDescription = description,
        onClick = onClick
    )
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> "%.0f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}
