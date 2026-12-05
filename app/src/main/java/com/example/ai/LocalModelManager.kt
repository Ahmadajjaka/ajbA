package com.example.ai

import android.app.ActivityManager
import android.content.Context
import android.os.StatFs
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.data.local.db.LocalModelDao
import com.example.data.local.db.LocalModelEntity
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class DeviceHardwareInfo(
    val totalRamGb: Double,
    val freeStorageGb: Double,
)

enum class DownloadStartResult {
    STARTED,
    INSUFFICIENT_STORAGE,
    INVALID_URL,
}

class LocalModelManager(
    private val context: Context,
    private val localModelDao: LocalModelDao,
) {
    val modelsFlow: Flow<List<LocalModelEntity>> = localModelDao.observeModels()

    private val modelsDir: File by lazy {
        File(context.filesDir, "ai_models").apply { if (!exists()) mkdirs() }
    }

    @Volatile
    private var cachedInference: Pair<String, LlmInference>? = null

    @Volatile
    private var cachedLiteRtEngine: Pair<String, Engine>? = null

    fun observeDownloadStates(): Flow<Map<String, ModelDownloadState>> {
        val workManager = runCatching { WorkManager.getInstance(context) }.getOrNull()
            ?: return flowOf(emptyMap())
        return workManager
            .getWorkInfosByTagFlow(ModelDownloadWorker.TAG_MODEL_DOWNLOAD)
            .map { infos ->
                val map = LinkedHashMap<String, ModelDownloadState>()
                for (info in infos) {
                    val modelId = info.progress.getString(ModelDownloadWorker.KEY_MODEL_ID)
                        ?: info.outputData.getString(ModelDownloadWorker.KEY_MODEL_ID)
                        ?: ModelDownloadWorker.modelIdFromTags(info.tags)
                        ?: continue
                    when (info.state) {
                        WorkInfo.State.ENQUEUED,
                        WorkInfo.State.BLOCKED -> {
                            map[modelId] = ModelDownloadState(
                                modelId = modelId,
                                progress = -1f,
                                isQueuedOrRunning = true,
                            )
                        }
                        WorkInfo.State.RUNNING -> {
                            val pct = info.progress.getFloat(ModelDownloadWorker.KEY_PROGRESS, -1f)
                            val downloaded = info.progress.getLong(ModelDownloadWorker.KEY_DOWNLOADED_BYTES, 0L)
                            val total = info.progress.getLong(ModelDownloadWorker.KEY_TOTAL_BYTES, -1L)
                            map[modelId] = ModelDownloadState(
                                modelId = modelId,
                                progress = pct,
                                downloadedBytes = downloaded,
                                totalBytes = total,
                                isQueuedOrRunning = true,
                            )
                        }
                        WorkInfo.State.FAILED -> {
                            val err = info.outputData.getString(ModelDownloadWorker.KEY_ERROR)
                            val authReq = info.outputData.getBoolean(ModelDownloadWorker.KEY_AUTH_REQUIRED, false)
                            if (!err.isNullOrBlank()) {
                                map[modelId] = ModelDownloadState(
                                    modelId = modelId,
                                    isQueuedOrRunning = false,
                                    errorMessage = err,
                                    isAuthRequired = authReq,
                                )
                            }
                        }
                        else -> Unit
                    }
                }
                map.toMap()
            }
            .catch { emit(emptyMap()) }
    }

    suspend fun ensureSeededCatalog() = withContext(Dispatchers.IO) {
        val existingById = localModelDao.getModelsSync().associateBy { it.id }

        // Remove legacy placeholder catalog entries if they were never installed
        listOf("gemma_2b_it_gpu_int4", "gemma_4b_balanced").forEach { legacyId ->
            val old = existingById[legacyId]
            if (old != null && !old.isInstalled) {
                localModelDao.deleteModelById(legacyId)
            }
        }

        val catalog = curatedCatalog().map { preset ->
            val prev = existingById[preset.id]
            if (prev == null) {
                preset
            } else if (preset.id == BUILTIN_HYBRID_ID) {
                preset.copy(
                    isInstalled = true,
                    installedAtMillis = prev.installedAtMillis ?: System.currentTimeMillis(),
                )
            } else {
                val fileExists = prev.localFilePath.isNotBlank() && File(prev.localFilePath).exists()
                val installed = prev.isInstalled && fileExists
                preset.copy(
                    localFilePath = if (installed) prev.localFilePath else "",
                    isInstalled = installed,
                    installedAtMillis = if (installed) prev.installedAtMillis else null,
                    sizeMb = if (installed && prev.sizeMb > 0) prev.sizeMb else preset.sizeMb,
                )
            }
        }
        localModelDao.upsertModels(catalog)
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

    fun enqueueModelDownload(model: LocalModelEntity): DownloadStartResult {
        val url = model.downloadUrl.trim()
        if (!isValidDirectUrl(url)) return DownloadStartResult.INVALID_URL

        if (model.sizeMb > 0) {
            val freeMb = inspectHardware().freeStorageGb * 1024.0
            if (freeMb < model.sizeMb * 1.1) {
                return DownloadStartResult.INSUFFICIENT_STORAGE
            }
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<ModelDownloadWorker>()
            .setConstraints(constraints)
            .setInputData(workDataOf(ModelDownloadWorker.KEY_MODEL_ID to model.id))
            .addTag(ModelDownloadWorker.TAG_MODEL_DOWNLOAD)
            .addTag(ModelDownloadWorker.modelTag(model.id))
            .build()

        runCatching {
            WorkManager.getInstance(context).enqueueUniqueWork(
                ModelDownloadWorker.workName(model.id),
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
        return DownloadStartResult.STARTED
    }

    fun cancelModelDownload(modelId: String) {
        runCatching {
            WorkManager.getInstance(context).cancelUniqueWork(ModelDownloadWorker.workName(modelId))
        }
        runCatching {
            val part = File(modelsDir, "$modelId.part")
            if (part.exists()) part.delete()
        }
    }

    suspend fun addCustomUrlModel(
        name: String,
        downloadUrl: String,
        minRamGb: Int = 4,
    ): LocalModelEntity? = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        val cleanUrl = downloadUrl.trim()
        if (cleanName.isBlank() || !isValidDirectUrl(cleanUrl)) return@withContext null

        val entity = LocalModelEntity(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            descriptionAr = "نموذج مخصص للتحميل المباشر من الرابط المختار",
            descriptionEn = "Custom model added via direct download URL",
            sizeMb = 0,
            minRamGb = minRamGb,
            downloadUrl = cleanUrl,
            isInstalled = false,
            isCustomImported = true,
        )
        localModelDao.upsertModel(entity)
        entity
    }

    suspend fun deleteDownloadedModel(model: LocalModelEntity): Boolean = withContext(Dispatchers.IO) {
        if (model.id == BUILTIN_HYBRID_ID) return@withContext false
        cancelModelDownload(model.id)

        if (
            model.localFilePath.isNotBlank() &&
            (cachedInference?.first == model.localFilePath || cachedLiteRtEngine?.first == model.localFilePath)
        ) {
            releaseActiveInference()
        }
        if (model.localFilePath.isNotBlank()) {
            runCatching { File(model.localFilePath).delete() }
        }
        runCatching { File(modelsDir, "${model.id}.task").delete() }
        runCatching { File(modelsDir, "${model.id}.litertlm").delete() }
        runCatching { File(modelsDir, "${model.id}.part").delete() }

        if (model.isCustomImported) {
            localModelDao.deleteModelById(model.id)
        } else {
            localModelDao.upsertModel(
                model.copy(
                    localFilePath = "",
                    isInstalled = false,
                    installedAtMillis = null,
                )
            )
        }
        true
    }

    suspend fun generateWithActiveModelIfReady(
        modelPath: String,
        prompt: String,
    ): String? = withContext(Dispatchers.IO) {
        if (modelPath.isBlank() || !File(modelPath).exists()) return@withContext null
        if (modelPath.lowercase().endsWith(".litertlm")) {
            generateWithLiteRtLm(modelPath, prompt)
        } else {
            runCatching {
                val inference = getOrCreateMediaPipeInference(modelPath)
                inference.generateResponse(prompt)
            }.getOrNull()
        }
    }

    private suspend fun generateWithLiteRtLm(modelPath: String, prompt: String): String? {
        return runCatching {
            val engine = getOrCreateLiteRtEngine(modelPath)
            val sb = StringBuilder()
            engine.createConversation().use { conversation ->
                conversation.sendMessageAsync(prompt).collect { chunk ->
                    sb.append(chunk.toString())
                }
            }
            sb.toString().trim().takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    private fun getOrCreateLiteRtEngine(modelPath: String): Engine {
        val current = cachedLiteRtEngine
        if (current != null && current.first == modelPath) return current.second
        releaseActiveInference()

        val cachePath = File(context.cacheDir, "litertlm_cache").apply { if (!exists()) mkdirs() }.absolutePath
        val engine = try {
            Engine(
                EngineConfig(
                    modelPath = modelPath,
                    backend = Backend.GPU(),
                    cacheDir = cachePath,
                )
            ).also { it.initialize() }
        } catch (_: Throwable) {
            Engine(
                EngineConfig(
                    modelPath = modelPath,
                    backend = Backend.CPU(),
                    cacheDir = cachePath,
                )
            ).also { it.initialize() }
        }
        cachedLiteRtEngine = modelPath to engine
        return engine
    }

    private fun getOrCreateMediaPipeInference(modelPath: String): LlmInference {
        val current = cachedInference
        if (current != null && current.first == modelPath) return current.second
        releaseActiveInference()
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
        runCatching { cachedLiteRtEngine?.second?.close() }
        cachedLiteRtEngine = null
    }

    private fun curatedCatalog(): List<LocalModelEntity> = listOf(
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
            id = GEMMA_4_E2B_ID,
            name = "Google Gemma 4 E2B (.litertlm)",
            descriptionAr = "نموذج جوجل الأحدث للهواتف: ذكاء قوي، سرعة عالية، وتشغيل تلقائي GPU/CPU عبر LiteRT-LM",
            descriptionEn = "Google's latest edge Gemma 4 E2B model with automatic GPU/CPU LiteRT-LM acceleration",
            sizeMb = 2640,
            minRamGb = 6,
            downloadUrl = "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/main/gemma-4-E2B-it.litertlm",
            isInstalled = false,
        ),
        LocalModelEntity(
            id = GEMMA_4_E4B_ID,
            name = "Google Gemma 4 E4B (.litertlm)",
            descriptionAr = "النسخة الرائدة من Gemma 4 للفهم العميق وتخطيط المهام بالعربية عبر LiteRT-LM",
            descriptionEn = "Flagship Gemma 4 E4B on-device model for deep bilingual reasoning via LiteRT-LM",
            sizeMb = 3740,
            minRamGb = 8,
            downloadUrl = "https://huggingface.co/litert-community/gemma-4-E4B-it-litert-lm/resolve/main/gemma-4-E4B-it.litertlm",
            isInstalled = false,
        ),
        LocalModelEntity(
            id = "smollm_135m_task",
            name = "SmolLM 135M Nano (.task)",
            descriptionAr = "نموذج فائق الخفة وسريع جداً للردود اليومية البسيطة على الأجهزة الضعيفة والمتوسطة",
            descriptionEn = "Ultra-lightweight model for quick offline replies on any Android device",
            sizeMb = 160,
            minRamGb = 2,
            downloadUrl = "https://huggingface.co/litert-community/SmolLM-135M-Instruct/resolve/main/SmolLM-135M-Instruct_multi-prefill-seq_q8_ekv1280.task",
            isInstalled = false,
        ),
        LocalModelEntity(
            id = "qwen_25_0_5b_task",
            name = "Qwen 2.5 0.5B Ultra-Light (.task)",
            descriptionAr = "نموذج متعدد اللغات يدعم العربية والإنجليزية بحجم صغير وأداء متوازن",
            descriptionEn = "Compact multilingual Arabic/English assistant tuned for mobile CPUs",
            sizeMb = 550,
            minRamGb = 3,
            downloadUrl = "https://huggingface.co/litert-community/Qwen2.5-0.5B-Instruct/resolve/main/Qwen2.5-0.5B-Instruct_multi-prefill-seq_q8_ekv1280.task",
            isInstalled = false,
        ),
        LocalModelEntity(
            id = "qwen_25_1_5b_task",
            name = "Qwen 2.5 1.5B Bilingual (.task)",
            descriptionAr = "نموذج ذكي قوي للغة العربية وتلخيص اليوميات والمهام على الهاتف",
            descriptionEn = "Strong bilingual Arabic/English LLM for rich journal and task reasoning",
            sizeMb = 1600,
            minRamGb = 4,
            downloadUrl = "https://huggingface.co/litert-community/Qwen2.5-1.5B-Instruct/resolve/main/Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv1280.task",
            isInstalled = false,
        ),
        LocalModelEntity(
            id = "deepseek_r1_1_5b_task",
            name = "DeepSeek-R1 Qwen 1.5B (.task)",
            descriptionAr = "نموذج تحليل وتفكير منطقي متقدم لتخطيط الأسبوع والملاحظات المعقدة",
            descriptionEn = "Reasoning-focused 1.5B on-device model for deep planning & analysis",
            sizeMb = 1750,
            minRamGb = 4,
            downloadUrl = "https://huggingface.co/litert-community/DeepSeek-R1-Distill-Qwen-1.5B/resolve/main/DeepSeek-R1-Distill-Qwen-1.5B_multi-prefill-seq_q8_ekv1280.task",
            isInstalled = false,
        ),
    )

    companion object {
        const val BUILTIN_HYBRID_ID = "builtin_hybrid"
        const val GEMMA_4_E2B_ID = "gemma_4_e2b_litertlm"
        const val GEMMA_4_E4B_ID = "gemma_4_e4b_litertlm"

        fun isValidDirectUrl(url: String): Boolean {
            val trimmed = url.trim()
            return (trimmed.startsWith("https://") || trimmed.startsWith("http://")) && trimmed.length > 10
        }

        fun isLiteRtModel(model: LocalModelEntity): Boolean {
            return model.downloadUrl.lowercase().contains(".litertlm") ||
                model.localFilePath.lowercase().endsWith(".litertlm") ||
                model.id.contains("litertlm")
        }
    }
}
