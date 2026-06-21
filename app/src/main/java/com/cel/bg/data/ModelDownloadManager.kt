package com.cel.bg.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.cel.bg.ml.RembgModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

data class DownloadState(
    val model: RembgModel? = null,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = 0L,
    val isDownloading: Boolean = false,
    val error: String? = null,
    val cellularSuggestion: String? = null,
    val modelsCompleted: Int = 0,
    val modelsTotal: Int = 0,
    val statusMessage: String? = null,
) {
    val progressFraction: Float
        get() = when {
            totalBytes > 0 && isDownloading -> bytesDownloaded.toFloat() / totalBytes
            modelsTotal > 0 -> modelsCompleted.toFloat() / modelsTotal
            else -> 0f
        }
}

@Singleton
class ModelDownloadManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val modelRepository: ModelRepository,
    private val settingsRepository: SettingsRepository,
) {
    private val _state = MutableStateFlow(DownloadState())
    val state: StateFlow<DownloadState> = _state.asStateFlow()

    fun markBatchStarting(pendingCount: Int) {
        if (pendingCount <= 0) {
            _state.value = DownloadState(
                isDownloading = false,
                statusMessage = "All models ready",
            )
            return
        }
        _state.value = DownloadState(
            isDownloading = true,
            modelsTotal = pendingCount,
            modelsCompleted = 0,
            statusMessage = "Preparing downloads…",
            error = null,
        )
    }

    suspend fun downloadAllModels(wifiOnly: Boolean = false): Result<Unit> = withContext(Dispatchers.IO) {
        val order = RembgModel.onboardingOrder
        val pending = order.filter { !modelRepository.isModelReady(it) }
        if (pending.isEmpty()) {
            _state.value = DownloadState(
                isDownloading = false,
                modelsCompleted = order.size,
                modelsTotal = order.size,
                statusMessage = "All models ready",
            )
            return@withContext Result.success(Unit)
        }

        _state.value = DownloadState(
            isDownloading = true,
            modelsTotal = pending.size,
            modelsCompleted = 0,
            statusMessage = "Downloading models…",
        )

        pending.forEachIndexed { index, model ->
            _state.value = _state.value.copy(
                model = model,
                modelsCompleted = index,
                statusMessage = "Downloading ${model.displayName}…",
            )
            downloadModel(model, wifiOnly).getOrElse { error ->
                return@withContext Result.failure(error)
            }
        }

        _state.value = DownloadState(
            isDownloading = false,
            modelsCompleted = pending.size,
            modelsTotal = pending.size,
            statusMessage = "All models ready",
        )
        Result.success(Unit)
    }

    suspend fun downloadModel(
        model: RembgModel,
        wifiOnly: Boolean = false,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (modelRepository.isModelReady(model)) {
            return@withContext Result.success(Unit)
        }

        val cellularSuggestion = if (wifiOnly && !isOnWifi()) {
            "Tip: Wi‑Fi is recommended for large model downloads."
        } else {
            null
        }

        val dest = modelRepository.getModelFile(model)
        val temp = File(dest.parentFile, "${dest.name}.part")
        var connection: HttpURLConnection? = null

        try {
            _state.value = _state.value.copy(
                model = model,
                isDownloading = true,
                error = null,
                cellularSuggestion = cellularSuggestion,
                statusMessage = "Downloading ${model.displayName}…",
            )

            var existingBytes = 0L
            if (temp.exists()) {
                existingBytes = temp.length()
            }

            connection = openConnection(model.downloadUrl, existingBytes)

            val responseCode = connection.responseCode
            if (responseCode !in listOf(HttpURLConnection.HTTP_OK, HttpURLConnection.HTTP_PARTIAL)) {
                throw IllegalStateException("Download failed (HTTP $responseCode)")
            }

            val contentLength = connection.contentLengthLong
            val totalBytes = when {
                responseCode == HttpURLConnection.HTTP_PARTIAL ->
                    existingBytes + contentLength
                contentLength > 0 -> contentLength
                else -> model.minBytes
            }

            _state.value = _state.value.copy(
                model = model,
                bytesDownloaded = existingBytes,
                totalBytes = totalBytes,
                isDownloading = true,
                cellularSuggestion = cellularSuggestion,
            )

            connection.inputStream.use { input ->
                FileOutputStream(temp, existingBytes > 0).use { output ->
                    val buffer = ByteArray(8192)
                    var downloaded = existingBytes
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        _state.value = _state.value.copy(
                            bytesDownloaded = downloaded,
                            totalBytes = totalBytes,
                        )
                    }
                }
            }

            if (temp.length() < model.minBytes) {
                temp.delete()
                throw IllegalStateException("Download incomplete — file too small")
            }

            if (dest.exists()) dest.delete()
            if (!temp.renameTo(dest)) {
                temp.copyTo(dest, overwrite = true)
                temp.delete()
            }

            _state.value = _state.value.copy(
                model = model,
                isDownloading = false,
                bytesDownloaded = totalBytes,
                totalBytes = totalBytes,
            )
            Result.success(Unit)
        } catch (e: Exception) {
            _state.value = _state.value.copy(
                model = model,
                isDownloading = false,
                error = e.message ?: "Download failed",
            )
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    fun isOnWifi(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    private fun openConnection(urlString: String, rangeStart: Long = 0L): HttpURLConnection {
        var current = URL(urlString)
        repeat(8) {
            val conn = (current.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 30_000
                readTimeout = 120_000
                instanceFollowRedirects = false
                if (rangeStart > 0) {
                    setRequestProperty("Range", "bytes=$rangeStart-")
                }
            }
            when (val code = conn.responseCode) {
                in 300..399 -> {
                    val location = conn.getHeaderField("Location")
                        ?: throw IllegalStateException("Redirect without location (HTTP $code)")
                    conn.disconnect()
                    current = URL(current.toURI().resolve(location).toString())
                }
                else -> return conn
            }
        }
        throw IllegalStateException("Too many redirects")
    }
}
