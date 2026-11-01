package com.scampy_hippos.deals.ui.coverapp

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import com.scampy_hippos.deals.R
import com.scampy_hippos.deals.ui.components.PantryBottomNavigationBar
import com.scampy_hippos.deals.ui.components.PantryMenuButton
import com.scampy_hippos.deals.ui.components.PantryNotificationsButton
import com.scampy_hippos.deals.ui.theme.Lavender
import com.scampy_hippos.deals.ui.theme.LightPurple
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.SoftGreenHeader

// ============================================================================
// RECIPE SCREEN 2 (CoverApp v2 - Recipes)
// Folders and recipe browsing aren't backed by real data yet (see the dev note on the Figma
// mockup: folder creation and an "ingredients I have" tab are both still TBD) - this screen is
// presentational, matching the mockup's layout with local-only state for now.
// ============================================================================

private data class RecipeFolder(val id: String, val name: String)

private data class SampleRecipe(
    val id: String,
    val title: String,
    val prepMinutes: Int,
    val bakingMinutes: Int
)

private val sampleFolders = listOf(
    RecipeFolder("want_to_make", "Want to Make"),
    RecipeFolder("meal_planning", "Meal Planning"),
    RecipeFolder("thanksgiving", "Thanksgiving")
)

private val sampleRecipes = listOf(
    SampleRecipe(id = "1", title = "Brownies", prepMinutes = 5, bakingMinutes = 20)
)

@Composable
fun RecipeScreen2(
    onHomeClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onPantryClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onTutorialClick: () -> Unit = {},
    onFavoritesClick: () -> Unit = {},
    onMyRecipesClick: () -> Unit = {},
    onRecipeClick: (String) -> Unit = {}
) {
    var selectedFolderId by remember { mutableStateOf(sampleFolders.first().id) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Spacer(modifier = Modifier.height(8.dp))

                RecipeTopAppBarRow(
                    onTutorialClick = onTutorialClick,
                    onProfileClick = onProfileClick
                )

                Spacer(modifier = Modifier.height(16.dp))

                // "Let's get cooking!" callout + hippo avatar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(SoftGreenHeader)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = "Let's get cooking!",
                            color = Navy,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Image(
                        painter = painterResource(id = R.drawable.hippo_glasses_cropped),
                        contentDescription = "Hippo mascot",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(SoftGreenHeader)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Favorites / My Recipes
                RecipeShortcutRow(
                    icon = Icons.Default.Favorite,
                    label = "Favorites",
                    onClick = onFavoritesClick
                )

                Spacer(modifier = Modifier.height(10.dp))

                RecipeShortcutRow(
                    icon = Icons.Default.Edit,
                    label = "My Recipes",
                    onClick = onMyRecipesClick
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "My Folders",
                    color = Navy,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))
            }

            // Folder chips - horizontally scrollable, "+" creates a new folder (not wired yet)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Purple)
                        .clickable { /* TODO: create folder - not wired yet, see dev note */ },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "New folder",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                sampleFolders.forEach { folder ->
                    val isSelected = folder.id == selectedFolderId
                    Surface2(
                        selected = isSelected,
                        label = folder.name,
                        onClick = { selectedFolderId = folder.id }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Recipe list - notebook-paper styled cards, same texture as CoverHomeScreen's
            // Grocery List card. Only one real sample recipe exists; the rest are blank
            // placeholders until real recipe data/generation exists (see dev note).
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 100.dp)
            ) {
                items(sampleRecipes, key = { it.id }) { recipe ->
                    RecipeCard(recipe = recipe, onClick = { onRecipeClick(recipe.id) })
                }
                items(2) {
                    EmptyRecipeCard()
                }
            }
        }

        PantryBottomNavigationBar(
            selectedTab = 2,
            onTabSelected = { tab ->
                when (tab) {
                    0 -> onHomeClick()
                    1 -> onSearchClick()
                    3 -> onPantryClick()
                    4 -> onProfileClick()
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun RecipeTopAppBarRow(
    onTutorialClick: () -> Unit = {},
    onProfileClick: () -> Unit = {}
) {
    var isMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            PantryMenuButton(onClick = { isMenuExpanded = true })

            DropdownMenu(
                expanded = isMenuExpanded,
                onDismissRequest = { isMenuExpanded = false },
                properties = PopupProperties(focusable = true)
            ) {
                DropdownMenuItem(
                    text = { Text("App Tutorial") },
                    onClick = {
                        isMenuExpanded = false
                        onTutorialClick()
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.PersonOutline, contentDescription = null)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Account / Sign In") },
                    onClick = {
                        isMenuExpanded = false
                        onProfileClick()
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.PersonOutline, contentDescription = null)
                    }
                )
            }
        }

        PantryNotificationsButton(onClick = {})
    }
}

@Composable
private fun RecipeShortcutRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(LightPurple.copy(alpha = 0.6f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = Navy, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = label, color = Navy, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Surface2(
    selected: Boolean,
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) Purple else LightPurple)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else Navy
        )
    }
}

@Composable
private fun RecipeCard(
    recipe: SampleRecipe,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(90.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.notebookpaper_doodled),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClick)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Lavender.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "🍫", fontSize = 26.sp) // chocolate bar placeholder thumbnail
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = recipe.title,
                    color = Navy,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = Navy,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Prep: ${recipe.prepMinutes}mins",
                        color = Navy,
                        fontSize = 12.sp
                    )
                }
                Text(
                    text = "Baking: ${recipe.bakingMinutes}mins",
                    color = Navy,
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun EmptyRecipeCard() {
    Image(
        painter = painterResource(id = R.drawable.notebookpaper_doodled),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxWidth()
            .height(90.dp)
            .clip(RoundedCornerShape(16.dp))
    )
}

@Preview(showBackground = true, widthDp = 392, heightDp = 800)
@Composable
fun RecipeHomeScreenPreview() {
    MaterialTheme {
        RecipeScreen2()
    }
}
