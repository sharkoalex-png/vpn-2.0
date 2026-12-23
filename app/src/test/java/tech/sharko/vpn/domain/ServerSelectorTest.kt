package tech.sharko.vpn.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tech.sharko.vpn.domain.model.Protocol
import tech.sharko.vpn.domain.model.ServerProfile
import tech.sharko.vpn.domain.model.Transport
import tech.sharko.vpn.domain.selection.ServerSelector

class ServerSelectorTest {

    private fun node(
        id: String,
        name: String = id,
        transport: Transport = Transport.TCP,
        latency: Int? = null,
        address: String = "edge.sharko.tech",
        identifier: String = "uuid-1"
    ) = ServerProfile(
        id = id,
        name = name,
        protocol = Protocol.VLESS,
        address = address,
        port = 443,
        transport = transport,
        identifier = identifier,
        latencyMs = latency
    )

    @Test
    fun `auto select prefers the lowest measured ping`() {
        val servers = listOf(
            node("a", latency = 180),
            node("b", latency = 42),
            node("c", latency = null)
        )
        val selection = ServerSelector.choose(servers)
        assertEquals("b", selection.active?.id)
    }

    @Test
    fun `unmeasured nodes are ranked after measured ones`() {
        val servers = listOf(node("a", latency = null), node("b", latency = 900))
        assertEquals(listOf("b", "a"), ServerSelector.rank(servers).map { it.id })
    }

    @Test
    fun `explicit preference wins over ping ordering`() {
        val servers = listOf(node("a", latency = 10), node("b", latency = 200))
        assertEquals("b", ServerSelector.choose(servers, preferredId = "b").active?.id)
    }

    @Test
    fun `alternates are the same node on another transport`() {
        val tcp = node("tcp", transport = Transport.TCP, latency = 50)
        val xhttp = node("xhttp", transport = Transport.XHTTP, latency = 90)
        val otherNode = node("other", transport = Transport.XHTTP, address = "another.sharko.tech")

        val alternates = ServerSelector.alternatesOf(tcp, listOf(tcp, xhttp, otherNode))

        assertEquals(listOf("xhttp"), alternates.map { it.id })
    }

    @Test
    fun `failover skips already attempted transports`() {
        val tcp = node("tcp", transport = Transport.TCP)
        val xhttp = node("xhttp", transport = Transport.XHTTP)
        val hysteria = node("hysteria", transport = Transport.HYSTERIA)

        val next = ServerSelector.nextOnFailure(tcp, listOf(tcp, xhttp, hysteria), setOf("tcp", "xhttp"))

        assertEquals("hysteria", next?.id)
        assertNull(ServerSelector.nextOnFailure(tcp, listOf(tcp), setOf("tcp")))
    }

    @Test
    fun `empty subscription yields no selection`() {
        val selection = ServerSelector.choose(emptyList())
        assertNull(selection.active)
        assertTrue(selection.alternates.isEmpty())
    }
}
