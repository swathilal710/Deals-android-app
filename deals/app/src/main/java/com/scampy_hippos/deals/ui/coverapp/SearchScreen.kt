package com.scampy_hippos.deals.ui.coverapp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.scampy_hippos.deals.data.model.Meal
import com.scampy_hippos.deals.ui.theme.Lavender
import com.scampy_hippos.deals.ui.theme.MintBackground
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.viewmodel.coverVM.HomeUiState
import com.scampy_hippos.deals.viewmodel.coverVM.HomeViewModel

// ============================================================================
// SEARCH SCREEN
// Recipe search (TheMealDB) shown as a grid of picture + title cards.
// Same top and bottom bars as the cart. Tapping a result opens the recipe.
// ============================================================================

@Composable
fun SearchScreen(
    onRecipeClick: (Meal) -> Unit = {},
    onHomeClick: () -> Unit = {},
    onCartClick: () -> Unit = {},
    onFavoritesClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onTutorialClick: () -> Unit = {},
    // A search typed on the home screen - run once when the screen opens
    initialQuery: String? = null,
    onInitialQueryHandled: () -> Unit = {},
    homeViewModel: HomeViewModel? =
        if (LocalInspectionMode.current) null else hiltViewModel()
) {
    val uiState by homeViewModel?.uiState?.collectAsState()
        ?: remember { mutableStateOf(HomeUiState()) }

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
        onRecipeClick = onRecipeClick,
        onHomeClick = onHomeClick,
        onCartClick = onCartClick,
        onFavoritesClick = onFavoritesClick,
        onProfileClick = onProfileClick,
        onTutorialClick = onTutorialClick
    )
}

@Composable
fun SearchScreenContent(
    uiState: HomeUiState,
    onQueryChange: (String) -> Unit = {},
    onSearch: () -> Unit = {},
    onRecipeClick: (Meal) -> Unit = {},
    onHomeClick: () -> Unit = {},
    onCartClick: () -> Unit = {},
    onFavoritesClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onTutorialClick: () -> Unit = {}
) {
    val focusManager = LocalFocusManager.current

    Scaffold(
        containerColor = Color.White,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            CartDealsBottomBar(
                onHomeClick = onHomeClick,
                onSearchClick = {},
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
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            CartTopAppBarRow(
                onTutorialClick = onTutorialClick,
                onProfileClick = onProfileClick
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onQueryChange,
                placeholder = { Text("Search for recipes...", color = Navy.copy(alpha = 0.5f)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = Navy,
                        modifier = Modifier.size(26.dp)
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    onSearch()
                    focusManager.clearFocus()
                }),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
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

            when {
                uiState.isLoading -> CenteredBox {
                    CircularProgressIndicator(color = Purple)
                }

                uiState.errorMessage != null -> CenteredMessage(
                    "Couldn't load recipes. Check your connection and try again."
                )

                uiState.searchResults.isNotEmpty() -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(uiState.searchResults, key = { it.idMeal }) { meal ->
                        RecipeResultCard(meal = meal, onClick = { onRecipeClick(meal) })
                    }
                }

                // Only once a search has actually run for what's in the box
                uiState.searchedQuery.isNotBlank() &&
                    uiState.searchedQuery == uiState.searchQuery.trim() -> CenteredMessage(
                    "No recipes found for \"${uiState.searchQuery.trim()}\".\nTry another ingredient or dish."
                )

                else -> CenteredMessage("Search for a recipe, like \"chicken\" or \"pasta\".")
            }
        }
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

// ============================================================================
// RESULT CARD
// ============================================================================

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
            searchResults = listOf(
                Meal(rawId = "1", rawTitle = "Teriyaki Chicken Casserole"),
                Meal(rawId = "2", rawTitle = "Chicken Handi"),
                Meal(rawId = "3", rawTitle = "Kentucky Fried Chicken"),
                Meal(rawId = "4", rawTitle = "Chicken Alfredo Primavera")
            )
        )
    )
}
