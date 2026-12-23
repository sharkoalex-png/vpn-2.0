package tech.sharko.vpn.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tech.sharko.vpn.ui.theme.SharkoTheme
import tech.sharko.vpn.ui.theme.SharkoType

object SharkoHaptics {
    const val TICK_MILLIS = 20L

    fun tick(view: View, context: Context) {
        val handled = runCatching {
            view.performHapticFeedback(
                HapticFeedbackConstants.VIRTUAL_KEY,
                HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING or
                    HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
            )
        }.getOrDefault(false)
        if (needsVibratorFallback(handled)) pulse(context)
    }

    internal fun needsVibratorFallback(handled: Boolean): Boolean = !handled

    fun pulse(context: Context) {
        val vibrator = vibrator(context) ?: return
        if (!vibrator.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(TICK_MILLIS, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(TICK_MILLIS)
            }
        }
    }

    private fun vibrator(context: Context): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)
                ?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
}

object NavChrome {
    val shape: Shape = RoundedCornerShape(14.dp)
    val outline: Color = Color.White.copy(alpha = 0.14f)
    val iconSize = 24.dp
    val compactIconSize = 20.dp
    val buttonSize = 44.dp
    val minHeight = 44.dp
    const val CONTAINER_ALPHA = 0.94f
    const val CONTAINER_ALPHA_MUTED = 0.62f
}

@Composable
fun navContainer(active: Boolean = true): Color = SharkoTheme.colors.card.copy(
    alpha = if (active) NavChrome.CONTAINER_ALPHA else NavChrome.CONTAINER_ALPHA_MUTED
)

fun Modifier.navSurface(
    container: Color,
    outline: Color = NavChrome.outline,
    shape: Shape = NavChrome.shape
): Modifier = this
    .clip(shape)
    .background(container)
    .border(1.dp, outline, shape)

fun Modifier.sharkoPressable(
    role: Role,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val view = LocalView.current
    val context = LocalContext.current
    sharkoScaleClick(enabled = enabled, role = role) {
        SharkoHaptics.tick(view, context)
        onClick()
    }
}

fun Modifier.sharkoClickable(
    role: Role,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = sharkoScaleClick(enabled = enabled, role = role, onClick = onClick)

private fun Modifier.sharkoScaleClick(
    enabled: Boolean,
    role: Role,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = if (pressed) 90 else 180),
        label = "sharkoPressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            enabled = enabled,
            role = role,
            onClick = onClick
        )
}

@Composable
fun SharkoIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    iconSize: Dp = NavChrome.iconSize,
    tint: Color = SharkoTheme.colors.ink
) {
    Box(
        modifier = modifier
            .size(NavChrome.buttonSize)
            .navSurface(
                container = if (enabled) navContainer() else SharkoTheme.colors.canvas,
                outline = if (enabled) NavChrome.outline else SharkoTheme.colors.divider
            )
            .sharkoPressable(role = Role.Button, enabled = enabled, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) tint else SharkoTheme.colors.inkMuted,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun SharkoBackButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = label
) {
    NavPlateButton(
        label = label,
        onClick = onClick,
        modifier = modifier,
        icon = Icons.Rounded.ArrowBack,
        minHeight = NavChrome.minHeight,
        horizontalPadding = 14.dp,
        shape = RoundedCornerShape(12.dp),
        contentDescription = contentDescription
    )
}

@Composable
fun NavPlateButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    minHeight: Dp = NavChrome.minHeight,
    horizontalPadding: Dp = 12.dp,
    shape: Shape = NavChrome.shape,
    contentDescription: String = label
) {
    val colors = SharkoTheme.colors
    val container = when {
        !enabled -> colors.canvas
        selected -> navContainer(active = true)
        else -> navContainer()
    }
    val outline = when {
        !enabled -> colors.divider
        selected -> colors.signal
        else -> NavChrome.outline
    }
    val labelColor = if (enabled) colors.ink else colors.inkMuted
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = minHeight)
            .navSurface(container = container, outline = outline, shape = shape)
            .sharkoPressable(role = Role.Button, enabled = enabled, onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .padding(horizontal = horizontalPadding, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = labelColor,
                    modifier = Modifier.size(NavChrome.compactIconSize)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = label.uppercase(),
                style = SharkoType.navLabel,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
