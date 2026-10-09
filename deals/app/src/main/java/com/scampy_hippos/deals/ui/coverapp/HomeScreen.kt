package com.scampy_hippos.deals.ui.coverapp

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scampy_hippos.deals.R
import com.scampy_hippos.deals.ui.theme.Lavender
import com.scampy_hippos.deals.ui.theme.MintBackground
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleMint
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.White

// ============================================================================
// DATA MODELS
// ============================================================================

private data class CategoryItem(
    val title: String,
    @DrawableRes val iconRes: Int
)

// ============================================================================
// MAIN HOME SCREEN
// ============================================================================

@Composable
fun HomeScreen(
    onCartClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Scaffold(
        containerColor = Color.White,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            DealsBottomBar(
                onCartClick = onCartClick,
                onProfileClick = onProfileClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Padded top bar & search bar
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                TopAppBarRow()
            }
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                SearchBar()
            }

            // Edge-to-edge Hero Banner
            HeroBanner()

            // Scrollable categories row
            CategoriesRow()

            // Padded deals grid
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                DealsGrid()
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

// ============================================================================
// SCREEN SECTIONS
// ============================================================================

@Composable
private fun TopAppBarRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .shadow(12.dp, RoundedCornerShape(14.dp))
                .background(Purple, RoundedCornerShape(14.dp))
                .clickable { },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Menu,
                contentDescription = "Menu",
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }

        IconButton(
            onClick = { },
            modifier = Modifier
                .size(48.dp)
                .shadow(12.dp, CircleShape)
                .background(Lavender, CircleShape)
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
private fun SearchBar() {
    var searchText by remember { mutableStateOf("") }

    OutlinedTextField(
        value = searchText,
        onValueChange = { searchText = it },
        placeholder = {
            Text("Search for...", color = Navy.copy(alpha = 0.5f))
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
private fun HeroBanner() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
    ) {
        // Mint Background
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .background(MintBackground)
                .align(Alignment.BottomCenter)
        )

        // Hero Image - Adjust height/width directly to scale visually
        Image(
            painter = painterResource(id = R.drawable.hero_fruits),
            contentDescription = "Grocery bag",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .height(230.dp) // <-- Change this height to scale the bag up or down
                .offset(x = 80.dp, y = 0.dp), // <-- Small positive offset so it sits nicely at the edge
            contentScale = ContentScale.FillHeight
        )

        // Hero Text
        Text(
            text = "All the best\ndeals in\none place",
            color = Navy,
            fontSize = 32.sp,
            lineHeight = 40.sp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 28.dp, bottom = 25.dp)
        )
    }
}

@Composable
private fun CategoriesRow() {
    val categories = remember {
        listOf(
            CategoryItem("Produce", R.drawable.apple),
            CategoryItem("Bakery", R.drawable.croissant),
            CategoryItem("Entertainment", R.drawable.controller),
            CategoryItem("Appliances", R.drawable.blender),
            CategoryItem("Furniture", R.drawable.lamp),
            CategoryItem("Meat", R.drawable.meat)
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        categories.forEach { category ->
            CategoryButton(
                text = category.title,
                iconRes = category.iconRes
            )
        }
    }
}

@Composable
private fun DealsGrid() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(290.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DealCard(
                title = "Home\nmust-haves",
                imageRes = R.drawable.bedroom_cover,
                textColor = Navy,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            DealCard(
                title = "Budget-friendly\ndinners",
                imageRes = R.drawable.pizza_cover,
                textColor = White,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }

        DealCard(
            title = "For them",
            imageRes = R.drawable.dog_cover,
            textColor = Lavender,
            textAlignment = Alignment.BottomStart,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
    }
}

// ============================================================================
// REUSABLE COMPONENTS
// ============================================================================

@Composable
fun CategoryButton(
    text: String,
    @DrawableRes iconRes: Int
) {
    Row(
        modifier = Modifier
            .shadow(8.dp, RoundedCornerShape(14.dp))
            .background(PaleMint, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = text,
            tint = Navy,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            color = Navy,
            fontSize = 12.sp
        )
    }
}

@Composable
fun DealCard(
    title: String,
    @DrawableRes imageRes: Int,
    textColor: Color,
    modifier: Modifier = Modifier,
    textAlignment: Alignment = Alignment.TopStart
) {
    Box(
        modifier = modifier
            .shadow(8.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
    ) {
        Image(
            painter = painterResource(id = imageRes),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Text(
            text = title,
            fontSize = 20.sp,
            lineHeight = 21.sp,
            color = textColor,
            style = TextStyle(
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.35f),
                    offset = Offset(2f, 3f),
                    blurRadius = 5f
                )
            ),
            modifier = Modifier
                .align(textAlignment)
                .padding(12.dp)
        )
    }
}

@Composable
fun DealsBottomBar(
    onCartClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(90.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .align(Alignment.BottomCenter)
                .background(
                    color = Navy.copy(alpha = 0.75f),
                    shape = RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)
                )
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            NavigationCircle(icon = Icons.Default.Home, contentDescription = "Home") { }
            NavigationCircle(icon = Icons.Default.Search, contentDescription = "Search") { }

            Spacer(Modifier.width(62.dp))

            NavigationCircle(icon = Icons.Default.FavoriteBorder, contentDescription = "Favorites") { }
            NavigationCircle(icon = Icons.Default.PersonOutline, contentDescription = "Profile", onClick = onProfileClick)
        }

        FloatingActionButton(
            onClick = onCartClick,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(62.dp),
            shape = CircleShape,
            containerColor = MintBackground.copy(1.0f),
            contentColor = Color.White
        ) {
            Icon(
                imageVector = Icons.Default.ShoppingCart,
                contentDescription = "Cart",
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
fun NavigationCircle(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(50.dp)
            .shadow(8.dp, CircleShape)
            .background(Purple, CircleShape)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(27.dp)
        )
    }
}

// ============================================================================
// PREVIEW
// ============================================================================

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    HomeScreen(
        onCartClick = {},
        onProfileClick = {}
    )
}