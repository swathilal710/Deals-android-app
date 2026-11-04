package com.scampy_hippos.deals.ui.coverapp

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.scampy_hippos.deals.R
import com.scampy_hippos.deals.data.model.CartItemEntity
import com.scampy_hippos.deals.data.model.PantryUnits
import com.scampy_hippos.deals.data.model.formatAmount
import com.scampy_hippos.deals.ui.components.PantryAddButton
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleLavenderCard
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.White
import com.scampy_hippos.deals.viewmodel.coverVM.ShoppingCartViewModel

// ============================================================================
// CART SCREEN ("Grocery List" on the home screen)
// Shows the local shopping cart (Room). Items come from a recipe's "Add to grocery list", or are
// typed in with +. Checkout only says "coming soon" - the safety app's
// entrance is the code in Search (see data/SecureEntrance.kt).
// ============================================================================

@Composable
fun CartScreen(
    onHomeClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onRecipesClick: () -> Unit = {},
    onPantryClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onTutorialClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onCheckoutClick: () -> Unit = {},
    cartViewModel: ShoppingCartViewModel? =
        if (LocalInspectionMode.current) null else hiltViewModel()
) {
    val cartItems by cartViewModel?.activeCartItems?.collectAsState()
        ?: remember { mutableStateOf(emptyList<CartItemEntity>()) }

    CartScreenContent(
        cartItems = cartItems,
        onHomeClick = onHomeClick,
        onSearchClick = onSearchClick,
        onRecipesClick = onRecipesClick,
        onPantryClick = onPantryClick,
        onProfileClick = onProfileClick,
        onTutorialClick = onTutorialClick,
        onNotificationsClick = onNotificationsClick,
        onCheckoutClick = onCheckoutClick,
        onAddItem = { name, quantity, unit ->
            cartViewModel?.addManualItem(
                CartItemEntity(ingredientName = name, measure = formatAmount(quantity, unit), sourceMealTitle = "")
            )
        },
        onChangeAmount = { item, quantity, unit -> cartViewModel?.changeAmount(item, formatAmount(quantity, unit)) },
        onToggleItem = { item, checked -> cartViewModel?.toggleCheckmark(item, checked) },
        onDeleteItem = { item -> cartViewModel?.deleteItem(item) },
        onClearCart = { cartViewModel?.wipeWholeCart() }
    )
}

@Composable
fun CartScreenContent(
    cartItems: List<CartItemEntity>,
    onHomeClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onRecipesClick: () -> Unit = {},
    onPantryClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onTutorialClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onCheckoutClick: () -> Unit = {},
    onAddItem: (name: String, quantity: String, unit: String) -> Unit = { _, _, _ -> },
    onChangeAmount: (CartItemEntity, quantity: String, unit: String) -> Unit = { _, _, _ -> },
    onToggleItem: (CartItemEntity, Boolean) -> Unit = { _, _ -> },
    onDeleteItem: (CartItemEntity) -> Unit = {},
    onClearCart: () -> Unit = {}
) {
    val isEmpty = cartItems.isEmpty()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<CartItemEntity?>(null) }

    // No Scaffold: the green bottom bar floats over the content, like the other cover screens
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .background(Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CoverTopAppBarRow(
                onTutorialClick = onTutorialClick,
                onNotificationsClick = onNotificationsClick
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEmpty) "Grocery List" else "Grocery List (${cartItems.size})",
                    color = Navy,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isEmpty) {
                        TextButton(onClick = onClearCart) {
                            Text("Clear all", color = Purple, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    PantryAddButton(onClick = { showAddDialog = true })
                }
            }

            if (isEmpty) {
                Spacer(modifier = Modifier.weight(0.4f))

                Image(
                    painter = painterResource(id = R.drawable.emptyshoppingcart),
                    contentDescription = "Empty grocery list",
                    modifier = Modifier.size(120.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Your grocery list is empty!\nAdd ingredients from a recipe, or tap + to add your own.",
                    color = Navy,
                    fontSize = 19.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )

                Spacer(modifier = Modifier.weight(0.6f))
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    // Room for the Checkout button and the floating bottom bar below the last row
                    contentPadding = PaddingValues(top = 8.dp, bottom = 160.dp)
                ) {
                    items(cartItems, key = { it.id }) { item ->
                        CartItemRow(
                            item = item,
                            onClick = { editingItem = item },
                            onCheckedChange = { checked -> onToggleItem(item, checked) },
                            onDelete = { onDeleteItem(item) }
                        )
                    }
                }
            }
        }

        // Checkout sits just above the bottom bar. Greyed out while the cart is empty, but still
        // clickable.
        Button(
            onClick = onCheckoutClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isEmpty) Color(0xFFE0E0E0) else Purple,
                contentColor = if (isEmpty) Color(0xFF9E9E9E) else White
            ),
            shape = RoundedCornerShape(16.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 100.dp)
                .height(46.dp)
        ) {
            Text(text = "Checkout", fontSize = 15.sp)
        }

        CoverBottomBar(
            selectedTab = CoverTab.NONE,
            onHomeClick = onHomeClick,
            onSearchClick = onSearchClick,
            onRecipesClick = onRecipesClick,
            onPantryClick = onPantryClick,
            onProfileClick = onProfileClick,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (showAddDialog) {
        AddGroceryItemDialog(onAdd = onAddItem, onDismiss = { showAddDialog = false })
    }

    editingItem?.let { item ->
        EditGroceryAmountDialog(
            item = item,
            onSave = { quantity, unit ->
                onChangeAmount(item, quantity, unit)
                editingItem = null
            },
            onDismiss = { editingItem = null }
        )
    }
}

// ============================================================================
// ADD ITEM DIALOG (same item / amount / unit fields as the pantry's)
// ============================================================================

@Composable
private fun AddGroceryItemDialog(
    onAdd: (name: String, quantity: String, unit: String) -> Unit,
    onDismiss: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val quantityFocus = remember { FocusRequester() }
    var name by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf(PantryUnits.NONE) }

    val add = {
        if (name.isNotBlank()) {
            onAdd(name.trim(), quantity.trim(), unit)
            onDismiss()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to grocery list") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item") },
                    placeholder = { Text("e.g. Milk") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(onNext = { quantityFocus.requestFocus() })
                )
                PantryAmountFields(
                    quantity = quantity,
                    onQuantityChange = { quantity = it },
                    unit = unit,
                    onUnitChange = { unit = it },
                    onDone = {
                        focusManager.clearFocus()
                        add()
                    },
                    quantityModifier = Modifier.focusRequester(quantityFocus)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = add, enabled = name.isNotBlank()) {
                Text("Add", color = if (name.isNotBlank()) Purple else Color.Gray)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Navy) }
        }
    )
}

/**
 * Tap-to-edit: just the amount and unit. A recipe's amount ("3/4 cup", "2 Pounds") opens split
 * into the two fields when the unit is one we know; anything else ("a pinch") stays in Amount.
 */
@Composable
private fun EditGroceryAmountDialog(
    item: CartItemEntity,
    onSave: (quantity: String, unit: String) -> Unit,
    onDismiss: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val initial = remember(item.id) { PantryUnits.splitAmount(item.measure) }
    var quantity by remember(item.id) { mutableStateOf(initial.first) }
    var unit by remember(item.id) { mutableStateOf(initial.second) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(item.ingredientName) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (item.sourceMealTitle.isNotBlank()) {
                    Text("From ${item.sourceMealTitle}", color = Navy.copy(alpha = 0.7f), fontSize = 13.sp)
                }
                PantryAmountFields(
                    quantity = quantity,
                    onQuantityChange = { quantity = it },
                    unit = unit,
                    onUnitChange = { unit = it },
                    onDone = {
                        focusManager.clearFocus()
                        onSave(quantity.trim(), unit)
                    }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(quantity.trim(), unit) }) { Text("Save", color = Purple) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Navy) }
        }
    )
}

// ============================================================================
// CART ITEM ROW
// ============================================================================

@Composable
private fun CartItemRow(
    item: CartItemEntity,
    onClick: () -> Unit,
    onCheckedChange: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    // Tapping the row edits the amount; the checkbox and bin keep their own taps
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PaleLavenderCard),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = item.isChecked,
                onCheckedChange = onCheckedChange,
                colors = CheckboxDefaults.colors(checkedColor = Purple, uncheckedColor = Navy)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.ingredientName,
                    color = Navy,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (item.isChecked) TextDecoration.LineThrough else null
                )
                val details = listOf(item.measure, item.sourceMealTitle).filter { it.isNotBlank() }
                if (details.isNotEmpty()) {
                    Text(
                        text = details.joinToString(" · "),
                        color = Navy.copy(alpha = 0.7f),
                        fontSize = 13.sp
                    )
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Remove ${item.ingredientName}",
                    tint = Navy
                )
            }
        }
    }
}

// ============================================================================
// PREVIEW
// ============================================================================

@Preview(showBackground = true)
@Composable
fun CartScreenPreview() {
    CartScreen()
}

@Preview(showBackground = true, name = "Cart With Items")
@Composable
fun CartScreenWithItemsPreview() {
    CartScreenContent(
        cartItems = listOf(
            CartItemEntity(id = 1, ingredientName = "Chicken Breast", measure = "2 lbs", sourceMealTitle = "Chicken Stir Fry"),
            CartItemEntity(id = 2, ingredientName = "Soy Sauce", measure = "3 tbsp", sourceMealTitle = "Chicken Stir Fry", isChecked = true),
            CartItemEntity(id = 3, ingredientName = "Milk", measure = "", sourceMealTitle = "")
        )
    )
}