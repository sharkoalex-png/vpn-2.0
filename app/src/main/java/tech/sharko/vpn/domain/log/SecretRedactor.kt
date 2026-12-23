package tech.sharko.vpn.domain.log

object SecretRedactor {
    private val uuidPattern =
        Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")

    private val sensitiveKeys = listOf(
        "id", "uuid", "password", "passwd", "pwd", "pass", "auth", "token", "secret",
        "key", "privatekey", "publickey", "pbk", "sid", "psk", "shortid", "method"
    )

    private val sensitiveKeyPattern = Regex(
        "(\"?(?:" + sensitiveKeys.joinToString("|") + ")\"?\\s*[:=]\\s*)(\"([^\"]*)\"|'([^']*)'|[^\\s,;&}\\)]+)",
        RegexOption.IGNORE_CASE
    )

    private val userInfoPattern = Regex("(://)([^/@\\s]+)(@)")
    private val shadowsocksPayloadPattern = Regex("(ss://)([A-Za-z0-9+/=_-]{8,})")
    private val longSecretPattern = Regex("\\b[A-Za-z0-9+/]{32,}={0,2}\\b")

    fun redact(message: String): String {
        var result = message
        result = userInfoPattern.replace(result) { match -> "${match.groupValues[1]}***${match.groupValues[3]}" }
        result = shadowsocksPayloadPattern.replace(result) { match -> "${match.groupValues[1]}***" }
        result = uuidPattern.replace(result, "***")
        result = sensitiveKeyPattern.replace(result) { match ->
            val prefix = match.groupValues[1]
            val quote = if (match.value.contains('"')) "\"" else ""
            "$prefix$quote***$quote"
        }
        result = longSecretPattern.replace(result, "***")
        return result
    }
}
