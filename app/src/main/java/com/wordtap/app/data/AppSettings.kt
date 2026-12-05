package com.wordtap.app.data

import android.content.Context

/** Small switches and the quick-launch choice, kept in app-private preferences. */
class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Show a floating GO button when no macro is running. */
    var idleButton: Boolean
        get() = prefs.getBoolean(KEY_IDLE_BUTTON, false)
        set(value) {
            prefs.edit().putBoolean(KEY_IDLE_BUTTON, value).apply()
        }

    /** Pressing volume-down twice stops a running macro. */
    var volumeStop: Boolean
        get() = prefs.getBoolean(KEY_VOLUME_STOP, true)
        set(value) {
            prefs.edit().putBoolean(KEY_VOLUME_STOP, value).apply()
        }

    /** The macro started by the Quick Settings tile and the GO button. */
    var quickMacroId: String?
        get() = prefs.getString(KEY_QUICK, null)
        set(value) {
            prefs.edit().apply { if (value == null) remove(KEY_QUICK) else putString(KEY_QUICK, value) }.apply()
        }

    private companion object {
        const val PREFS = "wordtap_prefs"
        const val KEY_IDLE_BUTTON = "idle_button"
        const val KEY_VOLUME_STOP = "volume_stop"
        const val KEY_QUICK = "quick_macro_id"
    }
}
