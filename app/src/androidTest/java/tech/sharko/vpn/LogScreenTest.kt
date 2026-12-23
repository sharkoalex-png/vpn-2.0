package tech.sharko.vpn

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tech.sharko.vpn.domain.model.LogLevel
import tech.sharko.vpn.domain.model.LogRecord
import tech.sharko.vpn.ui.log.LogScreen
import tech.sharko.vpn.ui.log.LogUiState
import tech.sharko.vpn.ui.theme.SharkoTechTheme

@RunWith(AndroidJUnit4::class)
class LogScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun emptyJournalShowsGuidance() {
        composeRule.setContent {
            SharkoTechTheme {
                LogScreen(
                    state = LogUiState(now = System.currentTimeMillis()),
                    onLevelChange = {},
                    onTodayChange = {},
                    onClear = {},
                    onExport = {}
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.log_empty_title)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.log_empty_body)).assertIsDisplayed()
    }

    @Test
    fun rendersJournalRowsWithCodesAndMaskedMessages() {
        val now = System.currentTimeMillis()
        composeRule.setContent {
            SharkoTechTheme {
                LogScreen(
                    state = LogUiState(
                        records = listOf(
                            LogRecord(
                                id = 1,
                                timestamp = now,
                                level = LogLevel.INFO,
                                code = "SESSION_ACTIVE",
                                message = "mode=vpn socks=127.0.0.1:10808"
                            ),
                            LogRecord(
                                id = 2,
                                timestamp = now,
                                level = LogLevel.ERROR,
                                code = "CORE_START_FAILED",
                                message = "uuid=*** rejected"
                            )
                        ),
                        now = now
                    ),
                    onLevelChange = {},
                    onTodayChange = {},
                    onClear = {},
                    onExport = {}
                )
            }
        }

        composeRule.onNodeWithText("SESSION_ACTIVE").assertIsDisplayed()
        composeRule.onNodeWithText("CORE_START_FAILED").assertIsDisplayed()
        composeRule.onNodeWithText("mode=vpn socks=127.0.0.1:10808").assertIsDisplayed()
    }
}
