package com.scampy_hippos.deals.ui.coverapp

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/* ---------- Colors (approximated from the design) ---------- */
private val Purple = Color(0xFFA2449B)
private val NavyText = Color(0xFF2B3A6B)
private val LavenderCard = Color(0xFFE6DCFB)
private val LavenderLight = Color(0xFFF7F3FF)
private val ChipPink = Color(0xFFD9B3D8)
private val BannerGreen = Color(0xFFDCEBDD)
private val CircleGreen = Color(0xFFC6E2C6)
private val NavGreen = Color(0xFFD5E8D6)
private val SearchBg = Color(0xFFF8F8FA)
private val ScreenBg = Color.White

/* ---------- Data ---------- */
data class PantryItem(val name: String, val quantity: Int)

private val sampleItems = List(4) { PantryItem("Vegetable", 2) }
private val categories = listOf("Breakfast", "Lunch", "Dinner", "Dessert")

/* ---------- Screen ---------- */
@Composable
fun HomeScreen(
    pantryItems: List<PantryItem> = sampleItems,
    onMenuClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onSearch: (String) -> Unit = {},
    onCategoryClick: (String) -> Unit = {},
    onPantryClick: () -> Unit = {},
    onYouCanMakeClick: () -> Unit = {},
    onGroceryClick: () -> Unit = {},
    onNavigate: (BottomTab) -> Unit = {},
) {
    var selectedTab by remember { mutableStateOf(BottomTab.Home) }

    Scaffold(
        containerColor = ScreenBg,
        bottomBar = {
            CoverBottomBar(
                selected = selectedTab,
                onSelect = {
                    selectedTab = it
                    onNavigate(it)
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            TopBar(onMenuClick, onProfileClick)
            Spacer(Modifier.height(16.dp))
            SearchBar(onSearch, Modifier.padding(horizontal = 12.dp))
            Spacer(Modifier.height(16.dp))
            HeroBanner()
            Spacer(Modifier.height(12.dp))
            CategoryRow(onCategoryClick)
            Spacer(Modifier.height(16.dp))
            // Cards fill the remaining space
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PantryCard(
                    items = pantryItems,
                    onClick = onPantryClick,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(bottom = 12.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    YouCanMakeCard(onYouCanMakeClick)
                    GroceryListCard(onGroceryClick, Modifier.weight(1f))
                }
            }
        }
    }
}

/* ---------- Top bar ---------- */
@Composable
private fun TopBar(onMenuClick: () -> Unit, onProfileClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 42.dp, height = 42.dp)
                .shadow(6.dp, RoundedCornerShape(10.dp))
                .clip(RoundedCornerShape(10.dp))
                .background(Purple)
                .clickable(onClick = onMenuClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Menu, "Menu", tint = Color.White)
        }
        Box(
            modifier = Modifier
                .size(42.dp)
                .shadow(6.dp, CircleShape)
                .clip(CircleShape)
                .background(Purple)
                .clickable(onClick = onProfileClick),
            contentAlignment = Alignment.Center
        ) {
            // PLACEHOLDER: swap for your chef-hat icon
            Text("🧑‍🍳", fontSize = 20.sp)
        }
    }
}

/* ---------- Search ---------- */
@Composable
private fun SearchBar(onSearch: (String) -> Unit, modifier: Modifier = Modifier) {
    var query by remember { mutableStateOf("") }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(3.dp, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .background(SearchBg)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Search, null, tint = NavyText, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        TextField(
            value = query,
            onValueChange = { query = it; onSearch(it) },
            placeholder = { Text("Craving something?", fontSize = 12.sp, color = NavyText.copy(alpha = 0.7f)) },
            singleLine = true,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/* ---------- Hero banner ---------- */
@Composable
private fun HeroBanner() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .background(BannerGreen)
    ) {
        // Decorative circle behind the mascot
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 10.dp, y = 40.dp)
                .size(190.dp)
                .clip(CircleShape)
                .background(CircleGreen)
        )
        Text(
            text = "Your #1\nrecipe\nfinder!",
            color = NavyText,
            fontSize = 28.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 24.dp)
        )
        // PLACEHOLDER: swap for your hippo mascot Image(painterResource(...))
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp)
                .height(150.dp)
                .width(140.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("🦛", fontSize = 80.sp)
        }
    }
}

/* ---------- Category chips ---------- */
@Composable
private fun CategoryRow(onClick: (String) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(categories) { label ->
            Row(
                modifier = Modifier
                    .width(112.dp)
                    .height(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ChipPink)
                    .clickable { onClick(label) }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                // PLACEHOLDER: swap for your apple icon
                Text("🍎", fontSize = 13.sp)
                Spacer(Modifier.width(10.dp))
                Text(label, fontSize = 11.sp, color = NavyText, fontWeight = FontWeight.Medium)
            }
        }
    }
}

/* ---------- Cards ---------- */
@Composable
private fun CardHeader(title: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(title, color = NavyText, fontSize = 17.sp, fontWeight = FontWeight.Medium)
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight, null,
            tint = NavyText, modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun PantryCard(
    items: List<PantryItem>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .shadow(4.dp, RoundedCornerShape(6.dp))
            .clip(RoundedCornerShape(6.dp))
            .background(LavenderCard)
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        CardHeader("My Pantry", Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { PantryRow(it) }
        }
    }
}

@Composable
private fun PantryRow(item: PantryItem) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .shadow(3.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
                .border(BorderStroke(1.dp, LavenderCard), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            // PLACEHOLDER: swap for your ingredient illustration
            Text("🥦", fontSize = 26.sp)
        }
        Spacer(Modifier.width(8.dp))
        Column {
            Text(item.name, color = NavyText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text("x${item.quantity}", color = NavyText, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun YouCanMakeCard(onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(6.dp))
            .clip(RoundedCornerShape(6.dp))
            .background(LavenderCard)
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        CardHeader("You can make..", Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        // Recipe thumbnails (placeholder tiles; swap for AsyncImage when data is ready)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(LavenderLight)
                )
            }
        }
    }
}

@Composable
private fun GroceryListCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(4.dp))
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFFF3F4FA))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // PLACEHOLDER: ruled-paper lines; swap for your notebook doodle image
        Canvas(modifier = Modifier.matchParentSize()) {
            val gap = 14.dp.toPx()
            var y = gap
            while (y < size.height) {
                drawLine(
                    color = Color(0xFFC9CFE8),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
                y += gap
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Grocery List", color = NavyText, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight, null,
                tint = NavyText, modifier = Modifier.size(18.dp)
            )
        }
    }
}

/* ---------- Bottom navigation ---------- */
enum class BottomTab(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Default.Home),
    Search("Search", Icons.Default.Search),
    // PLACEHOLDER icons from core Material set; swap for book / apple icons
    Recipes("Recipes", Icons.Default.Favorite),
    Pantry("Pantry", Icons.Default.ShoppingCart),
    Profile("Profile", Icons.Default.Person)
}

@Composable
private fun CoverBottomBar(selected: BottomTab, onSelect: (BottomTab) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .navigationBarsPadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(NavGreen)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            BottomTab.entries.forEach { tab ->
                if (tab == BottomTab.Recipes) {
                    // Slot reserved for the raised center button
                    Spacer(Modifier.width(56.dp))
                } else {
                    NavItem(tab, selected == tab) { onSelect(tab) }
                }
            }
        }
        // Raised center "Recipes" button
        Column(
            modifier = Modifier
                .offset(y = (-4).dp)
                .clickable { onSelect(BottomTab.Recipes) },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .shadow(6.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Purple)
                    .border(2.dp, NavGreen, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(BottomTab.Recipes.icon, "Recipes", tint = Color.White)
            }
            Text("Recipes", fontSize = 9.sp, color = NavyText, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun NavItem(tab: BottomTab, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) Color.White else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(tab.icon, tab.label, tint = NavyText, modifier = Modifier.size(22.dp))
        Text(tab.label, fontSize = 9.sp, color = NavyText, textAlign = TextAlign.Center, fontWeight = FontWeight.Medium)
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
private fun TestScreenPreview() {
    MaterialTheme { HomeScreen() }
}