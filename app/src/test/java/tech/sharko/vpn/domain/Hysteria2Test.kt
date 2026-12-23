package tech.sharko.vpn.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tech.sharko.vpn.domain.config.LinkParser
import tech.sharko.vpn.domain.config.RoutingPresets
import tech.sharko.vpn.domain.config.XrayConfigBuilder
import tech.sharko.vpn.domain.model.AppSettings
import tech.sharko.vpn.domain.model.ParseResult
import tech.sharko.vpn.domain.model.Protocol
import tech.sharko.vpn.domain.model.RoutingOutbound
import tech.sharko.vpn.domain.model.Transport

class Hysteria2Test {

    private val link =
        "hysteria2://s3cret-auth@hy.sharko.tech:8443?sni=hy.sharko.tech&obfs=salamander&obfs-password=obfs-pw&alpn=h3#HY%20NODE"

    @Test
    fun `parses hysteria2 link`() {
        val profile = (LinkParser.parse(link) as ParseResult.Success).profile
        assertEquals(Protocol.HYSTERIA2, profile.protocol)
        assertEquals("s3cret-auth", profile.password)
        assertEquals(8443, profile.port)
        assertEquals("hy.sharko.tech", profile.sni)
        assertEquals(listOf("h3"), profile.alpn)
        assertEquals(Transport.HYSTERIA, profile.transport)
        assertEquals("HY NODE", profile.name)
    }

    @Test
    fun `hy2 alias and default port are accepted`() {
        val profile = (LinkParser.parse("hy2://auth@hy.sharko.tech#ALIAS") as ParseResult.Success).profile
        assertEquals(Protocol.HYSTERIA2, profile.protocol)
        assertEquals(443, profile.port)
    }

    @Test
    fun `hysteria2 without auth is rejected`() {
        val result = LinkParser.parse("hysteria2://hy.sharko.tech:443")
        assertTrue(result is ParseResult.Failure)
    }

    @Test
    fun `config uses xray hysteria outbound with auth`() {
        val profile = (LinkParser.parse(link) as ParseResult.Success).profile
        val json = XrayConfigBuilder.build(profile, AppSettings())
        assertTrue(json.contains("\"protocol\":\"hysteria\""))
        assertTrue(json.contains("\"version\":2"))
        assertTrue(json.contains("\"network\":\"hysteria\""))
        assertTrue(json.contains("\"hysteriaSettings\""))
        assertTrue(json.contains("\"auth\":\"s3cret-auth\""))
        assertTrue(json.contains("\"serverName\":\"hy.sharko.tech\""))
        assertFalse(json.contains("\"protocol\":\"vless\""))
    }

    @Test
    fun `round trip export keeps auth and sni`() {
        val profile = (LinkParser.parse(link) as ParseResult.Success).profile
        val reparsed = (LinkParser.parse(LinkParser.toLink(profile)) as ParseResult.Success).profile
        assertEquals(profile.password, reparsed.password)
        assertEquals(profile.sni, reparsed.sni)
        assertEquals(profile.port, reparsed.port)
    }

    @Test
    fun `ru geo rules are appended only when geo assets exist`() {
        val settings = AppSettings()
        assertTrue(RoutingPresets.complementaryRules(settings, geoAssetsAvailable = false).isEmpty())

        val rules = RoutingPresets.complementaryRules(settings, geoAssetsAvailable = true)
        assertTrue(rules.any { it.matcher == "geosite:category-ru" && it.outbound == RoutingOutbound.DIRECT })
        assertTrue(rules.any { it.matcher == "geoip:ru" && it.outbound == RoutingOutbound.DIRECT })

        val profile = (LinkParser.parse(link) as ParseResult.Success).profile
        val json = XrayConfigBuilder.build(profile, settings, extraRules = rules)
        assertTrue(json.contains("geosite:category-ru"))
        assertTrue(json.contains("geoip:ru"))
    }
}
