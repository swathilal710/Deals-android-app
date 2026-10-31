package com.scampy_hippos.deals.ui.messaging

import com.scampy_hippos.deals.viewmodel.MessageDeliveryStatus
import com.scampy_hippos.deals.data.network.MessagePayload
import androidx.compose.material.icons.filled.Schedule
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.scampy_hippos.deals.R
import com.scampy_hippos.deals.ui.theme.*
import com.scampy_hippos.deals.viewmodel.ChatViewModel
import kotlinx.coroutines.launch

sealed class ChatItem {
    data class Message(
        val id: String,
        val text: String,
        val isIncoming: Boolean,
        val hasTail: Boolean = true
    ) : ChatItem()

    data class Timestamp(
        val timeText: String
    ) : ChatItem()
}

@Composable
fun ChatDetailScreen(
    friendUserId: String = "",
    contactName: String = "Name",
    contactLocation: String = "Location",
    onBack: () -> Unit = {},
    onCallClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onExitToCover: () -> Unit = {},
    chatViewModel: ChatViewModel = hiltViewModel(),
    currentUserId: String = FirebaseAuth.getInstance().currentUser?.uid ?: ""
) {
    var messageInput by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    // Subscribe to real-time chat room stream from ChatViewModel & ChatRepository
    LaunchedEffect(friendUserId) {
        if (friendUserId.isNotBlank()) {
            chatViewModel.loadConversation(friendUserId)
        }
    }

    val messageList by chatViewModel.messageThread.collectAsState()
    val pendingStatus by chatViewModel.pendingMessageStatus.collectAsState()

    // Auto-scroll to latest message when message list updates
    LaunchedEffect(messageList.size) {
        if (messageList.isNotEmpty()) {
            listState.animateScrollToItem(messageList.size - 1)
        }
    }

    fun sendMessage() {
        if (messageInput.isNotBlank()) {
            chatViewModel.sendTextMessage(messageInput.trim())
            messageInput = ""
            coroutineScope.launch {
                if (messageList.isNotEmpty()) {
                    listState.animateScrollToItem(messageList.size - 1)
                }
            }
        }
    }

    Scaffold(
        topBar = {
            ChatTopHeaderBar(
                contactName = contactName,
                contactLocation = contactLocation,
                onBack = onBack,
                onCallClick = onCallClick,
                onProfileClick = onProfileClick
            )
        },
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
                if (messageList.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No messages yet. Say hello!",
                                fontSize = 14.sp,
                                color = Navy.copy(alpha = 0.6f)
                            )
                        }
                    }
                } else {
                    items(
                        items = messageList,
                        key = { it.messageId }
                    ) { message ->
                        val isIncoming = message.senderId != currentUserId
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
                            val deliveryStatus = deliveryStatusFor(message, currentUserId, pendingStatus)
                            if (deliveryStatus != null) {
                                MessageDeliveryStatusLabel(deliveryStatus)
                            } else {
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

// --- Delivery status under your own unsent messages (replaces the timestamp until it's sent) ---

/** The status to show under [message], or null to show its time instead. Never shown on incoming messages. */
internal fun deliveryStatusFor(
    message: MessagePayload,
    currentUserId: String,
    pendingStatus: Map<String, MessageDeliveryStatus>
): MessageDeliveryStatus? =
    if (message.senderId != currentUserId) null else pendingStatus[message.messageId]

internal fun deliveryStatusText(status: MessageDeliveryStatus): String = when (status) {
    MessageDeliveryStatus.SENDING -> "Sending..."
    MessageDeliveryStatus.WAITING_FOR_NETWORK -> "Waiting for connection"
}

@Composable
fun MessageDeliveryStatusLabel(status: MessageDeliveryStatus) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 4.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Schedule,
            contentDescription = null,
            tint = Navy.copy(alpha = 0.5f),
            modifier = Modifier.size(11.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = deliveryStatusText(status),
            fontSize = 10.sp,
            color = Navy.copy(alpha = 0.5f)
        )
    }
}

// --- Chat Message Bubble Composable ---
@Composable
fun ChatMessageBubble(
    text: String,
    isIncoming: Boolean,
    hasTail: Boolean
) {
    val backgroundColor = if (isIncoming) Color(0xFFEBE8FA) else Color(0xFFD4B2C8)

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isIncoming) Alignment.CenterStart else Alignment.CenterEnd
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 300.dp)
                .background(
                    color = backgroundColor,
                    shape = RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isIncoming && hasTail) 4.dp else 16.dp,
                        bottomEnd = if (!isIncoming && hasTail) 4.dp else 16.dp
                    )
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = text,
                fontSize = 14.sp,
                color = Navy,
                lineHeight = 20.sp
            )
        }
    }
}

// --- Top Header for Chat Detail ---
@Composable
fun ChatTopHeaderBar(
    contactName: String,
    contactLocation: String,
    onBack: () -> Unit,
    onCallClick: () -> Unit,
    onProfileClick: (() -> Unit)? = null // null = profile isn't tappable (e.g. anonymous support)
) {
    val profileModifier = if (onProfileClick != null) {
        Modifier.clickable(onClickLabel = "View contact info", onClick = onProfileClick)
    } else {
        Modifier
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .background(
                color = White,
                shape = RectangleShape
            )
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .shadow(12.dp, RoundedCornerShape(14.dp))
                    .background(Purple, RoundedCornerShape(14.dp))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to Secure Home",
                    tint = Color.White
                )
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .shadow(4.dp, CircleShape)
                    .background(SoftGreenHeader, CircleShape)
                    .clip(CircleShape)
                    .then(profileModifier),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.hippo_mascot),
                    contentDescription = contactName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            IconButton(
                onClick = onCallClick,
                modifier = Modifier
                    .size(48.dp)
                    .shadow(4.dp, CircleShape)
                    .background(White, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Call,
                    contentDescription = "Call Contact",
                    tint = Navy,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = contactName,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = Navy,
            modifier = profileModifier
        )

        Text(
            text = "$contactLocation ›",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = Navy.copy(alpha = 0.7f)
        )
    }
}

// --- Bottom Message Input Bar ---
@Composable
fun ChatMessageInputBar(
    messageInput: String,
    onMessageChange: (String) -> Unit,
    onSend: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End
    ) {
        // Purple Exit/Close Button positioned vertically above the message box with no backing
        FloatingActionButton(
            onClick = onClose,
            containerColor = Purple,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .padding(bottom = 8.dp)
                .size(56.dp)
                .shadow(elevation = 8.dp, shape = CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Back to Cover Page"
            )
        }

        // Message input row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { /* Attachment action */ },
                modifier = Modifier
                    .size(48.dp)
                    .shadow(4.dp, CircleShape)
                    .background(SoftGreenHeader)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add attachment",
                    tint = Navy,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            OutlinedTextField(
                value = messageInput,
                onValueChange = onMessageChange,
                placeholder = {
                    Text("Type a message...", color = Navy.copy(alpha = 0.6f))
                },
                trailingIcon = {
                    IconButton(onClick = onSend) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send message",
                            tint = Navy,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp, max = 120.dp)
                    .shadow(4.dp, RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color(0xFFEBE8FA),
                    unfocusedContainerColor = Color(0xFFEBE8FA)
                )
            )
        }
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFFFFFFFF,
    name = "Chat Detail Screen",
    device = "spec:width=411dp,height=891dp"
)
@Composable
fun ChatDetailScreenPreview() {
    MaterialTheme {
        ChatDetailScreen()
    }
}