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
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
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
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleMint
import com.scampy_hippos.deals.ui.theme.Purple

private val LavenderHeader = Color(0xFFE2D5F8)
private val DarkPurple = Color(0xFF343063)
private val AccentPurple = Color(0xFFC9A8EE)
private val SoftPurple = Color(0xFFE5CEF7)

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
            title = { Text("Create New Folder", color = DarkPurple, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Enter folder name:", fontSize = 13.sp, color = DarkPurple.copy(alpha = 0.7f))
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
                    }
                ) { Text("Create") }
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
            title = { Text("Move Fund Card", color = DarkPurple, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Select a folder for this card:", fontSize = 13.sp, color = DarkPurple.copy(alpha = 0.7f))
                    Spacer(modifier = Modifier.height(12.dp))

                    if (folderList.isEmpty()) {
                        Text("No folders created yet. Tap '+ Folder' first.", fontSize = 12.sp, color = DarkPurple.copy(alpha = 0.5f))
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
            title = { Text("Edit Card", color = DarkPurple, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Type selector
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
                                tint = Navy,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("No Expiry Date (None)", fontSize = 12.sp, color = Navy)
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
                    }
                ) {
                    Text("Save Changes")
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // Header Bar matching other screens
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .shadow(elevation = 6.dp, shape = RoundedCornerShape(bottomEnd = 120.dp)),
                color = LavenderHeader,
                shape = RoundedCornerShape(bottomEnd = 120.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 20.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.Bottom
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

                    Spacer(modifier = Modifier.width(24.dp))

                    Text(
                        text = "Funds & Cards",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Navy
                    )
                }
            }

            // Scrollable Body
            LazyVerticalGrid(
                columns = GridCells.Fixed(6),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 90.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                // Add Card Form Card
                item(span = { GridItemSpan(6) }) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(elevation = 8.dp, shape = RoundedCornerShape(20.dp)),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = PaleMint)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalance,
                                    contentDescription = "Add Fund Card",
                                    modifier = Modifier.size(28.dp),
                                    tint = Navy
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Add New Card / Fund",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = Navy
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Card Type Dropdown Selector
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text("Card Type:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Navy)
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { cardTypeDropdownExpanded = true },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
                                    ) {
                                        Text(cardTypeInput, color = Navy, fontWeight = FontWeight.Bold)
                                    }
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
                                label = { Text(if (cardTypeInput == "Credit/Debit") "Card Name (e.g. Visa, Mastercard)" else "Title", color = Navy) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Navy,
                                    unfocusedTextColor = Navy,
                                    focusedLabelColor = Navy,
                                    unfocusedLabelColor = Navy.copy(alpha = 0.6f),
                                    focusedBorderColor = Navy,
                                    unfocusedBorderColor = Navy.copy(alpha = 0.4f),
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White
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
                                    label = { Text("Balance Amount (numbers only, e.g. 250.00)", color = Navy) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Decimal,
                                        imeAction = ImeAction.Next
                                    ),
                                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Navy,
                                        unfocusedTextColor = Navy,
                                        focusedLabelColor = Navy,
                                        unfocusedLabelColor = Navy.copy(alpha = 0.6f),
                                        focusedBorderColor = Navy,
                                        unfocusedBorderColor = Navy.copy(alpha = 0.4f),
                                        focusedContainerColor = Color.White,
                                        unfocusedContainerColor = Color.White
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
                                            tint = Navy,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("No Expiry Date (None)", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Navy)
                                    }

                                    if (!isNoExpiry) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        OutlinedTextField(
                                            value = expiryDateInput,
                                            onValueChange = { expiryDateInput = it.replace("\n", "").replace("\r", "") },
                                            label = { Text("Expiry Date (e.g. 12/26)", color = Navy) },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = Navy,
                                                unfocusedTextColor = Navy,
                                                focusedLabelColor = Navy,
                                                unfocusedLabelColor = Navy.copy(alpha = 0.6f),
                                                focusedBorderColor = Navy,
                                                unfocusedBorderColor = Navy.copy(alpha = 0.4f),
                                                focusedContainerColor = Color.White,
                                                unfocusedContainerColor = Color.White
                                            )
                                        )
                                    }
                                }
                            } else if (cardTypeInput == "Credit/Debit") {
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = expiryDateInput,
                                    onValueChange = { expiryDateInput = it.replace("\n", "").replace("\r", "") },
                                    label = { Text("Expiration Date (e.g. 12/26)", color = Navy) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Navy,
                                        unfocusedTextColor = Navy,
                                        focusedLabelColor = Navy,
                                        unfocusedLabelColor = Navy.copy(alpha = 0.6f),
                                        focusedBorderColor = Navy,
                                        unfocusedBorderColor = Navy.copy(alpha = 0.4f),
                                        focusedContainerColor = Color.White,
                                        unfocusedContainerColor = Color.White
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Card Number
                            OutlinedTextField(
                                value = cardNumberInput,
                                onValueChange = { cardNumberInput = it.replace("\n", "").replace("\r", "") },
                                label = { Text("Card Number", color = Navy) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Navy,
                                    unfocusedTextColor = Navy,
                                    focusedLabelColor = Navy,
                                    unfocusedLabelColor = Navy.copy(alpha = 0.6f),
                                    focusedBorderColor = Navy,
                                    unfocusedBorderColor = Navy.copy(alpha = 0.4f),
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White
                                )
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // PIN or CVV with visibility toggle
                            OutlinedTextField(
                                value = pinOrCvvInput,
                                onValueChange = { pinOrCvvInput = it.replace("\n", "").replace("\r", "") },
                                label = { Text(if (cardTypeInput == "Credit/Debit") "CVV" else "PIN", color = Navy) },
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
                                            tint = Navy
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Navy,
                                    unfocusedTextColor = Navy,
                                    focusedLabelColor = Navy,
                                    unfocusedLabelColor = Navy.copy(alpha = 0.6f),
                                    focusedBorderColor = Navy,
                                    unfocusedBorderColor = Navy.copy(alpha = 0.4f),
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White
                                )
                            )

                            Spacer(modifier = Modifier.height(16.dp))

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

                                    // Reset inputs
                                    titleInput = ""
                                    balanceInput = ""
                                    expiryDateInput = ""
                                    isNoExpiry = false
                                    cardNumberInput = ""
                                    pinOrCvvInput = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Navy),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Save,
                                    contentDescription = "Save Card",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Save Card to My App", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Banner Section Toggle
                item(span = { GridItemSpan(6) }) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .shadow(elevation = 6.dp, shape = RoundedCornerShape(16.dp))
                            .clickable {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                showSavedCardsSection = !showSavedCardsSection
                            },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = AccentPurple)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "My Saved Cards & Funds",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                color = Navy
                            )

                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(Navy, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Go",
                                    tint = AccentPurple,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .rotate(if (showSavedCardsSection) 90f else 0f)
                                )
                            }
                        }
                    }
                }

                // Saved Cards List
                if (showSavedCardsSection) {
                    item(span = { GridItemSpan(6) }) {
                        Column(modifier = Modifier.fillMaxWidth()) {

                            // Folder Filter Row Bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { showCreateFolderDialog = true },
                                    modifier = Modifier.height(36.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "New Folder",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Folder", fontSize = 12.sp)
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    item {
                                        Surface(
                                            modifier = Modifier.clickable { selectedFolder = "All Cards" },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selectedFolder == "All Cards") AccentPurple else SoftPurple.copy(alpha = 0.5f)
                                        ) {
                                            Text(
                                                text = "All Cards",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (selectedFolder == "All Cards") Color.White else Navy,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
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

                            Spacer(modifier = Modifier.height(6.dp))

                            // Search Bar
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it.replace("\n", "").replace("\r", "") },
                                singleLine = true,
                                placeholder = { Text("Search cards...", color = Navy.copy(alpha = 0.5f)) },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Default.Search, contentDescription = "Search", tint = Navy)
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
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Navy,
                                    unfocusedTextColor = Navy,
                                    focusedBorderColor = Navy,
                                    unfocusedBorderColor = Navy.copy(alpha = 0.3f),
                                    focusedContainerColor = Color(0xFFF8F8F8),
                                    unfocusedContainerColor = Color(0xFFF8F8F8)
                                )
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            if (filteredCards.isEmpty()) {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp)
                                        .shadow(elevation = 2.dp, shape = RoundedCornerShape(16.dp)),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AccountBalance,
                                            contentDescription = "No cards",
                                            modifier = Modifier.size(36.dp),
                                            tint = DarkPurple.copy(alpha = 0.4f)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "No cards or funds saved yet. Add one above!",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = DarkPurple.copy(alpha = 0.6f),
                                            textAlign = TextAlign.Center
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

        // Floating Quick Exit Button
        FloatingActionButton(
            onClick = onCoverBack,
            containerColor = Purple,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .size(56.dp)
                .shadow(elevation = 8.dp, shape = CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Back to Cover Page"
            )
        }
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
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) AccentPurple else SoftPurple.copy(alpha = 0.5f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isSelected) Icons.Default.Folder else Icons.Outlined.Folder,
                contentDescription = name,
                modifier = Modifier.size(16.dp),
                tint = if (isSelected) Color.White else Navy
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = name,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (isSelected) Color.White else Navy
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
            .shadow(elevation = 4.dp, shape = RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F7FD))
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
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SoftPurple),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalance,
                            contentDescription = "Card",
                            tint = DarkPurple,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = card.title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = Navy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${card.cardType}${if (!currentFolder.isNullOrEmpty()) " • $currentFolder" else ""}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DarkPurple
                        )
                    }
                }

                // Balance Badge (for Gift Card / Other) or Expiry (for Credit/Debit)
                Surface(
                    color = PaleMint,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Navy.copy(alpha = 0.2f))
                ) {
                    Text(
                        text = if (card.cardType == "Credit/Debit") "Exp: ${card.expiryDate}" else card.balance,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Navy,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = Navy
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
                border = BorderStroke(1.dp, Navy.copy(alpha = 0.12f)),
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
                                color = Navy.copy(alpha = 0.7f)
                            )
                            Text(
                                text = card.expiryDate,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkPurple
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
                                color = Navy.copy(alpha = 0.7f)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (showCardNumber) card.cardNumber else if (card.cardNumber.length > 4) "•••• •••• ${card.cardNumber.takeLast(4)}" else "••••",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Navy
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                IconButton(
                                    onClick = { showCardNumber = !showCardNumber },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = if (showCardNumber) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = "Toggle Card Number",
                                        tint = Navy,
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
                                        tint = Navy,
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
                                color = Navy.copy(alpha = 0.7f)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (showPinOrCvv) card.pinOrCvv else "•••",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Navy
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                IconButton(
                                    onClick = { showPinOrCvv = !showPinOrCvv },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = if (showPinOrCvv) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = "Toggle PIN/CVV",
                                        tint = Navy,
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
                                        tint = Navy,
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
