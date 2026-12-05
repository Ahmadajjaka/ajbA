package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.core.i18n.AppLanguage
import com.example.domain.model.VoiceProfilePreset
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

data class YawmiVoiceOption(
    val name: String,
    val displayLabel: String,
    val localeTag: String,
    val isOffline: Boolean,
    val quality: Int,
)

class YawmiVoiceEngine(private val context: Context) {

    @Volatile
    private var activeTts: TextToSpeech? = null
    private val isSpeakingFlag = AtomicBoolean(false)

    fun isSpeaking(): Boolean = isSpeakingFlag.get()

    fun fetchDeviceVoices(onLoaded: (List<YawmiVoiceOption>) -> Unit) {
        var probe: TextToSpeech? = null
        probe = TextToSpeech(context.applicationContext) { status ->
            val result = if (status == TextToSpeech.SUCCESS) {
                extractOptions(probe)
            } else {
                emptyList()
            }
            runCatching { probe?.shutdown() }
            onLoaded(result)
        }
    }

    fun speak(
        text: String,
        volume: Float,
        rate: Float,
        pitch: Float,
        preset: VoiceProfilePreset,
        voiceName: String = "",
        useAlarmStream: Boolean = false,
        repeatDelayMillis: Long? = null,
        onStart: () -> Unit = {},
        onDone: () -> Unit = {},
    ) {
        if (text.isBlank()) {
            onDone()
            return
        }
        stop()
        isSpeakingFlag.set(true)

        val safeVol = clampVolume(volume)
        val safeRate = clampRate(if (voiceName.isBlank() && rate == 0.96f) preset.rate else rate)
        val safePitch = clampPitch(if (voiceName.isBlank() && pitch == 1.0f) preset.pitch else pitch)
        val utteranceId = "yawmi_${UUID.randomUUID()}"

        var localTts: TextToSpeech? = null
        localTts = TextToSpeech(context.applicationContext) { status ->
            val engine = localTts ?: return@TextToSpeech
            if (status != TextToSpeech.SUCCESS) {
                isSpeakingFlag.set(false)
                runCatching { engine.shutdown() }
                onDone()
                return@TextToSpeech
            }

            if (activeTts !== engine) {
                runCatching { engine.shutdown() }
                return@TextToSpeech
            }

            configureVoiceAndLanguage(engine, text, preset, voiceName, useAlarmStream)
            engine.setSpeechRate(safeRate)
            engine.setPitch(safePitch)

            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {
                    onStart()
                }

                override fun onDone(id: String?) {
                    if (repeatDelayMillis != null && isSpeakingFlag.get() && activeTts === engine) {
                        val params = buildVolumeBundle(safeVol, useAlarmStream)
                        runCatching {
                            Thread.sleep(repeatDelayMillis.coerceIn(500L, 4000L))
                            if (isSpeakingFlag.get() && activeTts === engine) {
                                engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, "repeat_$utteranceId")
                            }
                        }
                    } else {
                        isSpeakingFlag.set(false)
                        onDone()
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    isSpeakingFlag.set(false)
                    onDone()
                }
            })

            val params = buildVolumeBundle(safeVol, useAlarmStream)
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        }
        activeTts = localTts
    }

    fun stop() {
        isSpeakingFlag.set(false)
        val current = activeTts
        activeTts = null
        runCatching { current?.stop() }
        runCatching { current?.shutdown() }
    }

    private fun configureVoiceAndLanguage(
        engine: TextToSpeech,
        text: String,
        preset: VoiceProfilePreset,
        explicitVoiceName: String,
        useAlarmStream: Boolean,
    ) {
        val hasArabic = text.any { it in '\u0600'..'\u06FF' }
        val targetLang = if (hasArabic) "ar" else "en"
        val res = engine.setLanguage(if (hasArabic) Locale("ar") else Locale.ENGLISH)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            runCatching { engine.language = Locale.getDefault() }
        }

        if (useAlarmStream) {
            runCatching {
                engine.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
            }
        }

        val voices = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())
        if (voices.isEmpty()) return

        if (explicitVoiceName.isNotBlank()) {
            val chosen = voices.firstOrNull { it.name == explicitVoiceName }
            if (chosen != null) {
                runCatching { engine.voice = chosen }
                return
            }
        }

        val matchingLangVoices = voices.filter { v ->
            v.locale?.language?.equals(targetLang, ignoreCase = true) == true
        }.ifEmpty { voices }

        val offlineVoices = matchingLangVoices.filter { !it.isNetworkConnectionRequired }
            .ifEmpty { matchingLangVoices }

        val chosenPresetVoice = when (preset) {
            VoiceProfilePreset.PRO_FEMALE, VoiceProfilePreset.NATURAL_FEMALE ->
                offlineVoices.firstOrNull { v ->
                    val n = v.name.lowercase(Locale.ROOT)
                    n.contains("female") || n.contains("-f-") || n.contains("sfg") || n.contains("arz")
                } ?: offlineVoices.lastOrNull()
            VoiceProfilePreset.CALM_MALE, VoiceProfilePreset.ENERGETIC_MALE ->
                offlineVoices.firstOrNull { v ->
                    val n = v.name.lowercase(Locale.ROOT)
                    n.contains("male") || n.contains("-m-") || n.contains("smg")
                } ?: offlineVoices.firstOrNull()
            VoiceProfilePreset.DEVICE_DEFAULT -> offlineVoices.firstOrNull()
        }
        chosenPresetVoice?.let { v -> runCatching { engine.voice = v } }
    }

    private fun extractOptions(engine: TextToSpeech?): List<YawmiVoiceOption> {
        val raw: Set<Voice> = runCatching { engine?.voices }.getOrNull() ?: return emptyList()
        return raw
            .filter { v ->
                val lang = v.locale?.language?.lowercase(Locale.ROOT).orEmpty()
                lang == "ar" || lang == "en"
            }
            .sortedWith(
                compareBy<Voice> { it.isNetworkConnectionRequired }
                    .thenByDescending { it.quality }
                    .thenBy { it.locale?.toLanguageTag().orEmpty() }
            )
            .take(24)
            .map { v ->
                val tag = v.locale?.toLanguageTag().orEmpty()
                val offline = !v.isNetworkConnectionRequired
                val shortCode = v.name.substringAfterLast('#').take(16)
                val label = "$tag • $shortCode" + if (offline) " (Offline)" else " (Network)"
                YawmiVoiceOption(
                    name = v.name,
                    displayLabel = label,
                    localeTag = tag,
                    isOffline = offline,
                    quality = v.quality,
                )
            }
    }

    private fun buildVolumeBundle(volume: Float, useAlarmStream: Boolean): Bundle {
        return Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, clampVolume(volume))
            if (useAlarmStream) {
                putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, android.media.AudioManager.STREAM_ALARM)
            }
        }
    }

    companion object {
        fun clampVolume(v: Float): Float = v.coerceIn(0f, 1f)
        fun clampRate(r: Float): Float = r.coerceIn(0.65f, 1.5f)
        fun clampPitch(p: Float): Float = p.coerceIn(0.75f, 1.35f)

        fun buildPreviewSample(language: AppLanguage, preset: VoiceProfilePreset): String {
            return if (language == AppLanguage.AR) {
                when (preset) {
                    VoiceProfilePreset.CALM_MALE -> "مرحباً! أنا مساعدك الشخصي في تطبيق يومي. كل يوم له خطة، وكل لحظة لها موعد."
                    VoiceProfilePreset.ENERGETIC_MALE -> "أهلاً بك! حان وقت الإنجاز والانطلاق في مهامك اليومية بنشاط."
                    VoiceProfilePreset.PRO_FEMALE -> "مرحباً بك في يومي. مواعيدك منظمة وتنبيهاتك جاهزة بهدوء ووضوح."
                    VoiceProfilePreset.NATURAL_FEMALE -> "مساء النور أو صباح الخير! لا تنسَ متابعة أهم مهامك اليوم."
                    VoiceProfilePreset.DEVICE_DEFAULT -> "تذكير شخصي لطيف من تطبيق يومي."
                }
            } else {
                "Hello! This is your YAWMI companion voice preview. Every day has a plan, and every moment has an appointment."
            }
        }
    }
}
