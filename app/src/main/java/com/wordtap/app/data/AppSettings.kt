package com.wordtap.app.data

import android.content.Context

/** Small switches and choices, kept in app-private preferences. */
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

    /** Ask "Run this macro?" before a voice command starts it. */
    var voiceConfirm: Boolean
        get() = prefs.getBoolean(KEY_VOICE_CONFIRM, true)
        set(value) {
            prefs.edit().putBoolean(KEY_VOICE_CONFIRM, value).apply()
        }

    /** Only use the phone's offline speech model, never a speech service that may use the network. */
    var voiceOnDeviceOnly: Boolean
        get() = prefs.getBoolean(KEY_VOICE_ON_DEVICE, true)
        set(value) {
            prefs.edit().putBoolean(KEY_VOICE_ON_DEVICE, value).apply()
        }

    /** Keep listening for the wake word in the background. */
    var handsFree: Boolean
        get() = prefs.getBoolean(KEY_HANDS_FREE, false)
        set(value) {
            prefs.edit().putBoolean(KEY_HANDS_FREE, value).apply()
        }

    /** Said before a phrase in hands-free mode, for example "wordtap auto report". */
    var wakeWord: String
        get() = prefs.getString(KEY_WAKE_WORD, DEFAULT_WAKE_WORD) ?: DEFAULT_WAKE_WORD
        set(value) {
            prefs.edit().putString(KEY_WAKE_WORD, value).apply()
        }

    private companion object {
        const val PREFS = "wordtap_prefs"
        const val KEY_IDLE_BUTTON = "idle_button"
        const val KEY_VOLUME_STOP = "volume_stop"
        const val KEY_QUICK = "quick_macro_id"
        const val KEY_VOICE_CONFIRM = "voice_confirm"
        const val KEY_VOICE_ON_DEVICE = "voice_on_device_only"
        const val KEY_HANDS_FREE = "hands_free"
        const val KEY_WAKE_WORD = "wake_word"
        const val DEFAULT_WAKE_WORD = "wordtap"
    }
}
