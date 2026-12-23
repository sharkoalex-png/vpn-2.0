package tech.sharko.vpn.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tech.sharko.vpn.domain.config.Base64Codec
import tech.sharko.vpn.domain.config.LinkParser
import tech.sharko.vpn.domain.config.SubscriptionParser
import tech.sharko.vpn.domain.model.ParseFailure
import tech.sharko.vpn.domain.model.ParseResult
import tech.sharko.vpn.domain.model.Protocol
import tech.sharko.vpn.domain.model.Security
import tech.sharko.vpn.domain.model.Transport

class LinkParserTest {

    private val vlessLink =
        "vless://11111111-2222-3333-4444-555555555555@edge.sharko.tech:443" +
            "?type=ws&security=reality&sni=cdn.sharko.tech&fp=chrome&pbk=PUBLIC_KEY_VALUE" +
            "&sid=abcd&spx=%2F&path=%2Fws&host=cdn.sharko.tech#ARCHIVE%20NODE"

    @Test
    fun `parses vless reality link`() {
        val result = LinkParser.parse(vlessLink, now = 42L)
        assertTrue(result is ParseResult.Success)
        val profile = (result as ParseResult.Success).profile
        assertEquals(Protocol.VLESS, profile.protocol)
        assertEquals("edge.sharko.tech", profile.address)
        assertEquals(443, profile.port)
        assertEquals(Transport.WS, profile.transport)
        assertEquals(Security.REALITY, profile.security)
        assertEquals("cdn.sharko.tech", profile.sni)
        assertEquals("PUBLIC_KEY_VALUE", profile.publicKey)
        assertEquals("/ws", profile.path)
        assertEquals("ARCHIVE NODE", profile.name)
        assertEquals(42L, profile.createdAt)
    }

    @Test
    fun `parses vless without fragment using endpoint as name`() {
        val link = "vless://11111111-2222-3333-4444-555555555555@10.0.0.1:8443?security=tls&sni=example.org"
        val profile = (LinkParser.parse(link) as ParseResult.Success).profile
        assertEquals("10.0.0.1:8443", profile.name)
        assertEquals(Security.TLS, profile.security)
        assertEquals(Transport.TCP, profile.transport)
    }

    @Test
    fun `parses vless tls alpn`() {
        val link = "vless://11111111-2222-3333-4444-555555555555@example.org:443" +
            "?security=tls&alpn=http%2F1.1"
        val profile = (LinkParser.parse(link) as ParseResult.Success).profile

        assertEquals(listOf("http/1.1"), profile.alpn)
        assertTrue(LinkParser.toLink(profile).contains("alpn=http%2F1.1"))
    }

    @Test
    fun `parses xhttp transport with flow`() {
        val link = "vless://d5e960ec-901a-4eb9-b49c-2f5593c6b48e@sharko.tech:443" +
            "?type=xhttp&security=tls&sni=sharko.tech&fp=chrome&flow=xtls-rprx-vision#Kot_2"
        val profile = (LinkParser.parse(link) as ParseResult.Success).profile

        assertEquals(Transport.XHTTP, profile.transport)
        assertEquals(Security.TLS, profile.security)
        assertEquals("xtls-rprx-vision", profile.flow)
        assertEquals("Kot_2", profile.name)
    }

    @Test
    fun `parses encryption and tcp header type`() {
        val link = "vless://d5e960ec-901a-4e9b-b49c-2f5593c6b48e@sharko.tech:443" +
            "?type=tcp&security=tls&sni=sharko.tech&fp=chrome&encryption=none" +
            "&headerType=http&flow=xtls-rprx-vision#Kot"
        val profile = (LinkParser.parse(link) as ParseResult.Success).profile

        assertEquals("none", profile.encryption)
        assertEquals("http", profile.headerType)
        assertEquals(Transport.TCP, profile.transport)
        val exported = LinkParser.toLink(profile)
        assertTrue(exported.contains("encryption=none"))
        assertTrue(exported.contains("headerType=http"))
    }

    @Test
    fun `absent encryption and header type stay null`() {
        val profile = (LinkParser.parse(vlessLink) as ParseResult.Success).profile
        assertEquals(null, profile.encryption)
        assertEquals(null, profile.headerType)
    }

    @Test
    fun `rejects every removed protocol scheme`() {
        val removed = listOf(
            "vmess://eyJ2IjoiMiJ9",
            "trojan://secret-pass@tr.sharko.tech:443#T",
            "ss://YWVzLTI1Ni1nY206cHc@ss.sharko.tech:8388#S",
            "tuic://user:pass@host:443",
            "wg://publickey@host:51820",
            "awg://publickey@host:51820"
        )
        removed.forEach { link ->
            val result = LinkParser.parse(link)
            assertEquals(link, ParseFailure.UNSUPPORTED_SCHEME, (result as ParseResult.Failure).reason)
        }
    }

    @Test
    fun `rejects empty link`() {
        val result = LinkParser.parse("   ")
        assertEquals(ParseFailure.EMPTY, (result as ParseResult.Failure).reason)
    }

    @Test
    fun `rejects http scheme in link parser`() {
        val result = LinkParser.parse("http://example.org:8080")
        assertEquals(ParseFailure.UNSUPPORTED_SCHEME, (result as ParseResult.Failure).reason)
    }

    @Test
    fun `detects subscription urls`() {
        assertTrue(LinkParser.isSubscriptionUrl("https://sharko.tech/subgeo/sub/example-token?name=Example"))
        assertTrue(LinkParser.isSubscriptionUrl("http://sharko.tech/sub/example"))
        assertEquals(false, LinkParser.isSubscriptionUrl(vlessLink))
        assertEquals(false, LinkParser.isSubscriptionUrl("https://sharko.tech/sub geo"))
    }

    @Test
    fun `rejects link without host`() {
        val result = LinkParser.parse("vless://uuid@:443?security=tls")
        assertEquals(ParseFailure.MISSING_HOST, (result as ParseResult.Failure).reason)
    }

    @Test
    fun `rejects invalid port`() {
        val result = LinkParser.parse("vless://uuid@example.org:99999?security=tls")
        assertEquals(ParseFailure.MISSING_PORT, (result as ParseResult.Failure).reason)
    }

    @Test
    fun `rejects missing credentials`() {
        val vless = LinkParser.parse("vless://example.org:443?security=tls")
        assertEquals(ParseFailure.MISSING_CREDENTIALS, (vless as ParseResult.Failure).reason)
    }

    @Test
    fun `imports many links and reports failures separately`() {
        val text = listOf(
            vlessLink,
            "",
            "ftp://nope",
            "trojan://pw@tr.example.org:443#T"
        ).joinToString("\n")
        val results = LinkParser.parseMany(text, now = 7L)
        assertEquals(3, results.size)
        assertEquals(1, results.count { it is ParseResult.Success })
        assertEquals(2, results.count { it is ParseResult.Failure })
    }

    @Test
    fun `source url is attached to every parsed node`() {
        val source = "https://sharko.tech/subgeo/sub/example"
        val profile = (LinkParser.parse(vlessLink, sourceUrl = source) as ParseResult.Success).profile
        assertEquals(source, profile.sourceUrl)
    }

    @Test
    fun `stable id depends on the link and is repeatable`() {
        val first = (LinkParser.parse(vlessLink) as ParseResult.Success).profile
        val second = (LinkParser.parse(vlessLink) as ParseResult.Success).profile
        val other = (LinkParser.parse(vlessLink.replace("443", "8443")) as ParseResult.Success).profile

        assertEquals(first.id, second.id)
        assertNotEquals(first.id, other.id)
        assertTrue(first.id.startsWith("n"))
    }

    @Test
    fun `round trip vless export keeps critical fields`() {
        val original = (LinkParser.parse(vlessLink) as ParseResult.Success).profile
        val exported = LinkParser.toLink(original)
        val reparsed = LinkParser.parse(exported)
        assertNotNull(reparsed)
        val profile = (reparsed as ParseResult.Success).profile
        assertEquals(original.address, profile.address)
        assertEquals(original.port, profile.port)
        assertEquals(original.identifier, profile.identifier)
        assertEquals(original.transport, profile.transport)
        assertEquals(original.security, profile.security)
        assertEquals(original.sni, profile.sni)
        assertEquals(original.publicKey, profile.publicKey)
    }

    @Test
    fun `parses ipv6 literal host`() {
        val link = "vless://uuid@[2001:db8::1]:443?security=tls"
        val profile = (LinkParser.parse(link) as ParseResult.Success).profile
        assertEquals("2001:db8::1", profile.address)
        assertEquals(443, profile.port)
    }

    @Test
    fun `decodes base64 subscription body into vless links`() {
        val encoded = Base64Codec.encode("$vlessLink\nvless://uuid@example.org:443?security=tls#OTHER")
        val body = SubscriptionParser.decodeBody(encoded)
        val links = SubscriptionParser.extractVlessLinks(body)

        assertEquals(2, links.size)
        assertEquals(vlessLink, links.first())
    }

    @Test
    fun `keeps plain text subscription body untouched`() {
        val body = SubscriptionParser.decodeBody("$vlessLink\nvmess://ignored")
        val links = SubscriptionParser.extractVlessLinks(body)

        assertEquals(listOf(vlessLink), links)
    }

    @Test
    fun `decodes subscription headers`() {
        val title = SubscriptionParser.decodeHeaderValue("base64:" + Base64Codec.encode("Kot_2"))
        assertEquals("Kot_2", title)
        assertEquals("plain title", SubscriptionParser.decodeHeaderValue("plain title"))
        assertEquals(null, SubscriptionParser.decodeHeaderValue("  "))
    }

    @Test
    fun `parses subscription user info header`() {
        val info = SubscriptionParser.parseUserInfo("upload=100; download=250; total=1000; expire=1767225600")

        assertEquals(100L, info.uploadBytes)
        assertEquals(250L, info.downloadBytes)
        assertEquals(350L, info.usedBytes)
        assertEquals(1000L, info.totalBytes)
        assertTrue(info.hasQuota)
        assertEquals(1_767_225_600_000L, info.expireAtMillis)
    }

    @Test
    fun `partially specified user info header keeps zero defaults`() {
        val info = SubscriptionParser.parseUserInfo("upload=0; download=0")

        assertEquals(0L, info.usedBytes)
        assertEquals(0L, info.totalBytes)
        assertEquals(false, info.hasQuota)
        assertEquals(null, info.expireAtMillis)
    }
}
