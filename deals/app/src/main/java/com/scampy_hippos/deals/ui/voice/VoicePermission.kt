package com.scampy_hippos.deals.ui.voice

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.White

/*
 * Voice commands - permission framework.
 *
 * Rules for using this (safety app):
 *  - Only ever ask from the secure side, and only when the user taps a voice/mic control.
 *    Never at launch or from the cover app - a microphone prompt there would look suspicious.
 *  - Prefer on-device recognition (isOnDeviceRecognitionAvailable) so speech never leaves the phone.
 *
 * Typical use in a screen:
 *   val voicePermission = rememberVoicePermission()
 *   IconButton(onClick = { voicePermission.request(onReady = { startListening() }) }) { ... }
 *   VoicePermissionDialogs(voicePermission)
 */

/** Where the microphone permission stands. */
enum class VoicePermissionStatus {
    GRANTED,
    NOT_ASKED_OR_CAN_ASK,
    PERMANENTLY_DENIED   // Android won't show the prompt again; only Settings can change it
}

fun hasMicrophonePermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED

/** True if the phone has any speech recognition service (most Google/Samsung phones do). */
fun isSpeechRecognitionAvailable(context: Context): Boolean =
    SpeechRecognizer.isRecognitionAvailable(context)

/** True if speech can be recognised entirely on the phone (Android 12+, when the model is installed). */
fun isOnDeviceRecognitionAvailable(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        SpeechRecognizer.isOnDeviceRecognitionAvailable(context)

/** Opens this app's page in system Settings, where a permanently denied permission can be turned on. */
fun openAppSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Remembers the microphone permission for a screen and runs the request flow:
 * already granted -> go; first time -> system prompt; refused before -> explain, then prompt;
 * refused permanently -> offer Settings. Pair with [VoicePermissionDialogs].
 */
@Stable
class VoicePermissionState internal constructor(
    private val context: Context,
    private val launchPrompt: () -> Unit
) {
    var status by mutableStateOf(
        if (hasMicrophonePermission(context)) VoicePermissionStatus.GRANTED
        else VoicePermissionStatus.NOT_ASKED_OR_CAN_ASK
    )
        internal set

    // Which of our own dialogs is showing
    var showRationale by mutableStateOf(false)
        internal set
    var showSettingsPrompt by mutableStateOf(false)
        internal set
    var showUnavailable by mutableStateOf(false)
        internal set

    internal var pendingOnReady: (() -> Unit)? = null

    val isGranted: Boolean get() = status == VoicePermissionStatus.GRANTED

    /** Call when the user taps a voice control. [onReady] runs once voice can be used. */
    fun request(onReady: () -> Unit) {
        if (!isSpeechRecognitionAvailable(context)) {
            showUnavailable = true
            return
        }
        // Re-check: the user may have changed it in Settings while the app was in the background
        if (hasMicrophonePermission(context)) {
            status = VoicePermissionStatus.GRANTED
            onReady()
            return
        }

        pendingOnReady = onReady
        val activity = context.findActivity()
        when {
            status == VoicePermissionStatus.PERMANENTLY_DENIED -> showSettingsPrompt = true
            activity != null && ActivityCompat.shouldShowRequestPermissionRationale(
                activity, Manifest.permission.RECORD_AUDIO
            ) -> showRationale = true
            else -> launchPrompt()
        }
    }

    internal fun onPromptResult(granted: Boolean) {
        val onReady = pendingOnReady
        pendingOnReady = null
        if (granted) {
            status = VoicePermissionStatus.GRANTED
            onReady?.invoke()
            return
        }
        // Refused, and Android won't show the prompt again -> only Settings can turn it on
        val activity = context.findActivity()
        val canAskAgain = activity != null && ActivityCompat.shouldShowRequestPermissionRationale(
            activity, Manifest.permission.RECORD_AUDIO
        )
        status = if (canAskAgain) VoicePermissionStatus.NOT_ASKED_OR_CAN_ASK
            else VoicePermissionStatus.PERMANENTLY_DENIED
    }

    internal fun continueAfterRationale() {
        showRationale = false
        launchPrompt()
    }

    internal fun dismissDialogs() {
        showRationale = false
        showSettingsPrompt = false
        showUnavailable = false
        pendingOnReady = null
    }
}

@Composable
fun rememberVoicePermission(): VoicePermissionState {
    val context = LocalContext.current
    var state: VoicePermissionState? = null
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        state?.onPromptResult(granted)
    }
    return remember(context) {
        VoicePermissionState(context) { launcher.launch(Manifest.permission.RECORD_AUDIO) }
    }.also { state = it }
}

/** The explanation / Settings / unavailable dialogs for [state]. Place once in the screen. */
@Composable
fun VoicePermissionDialogs(state: VoicePermissionState) {
    val context = LocalContext.current
    when {
        state.showRationale -> VoiceDialog(
            title = "Use your voice",
            text = "Voice commands need the microphone so you can control the app hands-free. " +
                "The microphone is only used while you're giving a command.",
            confirmText = "Continue",
            onConfirm = state::continueAfterRationale,
            onDismiss = state::dismissDialogs
        )
        state.showSettingsPrompt -> VoiceDialog(
            title = "Microphone is off",
            text = "Microphone access was turned off for this app. To use voice commands, " +
                "allow it in Settings → Permissions → Microphone.",
            confirmText = "Open Settings",
            onConfirm = {
                state.dismissDialogs()
                openAppSettings(context)
            },
            onDismiss = state::dismissDialogs
        )
        state.showUnavailable -> VoiceDialog(
            title = "Voice not available",
            text = "This phone doesn't have speech recognition set up, so voice commands can't be used.",
            confirmText = null,
            onConfirm = {},
            onDismiss = state::dismissDialogs
        )
    }
}

@Composable
private fun VoiceDialog(
    title: String,
    text: String,
    confirmText: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold, color = Navy) },
        text = { Text(text, fontSize = 16.sp, color = Navy) },
        confirmButton = {
            if (confirmText != null) {
                TextButton(onClick = onConfirm) {
                    Text(confirmText, fontWeight = FontWeight.Bold, color = Purple)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (confirmText == null) "OK" else "Not now", fontWeight = FontWeight.Bold, color = Navy)
            }
        },
        containerColor = White,
        shape = RoundedCornerShape(24.dp)
    )
}
