package com.scampy_hippos.deals.ui.coverapp

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.scampy_hippos.deals.data.model.FavoriteRecipeEntity
import com.scampy_hippos.deals.data.model.LocalIngredient
import com.scampy_hippos.deals.ui.theme.Lavender
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleLavenderCard
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.viewmodel.coverVM.FavoriteRecipesViewModel
import com.scampy_hippos.deals.viewmodel.coverVM.ShoppingCartViewModel

// ============================================================================
// FAVOURITES SCREEN
// The user's saved recipes (Room), opened from the Recipes hub. Each recipe can
// send its ingredients to the grocery list or be removed from favourites.
// ============================================================================

@Composable
fun FavoritesScreen(
    onHomeClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onRecipesClick: () -> Unit = {},
    onPantryClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onTutorialClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onRecipeClick: (FavoriteRecipeEntity) -> Unit = {},
    favoritesViewModel: FavoriteRecipesViewModel? =
        if (LocalInspectionMode.current) null else hiltViewModel(),
    cartViewModel: ShoppingCartViewModel? =
        if (LocalInspectionMode.current) null else hiltViewModel()
) {
    val context = LocalContext.current
    val favorites by favoritesViewModel?.favoritedRecipes?.collectAsState()
        ?: remember { mutableStateOf(emptyList<FavoriteRecipeEntity>()) }

    FavoritesScreenContent(
        favorites = favorites,
        onHomeClick = onHomeClick,
        onSearchClick = onSearchClick,
        onRecipesClick = onRecipesClick,
        onPantryClick = onPantryClick,
        onProfileClick = onProfileClick,
        onTutorialClick = onTutorialClick,
        onNotificationsClick = onNotificationsClick,
        onRecipeClick = onRecipeClick,
        onAddToCart = { recipe ->
            cartViewModel?.importRecipeIngredients(recipe)
            val count = recipe.ingredients.size
            Toast.makeText(
                context,
                if (count == 1) "Added 1 ingredient to your grocery list" else "Added $count ingredients to your grocery list",
                Toast.LENGTH_SHORT
            ).show()
        },
        onRemoveFavorite = { recipe -> favoritesViewModel?.removeAsFavorite(recipe.mealId) }
    )
}

@Composable
fun FavoritesScreenContent(
    favorites: List<FavoriteRecipeEntity>,
    onHomeClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onRecipesClick: () -> Unit = {},
    onPantryClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onTutorialClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onRecipeClick: (FavoriteRecipeEntity) -> Unit = {},
    onAddToCart: (FavoriteRecipeEntity) -> Unit = {},
    onRemoveFavorite: (FavoriteRecipeEntity) -> Unit = {}
) {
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

            if (favorites.isEmpty()) {
                Spacer(modifier = Modifier.weight(0.4f))

                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .background(Lavender.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.FavoriteBorder,
                        contentDescription = null,
                        tint = Purple,
                        modifier = Modifier.size(64.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "You have no favourite recipes yet!\nTap the heart on a recipe to save it here.",
                    color = Navy,
                    fontSize = 19.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )

                Spacer(modifier = Modifier.weight(0.6f))
            } else {
                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "My Favourites (${favorites.size})",
                    color = Navy,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    // Room for the floating bottom bar below the last row
                    contentPadding = PaddingValues(top = 4.dp, bottom = 100.dp)
                ) {
                    items(favorites, key = { it.mealId }) { recipe ->
                        FavoriteRecipeRow(
                            recipe = recipe,
                            onClick = { onRecipeClick(recipe) },
                            onAddToCart = { onAddToCart(recipe) },
                            onRemove = { onRemoveFavorite(recipe) }
                        )
                    }
                }
            }
        }

        // Reached from the Recipes hub, so Recipes stays highlighted
        CoverBottomBar(
            selectedTab = CoverTab.RECIPES,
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
// FAVOURITE RECIPE ROW
// ============================================================================

@Composable
private fun FavoriteRecipeRow(
    recipe: FavoriteRecipeEntity,
    onClick: () -> Unit,
    onAddToCart: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PaleLavenderCard),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RecipeThumbnail(url = recipe.thumbnail, title = recipe.title)

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = recipe.title.ifBlank { "Untitled recipe" },
                    color = Navy,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val ingredientCount = recipe.ingredients.size
                val details = listOf(recipe.category, recipe.area)
                    .filter { it.isNotBlank() && it != "Unknown" } +
                    (if (ingredientCount == 1) "1 ingredient" else "$ingredientCount ingredients")
                Text(
                    text = details.joinToString(" · "),
                    color = Navy.copy(alpha = 0.7f),
                    fontSize = 13.sp
                )
            }

            IconButton(onClick = onAddToCart, enabled = recipe.ingredients.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Default.AddShoppingCart,
                    contentDescription = "Add ${recipe.title} ingredients to grocery list",
                    tint = Navy
                )
            }

            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Remove ${recipe.title} from favourites",
                    tint = Purple
                )
            }
        }
    }
}

@Composable
private fun RecipeThumbnail(url: String, title: String) {
    val modifier = Modifier
        .size(56.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(Lavender.copy(alpha = 0.35f))

    if (url.isBlank()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Restaurant, contentDescription = null, tint = Purple)
        }
    } else {
        AsyncImage(
            model = url,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

// ============================================================================
// PREVIEW
// ============================================================================

@Preview(showBackground = true)
@Composable
fun FavoritesScreenPreview() {
    FavoritesScreen()
}

@Preview(showBackground = true, name = "Favourites With Recipes")
@Composable
fun FavoritesScreenWithRecipesPreview() {
    FavoritesScreenContent(
        favorites = listOf(
            FavoriteRecipeEntity(
                mealId = "1", title = "Chicken Stir Fry", thumbnail = "", category = "Chicken", area = "Chinese",
                instructions = "", ingredients = listOf(LocalIngredient("Chicken Breast", "2 lbs"), LocalIngredient("Soy Sauce", "3 tbsp"))
            ),
            FavoriteRecipeEntity(
                mealId = "2", title = "Pancakes", thumbnail = "", category = "Dessert", area = "Unknown",
                instructions = "", ingredients = listOf(LocalIngredient("Flour", "1 cup"))
            )
        )
    )
}
