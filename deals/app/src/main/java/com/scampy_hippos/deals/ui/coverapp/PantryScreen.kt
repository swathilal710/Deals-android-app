package com.scampy_hippos.deals.ui.coverapp

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SetMeal
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.scampy_hippos.deals.data.model.PantryCategory
import com.scampy_hippos.deals.data.model.PantryItemEntity
import com.scampy_hippos.deals.data.model.PantrySection
import com.scampy_hippos.deals.data.model.StapleChip
import com.scampy_hippos.deals.data.model.PantryUnits
import com.scampy_hippos.deals.data.model.amountText
import com.scampy_hippos.deals.data.model.pantrySections
import com.scampy_hippos.deals.ui.components.PantryAddButton
import com.scampy_hippos.deals.ui.theme.Lavender
import com.scampy_hippos.deals.ui.theme.LightPurple
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.White
import kotlinx.coroutines.delay
import com.scampy_hippos.deals.viewmodel.coverVM.PantryViewModel

// ============================================================================
// PANTRY SCREEN
// Food the user has at home (Room, device only), in sections (Dairy & Eggs, Fruit & Veg...).
// Each section has a few staples to tap on and off; anything else is typed in with +.
// Tapping an item edits its amount and unit. Items are filed into sections by name.
// ============================================================================

@Composable
fun PantryScreen(
    onHomeClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onRecipesClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onTutorialClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    pantryViewModel: PantryViewModel? =
        if (LocalInspectionMode.current) null else hiltViewModel()
) {
    val pantryItems by pantryViewModel?.pantryItems?.collectAsState()
        ?: remember { mutableStateOf(emptyList<PantryItemEntity>()) }

    PantryScreenContent(
        pantryItems = pantryItems,
        onHomeClick = onHomeClick,
        onSearchClick = onSearchClick,
        onRecipesClick = onRecipesClick,
        onProfileClick = onProfileClick,
        onTutorialClick = onTutorialClick,
        onNotificationsClick = onNotificationsClick,
        onAddItem = { name, quantity, unit ->
            pantryViewModel?.addNewIngredient(PantryItemEntity(ingredientName = name, quantity = quantity, unit = unit))
        },
        onAddStaple = { name -> pantryViewModel?.addStaple(name) },
        onRemoveItems = { items -> pantryViewModel?.removeItems(items) },
        onRestoreItems = { items -> pantryViewModel?.restore(items) },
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
    onRecipesClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onTutorialClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onAddItem: (name: String, quantity: String, unit: String) -> Unit = { _, _, _ -> },
    onAddStaple: (String) -> Unit = {},
    onRemoveItems: (List<PantryItemEntity>) -> Unit = {},
    onRestoreItems: (List<PantryItemEntity>) -> Unit = {},
    onEditItem: (PantryItemEntity) -> Unit = {},
    onDeleteItem: (PantryItemEntity) -> Unit = {},
    onClearPantry: () -> Unit = {}
) {
    var editingItem by remember { mutableStateOf<PantryItemEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val sections = remember(pantryItems, searchQuery) { pantrySections(pantryItems, searchQuery) }
    // Every section starts open; the user can fold them away
    val collapsed = remember { mutableStateMapOf<PantryCategory, Boolean>() }
    // A staple tapped off - kept briefly so it can be undone
    var lastRemoved by remember { mutableStateOf<Pair<String, List<PantryItemEntity>>?>(null) }

    LaunchedEffect(lastRemoved) {
        if (lastRemoved != null) {
            delay(UNDO_MILLIS)
            lastRemoved = null
        }
    }

    val toggleStaple: (StapleChip) -> Unit = { chip ->
        if (chip.isOn) {
            onRemoveItems(chip.matchingItems)
            lastRemoved = chip.name to chip.matchingItems
        } else {
            onAddStaple(chip.name)
        }
    }

    // No Scaffold here: Scaffold's bottomBar slot paints its containerColor behind the bar's
    // transparent gutters (a solid white backing), and reserves fixed space instead of letting
    // content scroll underneath. PantryBottomNavigationBar is overlaid directly instead, so it
    // stays a sticky green pill with nothing behind it, matching FundsScreen's pattern.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .background(Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            CoverTopAppBarRow(
                onTutorialClick = onTutorialClick,
                onNotificationsClick = onNotificationsClick
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "My Pantry",
                color = Navy,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Search + Add Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Do I have...", color = Navy.copy(alpha = 0.5f)) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = "Search pantry", tint = Navy, modifier = Modifier.size(22.dp))
                    },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .shadow(4.dp, RoundedCornerShape(18.dp)),
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color(0xFFF8F8F8),
                        unfocusedContainerColor = Color(0xFFF8F8F8)
                    )
                )

                PantryAddButton(onClick = { showAddDialog = true })
            }

            if (sections.isEmpty()) {
                // Only when a search matches nothing - otherwise the staples are always there to tap
                Spacer(modifier = Modifier.weight(0.4f))

                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .background(Lavender.copy(alpha = 0.35f), CircleShape)
                        .align(Alignment.CenterHorizontally),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Kitchen, contentDescription = null, tint = Purple, modifier = Modifier.size(64.dp))
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "No \"${searchQuery.trim()}\" in your pantry.\nTap + to add it.",
                    color = Navy,
                    fontSize = 19.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                )

                Spacer(modifier = Modifier.weight(0.5f))
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 100.dp)
                ) {
                    if (pantryItems.isEmpty()) {
                        item {
                            Text(
                                text = "Tap what you have at home, or + to add something else.",
                                color = Navy.copy(alpha = 0.75f),
                                fontSize = 14.sp,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }

                    sections.forEach { section ->
                        // A search shows everything it found, whatever was folded away
                        val isOpen = searchQuery.isNotBlank() || collapsed[section.category] != true
                        item(key = "header_${section.category.name}") {
                            PantryCategoryHeader(
                                section = section,
                                expanded = isOpen,
                                onToggle = { collapsed[section.category] = isOpen }
                            )
                        }
                        if (isOpen) {
                            if (section.chips.isNotEmpty()) {
                                item(key = "chips_${section.category.name}") {
                                    StapleChips(chips = section.chips, onToggle = toggleStaple)
                                }
                            }
                            items(section.items, key = { it.id }) { item ->
                                PantryItemRow(
                                    item = item,
                                    icon = section.category.icon(),
                                    onEdit = { editingItem = item }
                                )
                            }
                        }
                    }
                }
            }
        }

        lastRemoved?.let { (name, removed) ->
            UndoBar(
                text = "Removed $name",
                onUndo = {
                    onRestoreItems(removed)
                    lastRemoved = null
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = 96.dp)
            )
        }

        // Sticky floating nav bar - overlays the scrollable content instead of docking in a
        // Scaffold slot. Pantry is highlighted since that's where the user is.
        CoverBottomBar(
            selectedTab = CoverTab.PANTRY,
            onHomeClick = onHomeClick,
            onSearchClick = onSearchClick,
            onRecipesClick = onRecipesClick,
            onPantryClick = {},
            onProfileClick = onProfileClick,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (showAddDialog) {
        AddPantryItemDialog(
            onAdd = { name, quantity, unit -> onAddItem(name, quantity, unit) },
            onDismiss = { showAddDialog = false }
        )
    }

    editingItem?.let { item ->
        EditPantryItemDialog(
            item = item,
            onSave = { updated ->
                onEditItem(updated)
                editingItem = null
            },
            onDelete = {
                onDeleteItem(item)
                editingItem = null
            },
            onDismiss = { editingItem = null }
        )
    }
}

// ============================================================================
// SECTIONS: header, staple chips, undo
// ============================================================================

private const val UNDO_MILLIS = 4_000L

private fun PantryCategory.icon(): ImageVector = when (this) {
    PantryCategory.DAIRY -> Icons.Default.LocalDrink
    PantryCategory.PRODUCE -> Icons.Default.Eco
    PantryCategory.GRAINS -> Icons.Default.Grain
    PantryCategory.PROTEIN -> Icons.Default.SetMeal
    PantryCategory.STAPLES -> Icons.Default.Kitchen
    PantryCategory.OTHER -> Icons.Default.MoreHoriz
}

@Composable
private fun PantryCategoryHeader(
    section: PantrySection,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val count = section.items.size
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.clickable(onClick = onToggle),
                shape = RoundedCornerShape(16.dp),
                color = LightPurple
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(section.category.icon(), contentDescription = null, tint = Navy, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (count > 0) "${section.category.label} ($count)" else section.category.label,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Navy
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        // Closed = ">", open = "V"
                        imageVector = if (expanded) Icons.Default.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = if (expanded) "Hide ${section.category.label}" else "Show ${section.category.label}",
                        tint = Navy,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        HorizontalDivider(color = Color(0xFFEDEDED))
    }
}

/** Tap a staple to add it, tap again to remove it straight away. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StapleChips(chips: List<StapleChip>, onToggle: (StapleChip) -> Unit) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        chips.forEach { chip ->
            FilterChip(
                selected = chip.isOn,
                onClick = { onToggle(chip) },
                label = { Text(chip.name, fontSize = 13.sp) },
                leadingIcon = if (chip.isOn) {
                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                } else null,
                shape = RoundedCornerShape(16.dp),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = White,
                    labelColor = Navy,
                    selectedContainerColor = Purple,
                    selectedLabelColor = White,
                    selectedLeadingIconColor = White
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = chip.isOn,
                    borderColor = Lavender,
                    selectedBorderColor = Purple
                )
            )
        }
    }
}

@Composable
private fun UndoBar(text: String, onUndo: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Navy,
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = text, color = White, fontSize = 14.sp, modifier = Modifier.weight(1f))
            TextButton(onClick = onUndo) {
                Text("Undo", color = LightPurple, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ============================================================================
// ADD ITEM DIALOG
// ============================================================================

@Composable
private fun AddPantryItemDialog(
    onAdd: (name: String, quantity: String, unit: String) -> Unit,
    onDismiss: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val quantityFocus = remember { FocusRequester() }
    var name by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf(PantryUnits.NONE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add pantry item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item") },
                    placeholder = { Text("e.g. Eggs") },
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
                    onDone = { focusManager.clearFocus() },
                    quantityModifier = Modifier.focusRequester(quantityFocus)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank()) {
                        onAdd(name.trim(), quantity.trim(), unit)
                        onDismiss()
                    }
                },
                enabled = name.isNotBlank()
            ) { Text("Add", color = if (name.isNotBlank()) Purple else Color.Gray) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Navy) }
        }
    )
}

// ============================================================================
// AMOUNT + UNIT FIELDS (shared by the add and edit dialogs, and the Grocery List's add dialog)
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PantryAmountFields(
    quantity: String,
    onQuantityChange: (String) -> Unit,
    unit: String,
    onUnitChange: (String) -> Unit,
    onDone: () -> Unit = {},
    quantityModifier: Modifier = Modifier
) {
    var unitMenuExpanded by remember { mutableStateOf(false) }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = quantity,
            onValueChange = onQuantityChange,
            label = { Text("Amount") },
            placeholder = { Text("e.g. 2") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = quantityModifier.weight(1f)
        )

        ExposedDropdownMenuBox(
            expanded = unitMenuExpanded,
            onExpandedChange = { unitMenuExpanded = it },
            modifier = Modifier.weight(1f)
        ) {
            OutlinedTextField(
                value = PantryUnits.label(unit),
                onValueChange = {},
                readOnly = true,
                label = { Text("Unit") },
                singleLine = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitMenuExpanded) },
                modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
            )
            ExposedDropdownMenu(
                expanded = unitMenuExpanded,
                onDismissRequest = { unitMenuExpanded = false }
            ) {
                PantryUnits.all.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(PantryUnits.label(option)) },
                        onClick = {
                            onUnitChange(option)
                            unitMenuExpanded = false
                        }
                    )
                }
            }
        }
    }
}

// ============================================================================
// PANTRY ITEM ROW + EDIT DIALOG
// ============================================================================

@Composable
private fun PantryItemRow(
    item: PantryItemEntity,
    icon: ImageVector,
    onEdit: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(Lavender.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Purple, modifier = Modifier.size(22.dp))
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.ingredientName,
                color = Navy,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            val amount = item.amountText()
            if (amount.isNotBlank()) {
                Text(text = amount, color = Navy.copy(alpha = 0.7f), fontSize = 13.sp)
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Edit ${item.ingredientName}",
            tint = Navy.copy(alpha = 0.5f)
        )
    }
}

@Composable
private fun EditPantryItemDialog(
    item: PantryItemEntity,
    onSave: (PantryItemEntity) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    // Items saved before units existed ("2 lbs") open as "2" + "lb" where the unit is recognised
    val initialAmount = remember(item.id) {
        if (item.unit.isBlank()) PantryUnits.splitAmount(item.quantity) else item.quantity to item.unit
    }
    var name by remember(item.id) { mutableStateOf(item.ingredientName) }
    var quantity by remember(item.id) { mutableStateOf(initialAmount.first) }
    var unit by remember(item.id) { mutableStateOf(initialAmount.second) }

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
                PantryAmountFields(
                    quantity = quantity,
                    onQuantityChange = { quantity = it },
                    unit = unit,
                    onUnitChange = { unit = it }
                )
                TextButton(onClick = onDelete) {
                    Text("Delete item", color = Color(0xFFD32F2F))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(item.copy(ingredientName = name.trim(), quantity = quantity.trim(), unit = unit)) },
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
            PantryItemEntity(id = 2, ingredientName = "Rice", quantity = "2", unit = "lb"),
            PantryItemEntity(id = 3, ingredientName = "Olive oil", quantity = ""),
            PantryItemEntity(id = 4, ingredientName = "Cheddar", quantity = "200", unit = "g"),
            PantryItemEntity(id = 5, ingredientName = "Maple syrup", quantity = "")
        )
    )
}
