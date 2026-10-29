package com.scampy_hippos.deals.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import com.scampy_hippos.deals.data.voice.SpeechListener
import com.scampy_hippos.deals.data.voice.SpeechState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/**
 * Owns the SpeechListener for voice commands on the secure side.
 * Screens: request the mic permission (VoicePermission.kt), then call [startListening];
 * watch [speechState] for the text. Call [cancel] when leaving the screen or on quick exit.
 */
@HiltViewModel
class VoiceViewModel @Inject constructor(
    @ApplicationContext context: Context
) : ViewModel() {

    private val listener = SpeechListener(context)

    val speechState: StateFlow<SpeechState> = listener.state

    fun startListening() = listener.start()

    /** Finish now with what's been heard so far. */
    fun stopListening() = listener.stop()

    fun cancel() = listener.cancel()

    /** Clear a Result/Error once the screen has used it. */
    fun consumeResult() = listener.reset()

    override fun onCleared() {
        listener.destroy()
        super.onCleared()
    }
}
