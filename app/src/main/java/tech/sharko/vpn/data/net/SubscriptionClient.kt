package tech.sharko.vpn.data.net

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class SubscriptionResponse(
    val body: String,
    val headers: Map<String, String>
) {
    fun header(name: String): String? =
        headers[name.lowercase()] ?: headers[name]
}

class SubscriptionClient(
    private val hwidProvider: () -> String,
    private val userAgent: String = USER_AGENT
) {
    fun fetch(url: String): SubscriptionResponse {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("User-Agent", userAgent)
            connection.setRequestProperty("Accept", "*/*")
            connection.setRequestProperty("Accept-Encoding", "identity")
            connection.setRequestProperty("x-hwid", hwidProvider())
            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                throw IOException("subscription request failed with HTTP $responseCode")
            }
            val body = connection.inputStream.use { stream ->
                stream.readBytes().toString(Charsets.UTF_8)
            }
            if (body.isBlank()) throw IOException("subscription response is empty")
            val headers = LinkedHashMap<String, String>()
            connection.headerFields.forEach { (name, values) ->
                if (name != null && !values.isNullOrEmpty()) {
                    headers[name.lowercase()] = values.joinToString(", ")
                }
            }
            return SubscriptionResponse(body = body, headers = headers)
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val USER_AGENT = "SharkoVPN/1.0"
        private const val CONNECT_TIMEOUT_MS = 20_000
        private const val READ_TIMEOUT_MS = 30_000
    }
}
