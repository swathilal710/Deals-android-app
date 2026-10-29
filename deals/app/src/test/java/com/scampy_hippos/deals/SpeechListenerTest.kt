package com.scampy_hippos.deals

import android.speech.SpeechRecognizer
import com.scampy_hippos.deals.data.voice.SpeechError
import com.scampy_hippos.deals.data.voice.SpeechListener
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechListenerTest {

    @Test
    fun mapsRecognizerErrorsToReasons() {
        assertEquals(SpeechError.NO_MATCH, SpeechListener.reasonFor(SpeechRecognizer.ERROR_NO_MATCH))
        assertEquals(SpeechError.NO_SPEECH, SpeechListener.reasonFor(SpeechRecognizer.ERROR_SPEECH_TIMEOUT))
        assertEquals(SpeechError.NEEDS_CONNECTION, SpeechListener.reasonFor(SpeechRecognizer.ERROR_NETWORK))
        assertEquals(SpeechError.NO_PERMISSION, SpeechListener.reasonFor(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS))
        assertEquals(SpeechError.UNAVAILABLE, SpeechListener.reasonFor(13))   // language unavailable (Android 12+)
        assertEquals(SpeechError.OTHER, SpeechListener.reasonFor(999))
    }

    @Test
    fun everyReasonHasAFriendlyMessage() {
        SpeechError.entries.forEach { assertTrue(SpeechListener.messageFor(it).isNotBlank()) }
    }
}
