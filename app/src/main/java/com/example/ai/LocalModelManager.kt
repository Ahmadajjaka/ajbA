package com.example.ai

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import android.os.StatFs
import android.provider.OpenableColumns
import com.example.data.local.db.LocalModelDao
import com.example.data.local.db.LocalModelEntity
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

data class DeviceHardwareInfo(
    val totalRamGb: Double,
    val freeStorageGb: Double,
)

class LocalModelManager(
    private val context: Context,
    private val localModelDao: LocalModelDao,
) {
    val modelsFlow: Flow<List<LocalModelEntity>> = localModelDao.observeModels()

    private val modelsDir: File by lazy {
        File(context.filesDir, "ai_models").apply { if (!exists()) mkdirs() }
    }

    private val httpClient by lazy { OkHttpClient() }

    @Volatile
    private var cachedInference: Pair<String, LlmInference>? = null

    suspend fun ensureSeededCatalog() = withContext(Dispatchers.IO) {
        if (localModelDao.getModelsSync().isEmpty()) {
            localModelDao.upsertModels(
                listOf(
                    LocalModelEntity(
                        id = BUILTIN_HYBRID_ID,
                        name = "YAWMI Built-in Bilingual Engine",
                        descriptionAr = "محرك عربي/إنجليزي مدمج سريع للغاية يعمل دون تنزيل ويدعم ML Kit للصور",
                        descriptionEn = "Zero-download Arabic/English NLP & ML Kit vision engine",
                        sizeMb = 0,
                        minRamGb = 1,
                        isInstalled = true,
                        installedAtMillis = System.currentTimeMillis(),
                    ),
                    LocalModelEntity(
                        id = "gemma_2b_it_gpu_int4",
                        name = "Gemma 2B Compact (MediaPipe .task)",
                        descriptionAr = "نموذج محلي مضغوط مناسب للهواتف المتوسطة (يُستورد أو يُنزّل لمرة واحدة)",
                        descriptionEn = "Compact on-device LLM for mid-range phones (import or one-time download)",
                        sizeMb = 1350,
                        minRamGb = 4,
                        downloadUrl = "",
                        isInstalled = false,
                    ),
                    LocalModelEntity(
                        id = "gemma_4b_balanced",
                        name = "Balanced Multilingual 4B (.task)",
                        descriptionAr = "نموذج متقدم لتلخيص اليوميات والحوارات المعقدة (يحتاج ذاكرة أكبر)",
                        descriptionEn = "Balanced multilingual model for rich journal synthesis (higher RAM)",
                        sizeMb = 2500,
                        minRamGb = 6,
                        downloadUrl = "",
                        isInstalled = false,
                    ),
                )
            )
        }
    }

    fun inspectHardware(): DeviceHardwareInfo {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val totalRamGb = memInfo.totalMem / (1024.0 * 1024.0 * 1024.0)

        val stat = StatFs(context.filesDir.absolutePath)
        val freeStorageGb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)
        return DeviceHardwareInfo(totalRamGb = totalRamGb, freeStorageGb = freeStorageGb)
    }

    suspend fun importModelFromUri(uri: Uri): LocalModelEntity? = withContext(Dispatchers.IO) {
        val name = resolveFileName(uri) ?: "custom_model_${System.currentTimeMillis()}.task"
        val destFile = File(modelsDir, "${UUID.randomUUID()}_$name")
        val copied = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { out -> input.copyTo(out) }
                true
            } ?: false
        }.getOrDefault(false)

        if (!copied || !destFile.exists()) return@withContext null
        val sizeMb = ((destFile.length() / (1024L * 1024L)).toInt()).coerceAtLeast(1)
        val entity = LocalModelEntity(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = name,
            descriptionAr = "نموذج محلي مستورد من جهازك بصيغة MediaPipe",
            descriptionEn = "User-imported local MediaPipe model",
            sizeMb = sizeMb,
            minRamGb = if (sizeMb > 1800) 6 else 4,
            localFilePath = destFile.absolutePath,
            isInstalled = true,
            isCustomImported = true,
            installedAtMillis = System.currentTimeMillis(),
        )
        localModelDao.upsertModel(entity)
        entity
    }

    suspend fun downloadModelIfUrlAvailable(
        model: LocalModelEntity,
        onProgress: (Float) -> Unit,
    ): Boolean = withContext(Dispatchers.IO) {
        if (model.downloadUrl.isBlank()) return@withContext false
        runCatching {
            val request = Request.Builder().url(model.downloadUrl).build()
            httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext false
                val body = resp.body ?: return@withContext false
                val total = body.contentLength().coerceAtLeast(1L)
                val dest = File(modelsDir, "${model.id}.task")
                body.byteStream().use { input ->
                    dest.outputStream().use { output ->
                        val buffer = ByteArray(8192)
                        var copied = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            copied += read
                            onProgress((copied.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
                localModelDao.upsertModel(
                    model.copy(
                        localFilePath = dest.absolutePath,
                        isInstalled = true,
                        installedAtMillis = System.currentTimeMillis(),
                    )
                )
                true
            }
        }.getOrDefault(false)
    }

    suspend fun generateWithActiveModelIfReady(
        modelPath: String,
        prompt: String,
    ): String? = withContext(Dispatchers.IO) {
        if (modelPath.isBlank() || !File(modelPath).exists()) return@withContext null
        runCatching {
            val inference = getOrCreateInference(modelPath)
            inference.generateResponse(prompt)
        }.getOrNull()
    }

    private fun getOrCreateInference(modelPath: String): LlmInference {
        val current = cachedInference
        if (current != null && current.first == modelPath) return current.second
        current?.second?.close()
        val options = LlmInference.LlmInferenceOptions.builder()
            .setModelPath(modelPath)
            .setMaxTokens(512)
            .build()
        val created = LlmInference.createFromOptions(context, options)
        cachedInference = modelPath to created
        return created
    }

    fun releaseActiveInference() {
        runCatching { cachedInference?.second?.close() }
        cachedInference = null
    }

    private fun resolveFileName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        }.getOrNull() ?: uri.lastPathSegment
    }

    companion object {
        const val BUILTIN_HYBRID_ID = "builtin_hybrid"
    }
}
