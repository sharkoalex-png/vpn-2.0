package tech.sharko.vpn.data.repo

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tech.sharko.vpn.data.db.LogDao
import tech.sharko.vpn.data.db.LogEntity
import tech.sharko.vpn.data.db.toDomain
import tech.sharko.vpn.domain.log.SecretRedactor
import tech.sharko.vpn.domain.model.LogLevel
import tech.sharko.vpn.domain.model.LogRecord
import tech.sharko.vpn.domain.port.LogGateway
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LogRepository(private val dao: LogDao) : EventLog, LogGateway {

    override fun observe(): Flow<List<LogRecord>> = dao.observeAll().map { records -> records.map(LogEntity::toDomain) }

    override suspend fun log(level: LogLevel, code: String, message: String) {
        dao.insert(
            LogEntity(
                timestamp = System.currentTimeMillis(),
                level = level.name,
                code = code,
                message = SecretRedactor.redact(message)
            )
        )
    }

    override suspend fun clear() = dao.clear()

    suspend fun trim(olderThanMillis: Long) = dao.deleteOlderThan(System.currentTimeMillis() - olderThanMillis)

    override suspend fun exportSnapshot(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        return buildString {
            appendLine("SHARKO TECH // LOCAL EVENT JOURNAL")
            appendLine("GENERATED: ${formatter.format(Date())}")
            appendLine("------------------------------------------------------------")
            dao.snapshot().asReversed().forEach { entry ->
                val record = entry.toDomain()
                append(formatter.format(Date(record.timestamp)))
                append("  [").append(record.level.name.padEnd(5)).append("] ")
                append(record.code.padEnd(22)).append("  ")
                appendLine(record.message)
            }
        }
    }
}
