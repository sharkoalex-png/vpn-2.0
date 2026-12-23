package tech.sharko.vpn.data.repo

import android.system.Os
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import tech.sharko.vpn.domain.model.LogLevel
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class GeoAssetStatus(
    val fileName: String,
    val sizeBytes: Long = 0L,
    val updatedAt: Long? = null,
    val isDownloading: Boolean = false,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long? = null,
    val error: String? = null
)

data class GeoResourcesState(
    val geosite: GeoAssetStatus = GeoAssetStatus("geosite.dat"),
    val geoip: GeoAssetStatus = GeoAssetStatus("geoip.dat")
)

class GeoResourcesRepository(
    private val filesDir: File,
    private val onEvent: suspend (LogLevel, String, String) -> Unit = { _, _, _ -> }
) {
    private val refreshMutex = Mutex()
    private val mutableState = MutableStateFlow(readState())
    val state: StateFlow<GeoResourcesState> = mutableState.asStateFlow()

    suspend fun ensureAvailable() {
        refreshMutex.withLock {
            val missing = listOf("geosite.dat", "geoip.dat").filterNot { isPresent(it) }
            if (missing.isNotEmpty()) download(missing)
            mutableState.value = readState()
        }
    }

    suspend fun refresh() {
        refreshMutex.withLock {
            download(listOf("geosite.dat", "geoip.dat"))
            mutableState.value = readState()
        }
    }

    private suspend fun download(fileNames: List<String>) = coroutineScope {
        fileNames.map { fileName ->
            async(Dispatchers.IO) { downloadFile(fileName) }
        }.forEach { it.await() }
    }

    private suspend fun downloadFile(fileName: String) {
        val destination = File(filesDir, fileName)
        val temporary = File(filesDir, "$fileName.download")
        mutableState.update { it.withAsset(fileName) { copy(isDownloading = true, error = null, downloadedBytes = 0L, totalBytes = null) } }
        onEvent(LogLevel.INFO, "GEO_DOWNLOAD_STARTED", "downloading $fileName")

        var lastError: Exception? = null
        for (base in DOWNLOAD_BASES) {
            val sourceUrl = "$base/$fileName"
            try {
                withContext(Dispatchers.IO) {
                    val connection = URL(sourceUrl).openConnection() as HttpURLConnection
                    try {
                        connection.connectTimeout = 20_000
                        connection.readTimeout = 60_000
                        connection.instanceFollowRedirects = true
                        val responseCode = connection.responseCode
                        if (responseCode !in 200..299) {
                            throw IOException("download of $fileName failed with HTTP $responseCode")
                        }
                        val contentLength = connection.contentLengthLong.takeIf { it > 0L }
                        mutableState.update { state ->
                            state.withAsset(fileName) { copy(totalBytes = contentLength) }
                        }
                        connection.inputStream.use { input ->
                            FileOutputStream(temporary).use { output ->
                                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                                var downloaded = 0L
                                while (true) {
                                    val count = input.read(buffer)
                                    if (count < 0) break
                                    output.write(buffer, 0, count)
                                    downloaded += count
                                    mutableState.update { state ->
                                        state.withAsset(fileName) { copy(downloadedBytes = downloaded) }
                                    }
                                }
                                output.fd.sync()
                            }
                        }
                        if (temporary.length() == 0L) throw IOException("downloaded $fileName is empty")
                        Os.rename(temporary.absolutePath, destination.absolutePath)
                    } finally {
                        connection.disconnect()
                    }
                }
                mutableState.update { state ->
                    state.withAsset(fileName) {
                        copy(
                            sizeBytes = destination.length(),
                            updatedAt = destination.lastModified(),
                            isDownloading = false,
                            downloadedBytes = destination.length(),
                            totalBytes = destination.length(),
                            error = null
                        )
                    }
                }
                onEvent(LogLevel.INFO, "GEO_DOWNLOAD_COMPLETED", "$fileName size=${destination.length()} source=$sourceUrl")
                return
            } catch (error: CancellationException) {
                temporary.delete()
                mutableState.update { state ->
                    state.withAsset(fileName) { copy(isDownloading = false) }
                }
                throw error
            } catch (error: Exception) {
                temporary.delete()
                lastError = error
                onEvent(LogLevel.WARN, "GEO_SOURCE_UNAVAILABLE", "$fileName from $sourceUrl: ${error.message ?: "download failed"}")
            }
        }

        val failure = lastError ?: IOException("no download source available for $fileName")
        mutableState.update { state ->
            state.withAsset(fileName) {
                copy(isDownloading = false, error = failure.message ?: "download failed")
            }
        }
        onEvent(LogLevel.ERROR, "GEO_DOWNLOAD_FAILED", "$fileName: ${failure.message ?: "download failed"}")
        throw failure
    }

    private fun isPresent(fileName: String): Boolean {
        val file = File(filesDir, fileName)
        return file.isFile && file.length() > 0L
    }

    private fun readState(): GeoResourcesState = GeoResourcesState(
        geosite = readAsset("geosite.dat"),
        geoip = readAsset("geoip.dat")
    )

    private fun readAsset(fileName: String): GeoAssetStatus {
        val file = File(filesDir, fileName)
        return GeoAssetStatus(
            fileName = fileName,
            sizeBytes = if (file.isFile) file.length() else 0L,
            updatedAt = file.takeIf { it.isFile }?.lastModified()
        )
    }

    private fun GeoResourcesState.withAsset(
        fileName: String,
        transform: GeoAssetStatus.() -> GeoAssetStatus
    ): GeoResourcesState = when (fileName) {
        "geosite.dat" -> copy(geosite = geosite.transform())
        else -> copy(geoip = geoip.transform())
    }

    internal companion object {
        const val PRIMARY_DOWNLOAD_BASE =
            "https://github.com/Loyalsoldier/v2ray-rules-dat/releases/latest/download"
        const val FALLBACK_DOWNLOAD_BASE =
            "https://raw.githubusercontent.com/Loyalsoldier/v2ray-rules-dat/release"
        val DOWNLOAD_BASES = listOf(PRIMARY_DOWNLOAD_BASE, FALLBACK_DOWNLOAD_BASE)
    }
}
