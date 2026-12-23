package tech.sharko.vpn.domain.config

import tech.sharko.vpn.domain.model.AppSettings
import tech.sharko.vpn.domain.model.RoutingOutbound
import tech.sharko.vpn.domain.model.RoutingRule

object RoutingPresets {
    val ruDirect: List<RoutingRule> = listOf(
        RoutingRule("geosite:private", RoutingOutbound.DIRECT),
        RoutingRule("geoip:private", RoutingOutbound.DIRECT),
        RoutingRule("geosite:category-ru", RoutingOutbound.DIRECT),
        RoutingRule("geoip:ru", RoutingOutbound.DIRECT)
    )

    fun complementaryRules(settings: AppSettings, geoAssetsAvailable: Boolean): List<RoutingRule> {
        if (!geoAssetsAvailable) return emptyList()
        val existing = settings.routingRules.map { it.matcher to it.outbound }.toSet()
        return ruDirect.filterNot { (it.matcher to it.outbound) in existing }
    }
}
