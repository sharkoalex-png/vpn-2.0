package tech.sharko.vpn.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import tech.sharko.vpn.domain.model.LogLevel
import tech.sharko.vpn.domain.model.LogRecord
import tech.sharko.vpn.ui.log.LogViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class LogViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val now = 1_700_000_000_000L

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun records() = listOf(
        LogRecord(id = 1, timestamp = now - 1_000, level = LogLevel.INFO, code = "APP_STARTED", message = "started"),
        LogRecord(id = 2, timestamp = now - 500, level = LogLevel.WARN, code = "NETWORK_LOST", message = "lost"),
        LogRecord(id = 3, timestamp = now - 86_400_000L * 2, level = LogLevel.ERROR, code = "CORE_START_FAILED", message = "old")
    )

    @Test
    fun `filters by level`() = runTest {
        val gateway = FakeLogGateway(records())
        val model = LogViewModel(gateway) { now }
        backgroundScope.launch { model.uiState.collect {} }
        advanceUntilIdle()

        assertEquals(3, model.uiState.value.filtered.size)

        model.setLevel(LogLevel.WARN)
        advanceUntilIdle()
        assertEquals(listOf(2L), model.uiState.value.filtered.map { it.id })
    }

    @Test
    fun `filters by today`() = runTest {
        val gateway = FakeLogGateway(records())
        val model = LogViewModel(gateway) { now }
        backgroundScope.launch { model.uiState.collect {} }
        advanceUntilIdle()

        model.setTodayOnly(true)
        advanceUntilIdle()

        assertEquals(2, model.uiState.value.filtered.size)
    }

    @Test
    fun `clears journal`() = runTest {
        val gateway = FakeLogGateway(records())
        val model = LogViewModel(gateway) { now }
        backgroundScope.launch { model.uiState.collect {} }
        advanceUntilIdle()

        model.clear()
        advanceUntilIdle()

        assertEquals(0, model.uiState.value.filtered.size)
    }
}
