package com.scampy_hippos.deals

import com.scampy_hippos.deals.data.voice.VoiceCommand
import com.scampy_hippos.deals.data.voice.VoiceCommandMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VoiceCommandsTest {

    private val samples = mapOf(
        VoiceCommand.DOCUMENTS to listOf("documents", "open my documents", "show me my files", "upload a photo"),
        VoiceCommand.NOTES to listOf("notes", "open notes", "take me to my journal", "I want to write something down"),
        VoiceCommand.MESSAGES to listOf("messages", "open messages", "check my texts", "go to chat"),
        VoiceCommand.FUNDS to listOf("funds", "open funds", "my gift cards", "show me my money"),
        VoiceCommand.RESOURCES to listOf("resources", "24/7 resources", "open the help line", "I need to call someone"),
        VoiceCommand.SAFETY_NET to listOf("safety net", "open safety net", "share my location", "find a shelter"),
        VoiceCommand.HELPER to listOf("helper", "open the helper", "I need help", "open the chat bot"),
        VoiceCommand.CONTACTS to listOf("contacts", "open my contacts", "trusted contacts", "show my friends"),
        VoiceCommand.TUTORIAL to listOf("tutorial", "open the tutorial", "show me around"),
        VoiceCommand.LOG_OUT to listOf("log out", "logout", "sign me out"),
        VoiceCommand.QUICK_EXIT to listOf("quick exit", "exit", "close the app", "hide", "go back to recipes")
    )

    @Test
    fun everyCommandHasWorkingSamples() {
        assertEquals(VoiceCommand.entries.toSet(), samples.keys)
        samples.forEach { (command, phrases) ->
            phrases.forEach { phrase ->
                assertEquals("\"$phrase\"", command, VoiceCommandMatcher.match(phrase))
            }
        }
    }

    @Test
    fun capitalsPunctuationAndSmallTyposAreFine() {
        assertEquals(VoiceCommand.MESSAGES, VoiceCommandMatcher.match("Open Messages!"))
        assertEquals(VoiceCommand.DOCUMENTS, VoiceCommandMatcher.match("open my documetns"))
    }

    @Test
    fun moreSpecificPhraseWins() {
        // "chat" alone is messages, but "chat bot" is the helper
        assertEquals(VoiceCommand.HELPER, VoiceCommandMatcher.match("chat bot"))
        // "help" alone is the helper, but "help line" is resources
        assertEquals(VoiceCommand.RESOURCES, VoiceCommandMatcher.match("help line"))
    }

    @Test
    fun nonsenseOrAmbiguousIsNotGuessed() {
        assertNull(VoiceCommandMatcher.match("banana pancakes"))
        assertNull(VoiceCommandMatcher.match(""))
        assertNull(VoiceCommandMatcher.match("notes and messages"))
    }

    @Test
    fun fallsBackToTheRecognizersOtherGuesses() {
        assertEquals(VoiceCommand.NOTES, VoiceCommandMatcher.match("open boats", listOf("open notes")))
    }
}
