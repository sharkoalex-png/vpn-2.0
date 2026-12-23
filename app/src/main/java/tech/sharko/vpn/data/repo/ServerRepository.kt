package tech.sharko.vpn.data.repo

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tech.sharko.vpn.data.db.ServerDao
import tech.sharko.vpn.data.db.toDomain
import tech.sharko.vpn.data.db.toEntity
import tech.sharko.vpn.domain.config.LinkParser
import tech.sharko.vpn.domain.model.ImportReport
import tech.sharko.vpn.domain.model.LogLevel
import tech.sharko.vpn.domain.model.ParseResult
import tech.sharko.vpn.domain.model.ServerProfile
import tech.sharko.vpn.domain.port.ServerGateway

class ServerRepository(
    private val dao: ServerDao,
    private val eventLog: EventLog
) : ServerGateway {
    override fun observeServers(): Flow<List<ServerProfile>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun find(id: String?): ServerProfile? =
        id?.let { dao.findById(it) }?.toDomain()

    suspend fun count(): Int = dao.count()

    override suspend fun save(profile: ServerProfile) {
        dao.upsert(profile.toEntity())
    }

    override suspend fun delete(id: String) {
        dao.delete(id)
    }

    override suspend fun updateLatency(id: String, latencyMs: Int?) {
        dao.updateLatency(id, latencyMs, System.currentTimeMillis())
    }

    override suspend fun import(text: String): ImportReport {
        val imported = ArrayList<ServerProfile>()
        val failures = ArrayList<ParseResult.Failure>()
        LinkParser.parseMany(text).forEach { result ->
            when (result) {
                is ParseResult.Success -> {
                    dao.upsert(result.profile.toEntity())
                    imported.add(result.profile)
                }
                is ParseResult.Failure -> failures.add(result)
            }
        }
        if (imported.isEmpty()) {
            failures.forEach { failure ->
                eventLog.log(LogLevel.WARN, "IMPORT_REJECTED", "${failure.code}: ${failure.detail}")
            }
        } else {
            eventLog.log(
                LogLevel.INFO,
                "IMPORT_COMPLETED",
                "imported=${imported.size} rejected=${failures.size}"
            )
        }
        return ImportReport(imported, failures)
    }
}
