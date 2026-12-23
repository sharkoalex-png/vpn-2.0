package tech.sharko.vpn.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tech.sharko.vpn.ui.theme.SharkoTheme
import tech.sharko.vpn.ui.theme.SharkoType

data class NavCell(
    val route: String,
    val index: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun BottomGridBar(
    cells: List<NavCell>,
    currentRoute: String?,
    onSelect: (NavCell) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SharkoTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.navBar)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        cells.forEach { cell ->
            val active = cell.route == currentRoute
            if (!active) return@forEach
            val haze = LocalHazeState.current
            val plateSurface = if (haze != null) {
                Modifier.glassSurface(haze, tint = colors.card.copy(alpha = glassTintAlpha))
            } else {
                Modifier.background(colors.card)
            }
            Column(
                modifier = Modifier
                    .clip(NavChrome.shape)
                    .then(plateSurface)
                    .border(1.dp, NavChrome.outline, NavChrome.shape)
                    .sharkoPressable(role = Role.Tab) { onSelect(cell) }
                    .semantics {
                        contentDescription = "${cell.index} ${cell.label}"
                        selected = active
                    }
                    .padding(horizontal = 28.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = cell.icon,
                    contentDescription = null,
                    tint = if (active) colors.signal else colors.ink,
                    modifier = Modifier.size(NavChrome.iconSize)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = cell.label.uppercase(),
                    style = SharkoType.monoIndex,
                    color = if (active) colors.ink else colors.inkSecondary
                )
                Box(Modifier.height(2.dp))
            }
        }
    }
}
