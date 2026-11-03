package com.scampy_hippos.deals.ui.voice

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.scampy_hippos.deals.data.voice.SpeechState
import com.scampy_hippos.deals.data.voice.VoiceCommand
import com.scampy_hippos.deals.data.voice.VoiceCommandMatcher
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleLavenderCard
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.viewmodel.VoiceViewModel
import kotlinx.coroutines.delay

private const val NOT_UNDERSTOOD =
    "Sorry, I didn't get that. Try “open notes”, “messages” or “quick exit”."
private const val MESSAGE_MILLIS = 4_000L

/**
 * Round mic button for voice commands on the secure home screen. Tap to speak, tap again to stop.
 * The mic permission is only asked for on the first tap (never at launch).
 * A recognised command is passed to [onCommand]; anything else shows a short hint above the button.
 */
@Composable
fun VoiceCommandButton(
    onCommand: (VoiceCommand) -> Unit,
    modifier: Modifier = Modifier,
    voiceViewModel: VoiceViewModel? = if (LocalInspectionMode.current) null else hiltViewModel()
) {
    val permission = rememberVoicePermission()
    val speech by voiceViewModel?.speechState?.collectAsState()
        ?: remember { mutableStateOf<SpeechState>(SpeechState.Idle) }
    var message by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(speech) {
        when (val state = speech) {
            is SpeechState.Result -> {
                voiceViewModel?.consumeResult()
                val command = VoiceCommandMatcher.match(state.text, state.alternatives)
                if (command != null) {
                    message = null
                    onCommand(command)
                } else {
                    message = NOT_UNDERSTOOD
                }
            }
            is SpeechState.Error -> {
                voiceViewModel?.consumeResult()
                message = state.message
            }
            is SpeechState.Listening -> message = null
            SpeechState.Idle -> Unit
        }
    }

    // Hints fade away by themselves
    LaunchedEffect(message) {
        if (message != null) {
            delay(MESSAGE_MILLIS)
            message = null
        }
    }

    // Never leave the mic open behind another screen (or after a quick exit)
    DisposableEffect(Unit) {
        onDispose { voiceViewModel?.cancel() }
    }

    VoicePermissionDialogs(permission)

    VoiceCommandButtonContent(
        speech = speech,
        message = message,
        onClick = {
            if (speech is SpeechState.Listening) {
                voiceViewModel?.stopListening()
            } else {
                permission.request(onReady = { voiceViewModel?.startListening() })
            }
        },
        modifier = modifier
    )
}

@Composable
fun VoiceCommandButtonContent(
    speech: SpeechState,
    message: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listening = speech as? SpeechState.Listening
    val bubbleText = when {
        listening != null -> listening.partialText.ifBlank { "Listening… say where to go" }
        else -> message
    }

    Column(modifier = modifier, horizontalAlignment = Alignment.Start) {
        if (bubbleText != null) {
            Surface(
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 4.dp),
                color = PaleLavenderCard,
                shadowElevation = 4.dp,
                modifier = Modifier.widthIn(max = 240.dp)
            ) {
                Text(
                    text = bubbleText,
                    color = Navy,
                    fontSize = 14.sp,
                    fontWeight = if (listening != null) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Box(contentAlignment = Alignment.Center) {
            // Ring that grows with the speaker's voice while the mic is open
            if (listening != null) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .scale(1.15f + listening.level * 0.35f)
                        .background(Purple.copy(alpha = 0.25f), CircleShape)
                )
            }
            FloatingActionButton(
                onClick = onClick,
                containerColor = Purple,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier
                    .size(56.dp)
                    .shadow(elevation = 8.dp, shape = CircleShape)
            ) {
                Icon(
                    imageVector = if (listening != null) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = if (listening != null) "Stop listening" else "Voice command",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun VoiceCommandButtonPreview() {
    VoiceCommandButtonContent(
        speech = SpeechState.Listening(partialText = "open my notes", level = 0.5f),
        message = null,
        onClick = {},
        modifier = Modifier.padding(24.dp)
    )
}
