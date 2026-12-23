package tech.sharko.vpn.domain.config

import tech.sharko.vpn.domain.model.ParseFailure
import tech.sharko.vpn.domain.model.ParseResult
import tech.sharko.vpn.domain.model.Protocol
import tech.sharko.vpn.domain.model.Security
import tech.sharko.vpn.domain.model.ServerProfile
import tech.sharko.vpn.domain.model.Transport
import java.security.MessageDigest

object LinkParser {
    const val VLESS_SCHEME = "vless"
    const val HYSTERIA2_SCHEME = "hysteria2"
    private val HYSTERIA2_SCHEMES = setOf("hysteria2", "hy2")

    fun parse(raw: String, now: Long = System.currentTimeMillis(), sourceUrl: String? = null): ParseResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ParseResult.Failure(ParseFailure.EMPTY, "link is empty")
        val schemeEnd = trimmed.indexOf("://")
        if (schemeEnd <= 0) return ParseResult.Failure(ParseFailure.MALFORMED, "missing scheme separator")
        val scheme = trimmed.substring(0, schemeEnd).lowercase()
        return when {
            scheme == VLESS_SCHEME -> parseVless(trimmed, now, sourceUrl)
            scheme in HYSTERIA2_SCHEMES -> parseHysteria2(trimmed, now, sourceUrl)
            else -> ParseResult.Failure(ParseFailure.UNSUPPORTED_SCHEME, "scheme '$scheme' is not supported")
        }
    }

    fun parseMany(
        text: String,
        now: Long = System.currentTimeMillis(),
        sourceUrl: String? = null
    ): List<ParseResult> =
        text.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { parse(it, now, sourceUrl) }
            .toList()

    fun isSubscriptionUrl(value: String): Boolean = SubscriptionParser.isSubscriptionUrl(value)

    fun stableId(link: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(link.trim().toByteArray(Charsets.UTF_8))
        return buildString {
            append("n")
            digest.take(12).forEach { byte -> append("%02x".format(byte)) }
        }
    }

    fun toLink(profile: ServerProfile): String {
        val label = PercentCodec.encode(profile.name)
        if (profile.protocol == Protocol.HYSTERIA2) {
            return buildString {
                append(HYSTERIA2_SCHEME).append("://")
                append(PercentCodec.encode(profile.password.orEmpty()))
                append('@').append(profile.endpoint)
                profile.sni?.takeIf { it.isNotBlank() }?.let { append("?sni=").append(PercentCodec.encode(it)) }
                profile.obfs?.takeIf { it.isNotBlank() }?.let { append("&obfs=").append(PercentCodec.encode(it)) }
                profile.obfsPassword?.takeIf { it.isNotBlank() }?.let { append("&obfs-password=").append(PercentCodec.encode(it)) }
                if (profile.alpn.isNotEmpty()) append("&alpn=").append(PercentCodec.encode(profile.alpn.joinToString(",")))
                if (profile.allowInsecure) append("&insecure=1")
                append('#').append(label)
            }
        }
        return buildString {
            append("vless://").append(profile.identifier.orEmpty())
            append('@').append(profile.endpoint)
            append("?type=").append(profile.transport.id)
            append("&security=").append(profile.security.id)
            profile.sni?.takeIf { it.isNotBlank() }?.let { append("&sni=").append(PercentCodec.encode(it)) }
            profile.alpn.takeIf { it.isNotEmpty() }?.let {
                append("&alpn=").append(PercentCodec.encode(it.joinToString(",")))
            }
            profile.fingerprint?.takeIf { it.isNotBlank() }?.let { append("&fp=").append(PercentCodec.encode(it)) }
            profile.publicKey?.takeIf { it.isNotBlank() }?.let { append("&pbk=").append(PercentCodec.encode(it)) }
            profile.shortId?.takeIf { it.isNotBlank() }?.let { append("&sid=").append(PercentCodec.encode(it)) }
            profile.spiderX?.takeIf { it.isNotBlank() }?.let { append("&spx=").append(PercentCodec.encode(it)) }
            profile.encryption?.takeIf { it.isNotBlank() }?.let { append("&encryption=").append(PercentCodec.encode(it)) }
            profile.flow?.takeIf { it.isNotBlank() }?.let { append("&flow=").append(PercentCodec.encode(it)) }
            profile.path?.takeIf { it.isNotBlank() }?.let { append("&path=").append(PercentCodec.encode(it)) }
            profile.host?.takeIf { it.isNotBlank() }?.let { append("&host=").append(PercentCodec.encode(it)) }
            profile.serviceName?.takeIf { it.isNotBlank() }?.let { append("&serviceName=").append(PercentCodec.encode(it)) }
            profile.headerType?.takeIf { it.isNotBlank() }?.let { append("&headerType=").append(PercentCodec.encode(it)) }
            append('#').append(label)
        }
    }

    private fun parseHysteria2(link: String, now: Long, sourceUrl: String?): ParseResult {
        val parts = splitLink(normalizeHysteriaLink(link))
            ?: return ParseResult.Failure(ParseFailure.MALFORMED, "cannot split link")
        val password = parts.userInfo?.let { PercentCodec.decode(it) }
        if (password.isNullOrBlank()) {
            return ParseResult.Failure(ParseFailure.MISSING_CREDENTIALS, "Hysteria2 requires an auth password")
        }
        val host = validateHost(parts.host) ?: return ParseResult.Failure(ParseFailure.MISSING_HOST, "host is empty or invalid")
        val query = parts.query
        val port = validatePort(parts.port) ?: DEFAULT_HYSTERIA2_PORT
        val sni = query["sni"] ?: query["peer"] ?: query["host"] ?: host
        val alpn = query["alpn"]?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
        return ParseResult.Success(
            ServerProfile(
                id = stableId(link),
                name = parts.fragment?.takeIf { it.isNotBlank() } ?: "$host:$port",
                protocol = Protocol.HYSTERIA2,
                address = host,
                port = port,
                transport = Transport.HYSTERIA,
                security = Security.TLS,
                password = password,
                sni = sni,
                alpn = alpn,
                obfs = query["obfs"]?.takeIf { it.isNotBlank() },
                obfsPassword = query["obfs-password"]?.takeIf { it.isNotBlank() },
                fingerprint = query["fp"]?.takeIf { it.isNotBlank() },
                allowInsecure = query["insecure"].toBooleanFlag(),
                sourceUrl = sourceUrl,
                createdAt = now
            )
        )
    }

    private const val DEFAULT_HYSTERIA2_PORT = 443

    private fun normalizeHysteriaLink(link: String): String {
        val afterScheme = link.substringAfter("://", "")
        if (afterScheme.isEmpty()) return link
        val authorityEnd = afterScheme.indexOfFirst { it == '?' || it == '#' || it == '/' }
        val authority = if (authorityEnd >= 0) afterScheme.substring(0, authorityEnd) else afterScheme
        val rest = if (authorityEnd >= 0) afterScheme.substring(authorityEnd) else ""
        val hostPort = authority.substringAfterLast('@')
        val hasPort = if (hostPort.startsWith("[")) hostPort.contains("]:") else hostPort.contains(':')
        if (hasPort) return link
        return "$HYSTERIA2_SCHEME://$authority:$DEFAULT_HYSTERIA2_PORT$rest"
    }

    private fun parseVless(link: String, now: Long, sourceUrl: String?): ParseResult {
        val parts = splitLink(link) ?: return ParseResult.Failure(ParseFailure.MALFORMED, "cannot split link")
        val userInfo = parts.userInfo
        if (userInfo.isNullOrBlank()) {
            return ParseResult.Failure(ParseFailure.MISSING_CREDENTIALS, "VLESS requires a UUID")
        }
        val host = validateHost(parts.host) ?: return ParseResult.Failure(ParseFailure.MISSING_HOST, "host is empty or invalid")
        val port = validatePort(parts.port) ?: return ParseResult.Failure(ParseFailure.MISSING_PORT, "port must be 1..65535")
        val query = parts.query
        return ParseResult.Success(
            ServerProfile(
                id = stableId(link),
                name = parts.fragment?.takeIf { it.isNotBlank() } ?: "$host:$port",
                protocol = Protocol.VLESS,
                address = host,
                port = port,
                transport = Transport.fromId(query["type"]),
                security = Security.fromId(query["security"]),
                identifier = PercentCodec.decode(userInfo),
                encryption = query["encryption"]?.takeIf { it.isNotBlank() },
                flow = query["flow"]?.takeIf { it.isNotBlank() },
                sni = (query["sni"] ?: query["serverName"])?.takeIf { it.isNotBlank() },
                alpn = query["alpn"]?.split(',')?.filter(String::isNotBlank).orEmpty(),
                host = (query["host"] ?: query["authority"])?.takeIf { it.isNotBlank() },
                path = query["path"]?.takeIf { it.isNotBlank() },
                serviceName = query["serviceName"]?.takeIf { it.isNotBlank() },
                headerType = query["headerType"]?.takeIf { it.isNotBlank() },
                fingerprint = query["fp"]?.takeIf { it.isNotBlank() },
                publicKey = query["pbk"]?.takeIf { it.isNotBlank() },
                shortId = query["sid"]?.takeIf { it.isNotBlank() },
                spiderX = query["spx"]?.takeIf { it.isNotBlank() },
                allowInsecure = query["allowInsecure"].toBooleanFlag(),
                sourceUrl = sourceUrl,
                createdAt = now
            )
        )
    }

    private data class LinkParts(
        val userInfo: String?,
        val host: String,
        val port: String,
        val query: Map<String, String>,
        val fragment: String?
    )

    private fun splitLink(link: String): LinkParts? {
        val afterScheme = link.substringAfter("://", "")
        if (afterScheme.isEmpty()) return null
        val fragment = if (afterScheme.contains('#')) {
            PercentCodec.decode(afterScheme.substringAfter('#'))
        } else {
            null
        }
        val beforeFragment = afterScheme.substringBefore('#')
        val queryString = beforeFragment.substringAfter('?', "")
        val authority = beforeFragment.substringBefore('?')
        val query = parseQuery(queryString)
        val userInfo = if (authority.contains('@')) authority.substringBeforeLast('@') else null
        val hostPort = if (authority.contains('@')) authority.substringAfterLast('@') else authority
        if (hostPort.isBlank()) return null
        val hostPortParts = splitHostPort(hostPort) ?: return null
        return LinkParts(
            userInfo = userInfo,
            host = hostPortParts.first,
            port = hostPortParts.second,
            query = query,
            fragment = fragment
        )
    }

    private fun splitHostPort(value: String): Pair<String, String>? {
        val trimmed = value.trim().trim('/')
        if (trimmed.isEmpty()) return null
        return if (trimmed.startsWith("[")) {
            val end = trimmed.indexOf(']')
            if (end <= 1) return null
            val host = trimmed.substring(1, end)
            val port = trimmed.substring(end + 1).removePrefix(":")
            host to port
        } else {
            val separator = trimmed.lastIndexOf(':')
            if (separator < 0) return null
            trimmed.substring(0, separator) to trimmed.substring(separator + 1)
        }
    }

    private fun parseQuery(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        val result = LinkedHashMap<String, String>()
        query.split('&').forEach { pair ->
            if (pair.isBlank()) return@forEach
            val key = pair.substringBefore('=').trim()
            val rawValue = if (pair.contains('=')) pair.substringAfter('=') else ""
            if (key.isNotEmpty()) result[key] = PercentCodec.decode(rawValue)
        }
        return result
    }

    private fun validateHost(host: String?): String? {
        val value = host?.trim()?.removeSurrounding("[", "]").orEmpty()
        if (value.isEmpty()) return null
        if (value.any { it.isWhitespace() }) return null
        if (!value.contains(':')) {
            val allowed = value.all { it.isLetterOrDigit() || it == '.' || it == '-' || it == '_' }
            if (!allowed) return null
        }
        return value
    }

    private fun validatePort(port: String?): Int? {
        val value = port?.trim()?.toIntOrNull() ?: return null
        return value.takeIf { it in 1..65535 }
    }

    private fun String?.toBooleanFlag(): Boolean =
        this != null && (equals("1") || equals("true", ignoreCase = true))
}
