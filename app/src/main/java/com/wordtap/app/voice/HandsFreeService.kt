package com.wordtap.app.voice

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.widget.Toast
import com.wordtap.app.R
import com.wordtap.app.data.AppSettings
import com.wordtap.app.service.WordTapService

/**
 * Optional wake-word mode. Keeps the microphone on in a foreground service (with a notification) and
 * listens with the offline speech model. Only speech that starts with the wake word is acted on, and
 * while a macro runs only "stop" is accepted.
 */
class HandsFreeService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var voice: VoiceListener? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            AppSettings(this).handsFree = false
            stopSelf()
            return START_NOT_STICKY
        }
        startInForeground()
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            giveUp("Microphone permission is missing")
            return START_NOT_STICKY
        }
        if (!running) begin()
        return START_STICKY
    }

    private fun begin() {
        val listener = VoiceListener(this, onDeviceOnly = true)
        if (!listener.isAvailable()) {
            giveUp("Hands-free needs offline speech recognition (Android 12 or newer with the language installed)")
            return
        }
        voice = listener
        running = true
        listenOnce()
    }

    private fun listenOnce() {
        val listener = voice ?: return
        listener.start(
            object : VoiceListener.Callback {
                override fun onHeard(alternatives: List<String>) {
                    handle(alternatives)
                    scheduleNext(RESTART_MS)
                }

                override fun onError(message: String, retry: Boolean) {
                    if (retry) scheduleNext(if (message.contains("busy")) BUSY_RESTART_MS else RESTART_MS) else giveUp(message)
                }
            },
        )
    }

    private fun handle(alternatives: List<String>) {
        val wakeWord = AppSettings(this).wakeWord
        val result = VoiceCommands.resolve(this, alternatives, wakeWord)
        val macroRunning = WordTapService.instance?.isRunning() == true
        // While a macro runs, "stop" is the only command, so nothing else can start by accident.
        if (macroRunning && result !is VoiceResult.Stop) return
        val message = VoiceCommands.dispatch(this, result)
        if (message.isNotEmpty()) Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
    }

    private fun scheduleNext(delayMs: Long) {
        handler.postDelayed({ if (running) listenOnce() }, delayMs)
    }

    private fun giveUp(message: String) {
        AppSettings(this).handsFree = false
        Toast.makeText(applicationContext, "Hands-free stopped: $message", Toast.LENGTH_LONG).show()
        stopSelf()
    }

    private fun startInForeground() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Voice listening", NotificationManager.IMPORTANCE_LOW),
        )
        val stop = PendingIntent.getService(
            this,
            0,
            Intent(this, HandsFreeService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val wakeWord = AppSettings(this).wakeWord
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_mic)
            .setContentTitle("WordTap is listening")
            .setContentText("Say \"$wakeWord\" and a macro's phrase. Nothing leaves your phone.")
            .setOngoing(true)
            .addAction(
                Notification.Action.Builder(Icon.createWithResource(this, R.drawable.ic_mic), "Stop listening", stop)
                    .build(),
            )
            .build()
        startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
    }

    override fun onDestroy() {
        running = false
        handler.removeCallbacksAndMessages(null)
        voice?.release()
        voice = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.wordtap.app.action.STOP_HANDS_FREE"
        private const val CHANNEL_ID = "wordtap_listening"
        private const val NOTIFICATION_ID = 1001
        private const val RESTART_MS = 400L
        private const val BUSY_RESTART_MS = 1_500L

        @Volatile
        var running = false
            private set
    }
}
