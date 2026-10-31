package com.scampy_hippos.deals.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.White
import com.scampy_hippos.deals.viewmodel.LogoutWarning

/**
 * What the logout confirmation says about unsynced work, e.g. "You have 2 unsent messages.
 * Logging out now will delete them." Null when there's nothing unsynced.
 */
internal fun logoutWarningDetail(warning: LogoutWarning): String? {
    val parts = buildList {
        when (warning.unsentMessageCount) {
            0 -> {}
            1 -> add("1 unsent message")
            else -> add("${warning.unsentMessageCount} unsent messages")
        }
        when (warning.unsavedContactEditCount) {
            0 -> {}
            1 -> add("1 contact edit that hasn't synced")
            else -> add("${warning.unsavedContactEditCount} contact edits that haven't synced")
        }
    }
    if (parts.isEmpty()) return null

    val total = warning.unsentMessageCount + warning.unsavedContactEditCount
    val itThem = if (total == 1) "it" else "them"
    val itThey = if (total == 1) "it" else "they"
    val offlineNote = if (warning.isOffline) " You're offline, so $itThey can't be sent yet." else ""
    return "You have ${parts.joinToString(" and ")}.$offlineNote Logging out now will delete $itThem."
}

// Logout wipes everything stored on the phone, including messages and changes that haven't synced
@Composable
fun LogoutConfirmationDialog(
    warning: LogoutWarning,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val detail = logoutWarningDetail(warning)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Out?", fontWeight = FontWeight.Bold, color = Navy) },
        text = {
            Text(
                text = if (detail != null) {
                    "$detail\n\nAre you sure you want to log out?"
                } else {
                    "Are you sure you want to log out?"
                },
                fontSize = 16.sp,
                color = Navy
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = if (warning.hasUnsentWork) "Log Out Anyway" else "Log Out",
                    fontWeight = FontWeight.Bold,
                    color = Purple
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", fontWeight = FontWeight.Bold, color = Navy)
            }
        },
        containerColor = White,
        shape = RoundedCornerShape(24.dp)
    )
}

@Preview(showBackground = true)
@Composable
fun LogoutConfirmationDialogPreview() {
    LogoutConfirmationDialog(
        warning = LogoutWarning(unsentMessageCount = 2, isOffline = true),
        onConfirm = {},
        onDismiss = {}
    )
}
