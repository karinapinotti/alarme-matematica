package br.com.karina.despertador

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.tts.TextToSpeech
import java.util.Calendar
import java.util.Locale

/**
 * Foreground service that keeps the alarm ringing: loops the system alarm
 * sound and, when voice is on, speaks the current time out loud every
 * 25 seconds until the math is solved.
 */
class AlarmService : Service() {

    companion object {
        const val ACTION_START = "br.com.karina.despertador.START"
        const val ACTION_STOP = "br.com.karina.despertador.STOP"
        const val CHANNEL_ID = "alarme_tocando"
        const val NOTIF_ID = 1
        private const val SPEAK_INTERVAL_MS = 25_000L

        /** "São 7 horas e 5 minutos" / "São 7 horas" / "É 1 hora e 1 minuto". */
        fun formatTimeSpoken(hour: Int, minute: Int): String {
            val hourPart = if (hour == 1) "1 hora" else "$hour horas"
            val verb = if (hour == 1) "É" else "São"
            return if (minute == 0) {
                "$verb $hourPart"
            } else if (minute == 1) {
                "$verb $hourPart e 1 minuto"
            } else {
                "$verb $hourPart e $minute minutos"
            }
        }
    }

    private var mediaPlayer: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private val handler = Handler(Looper.getMainLooper())

    private val speakRunnable = object : Runnable {
        override fun run() {
            speakTime()
            handler.postDelayed(this, SPEAK_INTERVAL_MS)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopRinging()
                return START_NOT_STICKY
            }
            else -> {
                // START, or null intent after the system killed us: resume if
                // we were ringing when killed.
                if (intent?.action == ACTION_START || Prefs.ringing) {
                    startRinging()
                }
                return START_STICKY
            }
        }
    }

    private fun startRinging() {
        Prefs.ringing = true
        createChannel()
        startForeground(NOTIF_ID, buildNotification())

        startSound()
        if (Prefs.voiceOn) startVoice()
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, AlarmActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val fullScreenPending = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Despertador tocando")
            .setContentText("Resolva as contas para desligar")
            .setCategory(Notification.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPending)
            .setFullScreenIntent(fullScreenPending, true)
            .build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "Alarme tocando",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificação do alarme enquanto ele toca"
                setSound(null, null)
                enableVibration(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun startSound() {
        try {
            stopSound()
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                if (uri != null) {
                    setDataSource(this@AlarmService, uri)
                } else {
                    // Last resort: the default notification tone via RingtoneManager.
                    setDataSource(
                        this@AlarmService,
                        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                    )
                }
                isLooping = true
                prepare()
                start()
            }
            mediaPlayer = player
        } catch (e: Exception) {
            // Sound failure must not kill the alarm: the voice and the
            // full-screen screen still work. Keep ringing silently.
            mediaPlayer = null
        }
    }

    private fun stopSound() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (ignored: Exception) {
        }
        mediaPlayer = null
    }

    private fun startVoice() {
        if (tts != null) return
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val ptBr = Locale("pt", "BR")
                val result = tts?.setLanguage(ptBr)
                if (result == TextToSpeech.LANG_MISSING_DATA ||
                    result == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    tts?.setLanguage(Locale.getDefault())
                }
                ttsReady = true
                speakTime()
                handler.postDelayed(speakRunnable, SPEAK_INTERVAL_MS)
            }
        }
    }

    private fun speakTime() {
        if (!ttsReady || !Prefs.voiceOn) return
        val now = Calendar.getInstance()
        val h = now.get(Calendar.HOUR_OF_DAY)
        val m = now.get(Calendar.MINUTE)
        val text = formatTimeSpoken(h, m)
        try {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "hora")
        } catch (ignored: Exception) {
        }
    }

    private fun stopVoice() {
        handler.removeCallbacks(speakRunnable)
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (ignored: Exception) {
        }
        tts = null
        ttsReady = false
    }

    private fun stopRinging() {
        Prefs.ringing = false
        stopSound()
        stopVoice()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopSound()
        stopVoice()
        super.onDestroy()
    }
}
