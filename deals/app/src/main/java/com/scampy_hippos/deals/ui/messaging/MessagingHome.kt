// This file contains the base for messaging, the empty state where the user hasn't yet created any chats.
// Should implement functionality into here for when the user adds news chats, have them appear.

package com.scampy_hippos.deals.ui.messaging

import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scampy_hippos.deals.R
import com.scampy_hippos.deals.data.model.ActiveConversation
import com.scampy_hippos.deals.data.model.ContactItem
import com.scampy_hippos.deals.ui.components.AppBottomNavigationBar
import com.scampy_hippos.deals.ui.components.AppHeaderBar
import com.scampy_hippos.deals.ui.theme.*
import com.scampy_hippos.deals.viewmodel.ChatViewModel
import com.scampy_hippos.deals.viewmodel.SocialViewModel

@Composable
fun MessagesEmptyScreen(
    onBack: () -> Unit = {},
    onSupportClick: () -> Unit = {},
    onContactSelect: (ContactItem) -> Unit = {},
    socialViewModel: SocialViewModel = hiltViewModel(),
    chatViewModel: ChatViewModel = hiltViewModel()
) {
    var searchQuery by remember { mutableStateOf("") }
    var showContactPicker by remember { mutableStateOf(false) }

    // Both start in parallel; chat previews no longer wait for contact profiles to load
    LaunchedEffect(Unit) {
        socialViewModel.startListeningForContacts()
        chatViewModel.startListeningForActiveConversations()
    }

    val contacts by socialViewModel.contacts.collectAsState()
    val contactsLoaded by socialViewModel.contactsLoaded.collectAsState()

    // Hand contact names/initials over to pair with the conversation previews
    LaunchedEffect(contacts, contactsLoaded) {
        if (contactsLoaded) {
            chatViewModel.updateContacts(contacts)
        }
    }

    val activeConversations by chatViewModel.activeConversations.collectAsState()
    val conversationsLoaded by chatViewModel.activeConversationsLoaded.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(White)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AppHeaderBar(title = "Messages", onBack = onBack)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(modifier = Modifier.height(16.dp))

            // Search Bar + Add Button Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text("Search for...", color = Navy)
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = Navy,
                            modifier = Modifier.size(26.dp)
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .shadow(4.dp, RoundedCornerShape(18.dp)),
                    shape = RoundedCornerShape(18.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        //onSearch = { focusManager.clearFocus() } Related to searching functionality from CanadaResourceScreen set up.
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color(0xFFF8F8F8),
                        unfocusedContainerColor = Color(0xFFF8F8F8)
                    )
                )

                IconButton(
                    onClick = { showContactPicker = true }, // Add contact button/new chat button -> pulls up contacts list
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(4.dp, CircleShape)
                        .background(Purple, shape = CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Contact",
                        tint = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Support User Chat:
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSupportClick() }  //Makes it so the user can click the support row as a button basically.
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .shadow(4.dp, CircleShape)
                            .background(White, CircleShape)
                            .clip(CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.hippo_mascot),
                            contentDescription = "Hippo mascot",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Support",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Navy
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "How can we help you?",
                            fontSize = 14.sp,
                            color = Navy.copy(alpha = 0.7f)
                        )
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(start = 72.dp),
                    thickness = 1.dp,
                    color = LightGrayBorder
                )
            }

            // Center Empty State or Active Conversations List (Only rooms with message history)
            val filteredConversations = remember(activeConversations, searchQuery) {
                if (searchQuery.isBlank()) {
                    activeConversations
                } else {
                    activeConversations.filter {
                        it.contact.name.contains(searchQuery, ignoreCase = true) ||
                                it.contact.username.contains(searchQuery, ignoreCase = true)
                    }
                }
            }

            if (!conversationsLoaded) {
                // Still loading - show a spinner rather than a misleading empty state
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Purple)
                }
            } else if (activeConversations.isEmpty()) {
                // Center Empty State Message when no active conversations exist
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Start
                        ) {
                            Text(
                                text = "Press ",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Navy
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .shadow(2.dp, CircleShape)
                                    .background(Purple, shape = CircleShape)
                                    .clickable { showContactPicker = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "to select a contact and",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Navy
                            )
                        }
                        Text(
                            text = "start messaging.",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Navy,
                            modifier = Modifier.padding(start = 72.dp)
                        )
                    }
                }
            } else if (filteredConversations.isEmpty()) {
                // Search query yielded no matches
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No conversations match \"$searchQuery\"",
                        fontSize = 14.sp,
                        color = Navy.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                // Display active conversations list
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(filteredConversations, key = { it.contact.id }) { item ->
                        val contact = item.contact
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onContactSelect(contact) }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(PaleMint),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = contact.initials.ifBlank {
                                            contact.username.take(1).uppercase()
                                        },
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Navy
                                    )
                                }

                                Spacer(modifier = Modifier.width(16.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = contact.name.ifBlank { contact.username },
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Navy
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (item.lastMessage.isNotBlank()) item.lastMessage else "@${contact.username}",
                                        fontSize = 14.sp,
                                        color = Navy.copy(alpha = 0.7f),
                                        maxLines = 1
                                    )
                                }
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(start = 72.dp),
                                thickness = 1.dp,
                                color = LightGrayBorder
                            )
                        }
                    }
                }
            }
        }
    }

        // Sticky floating nav bar - overlays the scrollable list instead of docking in a reserved slot
        AppBottomNavigationBar(modifier = Modifier.align(Alignment.BottomCenter))
    }

    if (showContactPicker) {
        AlertDialog(
            onDismissRequest = { showContactPicker = false },
            containerColor = White,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Select Contact",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Navy
                    )
                    IconButton(onClick = { showContactPicker = false }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Navy
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 350.dp)
                ) {
                    val filteredContacts = if (searchQuery.isBlank()) {
                        contacts
                    } else {
                        contacts.filter {
                            it.name.contains(searchQuery, ignoreCase = true) ||
                                    it.username.contains(searchQuery, ignoreCase = true)
                        }
                    }

                    if (filteredContacts.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (contacts.isEmpty()) {
                                    "No contacts found.\nAdd contacts in Trusted Contacts first."
                                } else {
                                    "No contacts match \"$searchQuery\"."
                                },
                                fontSize = 14.sp,
                                color = Navy.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(filteredContacts, key = { it.id }) { contact ->
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = PaleMint
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            showContactPicker = false
                                            onContactSelect(contact)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(Purple),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = contact.initials.ifBlank {
                                                    contact.username.take(1).uppercase()
                                                },
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = White
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = contact.name.ifBlank { contact.username },
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Navy
                                            )
                                            Text(
                                                text = "@${contact.username}",
                                                fontSize = 12.sp,
                                                color = Navy.copy(alpha = 0.7f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }
}

// Related to previewing for UI implementation.
@Preview(
    showBackground = true,
    backgroundColor = 0xFFFFFFFF,
    name = "Messaging - Empty State",
    device = "spec:width=411dp,height=891dp"
)
@Composable
fun MessagesEmptyScreenPreview() {
    MaterialTheme {
        MessagesEmptyScreen()
    }
}