package com.example.ai

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.R
import com.example.data.local.db.YawmiDatabase
import com.example.notifications.NotificationChannels
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

data class ModelDownloadState(
    val modelId: String,
    val progress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L,
    val isQueuedOrRunning: Boolean = false,
    val errorMessage: String? = null,
    val isAuthRequired: Boolean = false,
)

class ModelDownloadWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val modelId = inputData.getString(KEY_MODEL_ID).orEmpty()
        if (modelId.isBlank()) return@withContext Result.failure()

        NotificationChannels.ensureCreated(applicationContext)
        val dao = YawmiDatabase.getInstance(applicationContext).localModelDao()
        val model = dao.getModelById(modelId) ?: return@withContext Result.failure()
        val url = model.downloadUrl.trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            return@withContext Result.failure(workDataOf(KEY_MODEL_ID to modelId, KEY_ERROR to "Invalid download URL"))
        }

        val modelsDir = File(applicationContext.filesDir, "ai_models").apply { if (!exists()) mkdirs() }
        val partFile = File(modelsDir, "${model.id}.part")
        val ext = modelExtensionForUrl(url)
        val destFile = File(modelsDir, "${model.id}.$ext")
        val notifId = NOTIF_ID_BASE + (modelId.hashCode() and 0x7FFF)

        val hfToken = runCatching {
            com.example.data.prefs.UserPreferencesRepository(applicationContext).currentPrefs().huggingFaceToken.trim()
        }.getOrDefault("")
        val isHuggingFaceHost = url.contains("huggingface.co", ignoreCase = true) ||
            url.contains("hf.co", ignoreCase = true)

        val client = OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        val requestBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", "YAWMI-Android/1.0")
        if (hfToken.isNotBlank() && isHuggingFaceHost) {
            requestBuilder.header("Authorization", "Bearer $hfToken")
        }
        val call = client.newCall(requestBuilder.build())

        var lastProgressEmitMs = 0L
        return@withContext try {
            postDownloadNotification(
                notifId = notifId,
                title = "${applicationContext.getString(R.string.notif_download_progress_title)}: ${model.name}",
                progressPct = 0,
                indeterminate = true,
                ongoing = true,
            )

            call.execute().use { resp ->
                if (!resp.isSuccessful) {
                    partFile.delete()
                    postResultNotification(notifId, model.name, success = false)
                    val authNeeded = resp.code == 401 || resp.code == 403
                    return@withContext Result.failure(
                        workDataOf(
                            KEY_MODEL_ID to modelId,
                            KEY_ERROR to "HTTP ${resp.code}",
                            KEY_AUTH_REQUIRED to authNeeded,
                        )
                    )
                }

                val body = resp.body ?: run {
                    partFile.delete()
                    postResultNotification(notifId, model.name, success = false)
                    return@withContext Result.failure(workDataOf(KEY_MODEL_ID to modelId, KEY_ERROR to "Empty response"))
                }

                val contentLength = body.contentLength().takeIf { it > 0L } ?: (model.sizeMb * 1024L * 1024L)
                var copied = 0L
                val buffer = ByteArray(16 * 1024)

                body.byteStream().use { input ->
                    partFile.outputStream().use { output ->
                        while (true) {
                            if (isStopped) {
                                call.cancel()
                                partFile.delete()
                                cancelNotification(notifId)
                                return@withContext Result.failure()
                            }
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            copied += read

                            val now = System.currentTimeMillis()
                            if (now - lastProgressEmitMs >= 300L) {
                                lastProgressEmitMs = now
                                val ratio = if (contentLength > 0L) {
                                    (copied.toFloat() / contentLength.toFloat()).coerceIn(0f, 0.99f)
                                } else -1f
                                setProgress(
                                    workDataOf(
                                        KEY_MODEL_ID to modelId,
                                        KEY_PROGRESS to ratio,
                                        KEY_DOWNLOADED_BYTES to copied,
                                        KEY_TOTAL_BYTES to contentLength,
                                    )
                                )
                                postDownloadNotification(
                                    notifId = notifId,
                                    title = "${applicationContext.getString(R.string.notif_download_progress_title)}: ${model.name}",
                                    progressPct = if (ratio >= 0f) (ratio * 100).toInt() else 0,
                                    indeterminate = ratio < 0f,
                                    ongoing = true,
                                )
                            }
                        }
                    }
                }

                if (isStopped || copied <= 0L) {
                    partFile.delete()
                    cancelNotification(notifId)
                    return@withContext Result.failure()
                }

                if (destFile.exists()) destFile.delete()
                val renamed = partFile.renameTo(destFile)
                if (!renamed) {
                    partFile.copyTo(destFile, overwrite = true)
                    partFile.delete()
                }

                val actualSizeMb = (destFile.length() / (1024L * 1024L)).toInt().coerceAtLeast(1)
                dao.upsertModel(
                    model.copy(
                        localFilePath = destFile.absolutePath,
                        sizeMb = actualSizeMb,
                        isInstalled = true,
                        installedAtMillis = System.currentTimeMillis(),
                    )
                )
                setProgress(
                    workDataOf(
                        KEY_MODEL_ID to modelId,
                        KEY_PROGRESS to 1f,
                        KEY_DOWNLOADED_BYTES to destFile.length(),
                        KEY_TOTAL_BYTES to destFile.length(),
                    )
                )
                postResultNotification(notifId, model.name, success = true)
                Result.success(workDataOf(KEY_MODEL_ID to modelId))
            }
        } catch (t: Throwable) {
            partFile.delete()
            cancelNotification(notifId)
            if (!isStopped) {
                postResultNotification(notifId, model.name, success = false)
            }
            Result.failure(workDataOf(KEY_MODEL_ID to modelId, KEY_ERROR to (t.message ?: "Download failed")))
        }
    }

    private fun canPostNotifications(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            applicationContext,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun postDownloadNotification(
        notifId: Int,
        title: String,
        progressPct: Int,
        indeterminate: Boolean,
        ongoing: Boolean,
    ) {
        if (!canPostNotifications()) return
        val builder = NotificationCompat.Builder(applicationContext, NotificationChannels.CHANNEL_DOWNLOADS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(if (indeterminate) "" else "$progressPct%")
            .setOngoing(ongoing)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setProgress(100, progressPct.coerceIn(0, 100), indeterminate)
        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(notifId, builder.build())
        }
    }

    private fun postResultNotification(notifId: Int, modelName: String, success: Boolean) {
        if (!canPostNotifications()) return
        val statusRes = if (success) R.string.notif_download_complete else R.string.notif_download_failed
        val builder = NotificationCompat.Builder(applicationContext, NotificationChannels.CHANNEL_DOWNLOADS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(modelName)
            .setContentText(applicationContext.getString(statusRes))
            .setOngoing(false)
            .setAutoCancel(true)
            .setSilent(true)
        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(notifId, builder.build())
        }
    }

    private fun cancelNotification(notifId: Int) {
        runCatching { NotificationManagerCompat.from(applicationContext).cancel(notifId) }
    }

    companion object {
        const val KEY_MODEL_ID = "model_id"
        const val KEY_PROGRESS = "progress"
        const val KEY_DOWNLOADED_BYTES = "downloaded_bytes"
        const val KEY_TOTAL_BYTES = "total_bytes"
        const val KEY_ERROR = "error"
        const val KEY_AUTH_REQUIRED = "auth_required"
        const val TAG_MODEL_DOWNLOAD = "yawmi_model_download"
        private const val NOTIF_ID_BASE = 88000

        fun workName(modelId: String): String = "model_download_$modelId"
        fun modelTag(modelId: String): String = "model_id:$modelId"
        fun modelIdFromTags(tags: Set<String>): String? =
            tags.firstOrNull { it.startsWith("model_id:") }?.removePrefix("model_id:")

        fun modelExtensionForUrl(url: String): String {
            val clean = url.trim().substringBefore('?').substringBefore('#').lowercase()
            return if (clean.endsWith(".litertlm")) "litertlm" else "task"
        }
    }
}
