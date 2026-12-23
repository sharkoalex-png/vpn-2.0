package tech.sharko.vpn.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import tech.sharko.vpn.domain.model.LogLevel
import tech.sharko.vpn.domain.model.LogRecord
import tech.sharko.vpn.domain.model.Protocol
import tech.sharko.vpn.domain.model.Security
import tech.sharko.vpn.domain.model.ServerProfile
import tech.sharko.vpn.domain.model.Transport

@Entity(tableName = "servers")
data class ServerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val protocol: String,
    val address: String,
    val port: Int,
    val transport: String,
    val security: String,
    val identifier: String?,
    val password: String?,
    val obfs: String?,
    val obfsPassword: String?,
    val encryption: String?,
    val flow: String?,
    val sni: String?,
    val host: String?,
    val path: String?,
    val serviceName: String?,
    val headerType: String?,
    val fingerprint: String?,
    val publicKey: String?,
    val shortId: String?,
    val spiderX: String?,
    val allowInsecure: Boolean,
    val sourceUrl: String?,
    val latencyMs: Int?,
    val latencyCheckedAt: Long?,
    val createdAt: Long
)

@Entity(tableName = "logs")
data class LogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestamp: Long,
    val level: String,
    val code: String,
    val message: String
)

fun ServerEntity.toDomain(): ServerProfile = ServerProfile(
    id = id,
    name = name,
    protocol = Protocol.fromId(protocol) ?: Protocol.VLESS,
    address = address,
    port = port,
    transport = Transport.fromId(transport),
    security = Security.fromId(security),
    identifier = identifier,
    password = password,
    obfs = obfs,
    obfsPassword = obfsPassword,
    encryption = encryption,
    flow = flow,
    sni = sni,
    host = host,
    path = path,
    serviceName = serviceName,
    headerType = headerType,
    fingerprint = fingerprint,
    publicKey = publicKey,
    shortId = shortId,
    spiderX = spiderX,
    allowInsecure = allowInsecure,
    sourceUrl = sourceUrl,
    latencyMs = latencyMs,
    latencyCheckedAt = latencyCheckedAt,
    createdAt = createdAt
)

fun ServerProfile.toEntity(): ServerEntity = ServerEntity(
    id = id,
    name = name,
    protocol = protocol.id,
    address = address,
    port = port,
    transport = transport.id,
    security = security.id,
    identifier = identifier,
    password = password,
    obfs = obfs,
    obfsPassword = obfsPassword,
    encryption = encryption,
    flow = flow,
    sni = sni,
    host = host,
    path = path,
    serviceName = serviceName,
    headerType = headerType,
    fingerprint = fingerprint,
    publicKey = publicKey,
    shortId = shortId,
    spiderX = spiderX,
    allowInsecure = allowInsecure,
    sourceUrl = sourceUrl,
    latencyMs = latencyMs,
    latencyCheckedAt = latencyCheckedAt,
    createdAt = createdAt
)

fun LogEntity.toDomain(): LogRecord = LogRecord(
    id = id,
    timestamp = timestamp,
    level = LogLevel.entries.firstOrNull { it.name == level } ?: LogLevel.INFO,
    code = code,
    message = message
)
