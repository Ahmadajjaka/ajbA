package com.example.ai

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import com.example.data.local.db.IndexedMediaDao
import com.example.data.local.db.IndexedMediaEntity
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

class LocalMediaIndexer(
    private val context: Context,
    private val indexedMediaDao: IndexedMediaDao,
) {
    val allIndexedMedia: Flow<List<IndexedMediaEntity>> = indexedMediaDao.observeAllMedia()

    private val imageLabeler by lazy {
        ImageLabeling.getClient(
            ImageLabelerOptions.Builder()
                .setConfidenceThreshold(0.52f)
                .build()
        )
    }

    private val textRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun indexSingleFileOrPhoto(
        file: File,
        displayName: String,
        mimeType: String,
    ): IndexedMediaEntity = withContext(Dispatchers.IO) {
        val uri = Uri.fromFile(file)
        val isImage = mimeType.startsWith("image/", ignoreCase = true) ||
            displayName.lowercase().let { it.endsWith(".jpg") || it.endsWith(".jpeg") || it.endsWith(".png") || it.endsWith(".webp") }
        val (enLabels, arLabels, ocr) = if (isImage) {
            analyzeImageUri(uri, displayName)
        } else {
            val base = displayName.lowercase()
            Triple("$base, document, file", "$displayName, ملف, مستند", "")
        }
        val entity = IndexedMediaEntity(
            sourceType = "VAULT",
            uriOrPath = file.absolutePath,
            displayName = displayName,
            mimeType = mimeType,
            labelsEn = enLabels,
            labelsAr = arLabels,
            ocrText = ocr,
            dateAddedMillis = System.currentTimeMillis(),
            sizeBytes = file.length(),
        )
        indexedMediaDao.upsertMedia(entity)
        entity
    }

    suspend fun indexDeviceGallery(
        maxItems: Int = 120,
        onProgress: (Int, Int) -> Unit = { _, _ -> },
    ): Int = withContext(Dispatchers.IO) {
        val existingUris = indexedMediaDao.getAllMediaSync().map { it.uriOrPath }.toHashSet()
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.MIME_TYPE,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.SIZE,
        )
        val candidates = mutableListOf<Triple<Uri, String, Triple<String, Long, Long>>>()
        runCatching {
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                "${MediaStore.Images.Media.DATE_ADDED} DESC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                while (cursor.moveToNext() && candidates.size < maxItems) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                    if (!existingUris.contains(uri.toString())) {
                        val name = cursor.getString(nameCol) ?: "image_$id.jpg"
                        val mime = cursor.getString(mimeCol) ?: "image/jpeg"
                        val added = cursor.getLong(dateCol) * 1000L
                        val size = cursor.getLong(sizeCol)
                        candidates += Triple(uri, name, Triple(mime, added, size))
                    }
                }
            }
        }

        var indexedCount = 0
        val total = candidates.size
        candidates.forEachIndexed { idx, (uri, name, meta) ->
            onProgress(idx + 1, total)
            val (enLabels, arLabels, ocr) = analyzeImageUri(uri, name)
            indexedMediaDao.upsertMedia(
                IndexedMediaEntity(
                    sourceType = "GALLERY",
                    uriOrPath = uri.toString(),
                    displayName = name,
                    mimeType = meta.first,
                    labelsEn = enLabels,
                    labelsAr = arLabels,
                    ocrText = ocr,
                    dateAddedMillis = meta.second,
                    sizeBytes = meta.third,
                )
            )
            indexedCount++
        }
        indexedCount
    }

    suspend fun indexSafFolder(treeUri: Uri): Int = withContext(Dispatchers.IO) {
        val root = DocumentFile.fromTreeUri(context, treeUri) ?: return@withContext 0
        var count = 0
        root.listFiles().take(80).forEach { doc ->
            if (doc.isFile) {
                val name = doc.name ?: "file"
                val mime = doc.type ?: "application/octet-stream"
                val isImage = mime.startsWith("image/")
                val (enLabels, arLabels, ocr) = if (isImage) {
                    analyzeImageUri(doc.uri, name)
                } else {
                    Triple("${name.lowercase()}, file, document", "$name, ملف, مستند", "")
                }
                indexedMediaDao.upsertMedia(
                    IndexedMediaEntity(
                        sourceType = "SAF",
                        uriOrPath = doc.uri.toString(),
                        displayName = name,
                        mimeType = mime,
                        labelsEn = enLabels,
                        labelsAr = arLabels,
                        ocrText = ocr,
                        dateAddedMillis = doc.lastModified().takeIf { it > 0 } ?: System.currentTimeMillis(),
                        sizeBytes = doc.length(),
                    )
                )
                count++
            }
        }
        count
    }

    suspend fun searchMedia(query: String): List<IndexedMediaEntity> = withContext(Dispatchers.IO) {
        val all = indexedMediaDao.getAllMediaSync()
        val normQuery = BilingualLabelDictionary.normalizeArabic(query)
        if (normQuery.isBlank()) return@withContext all
        val tokens = normQuery.split(Regex("\\s+")).filter { it.length >= 2 }.ifEmpty { listOf(normQuery) }
        all.mapNotNull { item ->
            val haystack = BilingualLabelDictionary.normalizeArabic(
                "${item.displayName} ${item.labelsEn} ${item.labelsAr} ${item.ocrText}"
            )
            val score = tokens.count { tok -> haystack.contains(tok) }
            if (score > 0) item to score else null
        }.sortedByDescending { it.second }.map { it.first }
    }

    private suspend fun analyzeImageUri(uri: Uri, displayName: String): Triple<String, String, String> {
        return try {
            val image = InputImage.fromFilePath(context, uri)
            val labels = suspendCancellableCoroutine<List<String>> { cont ->
                imageLabeler.process(image)
                    .addOnSuccessListener { result ->
                        if (cont.isActive) cont.resume(result.map { it.text })
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(emptyList())
                    }
            }
            val ocr = suspendCancellableCoroutine<String> { cont ->
                textRecognizer.process(image)
                    .addOnSuccessListener { result ->
                        if (cont.isActive) cont.resume(result.text.take(400))
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume("")
                    }
            }
            val (en, ar) = BilingualLabelDictionary.expandEnglishLabelsToArabic(labels)
            val extraEn = if (en.isBlank()) displayName.lowercase() else "$en, ${displayName.lowercase()}"
            val extraAr = if (ar.isBlank()) displayName else "$ar, $displayName"
            Triple(extraEn, extraAr, ocr)
        } catch (_: Throwable) {
            Triple(displayName.lowercase(), displayName, "")
        }
    }
}
