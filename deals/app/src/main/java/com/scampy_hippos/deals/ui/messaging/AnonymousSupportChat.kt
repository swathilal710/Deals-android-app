// Anonymous support chat. Reuses the MessagingChat building blocks so it looks identical,
// but the header shows the user's anonymous alias instead of a contact.

package com.scampy_hippos.deals.ui.messaging

import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.scampy_hippos.deals.data.model.SupportConversationStatus
import com.scampy_hippos.deals.data.network.MessagePayload
import com.scampy_hippos.deals.ui.theme.*
import com.scampy_hippos.deals.viewmodel.SupportChatViewModel
import kotlinx.coroutines.launch

private const val DEFAULT_ANON_NAME = "Anon_User"

@Composable
fun AnonymousSupportChatScreen(
    onBack: () -> Unit = {},
    onExitToCover: () -> Unit = {},
    // Keyed by uid so switching accounts never reuses another user's support session
    supportChatViewModel: SupportChatViewModel = hiltViewModel(
        key = "support_chat_${FirebaseAuth.getInstance().currentUser?.uid}"
    )
) {
    LaunchedEffect(Unit) {
        supportChatViewModel.start()
    }

    val uiState by supportChatViewModel.uiState.collectAsState()
    val conversation = uiState.activeConversation

    val statusText = when {
        uiState.isSupportStaff -> "Support staff account"
        !uiState.conversationsLoaded -> "Connecting..."
        conversation == null -> "Your identity is hidden"
        conversation.status == SupportConversationStatus.UNASSIGNED -> "Waiting for support staff"
        conversation.status == SupportConversationStatus.OPEN -> "Connected to support"
        else -> "Conversation closed"
    }

    val emptyText = when {
        uiState.isSupportStaff -> "Support staff answer questions from the support inbox."
        !uiState.conversationsLoaded -> ""
        else -> "Ask support anything.\nThey'll never see your name."
    }

    AnonymousSupportChatContent(
        anonymousName = conversation?.anonymousAlias ?: DEFAULT_ANON_NAME,
        statusText = statusText,
        emptyText = emptyText,
        messages = uiState.messages,
        isOwnMessage = supportChatViewModel::isOwnMessage,
        errorMessage = uiState.errorMessage,
        onErrorShown = supportChatViewModel::clearError,
        onSend = supportChatViewModel::sendOrAsk,
        onBack = onBack,
        onExitToCover = onExitToCover
    )
}

/**
 * Stateless layout, kept separate so it can be previewed without Firebase.
 */
@Composable
fun AnonymousSupportChatContent(
    anonymousName: String,
    statusText: String,
    emptyText: String,
    messages: List<MessagePayload>,
    isOwnMessage: (MessagePayload) -> Boolean,
    errorMessage: String?,
    onErrorShown: () -> Unit,
    onSend: (String) -> Unit,
    onBack: () -> Unit,
    onExitToCover: () -> Unit
) {
    var messageInput by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Auto-scroll to latest message when message list updates
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            snackbarHostState.showSnackbar(errorMessage)
            onErrorShown()
        }
    }

    fun sendMessage() {
        if (messageInput.isNotBlank()) {
            onSend(messageInput.trim())
            messageInput = ""
            coroutineScope.launch {
                if (messages.isNotEmpty()) {
                    listState.animateScrollToItem(messages.size - 1)
                }
            }
        }
    }

    Scaffold(
        topBar = {
            ChatTopHeaderBar(
                contactName = anonymousName,
                contactLocation = statusText,
                onBack = onBack,
                onCallClick = {} // No calling in anonymous support
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = White
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            // Scrollable messages list filling the background
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 130.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = emptyText,
                                fontSize = 14.sp,
                                color = Navy.copy(alpha = 0.6f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    items(
                        items = messages,
                        key = { it.messageId }
                    ) { message ->
                        val isIncoming = !isOwnMessage(message)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (isIncoming) Alignment.Start else Alignment.End
                        ) {
                            ChatMessageBubble(
                                text = message.text,
                                isIncoming = isIncoming,
                                hasTail = true
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = message.getFormattedDateTime(),
                                fontSize = 10.sp,
                                color = Navy.copy(alpha = 0.5f),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
            }

            // Floating input bar and exit button overlaying on top without white backing
            ChatMessageInputBar(
                messageInput = messageInput,
                onMessageChange = { newText -> messageInput = newText },
                onSend = { sendMessage() },
                onClose = onExitToCover,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            )
        }
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFFFFFFFF,
    name = "Anonymous Support Chat",
    device = "spec:width=411dp,height=891dp"
)
@Composable
fun AnonymousSupportChatPreview() {
    val now = System.currentTimeMillis()
    MaterialTheme {
        AnonymousSupportChatContent(
            anonymousName = "Anonymous #4821",
            statusText = "Connected to support",
            emptyText = "",
            messages = listOf(
                MessagePayload(messageId = "1", senderId = "ANONYMOUS", text = "Hi, I have a question.", timestamp = now - 60_000),
                MessagePayload(messageId = "2", senderId = "staff", text = "Of course, how can we help?", timestamp = now)
            ),
            isOwnMessage = { it.senderId == "ANONYMOUS" },
            errorMessage = null,
            onErrorShown = {},
            onSend = {},
            onBack = {},
            onExitToCover = {}
        )
    }
}
