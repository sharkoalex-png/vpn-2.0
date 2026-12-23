package tech.sharko.vpn.domain.model

data class SubscriptionUserInfo(
    val uploadBytes: Long = 0L,
    val downloadBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val expireAtSeconds: Long? = null
) {
    val usedBytes: Long get() = uploadBytes + downloadBytes

    val hasQuota: Boolean get() = totalBytes > 0L

    val expireAtMillis: Long? get() = expireAtSeconds?.takeIf { it > 0L }?.times(1000L)
}

data class SubscriptionInfo(
    val url: String,
    val title: String? = null,
    val announce: String? = null,
    val userInfo: SubscriptionUserInfo = SubscriptionUserInfo(),
    val updateIntervalMinutes: Int? = null,
    val nodeCount: Int = 0,
    val updatedAt: Long? = null,
    val lastError: String? = null,
    val botWords: List<String> = emptyList()
) {
    val isConfigured: Boolean get() = url.isNotBlank()

    fun isDue(now: Long): Boolean {
        val interval = (updateIntervalMinutes ?: DEFAULT_INTERVAL_MINUTES).coerceAtLeast(1)
        val last = updatedAt ?: return true
        return now - last >= interval * 60_000L
    }

    companion object {
        const val DEFAULT_INTERVAL_MINUTES = 15
    }
}

data class SubscriptionOutcome(
    val imported: List<ServerProfile> = emptyList(),
    val failures: List<ParseResult.Failure> = emptyList(),
    val info: SubscriptionInfo? = null,
    val error: String? = null
) {
    val isEmpty: Boolean get() = imported.isEmpty() && failures.isEmpty()
}
