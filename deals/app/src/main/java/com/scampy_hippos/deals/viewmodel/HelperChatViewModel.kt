package com.scampy_hippos.deals.viewmodel

import androidx.lifecycle.ViewModel
import com.scampy_hippos.deals.data.helper.FALLBACK_ANSWER
import com.scampy_hippos.deals.data.helper.GREETING_TOPIC_ID
import com.scampy_hippos.deals.data.helper.HelperAction
import com.scampy_hippos.deals.data.helper.HelperButton
import com.scampy_hippos.deals.data.helper.HelperMatcher
import com.scampy_hippos.deals.data.helper.HelperTopic
import com.scampy_hippos.deals.data.helper.emergencyTopic
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

sealed interface HelperMessage {
    val id: Long

    data class FromUser(override val id: Long, val text: String) : HelperMessage

    data class FromHelper(
        override val id: Long,
        val text: String,
        val buttons: List<HelperButton> = emptyList(),
        val isEmergency: Boolean = false
    ) : HelperMessage
}

/**
 * The scripted helper chat. Everything stays in memory - nothing is saved or sent anywhere - and
 * [clear] wipes it when the chat screen closes.
 */
@HiltViewModel
class HelperChatViewModel @Inject constructor() : ViewModel() {

    private val matcher = HelperMatcher()
    private var nextId = 0L

    private val _messages = MutableStateFlow<List<HelperMessage>>(emptyList())
    val messages: StateFlow<List<HelperMessage>> = _messages.asStateFlow()

    /** Opens with the greeting and topic buttons. Does nothing if a conversation is already showing. */
    fun start() {
        if (_messages.value.isNotEmpty()) return
        matcher.topic(GREETING_TOPIC_ID)?.let { addTopic(it) }
    }

    /** Answers something the person typed. */
    fun send(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        add(HelperMessage.FromUser(nextId++, trimmed))

        val reply = matcher.reply(trimmed)
        if (reply.emergency) addTopic(emergencyTopic, isEmergency = true)
        when {
            reply.topic != null -> addTopic(reply.topic)
            reply.suggestions.isNotEmpty() -> add(
                HelperMessage.FromHelper(
                    id = nextId++,
                    text = "Did you mean...",
                    buttons = reply.suggestions.map { HelperButton(it.title, HelperAction.Ask(it.id)) }
                )
            )
            // After an emergency answer, its buttons are enough
            !reply.emergency -> add(
                HelperMessage.FromHelper(
                    id = nextId++,
                    text = FALLBACK_ANSWER,
                    buttons = matcher.topic(GREETING_TOPIC_ID)?.buttons.orEmpty()
                )
            )
        }
    }

    /** A topic button was tapped: show it as the person's question, then answer it. */
    fun ask(topicId: String) {
        val topic = matcher.topic(topicId) ?: return
        add(HelperMessage.FromUser(nextId++, topic.title))
        addTopic(topic)
    }

    fun clear() {
        _messages.value = emptyList()
    }

    private fun addTopic(topic: HelperTopic, isEmergency: Boolean = false) =
        add(HelperMessage.FromHelper(nextId++, topic.answer, topic.buttons, isEmergency))

    private fun add(message: HelperMessage) = _messages.update { it + message }
}
