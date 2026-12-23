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
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import tech.sharko.vpn.domain.model.AppLanguage
import tech.sharko.vpn.domain.model.ConnectionMode
import tech.sharko.vpn.domain.model.DomainStrategy
import tech.sharko.vpn.domain.model.RoutingOutbound
import tech.sharko.vpn.domain.model.RoutingRule
import tech.sharko.vpn.ui.settings.SettingsViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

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
    fun `exposes defaults and core info`() = runTest {
        val model = SettingsViewModel(FakeSettingsGateway(), FakeCoreInfo())
        backgroundScope.launch { model.uiState.collect {} }
        advanceUntilIdle()

        val state = model.uiState.value
        assertEquals("1.1.1.1", state.settings.dnsPrimary)
        assertEquals("Xray 26.12.11", state.coreVersion)
    }

    @Test
    fun `updates settings through gateway`() = runTest {
        val gateway = FakeSettingsGateway()
        val model = SettingsViewModel(gateway, FakeCoreInfo())
        backgroundScope.launch { model.uiState.collect {} }
        advanceUntilIdle()

        model.setDnsPrimary("9.9.9.9")
        model.setIpv6(true)
        model.setLanguage(AppLanguage.EN)
        model.setMode(ConnectionMode.PROXY)
        model.setDomainStrategy(DomainStrategy.IP_ON_DEMAND)
        model.setMatrixBackground(false)
        model.addRoutingRule(RoutingRule("domain:example.org", RoutingOutbound.DIRECT))
        advanceUntilIdle()

        val state = model.uiState.value.settings
        assertEquals("9.9.9.9", state.dnsPrimary)
        assertEquals(true, state.ipv6Enabled)
        assertEquals(AppLanguage.EN, state.language)
        assertEquals(ConnectionMode.PROXY, state.mode)
        assertEquals(DomainStrategy.IP_ON_DEMAND, state.domainStrategy)
        assertFalse(state.matrixBackground)
        assertEquals(
            listOf(RoutingRule("domain:example.org", RoutingOutbound.DIRECT)),
            state.routingRules
        )
    }
}
