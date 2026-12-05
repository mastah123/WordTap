package com.wordtap.app.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/** Listens once per [start] call. Uses the phone's offline speech model when there is one. */
class VoiceListener(private val context: Context, private val onDeviceOnly: Boolean) {

    interface Callback {
        fun onHeard(alternatives: List<String>)

        /** [retry] is false for problems that will not go away on their own (no permission, no language). */
        fun onError(message: String, retry: Boolean)
    }

    private var recognizer: SpeechRecognizer? = null
    private var callback: Callback? = null

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) = Unit

        override fun onBeginningOfSpeech() = Unit

        override fun onRmsChanged(rmsdB: Float) = Unit

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() = Unit

        override fun onPartialResults(partialResults: Bundle?) = Unit

        override fun onEvent(eventType: Int, params: Bundle?) = Unit

        override fun onResults(results: Bundle?) {
            val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            if (heard.isEmpty()) callback?.onError("I didn't catch that.", true) else callback?.onHeard(heard)
        }

        override fun onError(error: Int) {
            val (message, retry) = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                    "I didn't catch that." to true
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "The speech recognizer is busy." to true
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is missing." to false
                SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
                    "The offline speech language is not installed on this phone." to false
                else -> "Speech recognition problem (code $error)." to true
            }
            callback?.onError(message, retry)
        }
    }

    fun isAvailable(): Boolean =
        onDeviceAvailable(context) || (!onDeviceOnly && SpeechRecognizer.isRecognitionAvailable(context))

    fun start(callback: Callback) {
        this.callback = callback
        val speech = recognizer ?: create()?.also {
            it.setRecognitionListener(listener)
            recognizer = it
        }
        if (speech == null) {
            callback.onError(unavailableMessage(), false)
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, MAX_RESULTS)
            .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            .putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        speech.startListening(intent)
    }

    fun release() {
        recognizer?.cancel()
        recognizer?.destroy()
        recognizer = null
        callback = null
    }

    private fun create(): SpeechRecognizer? {
        if (onDeviceAvailable(context)) {
            runCatching { SpeechRecognizer.createOnDeviceSpeechRecognizer(context) }.getOrNull()?.let { return it }
        }
        if (!onDeviceOnly && SpeechRecognizer.isRecognitionAvailable(context)) {
            return SpeechRecognizer.createSpeechRecognizer(context)
        }
        return null
    }

    private fun unavailableMessage(): String =
        if (onDeviceOnly) {
            "Offline speech recognition is not available here. It needs Android 12 or newer with the offline " +
                "language installed. You can turn off \"Require on-device\" in Settings."
        } else {
            "Speech recognition is not available on this phone."
        }

    companion object {
        private const val MAX_RESULTS = 5

        /** True if this phone can recognize speech without a speech service that may use the network. */
        fun onDeviceAvailable(context: Context): Boolean = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
            // Android 12 can create the recognizer; a missing language shows up as an error when listening.
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> true
            else -> false
        }
    }
}
