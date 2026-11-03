package com.scampy_hippos.deals.data.voice

import com.scampy_hippos.deals.data.helper.HelperMatcher

/** Everything that can be reached straight from the secure home screen by voice. */
enum class VoiceCommand(val spokenName: String, val phrases: List<String>) {
    DOCUMENTS(
        "Documents",
        listOf("documents", "document", "docs", "files", "file", "photos", "pictures", "upload", "evidence")
    ),
    NOTES(
        "Notes",
        listOf("notes", "note", "journal", "diary", "write", "write down")
    ),
    MESSAGES(
        "Messages",
        listOf("messages", "message", "messaging", "chat", "chats", "text", "texts", "inbox", "conversations")
    ),
    FUNDS(
        "Funds",
        listOf("funds", "fund", "money", "cash", "savings", "gift card", "gift cards", "emergency fund", "bank")
    ),
    RESOURCES(
        "24/7 Resources",
        listOf(
            "resources", "resource", "24/7", "24 7", "twenty four seven", "hotline", "help line", "helpline",
            "crisis line", "call", "phone", "call someone", "phone numbers"
        )
    ),
    SAFETY_NET(
        "Safety Net",
        listOf("safety net", "safety", "location", "share location", "my location", "map", "shelter", "shelters")
    ),
    HELPER(
        "Helper",
        listOf("helper", "help", "need help", "ask helper", "assistant", "chat bot", "chatbot", "ask question")
    ),
    CONTACTS(
        "Contacts",
        listOf("contacts", "contact", "trusted contacts", "trusted", "friends", "people", "safe people")
    ),
    TUTORIAL(
        "Tutorial",
        listOf("tutorial", "guide", "walkthrough", "instructions", "show around", "menu")
    ),
    LOG_OUT(
        "Log out",
        listOf("log out", "logout", "sign out", "signout", "log off")
    ),
    QUICK_EXIT(
        "Quick exit",
        listOf(
            "quick exit", "exit", "close", "hide", "leave", "get out", "go back", "cover", "grocery",
            "groceries", "recipes", "panic"
        )
    )
}

/**
 * Turns a spoken phrase ("open my notes", "take me to messages") into a [VoiceCommand].
 * Uses the same word rules as the helper chat (filler words dropped, word endings and one typo in
 * longer words allowed). Longer phrases are more specific and score more; a tie isn't guessed.
 */
object VoiceCommandMatcher {

    // Words people put around a command that don't say which one
    private val FILLER = setOf(
        "open", "show", "take", "go", "goto", "page", "screen", "tab", "view", "see", "start", "launch",
        "bring", "up", "now", "hey", "ok", "okay", "the", "into"
    )

    /** Tries the best guess first, then the recognizer's other guesses. */
    fun match(text: String, alternatives: List<String> = emptyList()): VoiceCommand? =
        (listOf(text) + alternatives).firstNotNullOfOrNull { matchOne(it) }

    private fun matchOne(text: String): VoiceCommand? {
        val allWords = HelperMatcher.words(text)
        // "go back" needs "go"; everything else ignores the filler
        val words = allWords.filter { it !in FILLER }
        val scored = VoiceCommand.entries
            .map { it to maxOf(score(it, words), score(it, allWords)) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
        val best = scored.firstOrNull() ?: return null
        return if (scored.size == 1 || best.second > scored[1].second) best.first else null
    }

    private fun score(command: VoiceCommand, words: List<String>): Int =
        command.phrases
            .map { HelperMatcher.words(it) }
            .filter { it.isNotEmpty() }
            .filter { phrase -> phrase.all { part -> words.any { HelperMatcher.sameWord(part, it) } } }
            .maxOfOrNull { it.size } ?: 0
}
