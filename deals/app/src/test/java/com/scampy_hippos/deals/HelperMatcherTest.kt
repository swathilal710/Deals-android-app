package com.scampy_hippos.deals

import com.scampy_hippos.deals.data.helper.HelperAction
import com.scampy_hippos.deals.data.helper.HelperMatcher
import com.scampy_hippos.deals.data.helper.HelperMatcher.Companion.sameWord
import com.scampy_hippos.deals.data.helper.helperTopics
import com.scampy_hippos.deals.viewmodel.HelperChatViewModel
import com.scampy_hippos.deals.viewmodel.HelperMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The scripted helper. The sample questions are the main check: add a few whenever you add or
 * change a topic in HelperContent.kt.
 */
class HelperMatcherTest {

    private val matcher = HelperMatcher()

    private val samples = mapOf(
        "what_can_you_do" to listOf("hi", "hello", "help", "what can you do?", "menu"),
        "quick_exit" to listOf("how do I leave quickly", "quick exit", "someone is coming how do i get out", "how do I close the app fast"),
        "disguise" to listOf("how do i get back in", "why does it look like a grocery app", "is the app hidden"),
        "share_location" to listOf("how do I share my location", "turn on location sharing", "share where I am", "gps"),
        "location_privacy" to listOf("who can see my location", "how do I stop sharing", "who can see where I am"),
        "contacts_map" to listOf("where are my contacts", "show the map", "find my friend"),
        "find_shelter" to listOf("I need a shelter", "somewhere to stay tonight", "i need a safe place to sleep", "help me find a shelter", "shleter"),
        "crisis_lines" to listOf("is there a hotline", "what number can I call", "crisis line", "resources"),
        "talk_to_someone" to listOf("I want to talk to someone", "can I talk to a counsellor", "support chat", "i need a real person"),
        "messages" to listOf("how do I send a message", "text my contact"),
        "add_contact" to listOf("how do I add a contact", "add a trusted contact", "accept a friend request"),
        "remove_contact" to listOf("how do I remove a contact", "delete contact", "block someone"),
        "documents" to listOf("where do I keep my passport", "upload documents", "save a photo of my id"),
        "notes" to listOf("write a note", "where is my journal"),
        "funds" to listOf("how do i save money", "gift cards", "emergency fund"),
        "safety_plan" to listOf("make a safety plan", "what should I prepare", "safety planning checklist"),
        "passcode" to listOf("how do I log out", "I forgot my password", "change passcode"),
        "tutorial" to listOf("how does this app work", "show me a tutorial"),
        "thanks" to listOf("thanks", "thank you!", "ok bye"),
        "more_topics" to listOf("more topics", "show me everything"),
        "what_to_take" to listOf("what should I take with me", "what do I pack", "what to bring if I leave"),
        "children" to listOf("what about my kids", "can my children come", "I have a baby"),
        "seniors" to listOf("help for seniors", "my elderly mother", "elder abuse"),
        "men" to listOf("is there help for men", "I'm male", "men's shelter"),
        "protection_order" to listOf("how do I get a protection order", "restraining order", "can the police keep him away"),
        "safe_to_stay" to listOf("how do I tell my contacts I'm safe", "safe to stay", "set my status"),
        "notifications" to listOf("will notifications give me away", "what shows on the lock screen"),
        "phone_safety" to listOf("is my phone being watched", "I think he is spying on me", "spyware"),
        "privacy" to listOf("is my data private", "who can read my notes", "privacy"),
        "share_files" to listOf("share a document", "send a photo to my sister", "what is a trusted user"),
        "message_status" to listOf("did my message send", "my message says waiting for connection", "I'm offline"),
        "language" to listOf("help in my language", "I need an interpreter", "I don't speak english well"),
        "other_province" to listOf("I'm not in Alberta", "I live in Ontario", "help in another province"),
        "mental_health" to listOf("I feel depressed", "I can't cope", "mental health", "I'm having a panic attack"),
        "about" to listOf("what is deals", "who made this")
    )

    @Test
    fun `sample questions reach the right topic`() {
        val wrong = samples.flatMap { (topicId, questions) ->
            questions.mapNotNull { question ->
                val got = matcher.reply(question).topic?.id
                if (got == topicId) null else "\"$question\" -> $got (expected $topicId)"
            }
        }
        assertTrue(wrong.joinToString("\n"), wrong.isEmpty())
    }

    @Test
    fun `every topic has sample questions`() {
        val missing = helperTopics.map { it.id }.filter { it !in samples }
        assertTrue("No samples for: $missing", missing.isEmpty())
    }

    @Test
    fun `danger is caught whatever else is asked`() {
        listOf(
            "he is hurting me",
            "I'm scared",
            "I am not safe",
            "I need help now",
            "he threatened to kill me",
            "Someone hit me, how do I share my location?"
        ).forEach { assertTrue(it, matcher.reply(it).emergency) }
    }

    @Test
    fun `everyday questions are not treated as danger`() {
        listOf("hi", "how do I share my location", "gift cards", "notes", "thanks", "find a shelter")
            .forEach { assertFalse(it, matcher.reply(it).emergency) }
    }

    @Test
    fun `someone describing an abusive partner isn't sent to the wrong topic`() {
        val reply = matcher.reply("my husband hits me")
        assertTrue(reply.emergency)
        assertTrue(reply.topic?.id != "men")
    }

    @Test
    fun `danger plus a question answers both`() {
        val reply = matcher.reply("he hit me, where can I find a shelter")
        assertTrue(reply.emergency)
        assertEquals("find_shelter", reply.topic?.id)
    }

    @Test
    fun `nonsense gets no topic and no suggestions`() {
        val reply = matcher.reply("purple elephant spaceship")
        assertNull(reply.topic)
        assertTrue(reply.suggestions.isEmpty())
        assertFalse(reply.emergency)
    }

    @Test
    fun `a question that fits two topics equally offers both`() {
        val reply = matcher.reply("share")
        assertNull(reply.topic)
        assertTrue(reply.suggestions.size >= 2)
    }

    @Test
    fun `word endings and small typos still match, short words must be exact`() {
        assertTrue(sameWord("sharing", "share"))
        assertTrue(sameWord("locations", "location"))
        assertTrue(sameWord("shleter", "shelter"))
        assertTrue(sameWord("loction", "location"))
        assertFalse(sameWord("hi", "hit"))
        assertFalse(sameWord("map", "mad"))
        assertFalse(sameWord("find", "funds"))
        assertFalse(sameWord("passport", "password"))
        assertFalse(sameWord("block", "lock"))
    }

    @Test
    fun `every button points somewhere real`() {
        val ids = helperTopics.map { it.id }.toSet()
        helperTopics.flatMap { it.buttons }.forEach { button ->
            val action = button.action
            if (action is HelperAction.Ask) assertTrue(button.label, action.topicId in ids)
            if (action is HelperAction.Call) assertTrue(button.label, action.phone.any { it.isDigit() })
        }
    }

    // ------------------------------------------------------------------ the conversation

    @Test
    fun `the chat opens with the menu, once`() {
        val vm = HelperChatViewModel()
        vm.start()
        vm.start()
        assertEquals(1, vm.messages.value.size)
        assertTrue((vm.messages.value.single() as HelperMessage.FromHelper).buttons.isNotEmpty())
    }

    @Test
    fun `asking shows the question then the answer`() {
        val vm = HelperChatViewModel()
        vm.send("how do I share my location")
        val (question, answer) = vm.messages.value
        assertEquals("how do I share my location", (question as HelperMessage.FromUser).text)
        assertTrue((answer as HelperMessage.FromHelper).text.contains("Safety Net"))
    }

    @Test
    fun `danger is answered first, highlighted`() {
        val vm = HelperChatViewModel()
        vm.send("I'm scared, I need a shelter")
        val replies = vm.messages.value.filterIsInstance<HelperMessage.FromHelper>()
        assertTrue(replies.first().isEmergency)
        assertTrue(replies.first().text.contains("911"))
        assertEquals(2, replies.size)
    }

    @Test
    fun `not understood offers the menu`() {
        val vm = HelperChatViewModel()
        vm.send("purple elephant spaceship")
        val reply = vm.messages.value.last() as HelperMessage.FromHelper
        assertTrue(reply.text.startsWith("Sorry"))
        assertTrue(reply.buttons.isNotEmpty())
    }

    @Test
    fun `tapping a topic button asks it`() {
        val vm = HelperChatViewModel()
        vm.ask("find_shelter")
        assertEquals("Find a shelter", (vm.messages.value.first() as HelperMessage.FromUser).text)
    }

    @Test
    fun `blank messages are ignored and clearing wipes everything`() {
        val vm = HelperChatViewModel()
        vm.send("   ")
        assertTrue(vm.messages.value.isEmpty())
        vm.send("hi")
        vm.clear()
        assertTrue(vm.messages.value.isEmpty())
    }
}
