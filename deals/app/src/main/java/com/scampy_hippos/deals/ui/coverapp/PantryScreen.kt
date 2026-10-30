package com.scampy_hippos.deals.ui.coverapp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.scampy_hippos.deals.data.model.PantryItemEntity
import com.scampy_hippos.deals.ui.theme.Lavender
import com.scampy_hippos.deals.ui.theme.MintBackground
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.White
import com.scampy_hippos.deals.viewmodel.coverVM.PantryViewModel

// ============================================================================
// PANTRY SCREEN
// Food the user has at home (Room, device only). Same layout as the cart:
// add an item with an optional amount, edit or remove it, or clear the lot.
// ============================================================================

@Composable
fun PantryScreen(
    onHomeClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onCartClick: () -> Unit = {},
    onFavoritesClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onTutorialClick: () -> Unit = {},
    pantryViewModel: PantryViewModel? =
        if (LocalInspectionMode.current) null else hiltViewModel()
) {
    val pantryItems by pantryViewModel?.pantryItems?.collectAsState()
        ?: remember { mutableStateOf(emptyList<PantryItemEntity>()) }

    PantryScreenContent(
        pantryItems = pantryItems,
        onHomeClick = onHomeClick,
        onSearchClick = onSearchClick,
        onCartClick = onCartClick,
        onFavoritesClick = onFavoritesClick,
        onProfileClick = onProfileClick,
        onTutorialClick = onTutorialClick,
        onAddItem = { name, quantity ->
            pantryViewModel?.addNewIngredient(PantryItemEntity(ingredientName = name, quantity = quantity))
        },
        onEditItem = { item -> pantryViewModel?.adjustStockQuantity(item) },
        onDeleteItem = { item -> pantryViewModel?.deleteFromPantry(item) },
        onClearPantry = { pantryViewModel?.clearAllInventory() }
    )
}

@Composable
fun PantryScreenContent(
    pantryItems: List<PantryItemEntity>,
    onHomeClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onCartClick: () -> Unit = {},
    onFavoritesClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onTutorialClick: () -> Unit = {},
    onAddItem: (name: String, quantity: String) -> Unit = { _, _ -> },
    onEditItem: (PantryItemEntity) -> Unit = {},
    onDeleteItem: (PantryItemEntity) -> Unit = {},
    onClearPantry: () -> Unit = {}
) {
    var editingItem by remember { mutableStateOf<PantryItemEntity?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.White,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            CartDealsBottomBar(
                onHomeClick = onHomeClick,
                onSearchClick = onSearchClick,
                onCartClick = onCartClick,
                onFavoritesClick = onFavoritesClick,
                onProfileClick = onProfileClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            CartTopAppBarRow(
                onTutorialClick = onTutorialClick,
                onProfileClick = onProfileClick
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (pantryItems.isEmpty()) "My Pantry" else "My Pantry (${pantryItems.size})",
                    color = Navy,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                if (pantryItems.isNotEmpty()) {
                    TextButton(onClick = { confirmClear = true }) {
                        Text("Clear all", color = Purple, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            AddPantryItemRow(onAdd = onAddItem)

            if (pantryItems.isEmpty()) {
                Spacer(modifier = Modifier.weight(0.4f))

                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .background(Lavender.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Kitchen, contentDescription = null, tint = Purple, modifier = Modifier.size(64.dp))
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Your pantry is empty!\nAdd the food you have at home to keep track of it.",
                    color = Navy,
                    fontSize = 19.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )

                Spacer(modifier = Modifier.weight(0.5f))
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp)
                ) {
                    items(pantryItems, key = { it.id }) { item ->
                        PantryItemRow(
                            item = item,
                            onEdit = { editingItem = item },
                            onDelete = { onDeleteItem(item) }
                        )
                    }
                }
            }
        }
    }

    editingItem?.let { item ->
        EditPantryItemDialog(
            item = item,
            onSave = { updated ->
                onEditItem(updated)
                editingItem = null
            },
            onDismiss = { editingItem = null }
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear your pantry?") },
            text = { Text("This removes every item from your pantry.") },
            confirmButton = {
                TextButton(onClick = {
                    onClearPantry()
                    confirmClear = false
                }) { Text("Clear all", color = Purple) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel", color = Navy) }
            }
        )
    }
}

// ============================================================================
// ADD ITEM ROW
// ============================================================================

@Composable
private fun AddPantryItemRow(onAdd: (name: String, quantity: String) -> Unit) {
    val focusManager = LocalFocusManager.current
    val nameFocus = remember { FocusRequester() }
    val quantityFocus = remember { FocusRequester() }
    var name by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }

    fun add() {
        if (name.isBlank()) return
        onAdd(name.trim(), quantity.trim())
        name = ""
        quantity = ""
        // Ready for the next item
        nameFocus.requestFocus()
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PantryTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = "Add an item",
            imeAction = ImeAction.Next,
            onImeAction = { quantityFocus.requestFocus() },
            modifier = Modifier
                .weight(1f)
                .focusRequester(nameFocus)
        )
        PantryTextField(
            value = quantity,
            onValueChange = { quantity = it },
            placeholder = "Amount",
            imeAction = ImeAction.Done,
            onImeAction = {
                if (name.isBlank()) focusManager.clearFocus() else add()
            },
            modifier = Modifier
                .width(100.dp)
                .focusRequester(quantityFocus)
        )
        IconButton(
            onClick = { add() },
            enabled = name.isNotBlank(),
            modifier = Modifier
                .size(48.dp)
                .shadow(8.dp, CircleShape)
                .background(if (name.isNotBlank()) Purple else Color(0xFFE0E0E0), CircleShape)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add to pantry", tint = White)
        }
    }
}

@Composable
private fun PantryTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    imeAction: ImeAction,
    onImeAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = Navy.copy(alpha = 0.5f)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(onAny = { onImeAction() }),
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color.Transparent,
            unfocusedBorderColor = Color.Transparent,
            focusedContainerColor = Color(0xFFF8F8F8),
            unfocusedContainerColor = Color(0xFFF8F8F8)
        ),
        modifier = modifier
            .height(54.dp)
            .shadow(4.dp, RoundedCornerShape(18.dp))
    )
}

// ============================================================================
// PANTRY ITEM ROW + EDIT DIALOG
// ============================================================================

@Composable
private fun PantryItemRow(
    item: PantryItemEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        onClick = onEdit,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MintBackground.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.ingredientName,
                    color = Navy,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (item.quantity.isNotBlank()) {
                    Text(text = item.quantity, color = Navy.copy(alpha = 0.7f), fontSize = 13.sp)
                }
            }

            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Edit ${item.ingredientName}", tint = Navy)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove ${item.ingredientName}", tint = Navy)
            }
        }
    }
}

@Composable
private fun EditPantryItemDialog(
    item: PantryItemEntity,
    onSave: (PantryItemEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(item.id) { mutableStateOf(item.ingredientName) }
    var quantity by remember(item.id) { mutableStateOf(item.quantity) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )
                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = { Text("Amount") },
                    placeholder = { Text("e.g. 2 lbs, 3 cans") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(item.copy(ingredientName = name.trim(), quantity = quantity.trim())) },
                enabled = name.isNotBlank()
            ) { Text("Save", color = if (name.isNotBlank()) Purple else Color.Gray) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Navy) }
        }
    )
}

// ============================================================================
// PREVIEW
// ============================================================================

@Preview(showBackground = true)
@Composable
fun PantryScreenPreview() {
    PantryScreen()
}

@Preview(showBackground = true, name = "Pantry With Items")
@Composable
fun PantryScreenWithItemsPreview() {
    PantryScreenContent(
        pantryItems = listOf(
            PantryItemEntity(id = 1, ingredientName = "Eggs", quantity = "6"),
            PantryItemEntity(id = 2, ingredientName = "Rice", quantity = "2 lbs"),
            PantryItemEntity(id = 3, ingredientName = "Olive oil", quantity = "")
        )
    )
}
