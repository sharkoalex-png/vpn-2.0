package tech.sharko.vpn.domain.model

enum class LogLevel { INFO, WARN, ERROR }

data class LogRecord(
    val id: Long = 0L,
    val timestamp: Long,
    val level: LogLevel,
    val code: String,
    val message: String
)
