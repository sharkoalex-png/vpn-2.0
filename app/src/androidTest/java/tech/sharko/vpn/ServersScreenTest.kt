package tech.sharko.vpn

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tech.sharko.vpn.domain.model.Protocol
import tech.sharko.vpn.domain.model.ServerProfile
import tech.sharko.vpn.ui.servers.ServersScreen
import tech.sharko.vpn.ui.servers.ServersUiState
import tech.sharko.vpn.ui.theme.SharkoTechTheme

@RunWith(AndroidJUnit4::class)
class ServersScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun profile(id: String, name: String) = ServerProfile(
        id = id,
        name = name,
        protocol = Protocol.VLESS,
        address = "edge.sharko.tech",
        port = 443,
        identifier = "11111111-2222-3333-4444-555555555555"
    )

    private fun render(state: ServersUiState, onSelect: (ServerProfile) -> Unit = {}) {
        composeRule.setContent {
            SharkoTechTheme {
                ServersScreen(
                    state = state,
                    onQueryChange = {},
                    onSelect = onSelect,
                    onPing = {},
                    onPingAll = {},
                    onImportClipboard = {},
                    onImportManual = {},
                    onImportQr = {},
                    onEdit = {},
                    onExportQr = {},
                    onDelete = {}
                )
            }
        }
    }

    @Test
    fun emptyStateIsDisplayed() {
        render(ServersUiState())
        composeRule.onNodeWithText(context.getString(R.string.servers_empty_title)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.servers_empty_body)).assertIsDisplayed()
    }

    @Test
    fun rendersNumberedRows() {
        val first = profile("a", "ARCHIVE EU")
        val second = profile("b", "TOKYO JP")
        render(ServersUiState(servers = listOf(first, second), selectedId = "a"))

        composeRule.onNodeWithText("01").assertIsDisplayed()
        composeRule.onNodeWithText("02").assertIsDisplayed()
        composeRule.onNodeWithText("/ VLESS").assertIsDisplayed()
        composeRule.onNodeWithText("ARCHIVE EU").assertIsDisplayed()
    }

    @Test
    fun rowSelectionInvokesCallback() {
        val first = profile("a", "ARCHIVE EU")
        var selected: String? = null
        render(ServersUiState(servers = listOf(first), selectedId = null), onSelect = { selected = it.id })

        composeRule.onNodeWithText("ARCHIVE EU").performClick()
        assertEquals("a", selected)
    }
}
