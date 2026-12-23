package tech.sharko.vpn

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tech.sharko.vpn.domain.model.AppSettings
import tech.sharko.vpn.ui.settings.SettingsScreen
import tech.sharko.vpn.ui.settings.SettingsHubScreen
import tech.sharko.vpn.ui.settings.SettingsPages
import tech.sharko.vpn.ui.settings.SettingsUiState
import tech.sharko.vpn.ui.theme.SharkoTechTheme

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun rendersAllSections() {
        composeRule.setContent {
            SharkoTechTheme {
                SettingsScreen(
                    state = SettingsUiState(settings = AppSettings(), coreVersion = "26.12.11"),
                    onDnsPrimary = {},
                    onDnsSecondary = {},
                    onIpv6 = {},
                    onAutoStart = {},
                    onLanguage = {},
                    onMode = {}
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.settings_net)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.settings_system)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.settings_ui)).assertIsDisplayed()
        composeRule.onNodeWithText("СХЕМА").assertDoesNotExist()
        composeRule.onNodeWithText("SWISS LIGHT").assertDoesNotExist()
        composeRule.onNodeWithText("ARCHITECTURAL DARK").assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.settings_docs)).assertIsDisplayed()
        composeRule.onNodeWithText("1.1.1.1").assertIsDisplayed()
    }

    @Test
    fun ipv6RowInvokesCallback() {
        var value = false
        composeRule.setContent {
            SharkoTechTheme {
                SettingsScreen(
                    state = SettingsUiState(),
                    onDnsPrimary = {},
                    onDnsSecondary = {},
                    onIpv6 = { value = it },
                    onAutoStart = {},
                    onLanguage = {},
                    onMode = {}
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.ipv6_title).uppercase()).performClick()
        assertTrue(value)
    }

    @Test
    fun matrixBackgroundToggleInvokesCallback() {
        var value: Boolean? = null
        composeRule.setContent {
            SharkoTechTheme {
                SettingsScreen(
                    state = SettingsUiState(settings = AppSettings(matrixBackground = true)),
                    onDnsPrimary = {},
                    onDnsSecondary = {},
                    onIpv6 = {},
                    onAutoStart = {},
                    onLanguage = {},
                    onMode = {},
                    onMatrixBackground = { value = it }
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.matrix_title).uppercase())
            .performClick()
        assertEquals(false, value)
    }

    @Test
    fun settingsHubOpensTrafficSettingsFromGroupedMenu() {
        var openedPage: String? = null
        composeRule.setContent {
            SharkoTechTheme {
                SettingsHubScreen(
                    state = SettingsUiState(),
                    onOpenPage = { openedPage = it }
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.settings_traffic))
            .performClick()
        assertEquals(SettingsPages.TRAFFIC, openedPage)
    }
}
