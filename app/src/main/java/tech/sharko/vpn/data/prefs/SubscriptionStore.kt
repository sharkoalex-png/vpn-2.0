package tech.sharko.vpn.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import tech.sharko.vpn.domain.model.SubscriptionInfo
import tech.sharko.vpn.domain.model.SubscriptionUserInfo

private val Context.subscriptionDataStore: DataStore<Preferences> by preferencesDataStore(name = "sharko_subscription")

class SubscriptionStore(private val context: Context) {

    private object Keys {
        val url = stringPreferencesKey("url")
        val title = stringPreferencesKey("title")
        val announce = stringPreferencesKey("announce")
        val botWords = stringPreferencesKey("bot_words")
        val upload = longPreferencesKey("upload")
        val download = longPreferencesKey("download")
        val total = longPreferencesKey("total")
        val expire = longPreferencesKey("expire")
        val interval = intPreferencesKey("interval")
        val nodeCount = intPreferencesKey("node_count")
        val updatedAt = longPreferencesKey("updated_at")
        val lastError = stringPreferencesKey("last_error")
    }

    val subscription: Flow<SubscriptionInfo?> = context.subscriptionDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences -> preferences.toInfo() }

    suspend fun current(): SubscriptionInfo? =
        context.subscriptionDataStore.data.catch { emit(emptyPreferences()) }.first().toInfo()

    suspend fun save(info: SubscriptionInfo) {
        context.subscriptionDataStore.edit { preferences ->
            preferences[Keys.url] = info.url
            preferences.setOrRemove(Keys.title, info.title)
            preferences.setOrRemove(Keys.announce, info.announce)
            preferences.setOrRemove(Keys.botWords, info.botWords.takeIf { it.isNotEmpty() }?.joinToString("\n"))
            preferences[Keys.upload] = info.userInfo.uploadBytes
            preferences[Keys.download] = info.userInfo.downloadBytes
            preferences[Keys.total] = info.userInfo.totalBytes
            val expire = info.userInfo.expireAtSeconds
            if (expire == null) preferences.remove(Keys.expire) else preferences[Keys.expire] = expire
            val interval = info.updateIntervalMinutes
            if (interval == null) preferences.remove(Keys.interval) else preferences[Keys.interval] = interval
            preferences[Keys.nodeCount] = info.nodeCount
            val updatedAt = info.updatedAt
            if (updatedAt == null) preferences.remove(Keys.updatedAt) else preferences[Keys.updatedAt] = updatedAt
            preferences.setOrRemove(Keys.lastError, info.lastError)
        }
    }

    suspend fun clear() {
        context.subscriptionDataStore.edit { preferences -> preferences.clear() }
    }

    private fun Preferences.toInfo(): SubscriptionInfo? {
        val url = this[Keys.url]?.takeIf { it.isNotBlank() } ?: return null
        return SubscriptionInfo(
            url = url,
            title = this[Keys.title],
            announce = this[Keys.announce],
            botWords = this[Keys.botWords]
                ?.split('\n')
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: emptyList(),
            userInfo = SubscriptionUserInfo(
                uploadBytes = this[Keys.upload] ?: 0L,
                downloadBytes = this[Keys.download] ?: 0L,
                totalBytes = this[Keys.total] ?: 0L,
                expireAtSeconds = this[Keys.expire]
            ),
            updateIntervalMinutes = this[Keys.interval],
            nodeCount = this[Keys.nodeCount] ?: 0,
            updatedAt = this[Keys.updatedAt],
            lastError = this[Keys.lastError]
        )
    }

    private fun androidx.datastore.preferences.core.MutablePreferences.setOrRemove(
        key: Preferences.Key<String>,
        value: String?
    ) {
        val normalized = value?.takeIf { it.isNotBlank() }
        if (normalized == null) remove(key) else set(key, normalized)
    }
}
