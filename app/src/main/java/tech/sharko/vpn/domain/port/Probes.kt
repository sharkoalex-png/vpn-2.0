package tech.sharko.vpn.domain.port

import tech.sharko.vpn.domain.model.ServerProfile

interface LatencyProbe {
    suspend fun measure(profile: ServerProfile): Int?
}

interface CoreInfo {
    fun version(): String
}
