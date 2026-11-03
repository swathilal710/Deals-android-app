package com.scampy_hippos.deals.ui.coverapp

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.scampy_hippos.deals.R
import com.scampy_hippos.deals.data.model.CartItemEntity
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleLavenderCard
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.White
import com.scampy_hippos.deals.viewmodel.coverVM.ShoppingCartViewModel

// ============================================================================
// CART SCREEN ("Grocery List" on the home screen)
// Shows the local shopping cart (Room). Checkout is the hidden entrance to the
// safety app, so it stays clickable even when the cart is empty.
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
    onToggleItem: (CartItemEntity, Boolean) -> Unit = { _, _ -> },
    onDeleteItem: (CartItemEntity) -> Unit = {},
    onClearCart: () -> Unit = {}
) {
    val isEmpty = cartItems.isEmpty()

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
                onNotificationsClick = onNotificationsClick,
                onProfileClick = onProfileClick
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
                if (!isEmpty) {
                    TextButton(onClick = onClearCart) {
                        Text("Clear all", color = Purple, fontWeight = FontWeight.SemiBold)
                    }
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
                    text = "Your grocery list is empty!\nAdd ingredients from a recipe to fill it up.",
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
                            onCheckedChange = { checked -> onToggleItem(item, checked) },
                            onDelete = { onDeleteItem(item) }
                        )
                    }
                }
            }
        }

        // Checkout sits just above the bottom bar. Greyed out while the cart is empty, but always
        // clickable (hidden entrance).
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
}

// ============================================================================
// CART ITEM ROW
// ============================================================================

@Composable
private fun CartItemRow(
    item: CartItemEntity,
    onCheckedChange: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    Card(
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