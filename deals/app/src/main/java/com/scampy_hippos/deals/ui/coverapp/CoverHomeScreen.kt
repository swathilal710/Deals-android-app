package com.scampy_hippos.deals.ui.coverapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
                    TopAppBarRow()
                }
            }

            // Search Bar (padded)
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SearchBar()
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
                    MealButton(title = "Breakfast")
                    MealButton(title = "Lunch")
                    MealButton(title = "Dinner")
                    MealButton(title = "Dessert")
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
                Spacer(modifier = Modifier.height(100.dp))
            }
        }

        // Sticky floating nav bar - overlays the scrollable content instead of docking in a
        // Scaffold slot.
        PantryBottomNavigationBar(
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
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
            Icon(ImageVector.vectorResource(id = R.drawable.broccoli), contentDescription = null, tint = Purple, modifier = Modifier.size(18.dp))
        }
        Column {
            Text(text = "Vegetable", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Navy)
            Text(text = "x2", fontSize = 11.sp, color = Color.Gray)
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