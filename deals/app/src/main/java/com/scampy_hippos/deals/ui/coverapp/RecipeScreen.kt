package com.scampy_hippos.deals.ui.coverapp

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restaurant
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.scampy_hippos.deals.data.model.myRecipeIdOf
import com.scampy_hippos.deals.ui.theme.LightPurple
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleLavenderCard
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.SoftGreenHeader
import com.scampy_hippos.deals.ui.theme.White
import com.scampy_hippos.deals.viewmodel.coverVM.FavoriteRecipesViewModel
import com.scampy_hippos.deals.viewmodel.coverVM.RecipeDetailsState
import com.scampy_hippos.deals.viewmodel.coverVM.RecipeDetailsViewModel
import com.scampy_hippos.deals.viewmodel.coverVM.ShoppingCartViewModel
import kotlinx.coroutines.flow.flowOf

// ============================================================================
// RECIPE SCREEN
// One recipe: picture, category/country, ingredients and instructions.
// The heart in the top right saves it to (or removes it from) favourites; on one of My Recipes
// it's an Edit button instead.
// Takes a FavoriteRecipeEntity so it can show saved recipes and search
// results alike (a search result Meal converts with toFavoriteEntity()).
// Ingredient-search results only have a name and picture, so the rest is
// fetched when the screen opens.
// ============================================================================

@Composable
fun RecipeScreen(
    recipe: FavoriteRecipeEntity,
    onBack: () -> Unit,
    onHomeClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onRecipesClick: () -> Unit = {},
    onPantryClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    // Opens the editor for one of My Recipes (by its My Recipes id)
    onEditMyRecipe: (Long) -> Unit = {},
    favoritesViewModel: FavoriteRecipesViewModel? =
        if (LocalInspectionMode.current) null else hiltViewModel(),
    cartViewModel: ShoppingCartViewModel? =
        if (LocalInspectionMode.current) null else hiltViewModel(),
    detailsViewModel: RecipeDetailsViewModel? =
        if (LocalInspectionMode.current) null else hiltViewModel()
) {
    val context = LocalContext.current

    LaunchedEffect(recipe.mealId) { detailsViewModel?.show(recipe) }
    val details by detailsViewModel?.state?.collectAsState()
        ?: remember { mutableStateOf(RecipeDetailsState(recipe = recipe)) }
    // Ignore a previous recipe's state until show() has caught up
    val current = details.takeIf { it.recipe?.mealId == recipe.mealId } ?: RecipeDetailsState(recipe = recipe)
    val shown = current.recipe ?: recipe

    val isSavedFlow = remember(recipe.mealId) {
        favoritesViewModel?.observeIsFavoriteStatus(recipe.mealId) ?: flowOf(false)
    }
    val isSaved by isSavedFlow.collectAsState(initial = false)

    RecipeScreenContent(
        recipe = shown,
        isSaved = isSaved,
        isLoading = current.isLoading,
        loadFailed = current.loadFailed,
        onBack = onBack,
        onHomeClick = onHomeClick,
        onSearchClick = onSearchClick,
        onRecipesClick = onRecipesClick,
        onPantryClick = onPantryClick,
        onProfileClick = onProfileClick,
        onEdit = { myRecipeIdOf(shown.mealId)?.let(onEditMyRecipe) },
        onToggleSaved = {
            if (isSaved) favoritesViewModel?.removeAsFavorite(shown.mealId)
            else favoritesViewModel?.saveAsFavorite(shown)
        },
        onAddToCart = {
            cartViewModel?.importRecipeIngredients(shown)
            val count = shown.ingredients.size
            Toast.makeText(
                context,
                if (count == 1) "Added 1 ingredient to your grocery list" else "Added $count ingredients to your grocery list",
                Toast.LENGTH_SHORT
            ).show()
        }
    )
}

@Composable
fun RecipeScreenContent(
    recipe: FavoriteRecipeEntity,
    isSaved: Boolean,
    isLoading: Boolean = false,
    loadFailed: Boolean = false,
    onBack: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onRecipesClick: () -> Unit = {},
    onPantryClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onEdit: () -> Unit = {},
    onToggleSaved: () -> Unit = {},
    onAddToCart: () -> Unit = {}
) {
    val steps = remember(recipe.instructions) { instructionSteps(recipe.instructions) }
    val cookingTime = remember(recipe.instructions) { estimatedCookingMinutes(recipe.instructions) }

    // No Scaffold: the green bottom bar floats over the content, like the other cover screens
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .background(Color.White)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            RecipeTopBar(
                title = recipe.title.ifBlank { "Untitled recipe" },
                isSaved = isSaved,
                // A half-loaded recipe can't be saved (it would be missing its ingredients), only un-saved
                canToggleSaved = isSaved || (!isLoading && !loadFailed),
                isMyRecipe = myRecipeIdOf(recipe.mealId) != null,
                onBack = onBack,
                onEdit = onEdit,
                onToggleSaved = onToggleSaved
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Spacer(modifier = Modifier.height(0.dp))

                RecipeImage(url = recipe.thumbnail, title = recipe.title)

                // Category, country and time - each only when known
                val category = recipe.category.takeIf { it.isKnown() }
                val country = recipe.area.takeIf { it.isKnown() }
                if (category != null || country != null || cookingTime != null) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        category?.let { RecipeTag(Icons.Default.Restaurant, it) }
                        country?.let { RecipeTag(Icons.Default.Public, it) }
                        cookingTime?.let { RecipeTag(Icons.Default.Schedule, formatCookingTime(it)) }
                    }
                }

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Purple)
                    }
                } else if (loadFailed) {
                    Text(
                        text = "Couldn't load this recipe. Check your connection and try again.",
                        color = Navy,
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    RecipeSection(title = "Ingredients") {
                        if (recipe.ingredients.isEmpty()) {
                            SectionPlaceholder("No ingredients listed.")
                        } else {
                            recipe.ingredients.forEach { IngredientRow(it) }
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = onAddToCart,
                                colors = ButtonDefaults.buttonColors(containerColor = Purple, contentColor = White),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                            ) {
                                Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Add to grocery list", fontSize = 15.sp)
                            }
                        }
                    }

                    RecipeSection(title = "Instructions") {
                        if (steps.isEmpty()) {
                            SectionPlaceholder("No instructions provided.")
                        } else {
                            steps.forEachIndexed { index, step -> InstructionStep(number = index + 1, text = step) }
                        }
                    }
                }

                // Room for the floating bottom bar below the last section
                Spacer(modifier = Modifier.height(84.dp))
            }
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

// TheMealDB uses "Unknown" (from toFavoriteEntity) or blanks when a field is missing
private fun String.isKnown() = isNotBlank() && !equals("Unknown", ignoreCase = true)

/**
 * Splits TheMealDB's instruction text into steps: one per non-blank line, dropping the
 * "STEP 1" style heading lines some recipes include (the steps are numbered on screen).
 */
internal fun instructionSteps(instructions: String): List<String> =
    instructions.lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.matches(Regex("(?i)^step\\s*\\d+[.:]?$")) }

private val DURATION = Regex(
    "(\\d+)(?:\\s*(?:-|–|to)\\s*(\\d+))?\\s*(hours?|hrs?|minutes?|mins?)\\b",
    RegexOption.IGNORE_CASE
)

/**
 * TheMealDB has no cooking time, so this estimates one by adding up every duration the
 * instructions mention ("bake for 35 minutes", "simmer 1-2 hours" counts the longer end).
 * Null when the instructions don't mention any.
 */
internal fun estimatedCookingMinutes(instructions: String): Int? {
    val total = DURATION.findAll(instructions).sumOf { match ->
        val amount = (match.groupValues[2].ifEmpty { match.groupValues[1] }).toInt()
        if (match.groupValues[3].startsWith("h", ignoreCase = true)) amount * 60 else amount
    }
    return total.takeIf { it > 0 }
}

/** "About 45 min", "About 1 hr 30 min", "About 2 hr". */
internal fun formatCookingTime(minutes: Int): String {
    val hours = minutes / 60
    val rest = minutes % 60
    return "About " + when {
        hours == 0 -> "$rest min"
        rest == 0 -> "$hours hr"
        else -> "$hours hr $rest min"
    }
}

// ============================================================================
// SECTIONS
// ============================================================================

@Composable
private fun RecipeTopBar(
    title: String,
    isSaved: Boolean,
    canToggleSaved: Boolean,
    isMyRecipe: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onToggleSaved: () -> Unit
) {
    // Same height as the other cover screens' menu / notification buttons. Buttons are pinned to
    // the top so a two-line title can't push them down.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = CoverTopBarTopPadding, bottom = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(48.dp)
                .shadow(12.dp, RoundedCornerShape(14.dp))
                .background(Purple, RoundedCornerShape(14.dp))
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = White)
        }

        Text(
            text = title,
            color = Navy,
            fontSize = 20.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .wrapContentHeight(Alignment.CenterVertically)
                .padding(horizontal = 12.dp)
        )

        if (isMyRecipe) {
            // The user's own recipe is already saved in My Recipes, so this edits it instead
            IconButton(
                onClick = onEdit,
                modifier = Modifier
                    .size(48.dp)
                    .shadow(12.dp, CircleShape)
                    .background(Purple, CircleShape)
            ) {
                Icon(Icons.Default.Edit, contentDescription = "Edit recipe", tint = White)
            }
        } else {
            IconButton(
                onClick = onToggleSaved,
                enabled = canToggleSaved,
                modifier = Modifier
                    .size(48.dp)
                    .shadow(12.dp, CircleShape)
                    .background(Purple, CircleShape)
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = if (isSaved) "Remove from favourites" else "Add to favourites",
                    tint = White
                )
            }
        }
    }
}

@Composable
private fun RecipeImage(url: String, title: String) {
    val modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(4f / 3f)
        .shadow(8.dp, RoundedCornerShape(18.dp))
        .clip(RoundedCornerShape(18.dp))
        .background(SoftGreenHeader)

    if (url.isBlank()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Restaurant, contentDescription = null, tint = Purple, modifier = Modifier.size(56.dp))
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

@Composable
private fun RecipeTag(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier
            .background(LightPurple, RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Navy, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text = text, color = Navy, fontSize = 13.sp)
    }
}

@Composable
private fun RecipeSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PaleLavenderCard),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(text = title, color = Navy, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun IngredientRow(ingredient: LocalIngredient) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(Purple, CircleShape)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = ingredient.name,
            color = Navy,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        if (ingredient.measure.isNotBlank()) {
            Text(
                text = ingredient.measure,
                color = Navy.copy(alpha = 0.7f),
                fontSize = 14.sp,
                textAlign = TextAlign.End,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
}

@Composable
private fun InstructionStep(number: Int, text: String) {
    Row {
        Box(
            modifier = Modifier
                .size(26.dp)
                .background(Purple, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "$number", color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = text,
            color = Navy,
            fontSize = 15.sp,
            lineHeight = 21.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SectionPlaceholder(text: String) {
    Text(text = text, color = Navy.copy(alpha = 0.6f), fontSize = 14.sp)
}

// ============================================================================
// PREVIEW
// ============================================================================

@Preview(showBackground = true, heightDp = 1100)
@Composable
fun RecipeScreenPreview() {
    RecipeScreenContent(
        recipe = FavoriteRecipeEntity(
            mealId = "52772",
            title = "Teriyaki Chicken Casserole",
            thumbnail = "",
            category = "Chicken",
            area = "Japanese",
            instructions = "STEP 1\r\nPreheat oven to 350° F.\r\n\r\nSTEP 2\r\nCombine soy sauce, water and brown sugar in a small saucepan.\r\nPour over the chicken and bake for 35 minutes, then rest for 5-10 minutes.",
            ingredients = listOf(
                LocalIngredient("soy sauce", "3/4 cup"),
                LocalIngredient("water", "1/2 cup"),
                LocalIngredient("brown sugar", "1/4 cup"),
                LocalIngredient("chicken thighs", "2 Pounds")
            )
        ),
        isSaved = true
    )
}
