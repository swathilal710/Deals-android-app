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
import androidx.compose.foundation.border
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.text.font.FontWeight

// ============================================================================
// DATA MODELS
// ============================================================================

private data class CategoryItem(
    val title: String,
    @param:DrawableRes
    @field:DrawableRes
    val iconRes: Int
)
enum class CoverTutorialHighlight {
    CATEGORIES,
    SEARCH,
    CART
}

// ============================================================================
// MAIN HOME SCREEN
// ============================================================================

@Composable
fun HomeScreen(
    onCartClick: () -> Unit,
    onProfileClick: () -> Unit,
    onTutorialClick: () -> Unit = {},
    onFavoritesClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onSearch: (String) -> Unit = {},
    onPantryClick: () -> Unit = {}
) {
    Scaffold(
        containerColor = Color.White,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            DealsBottomBar(
                onCartClick = onCartClick,
                onProfileClick = onProfileClick,
                onFavoritesClick = onFavoritesClick,
                onSearchClick = onSearchClick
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
                TopAppBarRow(
                    onTutorialClick = onTutorialClick,
                    onProfileClick = onProfileClick
                )
            }
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                SearchBar(onSearch = onSearch)
            }

            // Edge-to-edge Hero Banner
            HeroBanner()

            // Scrollable categories row
            CategoriesRow()

            // Padded deals grid
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                DealsGrid(onForThemClick = onPantryClick)
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

// ============================================================================
// SCREEN SECTIONS
// ============================================================================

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

        // Hippo Mascot App Logo & Title
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .shadow(8.dp, CircleShape)
                    .background(Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.hippo_mascot),
                    contentDescription = "DEALS Hippo Logo",
                    modifier = Modifier.size(38.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "DEALS",
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                color = Navy
            )
        }

        IconButton(
            onClick = { },
            modifier = Modifier
                .size(48.dp)
                .shadow(12.dp, CircleShape)
                .background(Lavender, CircleShape)
                .clickable(enabled = interactive) {
                },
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
    interactive: Boolean = true,
    onSearch: (String) -> Unit = {}
) {
    var searchText by remember { mutableStateOf("") }

    OutlinedTextField(
        readOnly = !interactive,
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
        // The keyboard's search key opens the Search screen with this text
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = {
            if (searchText.isNotBlank()) onSearch(searchText.trim())
        }),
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

        // Hero Image
        Image(
            painter = painterResource(id = R.drawable.hero_fruits),
            contentDescription = "Grocery bag",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .height(230.dp)
                .offset(x = 80.dp, y = 0.dp),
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
private fun DealsGrid(onForThemClick: () -> Unit = {}) {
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
            // Opens the pantry
            onClick = onForThemClick,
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
    textAlignment: Alignment = Alignment.TopStart,
    onClick: (() -> Unit)? = null
) {
    Box(
        modifier = modifier
            .shadow(8.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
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
    onProfileClick: () -> Unit,
    onFavoritesClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    interactive: Boolean = true,
    highlightCartForTutorial: Boolean = false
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
                    shape = RoundedCornerShape(
                        topStart = 5.dp,
                        topEnd = 5.dp
                    )
                )
                .padding(horizontal = 10.dp)
                .then(
                    if (highlightCartForTutorial) {
                        Modifier.blur(4.dp).alpha(0.4f)
                    } else {
                        Modifier
                    }
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            NavigationCircle(
                icon = Icons.Default.Home,
                contentDescription = "Home",
                enabled = interactive
            ) {}

            NavigationCircle(
                icon = Icons.Default.Search,
                contentDescription = "Search",
                enabled = interactive,
                onClick = onSearchClick
            )

            Spacer(Modifier.width(62.dp))

            NavigationCircle(
                icon = Icons.Default.FavoriteBorder,
                contentDescription = "Favorites",
                enabled = interactive,
                onClick = onFavoritesClick
            )

            NavigationCircle(
                icon = Icons.Default.PersonOutline,
                contentDescription = "Profile",
                enabled = interactive,
                onClick = onProfileClick
            )
        }

        // Keep the actual cart button, with a spotlight in tutorial mode.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(
                    if (highlightCartForTutorial) 76.dp else 62.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            if (highlightCartForTutorial) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(Purple, CircleShape)
                )
            }

            FloatingActionButton(
                onClick = {
                    if (interactive) onCartClick()
                },
                modifier = Modifier.size(62.dp),
                shape = CircleShape,
                containerColor = MintBackground.copy(1.0f), // Fully opaque background color[cite: 1]
                contentColor = White
            ) {
                Icon(
                    imageVector = Icons.Default.ShoppingCart,
                    contentDescription = "Cart",
                    tint = White,
                    modifier = Modifier.size(28.dp)
                )
            }

            if (highlightCartForTutorial) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-4).dp)
                        .background(
                            Purple,
                            RoundedCornerShape(6.dp)
                        )
                        .padding(
                            horizontal = 5.dp,
                            vertical = 2.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowDownward,
                        contentDescription = null,
                        tint = White,
                        modifier = Modifier.size(10.dp)
                    )
                    Text(
                        text = "CART",
                        color = White,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun NavigationCircle(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(50.dp)
            .shadow(8.dp, CircleShape)
            .background(Purple, CircleShape)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = White,
            modifier = Modifier.size(27.dp)
        )
    }
}

// ============================================================================
// COVER TUTORIAL PREVIEW
// ============================================================================

@Composable
fun CoverTutorialPreview(
    highlight: CoverTutorialHighlight,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(
                2.dp,
                Lavender.copy(alpha = 0.8f),
                RoundedCornerShape(18.dp)
            )
    ) {
        when (highlight) {
            CoverTutorialHighlight.CATEGORIES -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    CoverPreviewSpotlight(
                        highlighted = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                    ) {
                        SearchBar(interactive = false)
                    }

                    CoverCroppedSection(
                        height = 90.dp,
                        contentHeight = 220.dp,
                        contentOffsetY = (-55).dp
                    ) {
                        CoverPreviewSpotlight(
                            highlighted = false,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            HeroBanner()
                        }
                    }

                    CoverPreviewSpotlight(
                        highlighted = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CategoriesRow()
                    }

                    CoverCroppedSection(
                        height = 45.dp,
                        contentHeight = 290.dp,
                        contentOffsetY = (-100).dp
                    ) {
                        CoverPreviewSpotlight(
                            highlighted = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            DealsGrid()
                        }
                    }
                }
            }

            CoverTutorialHighlight.SEARCH -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    CoverPreviewSpotlight(
                        highlighted = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                    ) {
                        TopAppBarRow(interactive = false)
                    }

                    CoverPreviewSpotlight(
                        highlighted = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                    ) {
                        SearchBar(interactive = false)
                    }

                    CoverCroppedSection(
                        height = 90.dp,
                        contentHeight = 220.dp,
                        contentOffsetY = (-65).dp
                    ) {
                        CoverPreviewSpotlight(
                            highlighted = false,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            HeroBanner()
                        }
                    }

                    CoverPreviewSpotlight(
                        highlighted = false,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CategoriesRow()
                    }
                }
            }

            CoverTutorialHighlight.CART -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    CoverPreviewSpotlight(
                        highlighted = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                    ) {
                        SearchBar(interactive = false)
                    }

                    CoverPreviewSpotlight(
                        highlighted = false,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CategoriesRow()
                    }

                    CoverCroppedSection(
                        height = 60.dp,
                        contentHeight = 290.dp,
                        contentOffsetY = (-160).dp
                    ) {
                        CoverPreviewSpotlight(
                            highlighted = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            DealsGrid()
                        }
                    }

                    DealsBottomBar(
                        onCartClick = {},
                        onProfileClick = {},
                        interactive = false,
                        highlightCartForTutorial = true
                    )
                }
            }
        }
    }
}

@Composable
private fun CoverPreviewSpotlight(
    highlighted: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier) {
        Box(
            modifier = Modifier.then(
                if (highlighted) {
                    Modifier.border(
                        width = 2.dp,
                        color = Purple,
                        shape = RoundedCornerShape(12.dp)
                    )
                } else {
                    Modifier
                        .blur(4.dp)
                        .alpha(0.35f)
                }
            ),
            content = content
        )

        if (highlighted) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(y = (-5).dp)
                    .background(
                        Purple,
                        RoundedCornerShape(6.dp)
                    )
                    .padding(
                        horizontal = 5.dp,
                        vertical = 2.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowDownward,
                    contentDescription = null,
                    tint = White,
                    modifier = Modifier.size(10.dp)
                )

                Text(
                    text = "TAP HERE",
                    color = White,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun CoverCroppedSection(
    height: androidx.compose.ui.unit.Dp,
    contentHeight: androidx.compose.ui.unit.Dp,
    contentOffsetY: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .height(height)
            .clipToBounds()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .requiredHeight(contentHeight)
                .offset(y = contentOffsetY),
            content = content
        )
    }
}

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    HomeScreen(
        onCartClick = {},
        onProfileClick = {}
    )
}