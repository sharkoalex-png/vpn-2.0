package tech.sharko.vpn.data.repo

import tech.sharko.vpn.domain.model.LogLevel

interface EventLog {
    suspend fun log(level: LogLevel, code: String, message: String)
}
