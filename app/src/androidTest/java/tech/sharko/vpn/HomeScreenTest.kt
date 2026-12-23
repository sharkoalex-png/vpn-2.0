package tech.sharko.vpn

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tech.sharko.vpn.domain.model.ConnectionMode
import tech.sharko.vpn.domain.model.ConnectionPhase
import tech.sharko.vpn.domain.model.Protocol
import tech.sharko.vpn.domain.model.Security
import tech.sharko.vpn.domain.model.ServerProfile
import tech.sharko.vpn.domain.model.VpnStatus
import tech.sharko.vpn.ui.home.HomeScreen
import tech.sharko.vpn.ui.home.HomeUiState
import tech.sharko.vpn.ui.theme.SharkoTechTheme

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private val node = ServerProfile(
        id = "node",
        name = "ARCHIVE NODE",
        protocol = Protocol.VLESS,
        address = "edge.sharko.tech",
        port = 443,
        security = Security.REALITY,
        identifier = "11111111-2222-3333-4444-555555555555"
    )

    @Test
    fun showsDisconnectedStateAndNodeIdentity() {
        composeRule.setContent {
            SharkoTechTheme {
                HomeScreen(
                    state = HomeUiState(servers = listOf(node), selectedServer = node),
                    onToggle = {},
                    onChangeNode = {}
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.badge_disconnected)).assertIsDisplayed()
        composeRule.onNodeWithText("S//T").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.automation_bureau)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.slogan)).assertIsDisplayed()
        composeRule.onNodeWithText("ARCHIVE NODE").assertIsDisplayed()
        composeRule.onNodeWithText("00:00:00").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(context.getString(R.string.connect)).assertIsDisplayed()
    }

    @Test
    fun connectTriggerInvokesCallback() {
        var toggles = 0
        composeRule.setContent {
            SharkoTechTheme {
                HomeScreen(
                    state = HomeUiState(servers = listOf(node), selectedServer = node),
                    onToggle = { toggles++ },
                    onChangeNode = {}
                )
            }
        }

        composeRule.onNodeWithContentDescription(context.getString(R.string.connect)).performClick()
        assertEquals(1, toggles)
    }

    @Test
    fun showsSecuredStatusAndDisconnectAction() {
        composeRule.setContent {
            SharkoTechTheme {
                HomeScreen(
                    state = HomeUiState(
                        servers = listOf(node),
                        selectedServer = node,
                        status = VpnStatus(
                            phase = ConnectionPhase.CONNECTED,
                            mode = ConnectionMode.VPN,
                            connectedAt = System.currentTimeMillis(),
                            bytesDown = 2048,
                            bytesUp = 1024
                        )
                    ),
                    onToggle = {},
                    onChangeNode = {}
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.badge_connected)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(context.getString(R.string.disconnect)).assertIsDisplayed()
        composeRule.onNodeWithText("2.0 KB", substring = true).assertIsDisplayed()
    }

    @Test
    fun changeNodeTriggerOpensServers() {
        var opened = 0
        composeRule.setContent {
            SharkoTechTheme {
                HomeScreen(
                    state = HomeUiState(servers = listOf(node), selectedServer = node),
                    onToggle = {},
                    onChangeNode = { opened++ }
                )
            }
        }

        composeRule.onNodeWithContentDescription(
            context.getString(R.string.manage_configurations)
        ).performClick()
        assertEquals(1, opened)
    }

    @Test
    fun addMenuImportsClipboardConfiguration() {
        var imports = 0
        composeRule.setContent {
            SharkoTechTheme {
                HomeScreen(
                    state = HomeUiState(servers = listOf(node), selectedServer = node),
                    onToggle = {},
                    onChangeNode = {},
                    onImportClipboard = { imports++ }
                )
            }
        }

        composeRule.onNodeWithContentDescription(
            context.getString(R.string.add_configuration)
        ).performClick()
        composeRule.onNodeWithText(context.getString(R.string.servers_import_clipboard))
            .performClick()
        assertEquals(1, imports)
    }
}
