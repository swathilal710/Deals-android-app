package com.scampy_hippos.deals.ui.coverapp

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.scampy_hippos.deals.R
import com.scampy_hippos.deals.data.SecureEntrance
import com.scampy_hippos.deals.data.model.Meal
import com.scampy_hippos.deals.data.model.MyRecipeEntity
import com.scampy_hippos.deals.ui.theme.Lavender
import com.scampy_hippos.deals.ui.theme.LightPurple
import com.scampy_hippos.deals.ui.theme.MintBackground
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.viewmodel.coverVM.HomeUiState
import com.scampy_hippos.deals.viewmodel.coverVM.HomeViewModel

// ============================================================================
// SEARCH SCREEN
// Recipe search (TheMealDB) shown as a grid of picture + title cards, with the user's own
// matching My Recipes first (found on the phone, so they show even while loading or offline).
// Chrome restyled to match the CoverApp v2 Figma mockup (PantryCoverChrome's buttons/bar);
// the loading/error/results/no-results states underneath are unchanged.
// ============================================================================

private val searchCategories = listOf(
    "Quick & Easy",
    "Vegetarian",
    "Vegan",
    "Classic Comfort Meals",
    "High Protein",
    "For the Grill",
    "Sides",
    "Children's Favorites"
)

@Composable
fun SearchScreen(
    onRecipeClick: (Meal) -> Unit = {},
    onMyRecipeClick: (MyRecipeEntity) -> Unit = {},
    // The code in "No recipes found for "5432"" was tapped - the way into the safety app
    onSecureCodeClick: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onRecipesClick: () -> Unit = {},
    onPantryClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onTutorialClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    // A search typed on the home screen - run once when the screen opens
    initialQuery: String? = null,
    onInitialQueryHandled: () -> Unit = {},
    homeViewModel: HomeViewModel? =
        if (LocalInspectionMode.current) null else hiltViewModel()
) {
    val uiState by homeViewModel?.uiState?.collectAsState()
        ?: remember { mutableStateOf(HomeUiState()) }

    // The view model outlives this screen, so leaving Search wipes it - except when opening one
    // of the results, so Back from that recipe returns to the same results
    val openingRecipe = remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        onDispose { if (!openingRecipe.value) homeViewModel?.clearSearch() }
    }

    LaunchedEffect(initialQuery) {
        if (!initialQuery.isNullOrBlank()) {
            homeViewModel?.onSearchQueryChanged(initialQuery)
            homeViewModel?.executeSearch()
            onInitialQueryHandled()
        }
    }

    SearchScreenContent(
        uiState = uiState,
        onQueryChange = { homeViewModel?.onSearchQueryChanged(it) },
        onSearch = { homeViewModel?.executeSearch() },
        onRecipeClick = { meal ->
            openingRecipe.value = true
            onRecipeClick(meal)
        },
        onMyRecipeClick = { recipe ->
            openingRecipe.value = true
            onMyRecipeClick(recipe)
        },
        onSecureCodeClick = onSecureCodeClick,
        onHomeClick = onHomeClick,
        onRecipesClick = onRecipesClick,
        onPantryClick = onPantryClick,
        onProfileClick = onProfileClick,
        onTutorialClick = onTutorialClick,
        onNotificationsClick = onNotificationsClick
    )
}

@Composable
fun SearchScreenContent(
    uiState: HomeUiState,
    onQueryChange: (String) -> Unit = {},
    onSearch: () -> Unit = {},
    onRecipeClick: (Meal) -> Unit = {},
    onMyRecipeClick: (MyRecipeEntity) -> Unit = {},
    onSecureCodeClick: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onRecipesClick: () -> Unit = {},
    onPantryClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onTutorialClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {}
) {
    val focusManager = LocalFocusManager.current

    // No Scaffold here: Scaffold's bottomBar slot paints its containerColor behind the bar's
    // transparent gutters (a solid white backing), and reserves fixed space instead of letting
    // content scroll underneath. PantryBottomNavigationBar is overlaid directly instead, matching
    // CoverHomeScreen.kt/PantryScreen.kt/RecipeHomeScreen.kt.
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

            val runSearch = {
                onSearch()
                focusManager.clearFocus()
            }

            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onQueryChange,
                placeholder = { Text("Craving something?", color = Navy.copy(alpha = 0.5f)) },
                leadingIcon = {
                    IconButton(onClick = runSearch) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = Navy,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                },
                singleLine = true,
                // The on-screen keyboard's search key
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { runSearch() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    // Enter on a physical keyboard (e.g. the emulator's) doesn't send the search action
                    .onPreviewKeyEvent { event ->
                        val isEnter = event.key == Key.Enter || event.key == Key.NumPadEnter
                        if (isEnter && event.type == KeyEventType.KeyUp) runSearch()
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

            Spacer(modifier = Modifier.height(16.dp))

            val mine = uiState.myRecipeResults
            when {
                uiState.isLoading && mine.isEmpty() -> CenteredBox {
                    CircularProgressIndicator(color = Purple)
                }

                uiState.errorMessage != null && mine.isEmpty() -> CenteredMessage(
                    "Couldn't load recipes. Check your connection and try again."
                )

                mine.isNotEmpty() || uiState.searchResults.isNotEmpty() -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 100.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (mine.isNotEmpty()) {
                        sectionHeader("My Recipes")
                        items(mine, key = { "my_${it.id}" }) { recipe ->
                            MyRecipeResultCard(recipe = recipe, onClick = { onMyRecipeClick(recipe) })
                        }
                    }
                    when {
                        uiState.isLoading -> fullWidthItem {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = Purple)
                            }
                        }
                        uiState.errorMessage != null -> fullWidthItem {
                            Text(
                                text = "Couldn't load more recipes. Check your connection and try again.",
                                color = Navy.copy(alpha = 0.7f),
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp)
                            )
                        }
                        uiState.searchResults.isNotEmpty() -> {
                            if (mine.isNotEmpty()) sectionHeader("More recipes")
                            items(uiState.searchResults, key = { it.idMeal }) { meal ->
                                RecipeResultCard(meal = meal, onClick = { onRecipeClick(meal) })
                            }
                        }
                    }
                }

                // Only once a search has actually run for what's in the box
                uiState.searchedQuery.isNotBlank() &&
                    uiState.searchedQuery == uiState.searchQuery.trim() -> NoResultsMessage(
                    query = uiState.searchQuery.trim(),
                    onSecureCodeClick = {
                        focusManager.clearFocus()
                        onSecureCodeClick()
                    }
                )

                // Nothing searched yet - shortcuts + category list, matching the Figma mockup.
                // Purely presentational for now (not wired to real filtering/navigation yet).
                else -> SearchDefaultContent()
            }
        }

        CoverBottomBar(
            selectedTab = CoverTab.SEARCH,
            onHomeClick = onHomeClick,
            onSearchClick = {},
            onRecipesClick = onRecipesClick,
            onPantryClick = onPantryClick,
            onProfileClick = onProfileClick,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun ColumnScope.SearchDefaultContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
    ) {
        SearchShortcutRow(
            icon = ImageVector.vectorResource(id = R.drawable.apple),
            label = "Pantry Recipes"
        )

        Spacer(modifier = Modifier.height(10.dp))

        SearchShortcutRow(
            icon = Icons.Default.Eco,
            label = "Seasonal Favorites"
        )

        Spacer(modifier = Modifier.height(20.dp))

        searchCategories.forEach { category ->
            Text(
                text = category,
                color = Navy,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { /* TODO: not wired yet - appearance only for now */ }
                    .padding(vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun SearchShortcutRow(
    icon: ImageVector,
    label: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(LightPurple.copy(alpha = 0.6f))
            .clickable { /* TODO: not wired yet - appearance only for now */ }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = Navy, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = label, color = Navy, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ColumnScope.CenteredBox(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
private fun ColumnScope.CenteredMessage(text: String) {
    CenteredBox {
        Text(
            text = text,
            color = Navy,
            fontSize = 17.sp,
            lineHeight = 22.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
    }
}

/**
 * "No recipes found for "...". Try another ingredient or dish." When the search was the safety-app
 * code, the code itself can be tapped to get in - it looks exactly like the rest of the text, so
 * nothing on screen gives it away.
 */
@Composable
private fun ColumnScope.NoResultsMessage(query: String, onSecureCodeClick: () -> Unit) {
    val text = buildAnnotatedString {
        append("No recipes found for \"")
        if (SecureEntrance.isCode(query)) {
            withLink(LinkAnnotation.Clickable(tag = "secure_entrance") { onSecureCodeClick() }) {
                append(query)
            }
        } else {
            append(query)
        }
        append("\".\nTry another ingredient or dish.")
    }
    CenteredBox {
        Text(
            text = text,
            color = Navy,
            fontSize = 17.sp,
            lineHeight = 22.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
    }
}

// ============================================================================
// RESULT CARD
// ============================================================================

private fun LazyGridScope.fullWidthItem(content: @Composable () -> Unit) {
    item(span = { GridItemSpan(maxLineSpan) }) { content() }
}

private fun LazyGridScope.sectionHeader(title: String) = fullWidthItem {
    Text(
        text = title,
        color = Navy,
        fontSize = 17.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 4.dp)
    )
}

/** One of the user's own recipes - no photo, so a pencil marks it as theirs. */
@Composable
private fun MyRecipeResultCard(recipe: MyRecipeEntity, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = LightPurple.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                .background(Lavender.copy(alpha = 0.35f)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Edit, contentDescription = null, tint = Purple)
            }
        }

        Text(
            text = recipe.title,
            color = Navy,
            fontSize = 15.sp,
            lineHeight = 19.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun RecipeResultCard(meal: Meal, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MintBackground.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        val imageModifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
            .background(Lavender.copy(alpha = 0.35f))

        if (meal.strMealThumb.isBlank()) {
            Box(modifier = imageModifier, contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Restaurant, contentDescription = null, tint = Purple)
                }
            }
        } else {
            AsyncImage(
                model = meal.strMealThumb,
                contentDescription = meal.strMeal,
                contentScale = ContentScale.Crop,
                modifier = imageModifier
            )
        }

        Text(
            text = meal.strMeal.ifBlank { "Untitled recipe" },
            color = Navy,
            fontSize = 15.sp,
            lineHeight = 19.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        )
    }
}

// ============================================================================
// PREVIEW
// ============================================================================

@Preview(showBackground = true)
@Composable
fun SearchScreenPreview() {
    SearchScreen()
}

@Preview(showBackground = true, name = "Search With Results")
@Composable
fun SearchScreenWithResultsPreview() {
    SearchScreenContent(
        uiState = HomeUiState(
            searchQuery = "chicken",
            myRecipeResults = listOf(MyRecipeEntity(id = 1, title = "Mom's Chicken Soup")),
            searchResults = listOf(
                Meal(rawId = "1", rawTitle = "Teriyaki Chicken Casserole"),
                Meal(rawId = "2", rawTitle = "Chicken Handi"),
                Meal(rawId = "3", rawTitle = "Kentucky Fried Chicken"),
                Meal(rawId = "4", rawTitle = "Chicken Alfredo Primavera")
            )
        )
    )
}
