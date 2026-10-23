// This file contains the detailed individual chat screen shell.
// Chat message bubbles logic to be implemented next.

package com.scampy_hippos.deals.ui.messaging

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scampy_hippos.deals.R
import com.scampy_hippos.deals.ui.theme.*

@Composable
fun ChatDetailScreen(
    contactName: String = "Name",
    contactLocation: String = "Edmonton, AB",
    onBack: () -> Unit = {},
    onCallClick: () -> Unit = {}
) {
    var messageInput by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            ChatTopHeaderBar(
                contactName = contactName,
                contactLocation = contactLocation,
                onBack = onBack,
                onCallClick = onCallClick
            )
        },
        bottomBar = {
            ChatMessageInputBar(
                messageInput = messageInput,
                onMessageChange = { newText -> messageInput = newText },
                onSend = { /* Send message action */ }
            )
        },
        containerColor = White
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Chat message bubbles container reserved for future implementation
        }
    }
}

// --- Top Header for Chat Detail ---
@Composable
fun ChatTopHeaderBar(
    contactName: String,
    contactLocation: String,
    onBack: () -> Unit,
    onCallClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .shadow(4.dp, RectangleShape)
            .background(
                color = White,
                shape = RectangleShape
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.BottomCenter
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
                    .shadow(8.dp, RoundedCornerShape(14.dp))
                    .background(Purple, RoundedCornerShape(14.dp))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = White
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .shadow(4.dp, CircleShape)
                        .background(Color(0xFFC7E2C3), CircleShape)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.hippo_mascot),
                        contentDescription = contactName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = contactName,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )

                Text(
                    text = "$contactLocation ›",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Navy.copy(alpha = 0.7f)
                )
            }

            IconButton(
                onClick = onCallClick,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Call,
                    contentDescription = "Call Contact",
                    tint = Navy,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

// --- Bottom Message Input Bar ---
@Composable
fun ChatMessageInputBar(
    messageInput: String,
    onMessageChange: (String) -> Unit,
    onSend: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { /* Attachment action */ },
                modifier = Modifier
                    .size(48.dp)
                    .shadow(4.dp, CircleShape)
                    .background(Color(0xFFA8D0B3), shape = CircleShape)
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
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .shadow(4.dp, RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color(0xFFEBE8FA),
                    unfocusedContainerColor = Color(0xFFEBE8FA)
                )
            )
        }

        FloatingActionButton(
            onClick = { /* Close action */ },
            shape = CircleShape,
            containerColor = Purple,
            contentColor = White,
            modifier = Modifier
                .size(52.dp)
                .align(Alignment.CenterEnd)
                .offset(y = (-6).dp)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close",
                modifier = Modifier.size(24.dp)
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