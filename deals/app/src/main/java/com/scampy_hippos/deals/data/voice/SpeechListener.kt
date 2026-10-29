package com.scampy_hippos.deals.data.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What the listener is doing. */
sealed interface SpeechState {
    data object Idle : SpeechState

    /** Microphone is open. [partialText] fills in as the user speaks; [level] is 0..1 loudness for a mic animation. */
    data class Listening(val partialText: String = "", val level: Float = 0f) : SpeechState

    /** Finished. [text] is the best guess; [alternatives] are other guesses, best first. */
    data class Result(val text: String, val alternatives: List<String>) : SpeechState

    data class Error(val reason: SpeechError, val message: String) : SpeechState
}

enum class SpeechError {
    NO_MATCH,            // heard speech but couldn't make out words
    NO_SPEECH,           // nothing said before the timeout
    NO_PERMISSION,
    NEEDS_CONNECTION,    // only cloud recognition available and the phone is offline
    BUSY,
    UNAVAILABLE,         // no recognition service / language not supported
    OTHER
}

/**
 * Turns one spoken phrase into text using Android's SpeechRecognizer.
 *
 * Privacy: prefers ON-DEVICE recognition (Android 12+ when the language model is installed),
 * so audio never leaves the phone. Otherwise it asks the normal recognizer to stay offline when it
 * can. Audio is never recorded or saved - only the resulting text is returned.
 *
 * Must be used from the main thread. Call [destroy] when finished with it.
 * Check the microphone permission first (see ui/voice/VoicePermission.kt).
 */
class SpeechListener(private val context: Context) {

    private val _state = MutableStateFlow<SpeechState>(SpeechState.Idle)
    val state: StateFlow<SpeechState> = _state.asStateFlow()

    private var recognizer: SpeechRecognizer? = null
    private var usingOnDevice = false
    private var triedCloudFallback = false

    val isListening: Boolean get() = _state.value is SpeechState.Listening

    /** Opens the microphone for one phrase. Stops by itself when the user pauses. */
    fun start(languageTag: String? = null) {
        if (isListening) return
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _state.value = SpeechState.Error(SpeechError.UNAVAILABLE, messageFor(SpeechError.UNAVAILABLE))
            return
        }
        triedCloudFallback = false
        startRecognizer(onDevice = canUseOnDevice(), languageTag = languageTag)
    }

    /** Stop listening now and use what was heard so far. */
    fun stop() {
        recognizer?.stopListening()
    }

    /** Abandon this phrase without a result (e.g. quick exit, leaving the screen). */
    fun cancel() {
        recognizer?.cancel()
        _state.value = SpeechState.Idle
    }

    /** Back to Idle after a Result or Error has been handled. */
    fun reset() {
        if (!isListening) _state.value = SpeechState.Idle
    }

    fun destroy() {
        recognizer?.destroy()
        recognizer = null
        _state.value = SpeechState.Idle
    }

    private fun canUseOnDevice(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)

    private fun startRecognizer(onDevice: Boolean, languageTag: String?) {
        // A recognizer is tied to one mode, so make a fresh one when switching
        if (recognizer == null || usingOnDevice != onDevice) {
            recognizer?.destroy()
            recognizer = if (onDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            } else {
                SpeechRecognizer.createSpeechRecognizer(context)
            }.apply { setRecognitionListener(listener(languageTag)) }
            usingOnDevice = onDevice
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            // Ask the regular recognizer to stay on the phone when it can
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            languageTag?.let { putExtra(RecognizerIntent.EXTRA_LANGUAGE, it) }
        }

        _state.value = SpeechState.Listening()
        try {
            recognizer?.startListening(intent)
        } catch (e: Exception) {
            Log.w("SpeechListener", "Couldn't start listening: ${e.message}")
            _state.value = SpeechState.Error(SpeechError.OTHER, messageFor(SpeechError.OTHER))
        }
    }

    private fun listener(languageTag: String?) = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _state.value = SpeechState.Listening()
        }

        override fun onRmsChanged(rmsdB: Float) {
            val current = _state.value as? SpeechState.Listening ?: return
            // Roughly -2..10 dB in practice -> 0..1
            _state.value = current.copy(level = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f))
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val text = partialResults.bestText() ?: return
            val current = _state.value as? SpeechState.Listening ?: return
            _state.value = current.copy(partialText = text)
        }

        override fun onResults(results: Bundle?) {
            val all = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
            _state.value = if (all.isEmpty()) {
                SpeechState.Error(SpeechError.NO_MATCH, messageFor(SpeechError.NO_MATCH))
            } else {
                SpeechState.Result(all.first(), all.drop(1))
            }
        }

        override fun onError(error: Int) {
            val reason = reasonFor(error)
            // On-device model missing for this language -> try the regular recognizer once
            if (usingOnDevice && reason == SpeechError.UNAVAILABLE && !triedCloudFallback) {
                triedCloudFallback = true
                startRecognizer(onDevice = false, languageTag = languageTag)
                return
            }
            _state.value = SpeechState.Error(reason, messageFor(reason))
        }

        override fun onBeginningOfSpeech() = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit
        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun Bundle?.bestText(): String? =
        this?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim()?.ifEmpty { null }

    companion object {
        /** Maps SpeechRecognizer.ERROR_* codes to a reason the app can act on. */
        fun reasonFor(errorCode: Int): SpeechError = when (errorCode) {
            SpeechRecognizer.ERROR_NO_MATCH -> SpeechError.NO_MATCH
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> SpeechError.NO_SPEECH
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> SpeechError.NO_PERMISSION
            SpeechRecognizer.ERROR_NETWORK,
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
            SpeechRecognizer.ERROR_SERVER -> SpeechError.NEEDS_CONNECTION
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> SpeechError.BUSY
            // ERROR_LANGUAGE_NOT_SUPPORTED (12), ERROR_LANGUAGE_UNAVAILABLE (13),
            // ERROR_SERVER_DISCONNECTED (11) are Android 12+ codes
            12, 13 -> SpeechError.UNAVAILABLE
            11 -> SpeechError.NEEDS_CONNECTION
            else -> SpeechError.OTHER
        }

        fun messageFor(reason: SpeechError): String = when (reason) {
            SpeechError.NO_MATCH -> "Sorry, I didn't catch that. Please try again."
            SpeechError.NO_SPEECH -> "I didn't hear anything. Tap the mic and try again."
            SpeechError.NO_PERMISSION -> "Microphone access is needed for voice commands."
            SpeechError.NEEDS_CONNECTION -> "Voice commands need an internet connection on this phone."
            SpeechError.BUSY -> "Voice is busy right now. Try again in a moment."
            SpeechError.UNAVAILABLE -> "Voice commands aren't available on this phone."
            SpeechError.OTHER -> "Something went wrong with voice. Please try again."
        }
    }
}
