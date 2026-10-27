package com.scampy_hippos.deals.ui.funds

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scampy_hippos.deals.data.model.FundCard
import com.scampy_hippos.deals.data.repository.FundCardRepository
import com.scampy_hippos.deals.ui.theme.SoftGreenHeader

// Color definitions matching Figma design
private val LightMintHeader = Color(0xFFD8ECE1)
private val LightPurpleCard = Color(0xFFE8DEF8)
private val MagentaButton = Color(0xFFAC479B)
private val DarkNavyText = Color(0xFF2C396B)
private val SoftPurpleChip = Color(0xFFD6C0EC)
private val InputFieldBackground = Color(0xFFFFFFFF)

@Composable
fun FundsScreen(
    onBack: () -> Unit = {},
    onCoverBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val repository = remember { FundCardRepository(context) }
    val fundCards by repository.fundCards.collectAsState()

    val folderPrefs = remember { context.getSharedPreferences("funds_folders_prefs", Context.MODE_PRIVATE) }

    var folderList: List<String> by remember {
        mutableStateOf(
            try {
                folderPrefs.getStringSet("folder_list", emptySet())?.toList() ?: emptyList()
            } catch (_: Exception) {
                emptyList()
            }
        )
    }
    var selectedFolder by remember { mutableStateOf("All Cards") }
    var fileFolderMap: Map<String, String> by remember {
        mutableStateOf(
            try {
                folderPrefs.getStringSet("file_folder_map", emptySet())?.associate {
                    val parts = it.split("|", limit = 2)
                    parts[0] to (if (parts.size > 1) parts[1] else "")
                } ?: emptyMap()
            } catch (_: Exception) {
                emptyMap()
            }
        )
    }

    fun saveFoldersAndMap(newFolders: List<String>, newMap: Map<String, String>) {
        folderList = newFolders
        fileFolderMap = newMap
        folderPrefs.edit().apply {
            putStringSet("folder_list", newFolders.toSet())
            putStringSet("file_folder_map", newMap.entries.map { "${it.key}|${it.value}" }.toSet())
            apply()
        }
    }

    // Input fields for adding a fund card
    val cardTypeOptions = listOf("Credit/Debit", "Gift Card", "Other")
    var cardTypeInput by remember { mutableStateOf("Credit/Debit") }
    var cardTypeDropdownExpanded by remember { mutableStateOf(false) }

    var titleInput by remember { mutableStateOf("") }
    var balanceInput by remember { mutableStateOf("") }
    var expiryDateInput by remember { mutableStateOf("") }
    var isNoExpiry by remember { mutableStateOf(false) }
    var cardNumberInput by remember { mutableStateOf("") }
    var pinOrCvvInput by remember { mutableStateOf("") }
    var pinVisibleInput by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var showAddCardSection by remember { mutableStateOf(false) }
    var showSavedCardsSection by remember { mutableStateOf(true) }

    // Dialog states
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var newFolderNameInput by remember { mutableStateOf("") }

    var showMoveFolderDialog by remember { mutableStateOf(false) }
    var cardToMove by remember { mutableStateOf<FundCard?>(null) }

    var editingCard by remember { mutableStateOf<FundCard?>(null) }

    if (showCreateFolderDialog) {
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            title = { Text("Create New Folder", color = DarkNavyText, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Enter folder name:", fontSize = 13.sp, color = DarkNavyText.copy(alpha = 0.7f))
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newFolderNameInput,
                        onValueChange = { newFolderNameInput = it.replace("\n", "").replace("\r", "") },
                        singleLine = true,
                        label = { Text("Folder Name") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                            }
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        val trimmed = newFolderNameInput.trim()
                        if (trimmed.isNotEmpty() && !folderList.contains(trimmed)) {
                            val updatedFolders = folderList + trimmed
                            saveFoldersAndMap(updatedFolders, fileFolderMap)
                            selectedFolder = trimmed
                        }
                        newFolderNameInput = ""
                        showCreateFolderDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MagentaButton)
                ) { Text("Create", color = Color.White) }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        newFolderNameInput = ""
                        showCreateFolderDialog = false
                    }
                ) { Text("Cancel") }
            }
        )
    }

    if (showMoveFolderDialog && cardToMove != null) {
        AlertDialog(
            onDismissRequest = { showMoveFolderDialog = false },
            title = { Text("Move Fund Card", color = DarkNavyText, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Select a folder for this card:", fontSize = 13.sp, color = DarkNavyText.copy(alpha = 0.7f))
                    Spacer(modifier = Modifier.height(12.dp))

                    if (folderList.isEmpty()) {
                        Text("No folders created yet. Tap '+ Folder' first.", fontSize = 12.sp, color = DarkNavyText.copy(alpha = 0.5f))
                    } else {
                        folderList.forEach { folderName ->
                            DropdownMenuItem(
                                text = { Text(folderName, fontWeight = FontWeight.Medium) },
                                onClick = {
                                    cardToMove?.let { card ->
                                        val updatedMap = fileFolderMap.toMutableMap().apply { this[card.id] = folderName }
                                        saveFoldersAndMap(folderList, updatedMap)
                                    }
                                    showMoveFolderDialog = false
                                    cardToMove = null
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                OutlinedButton(onClick = { showMoveFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Edit Fund Card Dialog
    editingCard?.let { card ->
        var editType by remember { mutableStateOf(card.cardType) }
        var editTypeDropdown by remember { mutableStateOf(false) }
        var editTitle by remember { mutableStateOf(card.title) }
        var editBalance by remember { mutableStateOf(card.balance.replace("$", "")) }
        var editExpiry by remember { mutableStateOf(card.expiryDate) }
        var editNoExpiry by remember { mutableStateOf(card.expiryDate.equals("None", ignoreCase = true)) }
        var editCardNumber by remember { mutableStateOf(card.cardNumber) }
        var editPinOrCvv by remember { mutableStateOf(card.pinOrCvv) }

        AlertDialog(
            onDismissRequest = { editingCard = null },
            title = { Text("Edit Card", color = DarkNavyText, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box {
                        OutlinedButton(
                            onClick = { editTypeDropdown = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Type: $editType")
                        }
                        DropdownMenu(
                            expanded = editTypeDropdown,
                            onDismissRequest = { editTypeDropdown = false }
                        ) {
                            cardTypeOptions.forEach { opt ->
                                DropdownMenuItem(
                                    text = { Text(opt) },
                                    onClick = {
                                        editType = opt
                                        editTypeDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it.replace("\n", "").replace("\r", "") },
                        label = { Text(if (editType == "Credit/Debit") "Card Name (e.g. Visa)" else "Title") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (editType != "Credit/Debit") {
                        OutlinedTextField(
                            value = editBalance,
                            onValueChange = { input ->
                                val digitsAndDot = input.filter { char -> char.isDigit() || char == '.' }
                                if (digitsAndDot.count { char -> char == '.' } <= 1) {
                                    editBalance = digitsAndDot.replace("\n", "").replace("\r", "")
                                }
                            },
                            label = { Text("Balance Amount ($ - numbers only)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (editType == "Gift Card") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable {
                                editNoExpiry = !editNoExpiry
                                if (editNoExpiry) editExpiry = "None"
                            }
                        ) {
                            Icon(
                                imageVector = if (editNoExpiry) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                contentDescription = null,
                                tint = DarkNavyText,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("No Expiry Date (None)", fontSize = 12.sp, color = DarkNavyText)
                        }
                        if (!editNoExpiry) {
                            OutlinedTextField(
                                value = editExpiry,
                                onValueChange = { editExpiry = it.replace("\n", "").replace("\r", "") },
                                label = { Text("Expiry Date (e.g. 12/26)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else if (editType == "Credit/Debit") {
                        OutlinedTextField(
                            value = editExpiry,
                            onValueChange = { editExpiry = it.replace("\n", "").replace("\r", "") },
                            label = { Text("Expiration Date (e.g. 12/26)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = editCardNumber,
                        onValueChange = { editCardNumber = it.replace("\n", "").replace("\r", "") },
                        label = { Text("Card Number") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = editPinOrCvv,
                        onValueChange = { editPinOrCvv = it.replace("\n", "").replace("\r", "") },
                        label = { Text(if (editType == "Credit/Debit") "CVV" else "PIN") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        val formattedBal = if (editType == "Credit/Debit") "$0.00" else {
                            if (editBalance.isBlank()) "$0.00" else {
                                if (editBalance.startsWith("$")) editBalance.trim() else "$${editBalance.trim()}"
                            }
                        }
                        val finalExpiry = if (editType == "Credit/Debit" || (!editNoExpiry && editExpiry.isNotBlank())) editExpiry.trim() else "None"

                        val updated = card.copy(
                            cardType = editType,
                            title = editTitle.trim().ifEmpty { "Card" },
                            balance = formattedBal,
                            expiryDate = finalExpiry,
                            cardNumber = editCardNumber.trim(),
                            pinOrCvv = editPinOrCvv.trim()
                        )
                        repository.updateFundCard(updated)
                        editingCard = null
                        Toast.makeText(context, "Card updated!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MagentaButton)
                ) {
                    Text("Save Changes", color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        editingCard = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    val filteredCards = remember(fundCards, selectedFolder, searchQuery, fileFolderMap) {
        fundCards.filter { card ->
            val folderMatch = if (selectedFolder == "All Cards") true else fileFolderMap[card.id] == selectedFolder
            val searchMatch = searchQuery.isBlank() ||
                    card.title.contains(searchQuery, ignoreCase = true) ||
                    card.cardType.contains(searchQuery, ignoreCase = true) ||
                    card.cardNumber.contains(searchQuery, ignoreCase = true)
            folderMatch && searchMatch
        }.sortedByDescending { it.timestamp }
    }

    Scaffold(
        bottomBar = { CustomBottomNavigationBar(onClose = onCoverBack) },
        containerColor = Color(0xFFF9F9F9)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Mint Top Navigation Bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp),
                color = LightMintHeader
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(40.dp)
                            .background(MagentaButton, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(20.dp))

                    Text(
                        text = "Funds",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkNavyText
                    )
                }
            }

            // Scrollable Content
            LazyVerticalGrid(
                columns = GridCells.Fixed(6),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                // Collapsible / Expandable "Add New Funds" Box
                item(span = { GridItemSpan(6) }) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(elevation = 2.dp, shape = RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = LightPurpleCard)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Header Clickable area to toggle add section
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showAddCardSection = !showAddCardSection },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(contentAlignment = Alignment.BottomEnd) {
                                        Icon(
                                            imageVector = Icons.Default.AccountBalance,
                                            contentDescription = "Add Funds Icon",
                                            tint = DarkNavyText,
                                            modifier = Modifier.size(54.dp)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .background(MagentaButton, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Add",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = "Add New Funds",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = DarkNavyText
                                    )
                                }
                            }

                            // Form inputs display when expanded
                            if (showAddCardSection) {
                                Spacer(modifier = Modifier.height(16.dp))

                                // Card Type Dropdown Selector
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        OutlinedTextField(
                                            value = cardTypeInput,
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text("Card Type", color = DarkNavyText.copy(alpha = 0.6f)) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { cardTypeDropdownExpanded = true },
                                            enabled = false,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                disabledTextColor = DarkNavyText,
                                                disabledContainerColor = InputFieldBackground,
                                                disabledBorderColor = Color.Transparent,
                                                disabledLabelColor = DarkNavyText.copy(alpha = 0.6f)
                                            )
                                        )
                                        DropdownMenu(
                                            expanded = cardTypeDropdownExpanded,
                                            onDismissRequest = { cardTypeDropdownExpanded = false }
                                        ) {
                                            cardTypeOptions.forEach { option ->
                                                DropdownMenuItem(
                                                    text = { Text(option, fontWeight = FontWeight.Medium) },
                                                    onClick = {
                                                        cardTypeInput = option
                                                        cardTypeDropdownExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Title input
                                OutlinedTextField(
                                    value = titleInput,
                                    onValueChange = { titleInput = it.replace("\n", "").replace("\r", "") },
                                    placeholder = {
                                        Text(
                                            if (cardTypeInput == "Credit/Debit") "Card Name (e.g. Visa, Mastercard)" else "Title",
                                            color = DarkNavyText.copy(alpha = 0.5f)
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = DarkNavyText,
                                        unfocusedTextColor = DarkNavyText,
                                        focusedBorderColor = Color.Transparent,
                                        unfocusedBorderColor = Color.Transparent,
                                        focusedContainerColor = InputFieldBackground,
                                        unfocusedContainerColor = InputFieldBackground
                                    )
                                )

                                // Balance input (Only for Gift Card & Other, NOT Credit/Debit)
                                if (cardTypeInput != "Credit/Debit") {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    OutlinedTextField(
                                        value = balanceInput,
                                        onValueChange = { input ->
                                            val digitsAndDot = input.filter { char -> char.isDigit() || char == '.' }
                                            if (digitsAndDot.count { char -> char == '.' } <= 1) {
                                                balanceInput = digitsAndDot.replace("\n", "").replace("\r", "")
                                            }
                                        },
                                        placeholder = { Text("Balance Amount (numbers only)", color = DarkNavyText.copy(alpha = 0.5f)) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Decimal,
                                            imeAction = ImeAction.Next
                                        ),
                                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = DarkNavyText,
                                            unfocusedTextColor = DarkNavyText,
                                            focusedBorderColor = Color.Transparent,
                                            unfocusedBorderColor = Color.Transparent,
                                            focusedContainerColor = InputFieldBackground,
                                            unfocusedContainerColor = InputFieldBackground
                                        )
                                    )
                                }

                                // Expiry Date (for Gift Card or Credit/Debit expiration date)
                                if (cardTypeInput == "Gift Card") {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clickable {
                                                    isNoExpiry = !isNoExpiry
                                                    if (isNoExpiry) expiryDateInput = "None"
                                                }
                                                .padding(vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isNoExpiry) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                                contentDescription = "No Expiry",
                                                tint = DarkNavyText,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("No Expiry Date (None)", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = DarkNavyText)
                                        }

                                        if (!isNoExpiry) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            OutlinedTextField(
                                                value = expiryDateInput,
                                                onValueChange = { expiryDateInput = it.replace("\n", "").replace("\r", "") },
                                                placeholder = { Text("Expiry Date (e.g. 12/26)", color = DarkNavyText.copy(alpha = 0.5f)) },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedTextColor = DarkNavyText,
                                                    unfocusedTextColor = DarkNavyText,
                                                    focusedBorderColor = Color.Transparent,
                                                    unfocusedBorderColor = Color.Transparent,
                                                    focusedContainerColor = InputFieldBackground,
                                                    unfocusedContainerColor = InputFieldBackground
                                                )
                                            )
                                        }
                                    }
                                } else if (cardTypeInput == "Credit/Debit") {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    OutlinedTextField(
                                        value = expiryDateInput,
                                        onValueChange = { expiryDateInput = it.replace("\n", "").replace("\r", "") },
                                        placeholder = { Text("Expiration Date (e.g. 12/26)", color = DarkNavyText.copy(alpha = 0.5f)) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = DarkNavyText,
                                            unfocusedTextColor = DarkNavyText,
                                            focusedBorderColor = Color.Transparent,
                                            unfocusedBorderColor = Color.Transparent,
                                            focusedContainerColor = InputFieldBackground,
                                            unfocusedContainerColor = InputFieldBackground
                                        )
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Card Number
                                OutlinedTextField(
                                    value = cardNumberInput,
                                    onValueChange = { cardNumberInput = it.replace("\n", "").replace("\r", "") },
                                    placeholder = { Text("Card Number", color = DarkNavyText.copy(alpha = 0.5f)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Next
                                    ),
                                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = DarkNavyText,
                                        unfocusedTextColor = DarkNavyText,
                                        focusedBorderColor = Color.Transparent,
                                        unfocusedBorderColor = Color.Transparent,
                                        focusedContainerColor = InputFieldBackground,
                                        unfocusedContainerColor = InputFieldBackground
                                    )
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                // PIN or CVV with visibility toggle
                                OutlinedTextField(
                                    value = pinOrCvvInput,
                                    onValueChange = { pinOrCvvInput = it.replace("\n", "").replace("\r", "") },
                                    placeholder = { Text(if (cardTypeInput == "Credit/Debit") "CVV" else "PIN", color = DarkNavyText.copy(alpha = 0.5f)) },
                                    singleLine = true,
                                    visualTransformation = if (pinVisibleInput) VisualTransformation.None else PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.NumberPassword,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                        }
                                    ),
                                    trailingIcon = {
                                        IconButton(onClick = { pinVisibleInput = !pinVisibleInput }) {
                                            Icon(
                                                imageVector = if (pinVisibleInput) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                contentDescription = "Toggle Visibility",
                                                tint = DarkNavyText
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = DarkNavyText,
                                        unfocusedTextColor = DarkNavyText,
                                        focusedBorderColor = Color.Transparent,
                                        unfocusedBorderColor = Color.Transparent,
                                        focusedContainerColor = InputFieldBackground,
                                        unfocusedContainerColor = InputFieldBackground
                                    )
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Button(
                                        onClick = {
                                            focusManager.clearFocus()
                                            keyboardController?.hide()

                                            if (titleInput.isBlank()) {
                                                Toast.makeText(context, "Please enter a title or card name", Toast.LENGTH_SHORT).show()
                                                return@Button
                                            }

                                            val formattedBalance = if (cardTypeInput == "Credit/Debit") "$0.00" else {
                                                if (balanceInput.isBlank()) "$0.00" else {
                                                    if (balanceInput.startsWith("$")) balanceInput.trim() else "$${balanceInput.trim()}"
                                                }
                                            }

                                            val finalExpiry = if (cardTypeInput == "Credit/Debit") {
                                                expiryDateInput.trim().ifEmpty { "None" }
                                            } else if (cardTypeInput == "Gift Card") {
                                                if (isNoExpiry || expiryDateInput.isBlank()) "None" else expiryDateInput.trim()
                                            } else {
                                                expiryDateInput.trim().ifEmpty { "None" }
                                            }

                                            val newCard = FundCard(
                                                cardType = cardTypeInput,
                                                title = titleInput.trim(),
                                                balance = formattedBalance,
                                                expiryDate = finalExpiry,
                                                cardNumber = cardNumberInput.trim(),
                                                pinOrCvv = pinOrCvvInput.trim()
                                            )

                                            repository.addFundCard(newCard)

                                            if (selectedFolder != "All Cards") {
                                                val updatedMap = fileFolderMap.toMutableMap().apply { this[newCard.id] = selectedFolder }
                                                saveFoldersAndMap(folderList, updatedMap)
                                            }

                                            Toast.makeText(context, "Card saved successfully!", Toast.LENGTH_SHORT).show()

                                            // Reset inputs & close drawer
                                            titleInput = ""
                                            balanceInput = ""
                                            expiryDateInput = ""
                                            isNoExpiry = false
                                            cardNumberInput = ""
                                            pinOrCvvInput = ""
                                            showAddCardSection = false
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = DarkNavyText),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Add Funds", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Banner Toggle for "My Saved Cards & Funds"
                item(span = { GridItemSpan(6) }) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .shadow(elevation = 1.dp, shape = RoundedCornerShape(12.dp))
                            .clickable {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                showSavedCardsSection = !showSavedCardsSection
                            },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = LightMintHeader)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "My Saved Cards & Funds",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = DarkNavyText
                            )

                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(DarkNavyText, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (showSavedCardsSection) Icons.Default.ArrowDownward else Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Toggle Section",
                                    tint = LightMintHeader,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Saved Cards List & Folders Bar
                if (showSavedCardsSection) {
                    item(span = { GridItemSpan(6) }) {
                        Column(modifier = Modifier.fillMaxWidth()) {

                            // Folder Filter Horizontal Scroll
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { showCreateFolderDialog = true },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CreateNewFolder,
                                        contentDescription = "New Folder",
                                        tint = DarkNavyText,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    item {
                                        Surface(
                                            modifier = Modifier.clickable { selectedFolder = "All Cards" },
                                            shape = RoundedCornerShape(20.dp),
                                            color = if (selectedFolder == "All Cards") MagentaButton else SoftPurpleChip
                                        ) {
                                            Text(
                                                text = "All Cards",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                    items(folderList) { folderName ->
                                        FundFolderChipItem(
                                            name = folderName,
                                            isSelected = selectedFolder == folderName,
                                            onClick = { selectedFolder = folderName }
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Search Bar
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it.replace("\n", "").replace("\r", "") },
                                singleLine = true,
                                placeholder = { Text("Search for...", fontSize = 13.sp, color = DarkNavyText.copy(alpha = 0.4f)) },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Default.Search, contentDescription = "Search", tint = DarkNavyText.copy(alpha = 0.5f))
                                },
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp),
                                shape = RoundedCornerShape(22.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = DarkNavyText,
                                    unfocusedTextColor = DarkNavyText,
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedContainerColor = Color(0xFFF0F0F0),
                                    unfocusedContainerColor = Color(0xFFF0F0F0)
                                )
                            )

                            Spacer(modifier = Modifier.height(28.dp))

                            // Empty view matching screenshot
                            if (filteredCards.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 40.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "Press ",
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = DarkNavyText
                                        )

                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .background(MagentaButton, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Add",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        Text(
                                            text = " above to add funds.",
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = DarkNavyText
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    filteredCards.forEach { card ->
                                        FundCardRowItem(
                                            card = card,
                                            currentFolder = fileFolderMap[card.id],
                                            onMoveToFolder = {
                                                cardToMove = card
                                                showMoveFolderDialog = true
                                            },
                                            onEdit = { editingCard = card },
                                            onDelete = {
                                                repository.deleteFundCard(card.id)
                                                Toast.makeText(context, "Card deleted", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Exact Bottom Navigation Bar extracted from the messaging screen
@Composable
fun CustomBottomNavigationBar(onClose: () -> Unit = {}) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(SoftGreenHeader, shape = RoundedCornerShape(32.dp))
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            BottomNavItem(icon = Icons.Default.Home, label = "Home", isSelected = false)
            BottomNavItem(icon = Icons.Default.People, label = "Contacts", isSelected = false)

            // Spacer for floating center button
            Spacer(modifier = Modifier.width(48.dp))

            BottomNavItem(icon = Icons.Default.Call, label = "Call", isSelected = false)
            BottomNavItem(icon = Icons.Default.Person, label = "Profile", isSelected = false)
        }

        // Floating Center Button (X)
        FloatingActionButton(
            onClick = onClose,
            shape = CircleShape,
            containerColor = MagentaButton,
            contentColor = Color.White,
            modifier = Modifier
                .size(56.dp)
                .offset(y = (-12).dp)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close",
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun BottomNavItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .clickable { }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isSelected) MagentaButton else DarkNavyText,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = if (isSelected) MagentaButton else DarkNavyText
        )
    }
}

@Composable
private fun FundFolderChipItem(
    name: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) MagentaButton else SoftPurpleChip
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = name,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun FundCardRowItem(
    card: FundCard,
    currentFolder: String?,
    onMoveToFolder: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }
    var showCardNumber by remember { mutableStateOf(false) }
    var showPinOrCvv by remember { mutableStateOf(false) }

    fun copyToClipboard(label: String, textToCopy: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, textToCopy)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "$label copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = LightPurpleCard)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalance,
                            contentDescription = "Card",
                            tint = DarkNavyText,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = card.title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = DarkNavyText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${card.cardType}${if (!currentFolder.isNullOrEmpty()) " • $currentFolder" else ""}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = DarkNavyText.copy(alpha = 0.7f)
                        )
                    }
                }

                // Balance Badge (for Gift Card / Other) or Expiry (for Credit/Debit)
                Surface(
                    color = LightMintHeader,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (card.cardType == "Credit/Debit") "Exp: ${card.expiryDate}" else card.balance,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkNavyText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = DarkNavyText
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit Card Details") },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Move to Folder") },
                            onClick = {
                                menuExpanded = false
                                onMoveToFolder()
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = Color.Red) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                color = Color.White,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (card.cardType != "Credit/Debit" && card.expiryDate != "None" && card.expiryDate.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Expiry Date:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = DarkNavyText.copy(alpha = 0.7f)
                            )
                            Text(
                                text = card.expiryDate,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkNavyText
                            )
                        }
                    }

                    // Card Number Row
                    if (card.cardNumber.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Card Number:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = DarkNavyText.copy(alpha = 0.7f)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (showCardNumber) card.cardNumber else if (card.cardNumber.length > 4) "•••• •••• ${card.cardNumber.takeLast(4)}" else "••••",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkNavyText
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                IconButton(
                                    onClick = { showCardNumber = !showCardNumber },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = if (showCardNumber) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = "Toggle Card Number",
                                        tint = DarkNavyText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { copyToClipboard("Card Number", card.cardNumber) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Copy Card Number",
                                        tint = DarkNavyText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // PIN or CVV Row
                    if (card.pinOrCvv.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (card.cardType == "Credit/Debit") "CVV:" else "PIN:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = DarkNavyText.copy(alpha = 0.7f)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (showPinOrCvv) card.pinOrCvv else "•••",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkNavyText
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                IconButton(
                                    onClick = { showPinOrCvv = !showPinOrCvv },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = if (showPinOrCvv) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = "Toggle PIN/CVV",
                                        tint = DarkNavyText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { copyToClipboard(if (card.cardType == "Credit/Debit") "CVV" else "PIN", card.pinOrCvv) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Copy PIN/CVV",
                                        tint = DarkNavyText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 392, heightDp = 800)
@Composable
fun FundsScreenPreview() {
    MaterialTheme {
        FundsScreen()
    }
}