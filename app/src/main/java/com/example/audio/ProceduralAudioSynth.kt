package com.example.audio

import com.example.domain.model.AlertSoundPreset
import com.example.domain.model.SplashMusicPreset
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object ProceduralAudioSynth {

    private const val SAMPLE_RATE = 22050

    fun ensureSplashWav(dir: File, preset: SplashMusicPreset): File? {
        if (preset == SplashMusicPreset.NONE) return null
        if (!dir.exists()) dir.mkdirs()
        val outFile = File(dir, "splash_v2_${preset.name.lowercase()}.wav")
        if (outFile.exists() && outFile.length() > 1000L) return outFile

        val notes: List<Pair<Double, Double>> = when (preset) {
            SplashMusicPreset.LUXURY_WELCOME -> listOf(
                261.63 to 0.0, 329.63 to 0.32, 392.00 to 0.64, 493.88 to 0.96, 587.33 to 1.32, 783.99 to 1.75
            )
            SplashMusicPreset.SERENE_CHORDS -> listOf(
                220.00 to 0.0, 261.63 to 0.15, 329.63 to 0.30, 392.00 to 0.95, 440.00 to 1.45
            )
            SplashMusicPreset.CINEMATIC_SOFT -> listOf(
                146.83 to 0.0, 220.00 to 0.25, 293.66 to 0.60, 440.00 to 1.15, 587.33 to 1.65
            )
            SplashMusicPreset.FUTURISTIC_TECH -> listOf(
                392.00 to 0.0, 523.25 to 0.22, 659.25 to 0.44, 783.99 to 0.66, 1046.50 to 1.05
            )
            SplashMusicPreset.NONE -> emptyList()
        }
        val samples = synthesizePolyphonicNotes(durationSec = 2.6, notes = notes, decay = 1.9, shimmer = true)
        writeWav(outFile, samples)
        return outFile
    }

    fun ensureAlertWav(dir: File, preset: AlertSoundPreset): File {
        if (!dir.exists()) dir.mkdirs()
        val outFile = File(dir, "alert_v2_${preset.name.lowercase()}.wav")
        if (outFile.exists() && outFile.length() > 800L) return outFile

        val (dur, notes, decay) = when (preset) {
            AlertSoundPreset.CALM_CHIME -> Triple(1.4, listOf(523.25 to 0.0, 659.25 to 0.24, 783.99 to 0.48, 1046.5 to 0.78), 2.4)
            AlertSoundPreset.MORNING_BREEZE -> Triple(1.7, listOf(440.0 to 0.0, 554.37 to 0.22, 659.25 to 0.44, 880.0 to 0.72), 2.2)
            AlertSoundPreset.GENTLE_DROP -> Triple(1.2, listOf(587.33 to 0.0, 880.0 to 0.28, 1174.66 to 0.56), 2.8)
            AlertSoundPreset.PRO_TONE -> Triple(1.3, listOf(523.25 to 0.0, 783.99 to 0.18, 1046.5 to 0.36, 783.99 to 0.68), 2.7)
            AlertSoundPreset.URGENT_PULSE -> Triple(1.5, listOf(880.0 to 0.0, 1046.5 to 0.20, 880.0 to 0.42, 1046.5 to 0.64, 1318.51 to 0.88), 2.9)
            AlertSoundPreset.CLASSIC_BELL -> Triple(1.5, listOf(783.99 to 0.0, 783.99 to 0.36, 1046.5 to 0.72, 1046.5 to 1.06), 2.5)
            AlertSoundPreset.NATURE_CHIME -> Triple(1.7, listOf(392.0 to 0.0, 493.88 to 0.26, 587.33 to 0.52, 783.99 to 0.82), 2.1)
            AlertSoundPreset.SHORT_MELODY -> Triple(1.9, listOf(523.25 to 0.0, 587.33 to 0.24, 659.25 to 0.48, 783.99 to 0.74, 1046.5 to 1.02), 2.2)
        }
        val samples = synthesizePolyphonicNotes(durationSec = dur, notes = notes, decay = decay, shimmer = true)
        writeWav(outFile, samples)
        return outFile
    }

    private fun synthesizePolyphonicNotes(
        durationSec: Double,
        notes: List<Pair<Double, Double>>,
        decay: Double,
        shimmer: Boolean,
    ): ShortArray {
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val raw = DoubleArray(totalSamples)
        var maxAbs = 0.0001
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            var acc = 0.0
            for ((freq, startSec) in notes) {
                if (t >= startSec) {
                    val dt = t - startSec
                    val attack = (dt / 0.015).coerceAtMost(1.0)
                    val env = attack * exp(-decay * dt)
                    val fundamental = sin(2.0 * PI * freq * dt)
                    val harmonic = 0.42 * sin(2.0 * PI * (freq * 2.0) * dt)
                    val third = 0.18 * sin(2.0 * PI * (freq * 3.0) * dt)
                    val fifth = if (shimmer) 0.20 * sin(2.0 * PI * (freq * 1.5) * dt) else 0.0
                    acc += env * (fundamental + harmonic + third + fifth)
                }
            }
            // Global fade-out on last 110ms
            val fadeOut = ((durationSec - t) / 0.11).coerceIn(0.0, 1.0)
            val valOut = acc * fadeOut
            raw[i] = valOut
            val absVal = kotlin.math.abs(valOut)
            if (absVal > maxAbs) maxAbs = absVal
        }
        // Normalize waveform cleanly to 0.94 full-scale loudness without clipping
        val normGain = 0.94 / maxAbs
        return ShortArray(totalSamples) { idx ->
            val normalized = (raw[idx] * normGain).coerceIn(-0.96, 0.96)
            (normalized * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun writeWav(outFile: File, samples: ShortArray) {
        val byteData = ByteArray(samples.size * 2)
        ByteBuffer.wrap(byteData).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(samples)
        val dataSize = byteData.size
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // Mono
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * 2)
            putShort(2) // Block align
            putShort(16) // Bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        FileOutputStream(outFile).use { fos ->
            fos.write(header)
            fos.write(byteData)
        }
    }
}
