package com.scampy_hippos.deals.ui.contacts

import com.scampy_hippos.deals.data.model.SafeToStayStatus
import com.scampy_hippos.deals.data.model.SafeToStay
import com.scampy_hippos.deals.data.repository.SharedFilesRepository
import com.scampy_hippos.deals.data.repository.SharedNotesRepository
import com.scampy_hippos.deals.data.repository.SocialRepository
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.scampy_hippos.deals.data.model.ContactItem
import com.scampy_hippos.deals.data.model.ContactStatus
import com.scampy_hippos.deals.ui.theme.ExitPink
import com.scampy_hippos.deals.ui.theme.Green
import com.scampy_hippos.deals.ui.theme.MintBackground
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleLavenderCard
import com.scampy_hippos.deals.ui.theme.PaleMint
import com.scampy_hippos.deals.ui.theme.SoftBlue
import com.scampy_hippos.deals.viewmodel.SocialUiState
import com.scampy_hippos.deals.viewmodel.SocialViewModel
import kotlinx.coroutines.delay

@Composable
fun TrustedContactsScreen(
    viewModel: SocialViewModel = hiltViewModel(),
    onBack: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onCallClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onAddContactClick: () -> Unit = {},
    onContactClick: (ContactItem) -> Unit = {},
    onExitToCover: () -> Unit = {}
) {
    val currentUserId = Firebase.auth.currentUser?.uid ?: ""

    LaunchedEffect(currentUserId) {
        if (currentUserId.isNotBlank()) {
            viewModel.startListeningForContacts(currentUserId)
            viewModel.startListeningForMySafeToStay(currentUserId)
        }
    }

    val allContacts by viewModel.contacts.collectAsState()
    val mySafeToStay by viewModel.mySafeToStay.collectAsState()
    val socialUiState by viewModel.uiState.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var addUsernameText by remember { mutableStateOf("") }

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    var showBanner by remember { mutableStateOf(true) }

    // Auto-dismiss status messages after 3 seconds
    LaunchedEffect(socialUiState) {
        if (socialUiState is SocialUiState.Success || socialUiState is SocialUiState.Error) {
            delay(3500L)
            viewModel.resetUiState()
        }
    }

    val filteredContacts = allContacts.filter { contact ->
        val matchesSearch = contact.username.contains(searchQuery, ignoreCase = true) ||
                contact.name.contains(searchQuery, ignoreCase = true)
        val matchesFilter = when (selectedFilter) {
            "Trusted" -> contact.isTrusted
            "Pending" -> contact.isPending
            else -> true
        }
        matchesSearch && matchesFilter
    }

    val trustedCount = allContacts.count { it.isTrusted }
    val pendingCount = allContacts.count { it.isPending }

    val bgSageGreen = MintBackground
    val cardBgColor = Navy.copy(alpha = 0.3f)
    val headerBgColor = ExitPink.copy(alpha = 0.25f)
    val textNavy = Navy
    val textSubNavy = Navy

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = {
                showAddDialog = false
                addUsernameText = ""
                viewModel.resetUiState()
            },
            title = {
                Text(
                    text = "Add Contact by Username",
                    fontWeight = FontWeight.Bold,
                    color = textNavy
                )
            },
            text = {
                Column {
                    Text(
                        text = "Enter username to send a contact request:",
                        fontSize = 14.sp,
                        color = textSubNavy
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = addUsernameText,
                        onValueChange = { addUsernameText = it },
                        placeholder = { Text("Username") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    when (val state = socialUiState) {
                        is SocialUiState.Loading -> {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp).align(Alignment.CenterHorizontally))
                        }
                        is SocialUiState.Success -> {
                            Text(text = state.message, color = Green, fontSize = 13.sp)
                        }
                        is SocialUiState.Error -> {
                            Text(text = state.errorMessage, color = ExitPink, fontSize = 13.sp)
                        }
                        else -> {}
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addContactByUsername(addUsernameText, currentUserId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Navy)
                ) {
                    Text("Add", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddDialog = false
                        addUsernameText = ""
                        viewModel.resetUiState()
                    }
                ) {
                    Text("Cancel", color = textNavy)
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgSageGreen)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 50.dp, bottom = 130.dp, start = 18.dp, end = 18.dp)
        ) {
            // Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBgColor, shape = RoundedCornerShape(24.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Back button
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(textNavy)
                            .clickable { onBack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = "Trusted Contacts",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = textNavy
                        )

                    }
                }

                // Plus button
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ExitPink)
                        .clickable {
                            onAddContactClick()
                            showAddDialog = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Contact",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Title & Subtitle text with Hide toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Your people, close at hand.",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = textNavy
                )
                Text(
                    text = if (showBanner) "Hide" else "Show",
                    fontSize = 13.sp,
                    color = textSubNavy,
                    fontWeight = FontWeight.Medium,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable { showBanner = !showBanner }
                )
            }
            if (showBanner) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Manage the people you choose to reach out to.",
                    fontSize = 14.sp,
                    color = textSubNavy
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // On-screen status feedback banner
            if (!showAddDialog) {
                when (val state = socialUiState) {
                    is SocialUiState.Success -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Green.copy(alpha = 0.9f))
                                .padding(vertical = 8.dp, horizontal = 14.dp)
                        ) {
                            Text(text = state.message, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    is SocialUiState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ExitPink.copy(alpha = 0.9f))
                                .padding(vertical = 8.dp, horizontal = 14.dp)
                        ) {
                            Text(text = state.errorMessage, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    else -> {}
                }
            }

            // My own "safe to stay" answer, visible to my trusted contacts on their Contact Info screen
            MySafeToStayCard(
                safeToStay = mySafeToStay,
                onSelect = { isSafe -> viewModel.setMySafeToStay(isSafe, currentUserId) }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search by username...", color = Color.Gray, fontSize = 14.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = textNavy
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White.copy(alpha = 0.5f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.4f),
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Contacts Container Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(cardBgColor, shape = RoundedCornerShape(24.dp))
                    .padding(16.dp)
            ) {
                // Header row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "My contacts",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = textNavy
                    )
                    Text(
                        text = "${allContacts.size} people",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textNavy,
                        textDecoration = TextDecoration.Underline
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Filter Pill Tabs
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterPill(
                        label = "All (${allContacts.size})",
                        isSelected = selectedFilter == "All",
                        onClick = { selectedFilter = "All" }
                    )
                    FilterPill(
                        label = "Trusted ($trustedCount)",
                        isSelected = selectedFilter == "Trusted",
                        onClick = { selectedFilter = "Trusted" }
                    )
                    FilterPill(
                        label = "Pending ($pendingCount)",
                        isSelected = selectedFilter == "Pending",
                        onClick = { selectedFilter = "Pending" }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Scrollable contacts list with scrollbar and empty state
                val listState = rememberLazyListState()

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    if (filteredContacts.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "No trusted contacts yet",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = textNavy
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Tap the + button above to add contacts by username",
                                    fontSize = 13.sp,
                                    color = textSubNavy
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(top = 4.dp, bottom = 4.dp, end = 8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredContacts, key = { it.id }) { contact ->
                                ContactRowItem(
                                    contact = contact,
                                    onClick = { onContactClick(contact) },
                                    onAcceptClick = {
                                        viewModel.acceptRequest(currentUserId = currentUserId, friendId = contact.id)
                                    },
                                    onDeclineClick = {
                                        viewModel.deleteRequest(
                                            friendId = contact.id,
                                            isOutgoing = contact.status == ContactStatus.PENDING_SENT,
                                            currentUserId = currentUserId
                                        )
                                    }
                                )
                            }
                        }

                        // Scrollbar indicator
                        val totalItems = filteredContacts.size
                        val visibleItems by remember { derivedStateOf { listState.layoutInfo.visibleItemsInfo.size } }
                        if (visibleItems in 1 until totalItems) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .width(4.dp)
                                    .fillMaxHeight()
                                    .padding(vertical = 4.dp)
                                    .background(textNavy.copy(alpha = 0.1f), RoundedCornerShape(2.dp))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(fraction = (visibleItems.toFloat() / totalItems.toFloat()).coerceIn(0.15f, 1f))
                                        .align(Alignment.TopCenter)
                                        .background(textNavy.copy(alpha = 0.5f), RoundedCornerShape(2.dp))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Navigation Bar with centered Exit Button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            // Pill background bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(MintBackground.copy(alpha = 0.70f))
                    .padding(vertical = 10.dp, horizontal = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left group: Home and Contacts
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NavItem(
                            icon = Icons.Default.Home,
                            label = "Home",
                            isSelected = false,
                            onClick = onHomeClick
                        )
                        NavItem(
                            icon = Icons.Default.People,
                            label = "Contacts",
                            isSelected = true,
                            onClick = {}
                        )
                    }

                    // Spacer in middle for centered Exit button
                    Spacer(modifier = Modifier.width(56.dp))

                    // Right group: Call and Profile
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NavItem(
                            icon = Icons.Default.Phone,
                            label = "Call",
                            isSelected = false,
                            onClick = onCallClick
                        )
                        NavItem(
                            icon = Icons.Default.Person,
                            label = "Profile",
                            isSelected = false,
                            onClick = onProfileClick
                        )
                    }
                }
            }

            // Fixed Center Exit Button
            Button(
                onClick = onExitToCover,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-10).dp)
                    .size(56.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = ExitPink),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Exit",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
private fun MySafeToStayCard(
    safeToStay: SafeToStay,
    onSelect: (Boolean?) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.5f), shape = RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Am I safe to stay?",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
                Text(
                    text = safeToStay.updatedText()?.let { "Shared with your trusted contacts · $it" }
                        ?: "Shared with your trusted contacts",
                    fontSize = 11.sp,
                    color = Navy.copy(alpha = 0.7f)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterPill(
                label = "Yes",
                isSelected = safeToStay.status == SafeToStayStatus.SAFE,
                onClick = { onSelect(true) }
            )
            FilterPill(
                label = "No",
                isSelected = safeToStay.status == SafeToStayStatus.NOT_SAFE,
                onClick = { onSelect(false) }
            )
            FilterPill(
                label = "Not set",
                isSelected = safeToStay.status == SafeToStayStatus.NOT_SET,
                onClick = { onSelect(null) }
            )
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) PaleLavenderCard else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) Navy else Navy.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun ContactRowItem(
    contact: ContactItem,
    onClick: () -> Unit = {},
    onAcceptClick: () -> Unit = {},
    // Declines an incoming request, or cancels one I sent
    onDeclineClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClickLabel = "View contact info", onClick = onClick),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Avatar Circle
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(PaleLavenderCard),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = contact.initials,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = contact.name.ifBlank { contact.username },
                    fontSize = 15.sp,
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

        // Status Badge / Action
        when (contact.status) {
            ContactStatus.TRUSTED -> {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Green.copy(alpha = 0.5f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Trusted",
                            tint = Green,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Trusted",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Green
                        )
                    }
                }
            }

            ContactStatus.PENDING_RECEIVED -> Row(verticalAlignment = Alignment.CenterVertically) {
                // Active Accept button for inbound friend requests
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Green)
                        .clickable { onAcceptClick() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Accept",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Accept",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                DeclineRequestButton(contentDescription = "Decline request", onClick = onDeclineClick)
            }

            ContactStatus.PENDING_SENT -> Row(verticalAlignment = Alignment.CenterVertically) {
                // Outbound sent request badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(ExitPink.copy(alpha = 0.25f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = "Pending Sent",
                            tint = ExitPink,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Pending",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ExitPink
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                DeclineRequestButton(contentDescription = "Cancel request", onClick = onDeclineClick)
            }
        }
    }
}

// Small round X next to a pending request
@Composable
private fun DeclineRequestButton(contentDescription: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(ExitPink.copy(alpha = 0.15f))
            .clickable(onClickLabel = contentDescription, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = contentDescription,
            tint = ExitPink,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
fun NavItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    unselectedColor: Color = Navy.copy(alpha = 0.7f),
    selectedColor: Color = Navy,
    selectedContainerColor: Color = PaleLavenderCard,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) selectedContainerColor else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isSelected) selectedColor else unselectedColor,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) selectedColor else unselectedColor
        )
    }
}

// hiltViewModel() can't run in previews, so the preview builds its ViewModel by hand
@Suppress("ViewModelConstructorInComposable")
@Preview(showBackground = true)
@Composable
fun TrustedContactsScreenPreview() {
    val context = LocalContext.current
    TrustedContactsScreen(
        viewModel = SocialViewModel(SocialRepository(), SharedNotesRepository(), SharedFilesRepository(context))
    )
}
