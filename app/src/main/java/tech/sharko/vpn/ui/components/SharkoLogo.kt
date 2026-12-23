package tech.sharko.vpn.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tech.sharko.vpn.ui.theme.SharkoTheme
import tech.sharko.vpn.ui.theme.SharkoType

@Composable
fun SharkoMonogram(
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    frameWidth: Dp = 2.dp,
    contentDescription: String = "SHARKO TECH monogram"
) {
    val ink = SharkoTheme.colors.ink
    Box(
        modifier = modifier
            .size(size)
            .border(frameWidth, ink)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "S//T",
            style = SharkoType.monoStrong,
            color = ink,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun SharkoLogoLockup(
    modifier: Modifier = Modifier,
    monogramSize: Dp = 64.dp,
    contentDescription: String = "SHARKO TECH"
) {
    Box(modifier = modifier) {
        SharkoMonogram(size = monogramSize, contentDescription = contentDescription)
    }
}
