package com.example.audio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.example.data.local.db.CustomSoundDao
import com.example.data.local.db.CustomSoundEntity
import com.example.domain.model.AlertSoundPreset
import com.example.domain.model.SplashMusicPreset
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class YawmiSoundEngine(
    private val context: Context,
    private val customSoundDao: CustomSoundDao,
) {
    val customSoundsFlow: Flow<List<CustomSoundEntity>> = customSoundDao.observeAllSounds()

    private val presetsDir: File by lazy {
        File(context.filesDir, "sound_studio/presets").apply { if (!exists()) mkdirs() }
    }
    private val importedDir: File by lazy {
        File(context.filesDir, "sound_studio/imported").apply { if (!exists()) mkdirs() }
    }

    @Volatile
    private var activePlayer: MediaPlayer? = null
    @Volatile
    private var activeFocusRequest: AudioFocusRequest? = null

    suspend fun importAudioViaSaf(uri: Uri, scope: String = "GENERAL"): CustomSoundEntity? =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            val displayName = resolveName(uri) ?: "audio_${System.currentTimeMillis()}.mp3"
            val mimeType = context.contentResolver.getType(uri) ?: "audio/mpeg"
            val ext = displayName.substringAfterLast('.', "mp3")
            val destFile = File(importedDir, "${UUID.randomUUID()}.$ext")

            val copied = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    destFile.outputStream().use { out -> input.copyTo(out) }
                    true
                } ?: false
            }.getOrDefault(false)

            val savedPath = if (copied && destFile.exists()) destFile.absolutePath else uri.toString()
            val entity = CustomSoundEntity(
                title = displayName,
                uriOrPath = savedPath,
                mimeType = mimeType,
                scope = scope,
            )
            val id = customSoundDao.insertSound(entity)
            entity.copy(id = id)
        }

    suspend fun deleteCustomSound(sound: CustomSoundEntity) = withContext(Dispatchers.IO) {
        if (!sound.uriOrPath.startsWith("content://")) {
            runCatching { File(sound.uriOrPath).delete() }
        }
        customSoundDao.deleteSoundById(sound.id)
    }

    suspend fun playSplashMusic(
        preset: SplashMusicPreset,
        customUriOrPath: String,
        volume: Float,
    ) = withContext(Dispatchers.IO) {
        if (preset == SplashMusicPreset.NONE && customUriOrPath.isBlank()) return@withContext
        val uri = if (customUriOrPath.isNotBlank()) {
            toPlayableUri(customUriOrPath)
        } else {
            ProceduralAudioSynth.ensureSplashWav(presetsDir, preset)?.let { Uri.fromFile(it) }
        } ?: return@withContext
        playUri(uri, volume, isAlarmUsage = false, onDone = {})
    }

    suspend fun playAlertPreset(
        preset: AlertSoundPreset,
        volume: Float,
        isAlarmUsage: Boolean = true,
        onDone: () -> Unit = {},
    ) = withContext(Dispatchers.IO) {
        val wav = ProceduralAudioSynth.ensureAlertWav(presetsDir, preset)
        playUri(Uri.fromFile(wav), volume, isAlarmUsage, onDone)
    }

    suspend fun playSoundRef(
        soundRef: String,
        volume: Float,
        isAlarmUsage: Boolean = true,
        onDone: () -> Unit = {},
    ) = withContext(Dispatchers.IO) {
        if (soundRef.isBlank()) {
            playAlertPreset(AlertSoundPreset.CALM_CHIME, volume, isAlarmUsage, onDone)
            return@withContext
        }
        val preset = runCatching { AlertSoundPreset.valueOf(soundRef) }.getOrNull()
        if (preset != null) {
            playAlertPreset(preset, volume, isAlarmUsage, onDone)
            return@withContext
        }
        val splashPreset = runCatching { SplashMusicPreset.valueOf(soundRef) }.getOrNull()
        if (splashPreset != null && splashPreset != SplashMusicPreset.NONE) {
            playSplashMusic(splashPreset, "", volume)
            return@withContext
        }
        playUri(toPlayableUri(soundRef), volume, isAlarmUsage, onDone)
    }

    fun resolveAlertUri(soundRef: String?, fallbackPreset: AlertSoundPreset): Uri {
        if (!soundRef.isNullOrBlank()) {
            val preset = runCatching { AlertSoundPreset.valueOf(soundRef) }.getOrNull()
            if (preset != null) {
                return Uri.fromFile(ProceduralAudioSynth.ensureAlertWav(presetsDir, preset))
            }
            return toPlayableUri(soundRef)
        }
        return Uri.fromFile(ProceduralAudioSynth.ensureAlertWav(presetsDir, fallbackPreset))
    }

    private fun toPlayableUri(ref: String): Uri {
        return if (ref.startsWith("content://") || ref.startsWith("file://")) {
            Uri.parse(ref)
        } else {
            Uri.fromFile(File(ref))
        }
    }

    private fun playUri(
        uri: Uri,
        volume: Float,
        isAlarmUsage: Boolean,
        onDone: () -> Unit,
    ) {
        stopPlayback()
        runCatching {
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(if (isAlarmUsage) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            requestTransientFocus(audioAttrs)
            val clampedVol = volume.coerceIn(0f, 1f)
            val player = MediaPlayer().apply {
                setAudioAttributes(audioAttrs)
                setDataSource(context, uri)
                setVolume(clampedVol, clampedVol)
                setOnCompletionListener {
                    it.release()
                    if (activePlayer === it) activePlayer = null
                    abandonFocus()
                    onDone()
                }
                setOnErrorListener { mp, _, _ ->
                    mp.release()
                    if (activePlayer === mp) activePlayer = null
                    abandonFocus()
                    onDone()
                    true
                }
                prepare()
                start()
            }
            activePlayer = player
        }.onFailure {
            abandonFocus()
            onDone()
        }
    }

    private fun requestTransientFocus(attrs: AudioAttributes) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs)
                .build()
            activeFocusRequest = req
            runCatching { am.requestAudioFocus(req) }
        }
    }

    private fun abandonFocus() {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            activeFocusRequest?.let { req -> runCatching { am.abandonAudioFocusRequest(req) } }
            activeFocusRequest = null
        }
    }

    fun stopPlayback() {
        val current = activePlayer
        activePlayer = null
        runCatching { current?.stop() }
        runCatching { current?.release() }
        abandonFocus()
    }

    private fun resolveName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
            }
        }.getOrNull() ?: uri.lastPathSegment
    }
}
