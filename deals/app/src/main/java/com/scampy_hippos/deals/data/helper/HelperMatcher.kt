package com.scampy_hippos.deals.data.helper

/** What the helper should reply with for one message. */
data class HelperReply(
    /** Set when the message suggests danger - shown before anything else */
    val emergency: Boolean,
    /** The best-matching topic, or null if nothing matched clearly */
    val topic: HelperTopic?,
    /** Close matches to offer as "Did you mean..." when [topic] is null */
    val suggestions: List<HelperTopic>
)

/**
 * Matches a typed message to a [HelperTopic] with simple, predictable rules (no AI):
 * lowercase, drop punctuation and filler words, then score each topic's keyword phrases.
 * A phrase counts when every one of its words is in the message (any order), allowing word
 * endings ("sharing" = "share") and one typo in longer words ("shleter" = "shelter"). Longer phrases are
 * more specific, so they score more. A clear winner is answered; a tie is offered as
 * "Did you mean..."; nothing at all falls back to the menu.
 */
class HelperMatcher(private val topics: List<HelperTopic> = helperTopics) {

    fun reply(message: String): HelperReply {
        val words = words(message)
        val emergency = isDanger(words)

        // Only filler words ("what can you do?") - show the menu
        if (words.isEmpty()) {
            return HelperReply(emergency, topics.firstOrNull { it.id == GREETING_TOPIC_ID }, emptyList())
        }

        val allScored = topics
            .map { it to score(it, words) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
        // Greetings and thanks only answer when nothing else matched ("help me find a shelter" is about shelters)
        val scored = allScored.filter { !it.first.smallTalk }.ifEmpty { allScored }

        val best = scored.firstOrNull()
        val clearWinner = best != null && (scored.size == 1 || best.second > scored[1].second)
        return HelperReply(
            emergency = emergency,
            topic = if (clearWinner) best.first else null,
            suggestions = if (clearWinner) emptyList() else scored.take(MAX_SUGGESTIONS).map { it.first }
        )
    }

    fun topic(id: String): HelperTopic? = topics.firstOrNull { it.id == id }

    private fun score(topic: HelperTopic, words: List<String>): Int =
        topic.keywords
            .map { words(it) }
            // "message" and "messages" are the same keyword - count it once
            .distinctBy { phrase -> phrase.map { stem(it) }.sorted() }
            .sumOf { phrase ->
                if (phrase.isNotEmpty() && phrase.all { part -> words.any { sameWord(part, it) } }) phrase.size else 0
            }

    companion object {
        const val MAX_SUGGESTIONS = 3

        // Filler words that say nothing about the topic
        private val STOP_WORDS = setOf(
            "a", "an", "the", "i", "im", "me", "my", "to", "do", "does", "how", "can", "could", "is", "it",
            "of", "for", "on", "in", "at", "what", "whats", "you", "your", "with", "and", "or", "am", "be",
            "are", "please", "pls", "would", "like", "want", "need", "should", "this", "that", "app", "there"
        )

        // Exact words (after word endings are trimmed) that mean someone may be in danger.
        // Deliberately exact - no typo matching - so "hit" never fires on "hi".
        private val DANGER_WORDS = setOf(
            "danger", "dangerous", "unsafe", "emergency", "hurt", "hurting", "hit", "hitting", "kill",
            "attack", "attacked", "threaten", "threatened", "threatening", "scared", "afraid", "frightened",
            "suicide", "suicidal", "rape", "raped", "assault", "assaulted", "beat", "beating", "choke", "choked",
            "die", "dying", "hits", "hurts", "kills", "beats", "chokes", "threatens", "attacks"
        ).map { stem(it) }.toSet()

        private val DANGER_PHRASES = listOf(listOf("help", "now"), listOf("not", "safe"))

        /** Lowercase words with punctuation and filler removed. */
        fun words(text: String): List<String> =
            text.lowercase()
                .replace("'", "")
                .split(Regex("[^a-z0-9/]+"))
                .filter { it.isNotBlank() && it !in STOP_WORDS }

        private fun isDanger(words: List<String>): Boolean =
            words.any { stem(it) in DANGER_WORDS } || DANGER_PHRASES.any { phrase -> phrase.all { it in words } }

        /** "sharing", "shares", "shared" and "share" all become "shar". */
        fun stem(word: String): String {
            var w = word
            for (suffix in listOf("ing", "ed", "es", "s", "e")) {
                if (w.length > suffix.length + 3 && w.endsWith(suffix)) {
                    w = w.dropLast(suffix.length)
                    break
                }
            }
            return w
        }

        /** Same word after trimming endings, or one typo in a longer word. */
        fun sameWord(a: String, b: String): Boolean {
            if (a == b) return true
            val sa = stem(a)
            val sb = stem(b)
            if (sa == sb) return true
            // Short words must match exactly - too many unrelated short words are a letter apart
            // ("find"/"fund", "being"/"bring"). Typos keep the first letter, so "block" isn't "lock".
            if (minOf(sa.length, sb.length) < 6 || sa[0] != sb[0]) return false
            return typoDistance(sa, sb) <= 1
        }

        /**
         * Letters to add, remove or change to turn [a] into [b], where swapping two neighbouring
         * letters ("shleter") counts as one.
         */
        private fun typoDistance(a: String, b: String): Int {
            if (kotlin.math.abs(a.length - b.length) > 1) return 2
            val d = Array(a.length + 1) { i -> IntArray(b.length + 1) { j -> if (i == 0) j else if (j == 0) i else 0 } }
            for (i in 1..a.length) {
                for (j in 1..b.length) {
                    val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                    d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
                    if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                        d[i][j] = minOf(d[i][j], d[i - 2][j - 2] + 1)
                    }
                }
            }
            return d[a.length][b.length]
        }
    }
}
