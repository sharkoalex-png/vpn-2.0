package tech.sharko.vpn.domain.model

enum class Protocol(val id: String, val display: String) {
    VLESS("vless", "VLESS"),
    HYSTERIA2("hysteria2", "HYSTERIA2");

    companion object {
        fun fromId(value: String): Protocol? =
            entries.firstOrNull { it.id.equals(value, ignoreCase = true) || it.name.equals(value, ignoreCase = true) }
    }
}

enum class Transport(val id: String, val display: String) {
    TCP("tcp", "TCP"),
    WS("ws", "WS"),
    GRPC("grpc", "GRPC"),
    XHTTP("xhttp", "XHTTP"),
    HTTP_UPGRADE("httpupgrade", "HTTPUPGRADE"),
    H2("h2", "H2"),
    HYSTERIA("hysteria", "HYSTERIA");

    companion object {
        fun fromId(value: String?): Transport =
            entries.firstOrNull { it.id.equals(value ?: "", ignoreCase = true) } ?: TCP
    }
}

enum class Security(val id: String, val display: String) {
    NONE("none", "NONE"),
    TLS("tls", "TLS"),
    REALITY("reality", "REALITY");

    companion object {
        fun fromId(value: String?): Security =
            entries.firstOrNull { it.id.equals(value ?: "", ignoreCase = true) } ?: NONE
    }
}

data class ServerProfile(
    val id: String,
    val name: String,
    val protocol: Protocol,
    val address: String,
    val port: Int,
    val transport: Transport = Transport.TCP,
    val security: Security = Security.NONE,
    val identifier: String? = null,
    val password: String? = null,
    val obfs: String? = null,
    val obfsPassword: String? = null,
    val encryption: String? = null,
    val flow: String? = null,
    val sni: String? = null,
    val alpn: List<String> = emptyList(),
    val host: String? = null,
    val path: String? = null,
    val serviceName: String? = null,
    val headerType: String? = null,
    val fingerprint: String? = null,
    val publicKey: String? = null,
    val shortId: String? = null,
    val spiderX: String? = null,
    val allowInsecure: Boolean = false,
    val sourceUrl: String? = null,
    val latencyMs: Int? = null,
    val latencyCheckedAt: Long? = null,
    val createdAt: Long = 0L
) {
    val endpoint: String get() = "$address:$port"

    val protocolLabel: String get() = protocol.display

    val transportLabel: String get() = transport.display

    val securityLabel: String get() = security.display

    val securityLine: String
        get() = if (security == Security.NONE) transportLabel else "$transportLabel / $securityLabel"

    val pairingKey: String
        get() = "$address:$port|${identifier.orEmpty()}|${password.orEmpty()}"
}
