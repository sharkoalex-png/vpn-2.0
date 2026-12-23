package tech.sharko.vpn.domain.model

enum class ConnectionMode(val id: String) {
    VPN("vpn"),
    PROXY("proxy");

    companion object {
        fun fromId(value: String?): ConnectionMode =
            entries.firstOrNull { it.id.equals(value ?: "", ignoreCase = true) } ?: VPN
    }
}

enum class ConnectionPhase { DISCONNECTED, CONNECTING, CONNECTED, DISCONNECTING, ERROR }

data class VpnStatus(
    val phase: ConnectionPhase = ConnectionPhase.DISCONNECTED,
    val mode: ConnectionMode = ConnectionMode.VPN,
    val nodeLabel: String? = null,
    val protocolLabel: String? = null,
    val connectedAt: Long? = null,
    val bytesUp: Long = 0L,
    val bytesDown: Long = 0L,
    val socksPort: Int = 0,
    val message: String? = null
) {
    val isBusy: Boolean
        get() = phase == ConnectionPhase.CONNECTING || phase == ConnectionPhase.DISCONNECTING

    val isConnected: Boolean get() = phase == ConnectionPhase.CONNECTED

    fun elapsedSeconds(now: Long): Long =
        connectedAt?.takeIf { phase == ConnectionPhase.CONNECTED }?.let { ((now - it).coerceAtLeast(0L)) / 1000L } ?: 0L
}
