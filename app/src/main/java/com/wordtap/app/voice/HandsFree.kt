package com.wordtap.app.voice

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.wordtap.app.data.AppSettings

/** Starts and stops the hands-free listening service. Start it only while the app is on screen. */
object HandsFree {
    fun start(context: Context) {
        ContextCompat.startForegroundService(context, Intent(context, HandsFreeService::class.java))
    }

    fun stop(context: Context) {
        context.stopService(Intent(context, HandsFreeService::class.java))
    }

    /** Brings the service back if the switch is on but the phone stopped it (for example after a restart). */
    fun ensureRunning(context: Context) {
        if (AppSettings(context).handsFree && !HandsFreeService.running) start(context)
    }
}
