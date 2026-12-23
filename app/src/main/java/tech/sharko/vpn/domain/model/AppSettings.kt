package tech.sharko.vpn.domain.model

enum class AppLanguage(val id: String) {
    RU("ru"),
    EN("en");

    companion object {
        fun fromId(value: String?): AppLanguage =
            entries.firstOrNull { it.id.equals(value ?: "", ignoreCase = true) } ?: RU
    }
}

enum class DomainStrategy(val id: String) {
    IP_IF_NON_MATCH("IPIfNonMatch"),
    AS_IS("AsIs"),
    IP_ON_DEMAND("IPOnDemand");

    companion object {
        fun fromId(value: String?): DomainStrategy =
            entries.firstOrNull { it.id.equals(value ?: "", ignoreCase = true) } ?: IP_IF_NON_MATCH
    }
}

enum class RoutingOutbound(val id: String) {
    PROXY("proxy"),
    DIRECT("direct"),
    BLOCK("block")
}

data class RoutingRule(
    val matcher: String,
    val outbound: RoutingOutbound
)

data class AppSettings(
    val dnsPrimary: String = "1.1.1.1",
    val dnsSecondary: String = "8.8.8.8",
    val ipv6Enabled: Boolean = false,
    val autoStart: Boolean = false,
    val matrixBackground: Boolean = true,
    val language: AppLanguage = AppLanguage.RU,
    val mode: ConnectionMode = ConnectionMode.VPN,
    val socksPort: Int = 10808,
    val selectedServerId: String? = null,
    val domainStrategy: DomainStrategy = DomainStrategy.IP_IF_NON_MATCH,
    val routingRules: List<RoutingRule> = emptyList(),
    val splitTunnelingEnabled: Boolean = false,
    val splitBypassMode: Boolean = false,
    val selectedApplications: Set<String> = emptySet()
)
