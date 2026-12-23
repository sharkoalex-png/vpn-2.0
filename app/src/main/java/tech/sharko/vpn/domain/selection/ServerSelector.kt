package tech.sharko.vpn.domain.selection

import tech.sharko.vpn.domain.model.ServerProfile

data class ServerSelection(
    val active: ServerProfile? = null,
    val alternates: List<ServerProfile> = emptyList()
)

object ServerSelector {
    fun rank(servers: List<ServerProfile>): List<ServerProfile> =
        servers.sortedWith(compareBy<ServerProfile>({ it.latencyMs ?: Int.MAX_VALUE }, { it.name.lowercase() }))

    fun choose(servers: List<ServerProfile>, preferredId: String? = null): ServerSelection {
        if (servers.isEmpty()) return ServerSelection()
        val preferred = preferredId?.let { id -> servers.firstOrNull { it.id == id } }
        val active = preferred ?: rank(servers).first()
        return ServerSelection(active = active, alternates = alternatesOf(active, servers))
    }

    fun alternatesOf(failed: ServerProfile, servers: List<ServerProfile>): List<ServerProfile> =
        rank(
            servers.filter { candidate ->
                candidate.id != failed.id &&
                    candidate.pairingKey == failed.pairingKey &&
                    candidate.transport != failed.transport
            }
        )

    fun nextOnFailure(
        failed: ServerProfile,
        servers: List<ServerProfile>,
        attemptedIds: Set<String>
    ): ServerProfile? =
        alternatesOf(failed, servers).firstOrNull { it.id !in attemptedIds }

    fun bestMeasured(servers: List<ServerProfile>): ServerProfile? =
        servers.filter { it.latencyMs != null }.minByOrNull { it.latencyMs ?: Int.MAX_VALUE }
}
