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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import tech.sharko.vpn.domain.model.SubscriptionOutcome
import tech.sharko.vpn.ui.servers.ServersViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class ServersViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(
        gateway: FakeServerGateway = FakeServerGateway(),
        probe: FakeProbe = FakeProbe(42),
        subscription: FakeSubscriptionGateway = FakeSubscriptionGateway()
    ) = ServersViewModel(gateway, FakeSettingsGateway(), subscription, probe)

    @Test
    fun `imports valid links and reports failures`() = runTest {
        val gateway = FakeServerGateway()
        val model = viewModel(gateway)
        backgroundScope.launch { model.uiState.collect {} }
        advanceUntilIdle()

        model.importText(
            "vless://11111111-2222-3333-4444-555555555555@edge.sharko.tech:443?security=tls#A\nnot-a-link"
        )
        advanceUntilIdle()

        assertEquals(1, gateway.servers.value.size)
        assertEquals("IMPORTED_PARTIAL:1:1", model.uiState.value.message)
    }

    @Test
    fun `importing invalid link keeps list empty and reports rejection`() = runTest {
        val gateway = FakeServerGateway()
        val model = viewModel(gateway)
        backgroundScope.launch { model.uiState.collect {} }
        advanceUntilIdle()

        model.importText("ftp://invalid")
        advanceUntilIdle()

        assertTrue(gateway.servers.value.isEmpty())
        assertEquals("IMPORT_REJECTED:UNSUPPORTED_SCHEME", model.uiState.value.message)
    }

    @Test
    fun `filters by query`() = runTest {
        val gateway = FakeServerGateway(
            listOf(
                server(id = "a", name = "ARCHIVE EU"),
                server(id = "b", name = "TOKYO JP", address = "jp.sharko.tech")
            )
        )
        val model = viewModel(gateway)
        backgroundScope.launch { model.uiState.collect {} }
        advanceUntilIdle()

        model.setQuery("tokyo")
        advanceUntilIdle()
        assertEquals(listOf("b"), model.uiState.value.filtered.map { it.id })

        model.setQuery("jp.sharko.tech")
        advanceUntilIdle()
        assertEquals(listOf("b"), model.uiState.value.filtered.map { it.id })

        model.setQuery("")
        advanceUntilIdle()
        assertEquals(2, model.uiState.value.filtered.size)
    }

    @Test
    fun `importing a subscription url loads nodes through the gateway`() = runTest {
        val gateway = FakeServerGateway()
        val profile = server(id = "sub-1", name = "KOT_2")
        val subscription = FakeSubscriptionGateway(
            outcome = SubscriptionOutcome(imported = listOf(profile))
        )
        val model = viewModel(gateway, subscription = subscription)
        backgroundScope.launch { model.uiState.collect {} }
        advanceUntilIdle()

        model.importText("https://sharko.tech/subgeo/sub/example")
        advanceUntilIdle()

        assertEquals(1, subscription.subscribeCalls)
        assertEquals("https://sharko.tech/subgeo/sub/example", subscription.requestedUrls.first())
        assertEquals("SUBSCRIPTION_IMPORTED:1", model.uiState.value.message)
    }

    @Test
    fun `subscription failure is reported`() = runTest {
        val subscription = FakeSubscriptionGateway(
            outcome = SubscriptionOutcome(error = "HTTP 403")
        )
        val model = viewModel(subscription = subscription)
        backgroundScope.launch { model.uiState.collect {} }
        advanceUntilIdle()

        model.importText("https://sharko.tech/subgeo/sub/example")
        advanceUntilIdle()

        assertEquals("SUBSCRIPTION_FAILED:HTTP 403", model.uiState.value.message)
    }

    @Test
    fun `measures latency and stores it`() = runTest {
        val gateway = FakeServerGateway(listOf(server(id = "a")))
        val probe = FakeProbe(37)
        val model = viewModel(gateway, probe)
        backgroundScope.launch { model.uiState.collect {} }
        advanceUntilIdle()

        model.measure(gateway.servers.value.first())
        advanceUntilIdle()

        assertEquals(37, gateway.servers.value.first().latencyMs)
        assertEquals(1, probe.calls)
        assertEquals("PING_OK:37", model.uiState.value.message)
    }

    @Test
    fun `rejects edit with invalid port`() = runTest {
        val gateway = FakeServerGateway(listOf(server(id = "a")))
        val model = viewModel(gateway)
        backgroundScope.launch { model.uiState.collect {} }
        advanceUntilIdle()

        model.beginEdit(gateway.servers.value.first())
        advanceUntilIdle()
        model.saveEdit("NAME", "example.org", "70000", "", "")
        advanceUntilIdle()

        assertEquals("EDIT_INVALID", model.uiState.value.message)
        assertEquals("edge.sharko.tech", gateway.servers.value.first().address)
    }

    @Test
    fun `saves valid edit`() = runTest {
        val gateway = FakeServerGateway(listOf(server(id = "a")))
        val model = viewModel(gateway)
        backgroundScope.launch { model.uiState.collect {} }
        advanceUntilIdle()

        model.beginEdit(gateway.servers.value.first())
        advanceUntilIdle()
        model.saveEdit("NEW NAME", "new.sharko.tech", "8443", "sni.sharko.tech", "/ws")
        advanceUntilIdle()

        val updated = gateway.servers.value.first()
        assertEquals("NEW NAME", updated.name)
        assertEquals("new.sharko.tech", updated.address)
        assertEquals(8443, updated.port)
        assertEquals("/ws", updated.path)
        assertNull(model.uiState.value.editing)
    }

    @Test
    fun `deletes server`() = runTest {
        val gateway = FakeServerGateway(listOf(server(id = "a")))
        val model = viewModel(gateway)
        backgroundScope.launch { model.uiState.collect {} }
        advanceUntilIdle()

        model.delete(gateway.servers.value.first())
        advanceUntilIdle()

        assertTrue(gateway.servers.value.isEmpty())
        assertEquals("DELETED", model.uiState.value.message)
    }
}
