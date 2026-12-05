package com.example.notifications

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.audio.YawmiVoiceEngine
import com.example.domain.model.AlertMode
import com.example.domain.model.VoiceProfilePreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class AlertVoiceAlarmService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaPlayer: MediaPlayer? = null
    private lateinit var voiceEngine: YawmiVoiceEngine
    private var autoStopJob: Job? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        voiceEngine = YawmiVoiceEngine(applicationContext)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_ALERT) {
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        NotificationChannels.ensureCreated(this)

        val taskId = intent?.getLongExtra(EXTRA_TASK_ID, -1L) ?: -1L
        val title = intent?.getStringExtra(EXTRA_TITLE) ?: getString(R.string.app_name)
        val body = intent?.getStringExtra(EXTRA_BODY) ?: getString(R.string.notif_channel_alarms_desc)
        val spokenText = intent?.getStringExtra(EXTRA_SPOKEN_TEXT) ?: title
        val alertModeName = intent?.getStringExtra(EXTRA_ALERT_MODE) ?: AlertMode.MUSICAL_ALARM.name
        val ringtoneUriString = intent?.getStringExtra(EXTRA_RINGTONE_URI)
        val vibrate = intent?.getBooleanExtra(EXTRA_VIBRATE, true) ?: true
        val repeatUntilAck = intent?.getBooleanExtra(EXTRA_REPEAT_UNTIL_ACK, false) ?: false
        val isWakeUp = intent?.getBooleanExtra(EXTRA_IS_WAKE_UP, false) ?: false
        val durationSec = intent?.getIntExtra(EXTRA_ALERT_DURATION_SEC, 60) ?: 60
        val alertVolume = intent?.getFloatExtra(EXTRA_ALERT_VOLUME, 1.0f) ?: 1.0f
        val voiceVolume = intent?.getFloatExtra(EXTRA_VOICE_VOLUME, 1.0f) ?: 1.0f
        val voiceRate = intent?.getFloatExtra(EXTRA_VOICE_RATE, 0.96f) ?: 0.96f
        val voicePitch = intent?.getFloatExtra(EXTRA_VOICE_PITCH, 1.0f) ?: 1.0f
        val voicePresetName = intent?.getStringExtra(EXTRA_VOICE_PRESET) ?: VoiceProfilePreset.CALM_MALE.name
        val voiceName = intent?.getStringExtra(EXTRA_VOICE_NAME) ?: ""
        val voicePreset = runCatching { VoiceProfilePreset.valueOf(voicePresetName) }
            .getOrDefault(VoiceProfilePreset.CALM_MALE)

        acquireWakeLock(durationSec)
        requestAlarmAudioFocus()

        val notification = buildForegroundNotification(
            taskId = taskId,
            title = title,
            body = body,
            durationSec = durationSec,
        )
        startForeground(FOREGROUND_NOTIF_ID, notification)

        if (vibrate) triggerVibration(loop = durationSec < 0 || durationSec >= 15)

        val effectiveLoop = durationSec < 0 || durationSec >= 15 || repeatUntilAck || isWakeUp
        val mode = runCatching { AlertMode.valueOf(alertModeName) }.getOrDefault(AlertMode.MUSICAL_ALARM)
        when (mode) {
            AlertMode.SPOKEN_TTS -> {
                if (isWakeUp || effectiveLoop) {
                    playAlertThenSpeak(
                        ringtoneUriString = ringtoneUriString,
                        alertVolume = alertVolume,
                        spokenText = spokenText,
                        voiceVolume = voiceVolume,
                        voiceRate = voiceRate,
                        voicePitch = voicePitch,
                        voicePreset = voicePreset,
                        voiceName = voiceName,
                        repeatSpeech = effectiveLoop,
                    )
                } else {
                    speakNow(
                        spokenText = spokenText,
                        voiceVolume = voiceVolume,
                        voiceRate = voiceRate,
                        voicePitch = voicePitch,
                        voicePreset = voicePreset,
                        voiceName = voiceName,
                        useAlarmStream = true,
                        repeatSpeech = false,
                    )
                }
            }
            AlertMode.MUSICAL_ALARM, AlertMode.CUSTOM_RINGTONE, AlertMode.STANDARD_SOUND -> {
                playAlarmSound(
                    ringtoneUriString = ringtoneUriString,
                    volume = alertVolume,
                    looping = effectiveLoop,
                    isAlarmUsage = true,
                )
            }
        }

        autoStopJob?.cancel()
        if (durationSec > 0) {
            autoStopJob = serviceScope.launch {
                delay(durationSec * 1_000L)
                stopSelfCleanly()
            }
        } else {
            // durationSec < 0 means Continuous ("Until stopped") — stays active until user dismisses or snoozes
            autoStopJob = null
        }

        return START_NOT_STICKY
    }

    private fun playAlertThenSpeak(
        ringtoneUriString: String?,
        alertVolume: Float,
        spokenText: String,
        voiceVolume: Float,
        voiceRate: Float,
        voicePitch: Float,
        voicePreset: VoiceProfilePreset,
        voiceName: String,
        repeatSpeech: Boolean,
    ) {
        val played = startMediaPlayer(
            ringtoneUriString = ringtoneUriString,
            volume = alertVolume,
            looping = false,
            isAlarmUsage = true,
            onCompletion = {
                speakNow(
                    spokenText = spokenText,
                    voiceVolume = voiceVolume,
                    voiceRate = voiceRate,
                    voicePitch = voicePitch,
                    voicePreset = voicePreset,
                    voiceName = voiceName,
                    useAlarmStream = true,
                    repeatSpeech = repeatSpeech,
                )
            },
        )
        if (!played) {
            speakNow(
                spokenText = spokenText,
                voiceVolume = voiceVolume,
                voiceRate = voiceRate,
                voicePitch = voicePitch,
                voicePreset = voicePreset,
                voiceName = voiceName,
                useAlarmStream = true,
                repeatSpeech = repeatSpeech,
            )
        }
    }

    private fun speakNow(
        spokenText: String,
        voiceVolume: Float,
        voiceRate: Float,
        voicePitch: Float,
        voicePreset: VoiceProfilePreset,
        voiceName: String,
        useAlarmStream: Boolean,
        repeatSpeech: Boolean,
    ) {
        voiceEngine.speak(
            text = spokenText,
            volume = voiceVolume,
            rate = voiceRate,
            pitch = voicePitch,
            preset = voicePreset,
            voiceName = voiceName,
            useAlarmStream = useAlarmStream,
            repeatDelayMillis = if (repeatSpeech) 2000L else null,
            onDone = {
                if (!repeatSpeech) {
                    serviceScope.launch {
                        delay(450L)
                        stopSelfCleanly()
                    }
                }
            },
        )
    }

    private fun playAlarmSound(
        ringtoneUriString: String?,
        volume: Float,
        looping: Boolean,
        isAlarmUsage: Boolean,
    ) {
        val started = startMediaPlayer(
            ringtoneUriString = ringtoneUriString,
            volume = volume,
            looping = looping,
            isAlarmUsage = isAlarmUsage,
            onCompletion = {
                if (!looping) {
                    serviceScope.launch {
                        delay(350L)
                        stopSelfCleanly()
                    }
                }
            },
        )
        if (!started) stopSelfCleanly()
    }

    private fun startMediaPlayer(
        ringtoneUriString: String?,
        volume: Float,
        looping: Boolean,
        isAlarmUsage: Boolean,
        onCompletion: () -> Unit,
    ): Boolean {
        return runCatching {
            val uri = ringtoneUriString?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: return false

            val clampedVol = volume.coerceIn(0f, 1f)
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(if (isAlarmUsage) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(applicationContext, uri)
                setVolume(clampedVol, clampedVol)
                isLooping = looping
                setOnCompletionListener {
                    if (!looping) onCompletion()
                }
                prepare()
                start()
            }
            true
        }.getOrDefault(false)
    }

    private fun buildForegroundNotification(
        taskId: Long,
        title: String,
        body: String,
        durationSec: Int,
    ): Notification {
        val alarmScreenIntent = Intent(this, AlarmRingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_ALERT_DURATION_SEC, durationSec)
        }
        val alarmScreenPi = PendingIntent.getActivity(
            this,
            9001,
            alarmScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, AlertVoiceAlarmService::class.java).apply {
            action = ACTION_STOP_ALERT
        }
        val stopPi = PendingIntent.getService(
            this,
            9002,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val snoozeIntent = Intent(this, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_SNOOZE_TASK
            putExtra(AlarmScheduler.EXTRA_TASK_ID, taskId)
            putExtra(NotificationActionReceiver.EXTRA_SNOOZE_MINUTES, 10)
        }
        val snoozePi = PendingIntent.getBroadcast(
            this,
            9003,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, NotificationChannels.CHANNEL_ALARMS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(alarmScreenPi, true)
            .setContentIntent(alarmScreenPi)
            .addAction(0, getString(R.string.notif_action_stop_alert), stopPi)
            .addAction(0, getString(R.string.notif_action_snooze), snoozePi)
            .setOngoing(true)
            .build()
    }

    private fun acquireWakeLock(durationSec: Int) {
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            if (wakeLock?.isHeld == true) wakeLock?.release()
            val wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Yawmi:AlarmRingWakeLock")
            val timeoutMs = if (durationSec > 0) (durationSec + 10) * 1_000L else 15 * 60_000L
            wl.acquire(timeoutMs)
            wakeLock = wl
        }
    }

    private fun requestAlarmAudioFocus() {
        runCatching {
            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(attrs)
                    .build()
                audioFocusRequest = req
                am.requestAudioFocus(req)
            }
        }
    }

    private fun abandonAlarmAudioFocus() {
        runCatching {
            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                audioFocusRequest = null
            }
        }
    }

    private fun triggerVibration(loop: Boolean) {
        runCatching {
            val pattern = longArrayOf(0, 420, 260, 420, 420)
            val repeatIdx = if (loop) 0 else -1
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(VibrationEffect.createWaveform(pattern, repeatIdx))
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v.vibrate(VibrationEffect.createWaveform(pattern, repeatIdx))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(pattern, repeatIdx)
                }
            }
        }
    }

    private fun cancelVibration() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.cancel()
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                v.cancel()
            }
        }
    }

    private fun stopSelfCleanly() {
        autoStopJob?.cancel()
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        voiceEngine.stop()
        cancelVibration()
        abandonAlarmAudioFocus()
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        wakeLock = null
        runCatching {
            sendBroadcast(Intent(ACTION_ALARM_RING_FINISHED).setPackage(packageName))
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        runCatching { mediaPlayer?.release() }
        voiceEngine.stop()
        cancelVibration()
        abandonAlarmAudioFocus()
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        wakeLock = null
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val FOREGROUND_NOTIF_ID = 4401
        const val ACTION_STOP_ALERT = "com.aistudio.yawmi.STOP_ALERT"
        const val ACTION_ALARM_RING_FINISHED = "com.aistudio.yawmi.ALARM_RING_FINISHED"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        const val EXTRA_SPOKEN_TEXT = "extra_spoken_text"
        const val EXTRA_ALERT_MODE = "extra_alert_mode"
        const val EXTRA_RINGTONE_URI = "extra_ringtone_uri"
        const val EXTRA_VIBRATE = "extra_vibrate"
        const val EXTRA_REPEAT_UNTIL_ACK = "extra_repeat_until_ack"
        const val EXTRA_IS_WAKE_UP = "extra_is_wake_up"
        const val EXTRA_ALERT_DURATION_SEC = "extra_alert_duration_sec"
        const val EXTRA_ALERT_VOLUME = "extra_alert_volume"
        const val EXTRA_VOICE_VOLUME = "extra_voice_volume"
        const val EXTRA_VOICE_RATE = "extra_voice_rate"
        const val EXTRA_VOICE_PITCH = "extra_voice_pitch"
        const val EXTRA_VOICE_PRESET = "extra_voice_preset"
        const val EXTRA_VOICE_NAME = "extra_voice_name"
    }
}

