package com.scampy_hippos.deals.ui.coverapp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Restaurant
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.scampy_hippos.deals.data.model.LocalIngredient
import com.scampy_hippos.deals.data.model.MyRecipeEntity
import com.scampy_hippos.deals.ui.components.PantryAddButton
import com.scampy_hippos.deals.ui.theme.Lavender
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleLavenderCard
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.White
import com.scampy_hippos.deals.viewmodel.coverVM.MyRecipesViewModel

// ============================================================================
// MY RECIPES SCREEN
// Recipes the user wrote themselves (Room, phone only), opened from the Recipes hub.
// Tap one to view it on the Recipe screen; "+" adds a new one.
// ============================================================================

@Composable
fun MyRecipesScreen(
    onHomeClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onRecipesClick: () -> Unit = {},
    onPantryClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onTutorialClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onRecipeClick: (MyRecipeEntity) -> Unit = {},
    onAddClick: () -> Unit = {},
    onEditClick: (MyRecipeEntity) -> Unit = {},
    myRecipesViewModel: MyRecipesViewModel? =
        if (LocalInspectionMode.current) null else hiltViewModel()
) {
    val recipes by myRecipesViewModel?.recipes?.collectAsState()
        ?: remember { mutableStateOf(emptyList<MyRecipeEntity>()) }

    MyRecipesScreenContent(
        recipes = recipes,
        onHomeClick = onHomeClick,
        onSearchClick = onSearchClick,
        onRecipesClick = onRecipesClick,
        onPantryClick = onPantryClick,
        onProfileClick = onProfileClick,
        onTutorialClick = onTutorialClick,
        onNotificationsClick = onNotificationsClick,
        onRecipeClick = onRecipeClick,
        onAddClick = onAddClick,
        onEditClick = onEditClick
    )
}

@Composable
fun MyRecipesScreenContent(
    recipes: List<MyRecipeEntity>,
    onHomeClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onRecipesClick: () -> Unit = {},
    onPantryClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onTutorialClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onRecipeClick: (MyRecipeEntity) -> Unit = {},
    onAddClick: () -> Unit = {},
    onEditClick: (MyRecipeEntity) -> Unit = {}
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

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (recipes.isEmpty()) "My Recipes" else "My Recipes (${recipes.size})",
                    color = Navy,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                PantryAddButton(onClick = onAddClick)
            }

            if (recipes.isEmpty()) {
                Spacer(modifier = Modifier.weight(0.4f))

                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .background(Lavender.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = Purple,
                        modifier = Modifier.size(64.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "You haven't written any recipes yet!\nSave your own family favourites here.",
                    color = Navy,
                    fontSize = 19.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onAddClick,
                    colors = ButtonDefaults.buttonColors(containerColor = Purple, contentColor = White),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Add a recipe", fontSize = 15.sp)
                }

                Spacer(modifier = Modifier.weight(0.6f))
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    // Room for the floating bottom bar below the last row
                    contentPadding = PaddingValues(top = 12.dp, bottom = 100.dp)
                ) {
                    items(recipes, key = { it.id }) { recipe ->
                        MyRecipeRow(
                            recipe = recipe,
                            onClick = { onRecipeClick(recipe) },
                            onEdit = { onEditClick(recipe) }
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

@Composable
private fun MyRecipeRow(
    recipe: MyRecipeEntity,
    onClick: () -> Unit,
    onEdit: () -> Unit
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
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(Lavender.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Restaurant, contentDescription = null, tint = Purple)
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = recipe.title,
                    color = Navy,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = myRecipeDetails(recipe),
                    color = Navy.copy(alpha = 0.7f),
                    fontSize = 13.sp
                )
            }

            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit ${recipe.title}",
                    tint = Navy
                )
            }
        }
    }
}

/** "Dessert · 6 ingredients · 4 steps", leaving out whatever's empty. */
internal fun myRecipeDetails(recipe: MyRecipeEntity): String {
    val ingredients = recipe.ingredients.size
    val steps = instructionSteps(recipe.instructions).size
    return listOfNotNull(
        recipe.category.takeIf { it.isNotBlank() },
        if (ingredients == 1) "1 ingredient" else "$ingredients ingredients",
        when (steps) {
            0 -> null
            1 -> "1 step"
            else -> "$steps steps"
        }
    ).joinToString(" · ")
}

// ============================================================================
// PREVIEW
// ============================================================================

@Preview(showBackground = true)
@Composable
fun MyRecipesScreenPreview() {
    MyRecipesScreen()
}

@Preview(showBackground = true, name = "My Recipes With Recipes")
@Composable
fun MyRecipesScreenWithRecipesPreview() {
    MyRecipesScreenContent(
        recipes = listOf(
            MyRecipeEntity(
                id = 1, title = "Grandma's Brownies", category = "Dessert",
                ingredients = listOf(LocalIngredient("Butter", "1/2 cup"), LocalIngredient("Cocoa", "1/3 cup")),
                instructions = "Melt the butter.\nStir in the cocoa.\nBake for 25 minutes."
            ),
            MyRecipeEntity(id = 2, title = "Weeknight Chili")
        )
    )
}
