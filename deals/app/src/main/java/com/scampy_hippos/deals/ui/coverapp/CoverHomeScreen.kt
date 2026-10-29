package com.scampy_hippos.deals.ui.coverapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontWeight.Companion.Bold
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scampy_hippos.deals.R
import com.scampy_hippos.deals.ui.theme.*
import androidx.compose.ui.res.painterResource

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.White
                ) {
                    HomeScreen()
                }
            }
        }
    }
}

// Custom Colors matching the theme
val GreenNavBg = Color(0xFFE2EFE7)

@Composable
fun HomeScreen() {
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = Color.White,
        bottomBar = {
            CustomBottomBar(selectedTab = selectedTab, onTabSelected = { selectedTab = it })
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Bar Row (Menu & Notifications only, padded)
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    TopAppBarRow()
                }
            }

            // Search Bar (padded)
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SearchBar()
                }
            }

            // Banner Card (Hippo & Recipe Finder) - Full Width Edge-to-Edge
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .background(SoftGreenHeader)
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(180.dp),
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
                    // Placeholder for Hippo Illustration on the right
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 10.dp)
                            .size(130.dp)
                            .background(Color.LightGray.copy(alpha = 0.3f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Hippo Art", fontSize = 12.sp, color = Color.Gray)
                    }
                }
            }

            // Horizontally Scrollable Meal Type Filter Buttons (Breakfast, Lunch, Dinner, Dessert)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MealButton(title = "Breakfast")
                    MealButton(title = "Lunch")
                    MealButton(title = "Dinner")
                    MealButton(title = "Dessert")
                }
            }

            // Main Content Section: Two Columns (My Pantry vs You Can Make / Grocery List)
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Left Column: My Pantry
                        Card(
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
                                    Text(text = "My Pantry", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Navy)
                                    Icon(Icons.Default.ChevronRight, contentDescription = "More", tint = Navy, modifier = Modifier.size(18.dp))
                                }

                                // Pantry Items List
                                repeat(4) {
                                    PantryItemRow()
                                }
                            }
                        }

                        // Right Column: You can make... & Grocery List
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // You can make... Card
                            Card(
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
                                        Text(text = "You can make...", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Navy)
                                        Icon(Icons.Default.ChevronRight, contentDescription = "More", tint = Navy, modifier = Modifier.size(18.dp))
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        repeat(3) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(65.dp)
                                                    .background(Color.White, RoundedCornerShape(12.dp))
                                            )
                                        }
                                    }
                                }
                            }

                            // Grocery List Card
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.3f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(110.dp)
                                        .background(Color(0xFFFAF8F5))
                                        .padding(14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(text = "Grocery List", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Navy)
                                        Icon(Icons.Default.ChevronRight, contentDescription = "More", tint = Navy, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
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
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .shadow(12.dp, RoundedCornerShape(14.dp))
                    .background(Purple, RoundedCornerShape(14.dp))
                    .clickable(enabled = interactive) {
                        isMenuExpanded = true
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Menu",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }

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

        IconButton(
            onClick = { },
            modifier = Modifier
                .size(48.dp)
                .shadow(12.dp, CircleShape)
                .background(Purple, CircleShape)
                .clickable(enabled = interactive) {},
        ) {
            Icon(
                imageVector = Icons.Default.NotificationsNone,
                contentDescription = "Notifications",
                tint = Color.White,
                modifier = Modifier.size(25.dp)
            )
        }
    }
}

@Composable
private fun SearchBar(
    interactive: Boolean = true
) {
    var searchText by remember { mutableStateOf("") }

    OutlinedTextField(
        readOnly = !interactive,
        value = searchText,
        onValueChange = { searchText = it },
        placeholder = {
            Text("Craving something?", color = Navy.copy(alpha = 0.5f))
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search",
                tint = Navy,
                modifier = Modifier.size(26.dp)
            )
        },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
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
}

@Composable
fun MealButton(title: String) {
    Surface(
        modifier = Modifier.height(40.dp),
        shape = RoundedCornerShape(20.dp),
        color = LightPurple,
        onClick = {}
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

@Composable
fun PantryItemRow() {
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
            Icon(Icons.Default.Eco, contentDescription = null, tint = Purple, modifier = Modifier.size(18.dp))
        }
        Column {
            Text(text = "Vegetable", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Navy)
            Text(text = "x2", fontSize = 11.sp, color = Color.Gray)
        }
    }
}

@Composable
fun CustomBottomBar(selectedTab: Int, onTabSelected: (Int) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .height(64.dp)
                .fillMaxWidth()
                .background(SoftGreenHeader, RoundedCornerShape(32.dp))
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomBarItem(
                painter = painterResource(id = R.drawable.home_icon),
                label = "Home",
                isSelected = selectedTab == 0
            ) { onTabSelected(0) }

            BottomBarItem(
                painter = painterResource(id = R.drawable.search_icon), // replace with your search icon drawable
                label = "Search",
                isSelected = selectedTab == 1
            ) { onTabSelected(1) }

// Spacer for center floating action button
            Spacer(modifier = Modifier.width(36.dp))

            BottomBarItem(
                painter = painterResource(id = R.drawable.apple_icon), // replace with your pantry/kitchen icon drawable
                label = "Pantry",
                isSelected = selectedTab == 3
            ) { onTabSelected(3) }

            BottomBarItem(
                painter = painterResource(id = R.drawable.user_icon),
                label = "Profile",
                isSelected = selectedTab == 4
            ) { onTabSelected(4) }
        }

        // Floating Center Button (Recipes)
        Box(
            modifier = Modifier
                .size(56.dp)
                .background(Purple, CircleShape)
                .clickable { onTabSelected(2) },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.book_icon),
                contentDescription = "Recipes",
                tint = Color.White,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
fun BottomBarItem(painter: androidx.compose.ui.graphics.painter.Painter, label: String, isSelected: Boolean, onClick: () -> Unit) {
    val background = if (isSelected) White else Color.Transparent
    val tint = Navy

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                painter = painter,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// --- Preview Section ---

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 360, heightDp = 800)
@Composable
fun CoverHomeScreenPreview() {
    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.White
        ) {
            HomeScreen()
        }
    }
}