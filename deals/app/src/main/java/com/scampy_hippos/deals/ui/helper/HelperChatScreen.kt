package com.scampy_hippos.deals.ui.helper

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.scampy_hippos.deals.data.helper.HelperAction
import com.scampy_hippos.deals.data.helper.HelperButton
import com.scampy_hippos.deals.data.helper.HelperDestination
import com.scampy_hippos.deals.data.helper.emergencyTopic
import com.scampy_hippos.deals.data.helper.helperTopics
import com.scampy_hippos.deals.ui.components.AppBottomNavigationBar
import com.scampy_hippos.deals.ui.components.AppHeaderBar
import com.scampy_hippos.deals.ui.components.openDialer
import com.scampy_hippos.deals.ui.theme.Lavender
import com.scampy_hippos.deals.ui.theme.LightPurple
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleLavenderCard
import com.scampy_hippos.deals.ui.theme.PaleMint
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.White
import com.scampy_hippos.deals.viewmodel.HelperChatViewModel
import com.scampy_hippos.deals.viewmodel.HelperMessage

// ============================================================================
// HELPER CHAT
// A scripted helper (no AI, nothing leaves the phone): answers come from data/helper/HelperContent.kt.
// The conversation is wiped when this screen closes.
// ============================================================================

private val DangerRed = Color(0xFFFDE7E9)

@Composable
fun HelperChatScreen(
    onBack: () -> Unit,
    onOpen: (HelperDestination) -> Unit,
    onExitToCover: () -> Unit,
    helperViewModel: HelperChatViewModel? =
        if (LocalInspectionMode.current) null else hiltViewModel()
) {
    val context = LocalContext.current
    val messages by helperViewModel?.messages?.collectAsState()
        ?: remember { mutableStateOf(emptyList<HelperMessage>()) }

    LaunchedEffect(Unit) { helperViewModel?.start() }
    // The view model outlives the screen, so wipe the conversation on the way out
    DisposableEffect(Unit) {
        onDispose { helperViewModel?.clear() }
    }

    HelperChatContent(
        messages = messages,
        onSend = { helperViewModel?.send(it) },
        onButton = { action ->
            when (action) {
                is HelperAction.Ask -> helperViewModel?.ask(action.topicId)
                is HelperAction.Call -> openDialer(context, action.phone)
                is HelperAction.Open -> onOpen(action.destination)
            }
        },
        onBack = onBack,
        onExitToCover = onExitToCover
    )
}

@Composable
fun HelperChatContent(
    messages: List<HelperMessage>,
    onSend: (String) -> Unit = {},
    onButton: (HelperAction) -> Unit = {},
    onBack: () -> Unit = {},
    onExitToCover: () -> Unit = {}
) {
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    // Keep the newest message in view
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    val sendDraft = {
        if (draft.isNotBlank()) {
            onSend(draft)
            draft = ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(White)
            .imePadding()
    ) {
        AppHeaderBar(title = "Helper", onBack = onBack)

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { message ->
                when (message) {
                    is HelperMessage.FromUser -> UserBubble(message.text)
                    is HelperMessage.FromHelper -> HelperBubble(message, onButton)
                }
            }
        }

        // Message box - Enter on a physical keyboard sends too
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Ask a question...", color = Navy.copy(alpha = 0.5f)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(onSend = { sendDraft() }),
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Purple,
                    unfocusedBorderColor = Lavender,
                    focusedContainerColor = Color(0xFFF8F8F8),
                    unfocusedContainerColor = Color(0xFFF8F8F8)
                ),
                modifier = Modifier
                    .weight(1f)
                    .onPreviewKeyEvent { event ->
                        val isEnter = event.key == Key.Enter || event.key == Key.NumPadEnter
                        if (isEnter && event.type == KeyEventType.KeyUp) sendDraft()
                        isEnter
                    }
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = sendDraft,
                enabled = draft.isNotBlank(),
                modifier = Modifier
                    .size(48.dp)
                    .background(if (draft.isNotBlank()) Purple else Lavender, CircleShape)
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = White)
            }
        }

        AppBottomNavigationBar(onClose = onExitToCover)
    }
}

@Composable
private fun UserBubble(text: String) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Surface(
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp),
            color = Purple,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Text(
                text = text,
                color = White,
                fontSize = 15.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HelperBubble(message: HelperMessage.FromHelper, onButton: (HelperAction) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp),
            color = if (message.isEmergency) DangerRed else PaleMint,
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Text(
                text = message.text,
                color = Navy,
                fontSize = 15.sp,
                fontWeight = if (message.isEmergency) FontWeight.SemiBold else FontWeight.Normal,
                lineHeight = 21.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }

        if (message.buttons.isNotEmpty()) {
            Spacer(modifier = Modifier.size(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                message.buttons.forEach { button -> HelperChip(button, onButton) }
            }
        }
    }
}

@Composable
private fun HelperChip(button: HelperButton, onButton: (HelperAction) -> Unit) {
    val isCall = button.action is HelperAction.Call
    Surface(
        onClick = { onButton(button.action) },
        shape = RoundedCornerShape(16.dp),
        color = when (button.action) {
            is HelperAction.Call -> Purple
            is HelperAction.Open -> LightPurple
            is HelperAction.Ask -> PaleLavenderCard
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isCall) {
                Icon(Icons.Default.Phone, contentDescription = null, tint = White, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = button.label,
                color = if (isCall) White else Navy,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// ============================================================================
// PREVIEW
// ============================================================================

@Preview(showBackground = true)
@Composable
fun HelperChatScreenPreview() {
    val greeting = helperTopics.first()
    HelperChatContent(
        messages = listOf(
            HelperMessage.FromHelper(0, greeting.answer, greeting.buttons),
            HelperMessage.FromUser(1, "someone is threatening me"),
            HelperMessage.FromHelper(2, emergencyTopic.answer, emergencyTopic.buttons, isEmergency = true)
        )
    )
}
