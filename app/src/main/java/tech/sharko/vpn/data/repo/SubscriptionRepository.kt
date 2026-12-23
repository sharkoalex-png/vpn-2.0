package tech.sharko.vpn.data.repo

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import tech.sharko.vpn.data.db.ServerDao
import tech.sharko.vpn.data.db.toEntity
import tech.sharko.vpn.data.net.SubscriptionClient
import tech.sharko.vpn.data.prefs.SubscriptionStore
import tech.sharko.vpn.domain.config.LinkParser
import tech.sharko.vpn.domain.config.SubscriptionParser
import tech.sharko.vpn.domain.model.LogLevel
import tech.sharko.vpn.domain.model.ParseResult
import tech.sharko.vpn.domain.model.ServerProfile
import tech.sharko.vpn.domain.model.SubscriptionInfo
import tech.sharko.vpn.domain.model.SubscriptionOutcome
import tech.sharko.vpn.domain.port.ServerGateway
import tech.sharko.vpn.domain.port.SubscriptionGateway

class SubscriptionRepository(
    private val store: SubscriptionStore,
    private val dao: ServerDao,
    private val client: SubscriptionClient,
    private val serverGateway: ServerGateway,
    private val eventLog: EventLog
) : SubscriptionGateway {

    override val subscription: Flow<SubscriptionInfo?> = store.subscription

    override suspend fun current(): SubscriptionInfo? = store.current()

    override suspend fun subscribe(url: String): SubscriptionOutcome {
        val normalized = url.trim()
        if (!LinkParser.isSubscriptionUrl(normalized)) {
            return SubscriptionOutcome(error = "INVALID_SUBSCRIPTION_URL")
        }
        return load(normalized)
    }

    override suspend fun refresh(): SubscriptionOutcome {
        val configured = store.current() ?: return SubscriptionOutcome(error = "NO_SUBSCRIPTION")
        return load(configured.url)
    }

    override suspend fun refreshIfDue() {
        val configured = store.current() ?: return
        if (!configured.isDue(System.currentTimeMillis())) return
        load(configured.url)
    }

    override suspend fun clear() {
        val configured = store.current()
        if (configured != null) dao.deleteBySource(configured.url)
        store.clear()
        eventLog.log(LogLevel.INFO, "SUBSCRIPTION_REMOVED", "subscription profile cleared")
    }

    private suspend fun load(url: String): SubscriptionOutcome {
        val previous = store.current()
        val payload = try {
            withContext(Dispatchers.IO) { client.fetch(url) }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            val message = error.message ?: "subscription request failed"
            eventLog.log(LogLevel.ERROR, "SUBSCRIPTION_FETCH_FAILED", message)
            val kept = previous?.copy(url = url, updatedAt = previous.updatedAt, lastError = message)
            if (kept != null) store.save(kept)
            return SubscriptionOutcome(info = kept, error = message)
        }

        val body = SubscriptionParser.decodeBody(payload.body)
        val links = SubscriptionParser.extractVlessLinks(body)
        if (links.isEmpty()) {
            eventLog.log(LogLevel.WARN, "SUBSCRIPTION_EMPTY", "no vless profiles in subscription payload")
            val kept = previous?.copy(url = url, lastError = "NO_VLESS_PROFILES")
            if (kept != null) store.save(kept)
            return SubscriptionOutcome(info = kept, error = "NO_VLESS_PROFILES")
        }

        val imported = ArrayList<ServerProfile>()
        val failures = ArrayList<ParseResult.Failure>()
        val now = System.currentTimeMillis()
        LinkParser.parseMany(links.joinToString("\n"), now = now, sourceUrl = url).forEach { result ->
            when (result) {
                is ParseResult.Success -> imported.add(result.profile)
                is ParseResult.Failure -> failures.add(result)
            }
        }
        if (imported.isEmpty()) {
            eventLog.log(LogLevel.WARN, "SUBSCRIPTION_REJECTED", "${failures.firstOrNull()?.code ?: "NO_VLESS_PROFILES"}")
            val kept = previous?.copy(url = url, lastError = failures.firstOrNull()?.code)
            if (kept != null) store.save(kept)
            return SubscriptionOutcome(failures = failures, info = kept, error = failures.firstOrNull()?.code)
        }

        if (previous != null && previous.url != url) dao.deleteBySource(previous.url)
        imported.forEach { serverGateway.save(it) }
        dao.deleteStaleForSource(url, imported.map { it.id })

        val info = SubscriptionInfo(
            url = url,
            title = SubscriptionParser.decodeHeaderValue(payload.header("profile-title"))
                ?: previous?.title,
            announce = SubscriptionParser.decodeHeaderValue(payload.header("announce")),
            botWords = SubscriptionParser.parseBotWords(payload.header("x-sharko-words"))
                .ifEmpty { previous?.botWords ?: emptyList() },
            userInfo = SubscriptionParser.parseUserInfo(payload.header("subscription-userinfo")),
            updateIntervalMinutes = SubscriptionParser.parseUpdateInterval(payload.header("profile-update-interval"))
                ?: previous?.updateIntervalMinutes,
            nodeCount = imported.size,
            updatedAt = now,
            lastError = null
        )
        store.save(info)
        eventLog.log(
            LogLevel.INFO,
            "SUBSCRIPTION_UPDATED",
            "nodes=${imported.size} rejected=${failures.size}"
        )
        return SubscriptionOutcome(imported = imported, failures = failures, info = info)
    }
}
