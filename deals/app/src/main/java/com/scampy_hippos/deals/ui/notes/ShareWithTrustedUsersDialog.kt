package com.scampy_hippos.deals.ui.notes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scampy_hippos.deals.data.model.ContactItem
import com.scampy_hippos.deals.data.repository.UserRole
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.White

/**
 * Pick which Trusted Users can see a note or file. Pre-ticks who it's already shared with;
 * unticking someone stops sharing with them. [itemKind] is "note" or "file" for the wording.
 */
@Composable
fun ShareWithTrustedUsersDialog(
    noteTitle: String,
    itemKind: String = "note",
    trustedUsers: List<ContactItem>,
    currentlySharedWith: Set<String>,
    isSaving: Boolean,
    onSave: (Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by remember(currentlySharedWith) { mutableStateOf(currentlySharedWith) }
    val changed = selected != currentlySharedWith

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share \"$noteTitle\"", fontWeight = FontWeight.Bold, color = Navy) },
        text = {
            Column {
                if (trustedUsers.isEmpty()) {
                    Text(
                        text = "None of your contacts are Trusted Users yet. You can only share " +
                            "with contacts who have a Trusted User account.",
                        fontSize = 14.sp,
                        color = Navy
                    )
                } else {
                    Text(
                        text = "Choose who can see this $itemKind:",
                        fontSize = 14.sp,
                        color = Navy
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        trustedUsers.forEach { contact ->
                            val isChecked = contact.id in selected
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isSaving) {
                                        selected = if (isChecked) selected - contact.id else selected + contact.id
                                    }
                                    .padding(vertical = 2.dp)
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = null,
                                    enabled = !isSaving,
                                    colors = CheckboxDefaults.colors(checkedColor = Purple)
                                )
                                Column(modifier = Modifier.padding(start = 4.dp)) {
                                    Text(
                                        text = contact.name.ifBlank { contact.username },
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Navy
                                    )
                                    Text("@${contact.username}", fontSize = 12.sp, color = Navy.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "They'll get a copy of the $itemKind as it is now. Unsharing removes their " +
                            "access, but they may already have read it.",
                        fontSize = 12.sp,
                        color = Navy.copy(alpha = 0.7f)
                    )
                }
            }
        },
        confirmButton = {
            if (trustedUsers.isNotEmpty()) {
                TextButton(onClick = { onSave(selected) }, enabled = changed && !isSaving) {
                    Text(
                        text = if (isSaving) "Saving..." else "Save",
                        fontWeight = FontWeight.Bold,
                        color = if (changed && !isSaving) Purple else Navy.copy(alpha = 0.4f)
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (trustedUsers.isEmpty()) "OK" else "Cancel", fontWeight = FontWeight.Bold, color = Navy)
            }
        },
        containerColor = White,
        shape = RoundedCornerShape(24.dp)
    )
}

@Preview(showBackground = true)
@Composable
fun ShareWithTrustedUsersDialogPreview() {
    ShareWithTrustedUsersDialog(
        noteTitle = "Incident on Tuesday",
        trustedUsers = listOf(
            ContactItem(id = "1", username = "alex", name = "Alex", role = UserRole.TRUSTED_USER),
            ContactItem(id = "2", username = "sam_k", role = UserRole.TRUSTED_USER)
        ),
        currentlySharedWith = setOf("1"),
        isSaving = false,
        onSave = {},
        onDismiss = {}
    )
}
