package tech.sharko.vpn.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tech.sharko.vpn.ui.theme.SharkoTheme
import tech.sharko.vpn.ui.theme.SharkoType

val CardShape = RoundedCornerShape(14.dp)
val SmallCardShape = RoundedCornerShape(12.dp)
val PlateShape: Shape = NavChrome.shape
val ControlShape: Shape = PlateShape
val PillShape = RoundedCornerShape(50)

@Composable
fun SharkoCard(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = CardShape,
    background: Color = SharkoTheme.colors.card,
    borderColor: Color = SharkoTheme.colors.cardBorder,
    borderWidth: Dp = 1.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    glass: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val hazeState = LocalHazeState.current
    val surface = if (glass && hazeState != null) {
        Modifier.glassSurface(
            state = hazeState,
            tint = background.copy(alpha = glassTintAlpha)
        )
    } else {
        Modifier.background(background)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(surface)
            .border(borderWidth, borderColor, shape)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun CardDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(SharkoTheme.colors.divider)
    )
}

@Composable
fun StructuralRule(
    modifier: Modifier = Modifier,
    thickness: Dp = 1.dp,
    color: Color = SharkoTheme.colors.divider
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness)
            .background(color)
    )
}

@Composable
fun VerticalRule(
    modifier: Modifier = Modifier,
    thickness: Dp = 1.dp,
    color: Color = SharkoTheme.colors.divider
) {
    Box(
        modifier = modifier
            .width(thickness)
            .background(color)
    )
}

@Composable
fun SectionHeader(
    index: String,
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$index //",
            style = SharkoType.monoIndex,
            color = SharkoTheme.colors.signal
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = title.uppercase(),
            style = SharkoType.sectionTitle,
            color = SharkoTheme.colors.ink,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = SharkoType.monoIndex,
                color = SharkoTheme.colors.inkMuted
            )
        }
    }
}

@Composable
fun ModuleLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharkoTheme.colors.inkMuted
) {
    Text(
        text = text.uppercase(),
        style = SharkoType.monoIndex,
        color = color,
        modifier = modifier
    )
}

@Composable
fun MonoValue(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharkoTheme.colors.ink,
    style: androidx.compose.ui.text.TextStyle = SharkoType.monoStrong
) {
    Text(
        text = text,
        style = style,
        color = color,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
fun StatusDot(color: Color, modifier: Modifier = Modifier, size: Dp = 8.dp) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
fun SharkoToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    enabled: Boolean = true
) {
    val colors = SharkoTheme.colors
    val trackColor = if (checked) colors.signal.copy(alpha = 0.22f) else colors.surfaceAlt
    val borderColor = if (checked) colors.signal else colors.cardBorder
    Box(
        modifier = modifier
            .size(width = 44.dp, height = 26.dp)
            .clip(PillShape)
            .background(if (enabled) trackColor else colors.surfaceAlt)
            .border(1.dp, if (enabled) borderColor else colors.divider, PillShape)
            .sharkoPressable(role = Role.Switch, enabled = enabled) {
                onCheckedChange(!checked)
            }
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            ),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 3.dp)
                .size(18.dp)
                .clip(CircleShape)
                .background(if (checked) colors.signal else colors.inkMuted)
        )
    }
}

@Composable
fun SharkoPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    destructive: Boolean = false,
    contentDescription: String = label
) {
    val colors = SharkoTheme.colors
    val background = when {
        !enabled -> colors.surfaceAlt
        destructive -> colors.signal
        else -> colors.ink
    }
    val foreground = when {
        !enabled -> colors.inkMuted
        destructive -> colors.onSignal
        else -> colors.onInk
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .navSurface(container = background, outline = NavChrome.outline)
            .sharkoPressable(role = Role.Button, enabled = enabled, onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = foreground,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = label.uppercase(),
                style = SharkoType.button,
                color = foreground,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun SharkoOutlineButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    selected: Boolean = false,
    contentDescription: String = label
) {
    NavPlateButton(
        label = label,
        onClick = onClick,
        modifier = modifier,
        icon = icon,
        selected = selected,
        enabled = enabled,
        contentDescription = contentDescription
    )
}

@Composable
fun FilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    contentDescription: String = label
) {
    NavPlateButton(
        label = label,
        onClick = onClick,
        modifier = modifier,
        icon = icon,
        selected = selected,
        contentDescription = contentDescription
    )
}

@Composable
fun TelemetryCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
        ModuleLabel(text = label)
        Spacer(Modifier.height(8.dp))
        Text(
            text = value.uppercase(),
            style = SharkoType.monoLarge,
            color = SharkoTheme.colors.ink
        )
    }
}

@Composable
fun EmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = title.uppercase(),
            style = SharkoType.heroSmall,
            color = SharkoTheme.colors.ink
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = body,
            style = SharkoType.body,
            color = SharkoTheme.colors.inkSecondary,
            modifier = Modifier.widthIn(max = 420.dp)
        )
        if (action != null) {
            Spacer(Modifier.height(20.dp))
            action()
        }
    }
}

@Composable
fun RowScopeDividerRow(
    left: @Composable () -> Unit,
    right: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        Box(Modifier.weight(1f)) { left() }
        VerticalRule()
        Box(Modifier.weight(1f)) { right() }
    }
}
