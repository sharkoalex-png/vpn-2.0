package tech.sharko.vpn.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tech.sharko.vpn.domain.config.XrayConfigBuilder
import tech.sharko.vpn.domain.model.AppSettings
import tech.sharko.vpn.domain.model.DomainStrategy
import tech.sharko.vpn.domain.model.Protocol
import tech.sharko.vpn.domain.model.RoutingOutbound
import tech.sharko.vpn.domain.model.RoutingRule
import tech.sharko.vpn.domain.model.Security
import tech.sharko.vpn.domain.model.ServerProfile
import tech.sharko.vpn.domain.model.Transport

class XrayConfigBuilderTest {

    private val settings = AppSettings(dnsPrimary = "1.1.1.1", dnsSecondary = "8.8.8.8", ipv6Enabled = false)

    private fun profile(
        transport: Transport = Transport.TCP,
        security: Security = Security.TLS
    ) = ServerProfile(
        id = "id",
        name = "NODE",
        protocol = Protocol.VLESS,
        address = "edge.sharko.tech",
        port = 443,
        transport = transport,
        security = security,
        identifier = "11111111-2222-3333-4444-555555555555",
        sni = "cdn.sharko.tech",
        publicKey = "PBK",
        shortId = "abcd",
        path = "/ws"
    )

    @Test
    fun `builds vless reality outbound`() {
        val json = XrayConfigBuilder.build(profile(Transport.WS, Security.REALITY), settings)
        assertTrue(json.contains("\"protocol\":\"vless\""))
        assertTrue(json.contains("\"address\":\"edge.sharko.tech\""))
        assertTrue(json.contains("\"publicKey\":\"PBK\""))
        assertTrue(json.contains("\"shortId\":\"abcd\""))
        assertTrue(json.contains("\"network\":\"ws\""))
        assertTrue(json.contains("\"security\":\"reality\""))
        assertTrue(json.contains("\"serverName\":\"cdn.sharko.tech\""))
        assertTrue(json.contains("\"path\":\"/ws\""))
    }

    @Test
    fun `uses dns servers from settings`() {
        val json = XrayConfigBuilder.build(profile(), settings)
        assertTrue(json.contains("1.1.1.1"))
        assertTrue(json.contains("8.8.8.8"))
        assertTrue(json.contains("UseIPv4"))
    }

    @Test
    fun `ipv6 setting drops ipv4 query strategy`() {
        val json = XrayConfigBuilder.build(profile(), settings.copy(ipv6Enabled = true))
        assertFalse(json.contains("UseIPv4"))
    }

    @Test
    fun `emits xhttp settings for xhttp transport`() {
        val json = XrayConfigBuilder.build(profile(Transport.XHTTP, Security.TLS), settings)
        assertTrue(json.contains("\"network\":\"xhttp\""))
        assertTrue(json.contains("\"xhttpSettings\""))
        assertTrue(json.contains("\"path\":\"/ws\""))
    }

    @Test
    fun `emits vless flow only when configured`() {
        val withoutFlow = XrayConfigBuilder.build(profile(), settings)
        assertFalse(withoutFlow.contains("\"flow\""))

        val withFlow = XrayConfigBuilder.build(profile().copy(flow = "xtls-rprx-vision"), settings)
        assertTrue(withFlow.contains("\"flow\":\"xtls-rprx-vision\""))
        assertTrue(withFlow.contains("\"encryption\":\"none\""))
    }

    @Test
    fun `emits tcp header settings for tcp transport`() {
        val json = XrayConfigBuilder.build(profile(Transport.TCP, Security.TLS), settings)
        assertTrue(json.contains("\"tcpSettings\":{\"header\":{\"type\":\"none\"}}"))

        val http = XrayConfigBuilder.build(
            profile(Transport.TCP, Security.TLS).copy(headerType = "http"),
            settings
        )
        assertTrue(http.contains("\"tcpSettings\":{\"header\":{\"type\":\"http\"}}"))
    }

    @Test
    fun `emits vless encryption with none as default`() {
        val json = XrayConfigBuilder.build(profile(), settings)
        assertTrue(json.contains("\"id\":\"11111111-2222-3333-4444-555555555555\",\"encryption\":\"none\""))

        val explicit = XrayConfigBuilder.build(profile().copy(encryption = "none"), settings)
        assertTrue(explicit.contains("\"encryption\":\"none\""))
    }

    @Test
    fun `builds the full vless tcp vision tls shape`() {
        val vision = profile(Transport.TCP, Security.TLS).copy(
            address = "sharko.tech",
            port = 443,
            identifier = "d5e960ec-901a-4e9b-b49c-2f5593c6b48e",
            sni = "sharko.tech",
            fingerprint = "chrome",
            alpn = listOf("http/1.1"),
            flow = "xtls-rprx-vision"
        )
        val json = XrayConfigBuilder.build(vision, settings)

        assertTrue(json.contains("\"protocol\":\"vless\""))
        assertTrue(
            json.contains(
                "\"vnext\":[{\"address\":\"sharko.tech\",\"port\":443,\"users\":[{" +
                    "\"id\":\"d5e960ec-901a-4e9b-b49c-2f5593c6b48e\",\"encryption\":\"none\"," +
                    "\"flow\":\"xtls-rprx-vision\"}]}]"
            )
        )
        assertTrue(
            json.contains(
                "\"tlsSettings\":{\"serverName\":\"sharko.tech\",\"fingerprint\":\"chrome\"," +
                    "\"alpn\":[\"http/1.1\"],\"allowInsecure\":false}"
            )
        )
        assertTrue(json.contains("\"tcpSettings\":{\"header\":{\"type\":\"none\"}}"))
        assertTrue(json.contains("\"network\":\"tcp\",\"security\":\"tls\""))
    }

    @Test
    fun `never disables tls validation`() {
        val json = XrayConfigBuilder.build(profile(), settings)
        assertTrue(json.contains("\"allowInsecure\":false"))
    }

    @Test
    fun `emits configured tls alpn protocols`() {
        val configured = profile().copy(alpn = listOf("http/1.1", "h2"))
        val json = XrayConfigBuilder.build(configured, settings)

        assertTrue(json.contains("\"alpn\":[\"http/1.1\",\"h2\"]"))
    }

    @Test
    fun `produces balanced braces`() {
        val json = XrayConfigBuilder.build(profile(Transport.GRPC), settings)
        assertEquals(json.count { it == '{' }, json.count { it == '}' })
        assertEquals(json.count { it == '[' }, json.count { it == ']' })
    }

    @Test
    fun `emits socks inbound and tun inbound only for vpn mode`() {
        val json = XrayConfigBuilder.build(profile(), settings)
        assertTrue(json.contains("\"inbounds\""))
        assertTrue(json.contains("\"protocol\":\"socks\""))
        assertTrue(json.contains("\"tag\":\"${XrayConfigBuilder.SOCKS_INBOUND_TAG}\""))
        assertFalse(json.contains("\"protocol\":\"tun\""))

        val vpnJson = XrayConfigBuilder.build(profile(), settings, tunMtu = 1500)
        assertTrue(vpnJson.contains("\"protocol\":\"tun\""))
        assertTrue(vpnJson.contains("\"mtu\":1500"))
        assertTrue(vpnJson.contains("\"tag\":\"${XrayConfigBuilder.TUN_INBOUND_TAG}\""))
    }

    @Test
    fun `names the tun interface so the core never probes the system interfaces`() {
        val vpnJson = XrayConfigBuilder.build(profile(), settings, tunMtu = 1500)

        assertTrue(vpnJson.contains("\"name\":\"${XrayConfigBuilder.TUN_INTERFACE_NAME}\""))
        assertFalse(vpnJson.contains("autoSystemRoutingTable"))
        assertFalse(vpnJson.contains("autoOutboundsInterface"))
        assertFalse(vpnJson.contains("autoSystemDnsToGateway"))
        assertFalse(vpnJson.contains("autoSystemWfpBlockLeak"))
    }

    @Test
    fun `uses selected domain strategy and custom routing rules`() {
        val configured = settings.copy(
            domainStrategy = DomainStrategy.IP_ON_DEMAND,
            routingRules = listOf(
                RoutingRule("domain:example.org", RoutingOutbound.PROXY),
                RoutingRule("geoip:private", RoutingOutbound.DIRECT),
                RoutingRule("geosite:category-gambling", RoutingOutbound.BLOCK)
            )
        )
        val json = XrayConfigBuilder.build(profile(), configured)

        assertTrue(json.contains("\"domainStrategy\":\"IPOnDemand\""))
        assertTrue(json.contains("\"outboundTag\":\"sharko-proxy\",\"domain\":[\"domain:example.org\"]"))
        assertTrue(json.contains("\"outboundTag\":\"direct\",\"ip\":[\"geoip:private\"]"))
        assertTrue(json.contains("\"outboundTag\":\"block\",\"domain\":[\"geosite:category-gambling\"]"))
        assertTrue(json.indexOf("domain:example.org") < json.indexOf("geosite:category-ads-all"))
    }
}
