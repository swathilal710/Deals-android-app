package com.scampy_hippos.deals.ui.coverapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontWeight.Companion.Bold
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scampy_hippos.deals.R
import com.scampy_hippos.deals.ui.components.PantryBottomNavigationBar
import com.scampy_hippos.deals.ui.components.PantryMenuButton
import com.scampy_hippos.deals.ui.components.PantryNotificationsButton
import com.scampy_hippos.deals.ui.theme.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import com.scampy_hippos.deals.data.model.PantryItemEntity
import com.scampy_hippos.deals.data.model.amountText
import com.scampy_hippos.deals.data.repository.RecipeRepository
import com.scampy_hippos.deals.viewmodel.coverVM.PantryViewModel
import com.scampy_hippos.deals.viewmodel.coverVM.RecipeSuggestionsViewModel
import com.scampy_hippos.deals.data.model.FavoriteRecipeEntity
import com.scampy_hippos.deals.data.model.MealType
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import coil.compose.AsyncImage
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.White
                ) {
                    CoverHomeScreen()
                }
            }
        }
    }
}

// The cover app's home screen (recipe finder). Grocery List opens the cart, whose Checkout is one of
// the hidden entrances to the safety app - as is Profile / Account.
@Composable
fun CoverHomeScreen(
    onSearchClick: () -> Unit = {},
    onSearch: (String) -> Unit = {},
    onRecipesClick: () -> Unit = {},
    onPantryClick: () -> Unit = {},
    onGroceryListClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onTutorialClick: () -> Unit = {},
    onSuggestedRecipeClick: (FavoriteRecipeEntity) -> Unit = {},
    pantryViewModel: PantryViewModel? =
        if (LocalInspectionMode.current) null else hiltViewModel(),
    suggestionsViewModel: RecipeSuggestionsViewModel? =
        if (LocalInspectionMode.current) null else hiltViewModel()
) {
    // The same pantry the Pantry screen edits, so this card updates as items are added or removed
    val pantryItems by pantryViewModel?.pantryItems?.collectAsState()
        ?: remember { mutableStateOf(emptyList<PantryItemEntity>()) }
    // "You can make..." - recipes using what's in the pantry
    val suggestedRecipes by suggestionsViewModel?.suggestions?.collectAsState()
        ?: remember { mutableStateOf(emptyList<FavoriteRecipeEntity>()) }

    // No Scaffold here: Scaffold's bottomBar slot paints its containerColor behind the bar's
    // transparent gutters (a solid white backing), and reserves fixed space instead of letting
    // content scroll underneath. PantryBottomNavigationBar is overlaid directly instead, so it
    // stays a sticky green pill with nothing behind it, matching PantryScreen.kt/FundsScreen.kt.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .background(Color.White)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize()
        ) {
            // Top Bar Row (Menu & Notifications only, padded)
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    TopAppBarRow(
                        onTutorialClick = onTutorialClick,
                        onProfileClick = onProfileClick
                    )
                }
            }

            // Search Bar (padded)
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SearchBar(onSearch = onSearch)
                }
            }

            // Banner Card (Hippo & Recipe Finder) - Full Width Edge-to-Edge. Only a small gap
            // before it (per the Figma reference), not the normal 16dp section spacing.
            // The outer box must be as tall as the (oversized) hippo image itself: LazyColumn
            // clips each item to its own measured bounds, so anything taller than this Box would
            // just get silently cut off rather than visually overflowing above the green banner.
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .align(Alignment.BottomStart)
                            .background(SoftGreenHeader)
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(160.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Your #1\nrecipe\nfinder!",
                                fontSize = 26.sp,
                                fontWeight = Bold,
                                color = Navy,
                                lineHeight = 32.sp
                            )
                        }
                    }

                    // Hippo mascot illustration - already cropped at the bottom in the asset.
                    // ContentScale.Fit centers content within the Image's box by default, so
                    // alignment = BottomCenter is required too, or the hippo floats with a gap
                    // below it instead of actually touching the green banner's bottom edge.
                    Image(
                        painter = painterResource(id = R.drawable.hippo_glasses_cropped),
                        contentDescription = "Hippo mascot",
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.BottomCenter,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 30.dp)
                            .size(220.dp)
                    )
                }
            }

            // Horizontally Scrollable Meal Type Filter Buttons (Breakfast, Lunch, Dinner, Dessert)
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Each opens Search for that meal type (see MealType)
                    MealType.entries.forEach { type ->
                        MealButton(title = type.label, onClick = { onSearch(type.label) })
                    }
                }
            }

            // Main Content Section: Two Columns (My Pantry vs You Can Make / Grocery List)
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Left Column: My Pantry
                        Card(
                            onClick = onPantryClick,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = PaleLavenderCard)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = "My Pantry", fontWeight = Bold, fontSize = 16.sp, color = Navy)
                                    Icon(Icons.Default.ChevronRight, contentDescription = "More", tint = Navy, modifier = Modifier.size(18.dp))
                                }

                                HomePantrySummary(pantryItems)
                            }
                        }

                        // Right Column: You can make... & Grocery List
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // You can make... Card - the card searches for recipes using the pantry
                            // (newest items first); each photo opens its own recipe
                            Card(
                                onClick = {
                                    val query = RecipeRepository.ingredientListQuery(
                                        pantryItems.sortedByDescending { it.addedAtTimestamp }.map { it.ingredientName }
                                    )
                                    if (query.isBlank()) onSearchClick() else onSearch(query)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = PaleLavenderCard)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(text = "You can make...", fontWeight = Bold, fontSize = 15.sp, color = Navy)
                                        Icon(Icons.Default.ChevronRight, contentDescription = "More", tint = Navy, modifier = Modifier.size(18.dp))
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        repeat(3) { index ->
                                            SuggestedRecipeTile(
                                                recipe = suggestedRecipes.getOrNull(index),
                                                onClick = onSuggestedRecipeClick,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(65.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Grocery List Card - the shopping cart
                            Card(
                                onClick = onGroceryListClick,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.3f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(110.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.notebookpaper_doodled),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.matchParentSize()
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(text = "Grocery List", fontWeight = Bold, fontSize = 16.sp, color = Navy)
                                        Icon(Icons.Default.ChevronRight, contentDescription = "More", tint = Navy, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                Spacer(modifier = Modifier.height(100.dp))
            }
        }

        // Sticky floating nav bar - overlays the scrollable content instead of docking in a
        // Scaffold slot.
        PantryBottomNavigationBar(
            selectedTab = 0,
            onTabSelected = { tab ->
                when (tab) {
                    1 -> onSearchClick()
                    2 -> onRecipesClick()
                    3 -> onPantryClick()
                    4 -> onProfileClick()
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun TopAppBarRow(
    onTutorialClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    interactive: Boolean = true
) {
    var isMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            PantryMenuButton(
                onClick = {
                    if (interactive) isMenuExpanded = true
                }
            )

            DropdownMenu(
                expanded = isMenuExpanded && interactive,
                onDismissRequest = { isMenuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("App Tutorial") },
                    onClick = {
                        isMenuExpanded = false
                        onTutorialClick()
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.PersonOutline,
                            contentDescription = null
                        )
                    }
                )
                DropdownMenuItem(
                    text = { Text("Account / Sign In") },
                    onClick = {
                        isMenuExpanded = false
                        onProfileClick()
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.PersonOutline,
                            contentDescription = null
                        )
                    }
                )
            }
        }

        PantryNotificationsButton(
            onClick = {}
        )
    }
}

@Composable
private fun SearchBar(
    interactive: Boolean = true,
    onSearch: (String) -> Unit = {}
) {
    var searchText by remember { mutableStateOf("") }
    val runSearch = {
        if (searchText.isNotBlank()) onSearch(searchText.trim())
    }

    OutlinedTextField(
        readOnly = !interactive,
        value = searchText,
        onValueChange = { searchText = it },
        placeholder = {
            Text("Craving something?", color = Navy.copy(alpha = 0.5f))
        },
        leadingIcon = {
            IconButton(onClick = runSearch, enabled = interactive) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = Navy,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        singleLine = true,
        // The keyboard's search key, the magnifier, or Enter opens the Search screen with this text
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { runSearch() }),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            // Enter on a physical keyboard (e.g. the emulator's) doesn't send the search action
            .onPreviewKeyEvent { event ->
                val isEnter = event.key == Key.Enter || event.key == Key.NumPadEnter
                if (isEnter && interactive && event.type == KeyEventType.KeyUp) runSearch()
                isEnter
            }
            .shadow(4.dp, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color.Transparent,
            unfocusedBorderColor = Color.Transparent,
            focusedContainerColor = Color(0xFFF8F8F8),
            unfocusedContainerColor = Color(0xFFF8F8F8)
        )
    )
}

@Composable
fun MealButton(title: String, onClick: () -> Unit = {}) {
    Surface(
        modifier = Modifier.height(40.dp),
        shape = RoundedCornerShape(20.dp),
        color = LightPurple,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Restaurant, contentDescription = null, tint = Navy, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Navy)
        }
    }
}

/**
 * One of the "You can make..." windows: the recipe's photo filling the white rounded box, or the
 * plain white box while there's nothing to show (loading, or offline with no favourites).
 */
@Composable
private fun SuggestedRecipeTile(
    recipe: FavoriteRecipeEntity?,
    onClick: (FavoriteRecipeEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color.White, shape)
            .then(if (recipe != null) Modifier.clickable(onClickLabel = "Open ${recipe.title}") { onClick(recipe) } else Modifier)
    ) {
        if (recipe != null && recipe.thumbnail.isNotBlank()) {
            AsyncImage(
                model = recipe.thumbnail,
                contentDescription = recipe.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private const val HOME_PANTRY_ROWS = 4

/**
 * The "My Pantry" card's rows: always four, laid out like the design, filled with the most
 * recently added pantry items. Rows without an item show a faded empty circle so the card keeps
 * its shape next to the right-hand column.
 */
@Composable
private fun HomePantrySummary(items: List<PantryItemEntity>) {
    val newestFirst = remember(items) { items.sortedByDescending { it.addedAtTimestamp } }
    repeat(HOME_PANTRY_ROWS) { index ->
        val item = newestFirst.getOrNull(index)
        if (item != null) HomePantryItemRow(item) else EmptyPantryRow()
    }
}

// A plain count ("6") is shown as "x6" like the design; anything with a unit as "2 lb"
private fun pantryAmountText(item: PantryItemEntity): String {
    val trimmed = item.quantity.trim()
    val isPlainCount = item.unit.isBlank() && trimmed.isNotEmpty() && trimmed.all { it.isDigit() }
    return if (isPlainCount) "x$trimmed" else item.amountText()
}

@Composable
private fun HomePantryItemRow(item: PantryItemEntity) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(ImageVector.vectorResource(id = R.drawable.broccoli), contentDescription = null, tint = Navy, modifier = Modifier.size(18.dp))
        }
        Column {
            Text(
                text = item.ingredientName,
                fontSize = 13.sp,
                fontWeight = Bold,
                color = Navy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            // Always present (even when blank) so every row is the same height
            Text(
                text = pantryAmountText(item),
                fontSize = 11.sp,
                color = Color.Gray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// Same size as an item row (34dp circle), with nothing in it
@Composable
private fun EmptyPantryRow() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(Color.White.copy(alpha = 0.5f), CircleShape)
        )
    }
}

// --- Preview Section ---

@Preview(showBackground = true, backgroundColor = 0xFFE8DDFB, widthDp = 170, name = "Home pantry card")
@Composable
fun HomePantrySummaryPreview() {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Three items: the fourth row shows an empty circle
        HomePantrySummary(
            listOf(
                PantryItemEntity(id = 1, ingredientName = "Eggs", quantity = "6", addedAtTimestamp = 3),
                PantryItemEntity(id = 2, ingredientName = "Rice", quantity = "2", unit = "lb", addedAtTimestamp = 2),
                PantryItemEntity(id = 3, ingredientName = "Spinach", quantity = "", addedAtTimestamp = 1)
            )
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 360, heightDp = 800)
@Composable
fun CoverHomeScreenPreview() {
    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.White
        ) {
            CoverHomeScreen()
        }
    }
}