package tech.sharko.vpn.data.repo

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import tech.sharko.vpn.domain.model.ServerProfile
import tech.sharko.vpn.domain.port.LatencyProbe
import java.net.InetSocketAddress
import java.net.Socket

class TcpLatencyProbe(private val timeoutMillis: Int = 2500) : LatencyProbe {
    override suspend fun measure(profile: ServerProfile): Int? = withContext(Dispatchers.IO) {
        val socket = Socket()
        try {
            val started = System.nanoTime()
            socket.connect(InetSocketAddress(profile.address, profile.port), timeoutMillis)
            ((System.nanoTime() - started) / 1_000_000L).toInt()
        } catch (error: Exception) {
            null
        } finally {
            runCatching { socket.close() }
        }
    }
}
