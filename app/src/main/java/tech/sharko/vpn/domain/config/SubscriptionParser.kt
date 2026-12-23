package tech.sharko.vpn.domain.config

import tech.sharko.vpn.domain.model.SubscriptionUserInfo

object SubscriptionParser {
    private const val BASE64_PREFIX = "base64:"
    private val vlessPattern = Regex("vless://[^\\s\"'<>]+")

    fun isSubscriptionUrl(value: String): Boolean {
        val trimmed = value.trim()
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) return false
        return !trimmed.contains(' ')
    }

    fun decodeBody(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.contains("://")) return trimmed
        val decoded = Base64Codec.decodeToString(trimmed)
            ?: return trimmed
        return if (decoded.contains("://")) decoded.trim() else trimmed
    }

    fun extractVlessLinks(body: String): List<String> =
        body.lineSequence()
            .flatMap { line -> vlessPattern.findAll(line).map { it.value } }
            .map { it.trim() }
            .filter { it.length > "vless://".length }
            .distinct()
            .toList()

    fun decodeHeaderValue(value: String?): String? {
        val raw = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (!raw.startsWith(BASE64_PREFIX, ignoreCase = true)) return raw
        val payload = raw.substring(BASE64_PREFIX.length).trim()
        return Base64Codec.decodeToString(payload)?.trim()?.takeIf { it.isNotEmpty() } ?: raw
    }

    fun parseUserInfo(value: String?): SubscriptionUserInfo {
        val raw = value?.trim()?.takeIf { it.isNotEmpty() } ?: return SubscriptionUserInfo()
        val fields = raw.split(';')
            .mapNotNull { part ->
                val key = part.substringBefore('=', "").trim().lowercase()
                val fieldValue = part.substringAfter('=', "").trim().toLongOrNull()
                if (key.isEmpty() || fieldValue == null) null else key to fieldValue
            }
            .toMap()
        return SubscriptionUserInfo(
            uploadBytes = fields["upload"] ?: 0L,
            downloadBytes = fields["download"] ?: 0L,
            totalBytes = fields["total"] ?: 0L,
            expireAtSeconds = fields["expire"]?.takeIf { it > 0L }
        )
    }

    fun parseUpdateInterval(value: String?): Int? =
        value?.trim()?.toIntOrNull()?.takeIf { it > 0 }
            ?.let { hours -> (hours * 60).coerceAtMost(MAX_INTERVAL_MINUTES) }

    const val MAX_INTERVAL_MINUTES = 15
    const val MAX_BOT_WORDS = 16
    private const val MAX_BOT_WORD_CELLS = 24

    fun parseBotWords(value: String?): List<String> {
        val decoded = decodeHeaderValue(value) ?: return emptyList()
        return decoded.split('|', '\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { raw ->
                if (raw.codePointCount(0, raw.length) <= MAX_BOT_WORD_CELLS) {
                    raw
                } else {
                    raw.substring(0, raw.offsetByCodePoints(0, MAX_BOT_WORD_CELLS))
                }
            }
            .distinct()
            .take(MAX_BOT_WORDS)
    }
}
