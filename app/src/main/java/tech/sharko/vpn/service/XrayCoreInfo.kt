package tech.sharko.vpn.service

import tech.sharko.vpn.domain.port.CoreInfo

class XrayCoreInfo : CoreInfo {
    override fun version(): String = runCatching { libv2ray.Libv2ray.checkVersionX() }
        .getOrDefault("unavailable")
}
