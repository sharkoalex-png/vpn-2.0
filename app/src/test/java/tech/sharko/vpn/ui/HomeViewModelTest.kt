package tech.sharko.vpn.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import tech.sharko.vpn.domain.model.ConnectionPhase
import tech.sharko.vpn.domain.model.VpnStatus
import tech.sharko.vpn.ui.home.HomeViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `selects the first server when nothing is persisted`() = runTest {
        val settings = FakeSettingsGateway()
        val servers = FakeServerGateway(listOf(server(id = "a", name = "ALPHA"), server(id = "b", name = "BETA")))
        val viewModel = HomeViewModel(
            settings,
            servers,
            FakeSubscriptionGateway(),
            FakeCommands(),
            MutableStateFlow(VpnStatus()),
            FakeProbe(42)
        )
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertEquals("a", viewModel.uiState.value.selectedServer?.id)
        assertTrue(viewModel.uiState.value.hasServers)
    }

    @Test
    fun `honours persisted selection`() = runTest {
        val settings = FakeSettingsGateway(tech.sharko.vpn.domain.model.AppSettings(selectedServerId = "b"))
        val servers = FakeServerGateway(listOf(server(id = "a"), server(id = "b", name = "BETA")))
        val viewModel = HomeViewModel(
            settings,
            servers,
            FakeSubscriptionGateway(),
            FakeCommands(),
            MutableStateFlow(VpnStatus()),
            FakeProbe(42)
        )
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertEquals("b", viewModel.uiState.value.selectedServer?.id)
    }

    @Test
    fun `toggle requests connect when disconnected`() = runTest {
        val commands = FakeCommands()
        val viewModel = HomeViewModel(
            FakeSettingsGateway(),
            FakeServerGateway(listOf(server())),
            FakeSubscriptionGateway(),
            commands,
            MutableStateFlow(VpnStatus()),
            FakeProbe(42)
        )
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.toggleConnection()
        advanceUntilIdle()

        assertEquals(1, commands.connectCalls)
        assertEquals(0, commands.disconnectCalls)
    }

    @Test
    fun `toggle requests disconnect when connected`() = runTest {
        val commands = FakeCommands()
        val status = MutableStateFlow(
            VpnStatus(phase = ConnectionPhase.CONNECTED, connectedAt = 1_000L)
        )
        val viewModel = HomeViewModel(
            FakeSettingsGateway(),
            FakeServerGateway(listOf(server())),
            FakeSubscriptionGateway(),
            commands,
            status,
            FakeProbe(42)
        )
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.toggleConnection()
        advanceUntilIdle()

        assertEquals(1, commands.disconnectCalls)
        assertEquals(0, commands.connectCalls)
    }

    @Test
    fun `selecting a server persists it`() = runTest {
        val settings = FakeSettingsGateway()
        val servers = FakeServerGateway(listOf(server(id = "a"), server(id = "b")))
        val viewModel = HomeViewModel(
            settings,
            servers,
            FakeSubscriptionGateway(),
            FakeCommands(),
            MutableStateFlow(VpnStatus()),
            FakeProbe(42)
        )
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.selectServer(servers.servers.value.first { it.id == "b" })
        advanceUntilIdle()

        assertEquals("b", settings.state.value.selectedServerId)
        assertEquals("b", viewModel.uiState.value.selectedServer?.id)
    }

    @Test
    fun `refreshing latency updates the selected server`() = runTest {
        val servers = FakeServerGateway(listOf(server()))
        val probe = FakeProbe(42)
        val viewModel = HomeViewModel(
            FakeSettingsGateway(),
            servers,
            FakeSubscriptionGateway(),
            FakeCommands(),
            MutableStateFlow(VpnStatus()),
            probe
        )
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.refreshLatency()
        advanceUntilIdle()

        assertEquals(1, probe.calls)
        assertEquals(42, viewModel.uiState.value.selectedServer?.latencyMs)
    }
}
