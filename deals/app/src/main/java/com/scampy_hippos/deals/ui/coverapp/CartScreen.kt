package com.scampy_hippos.deals.ui.coverapp

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scampy_hippos.deals.R
import com.scampy_hippos.deals.ui.theme.Lavender
import com.scampy_hippos.deals.ui.theme.MintBackground
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.White

// ============================================================================
// CART SCREEN (EMPTY STATE)
// ============================================================================

@Composable
fun CartScreen(
    onHomeClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onTutorialClick: () -> Unit = {},
    onCheckoutClick: () -> Unit = {}
) {
    Scaffold(
        containerColor = Color.White,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            CartDealsBottomBar(
                onCartClick = {},
                onProfileClick = onProfileClick
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(4.dp))

                // Top App Bar Row
                CartTopAppBarRow(
                    onTutorialClick = onTutorialClick,
                    onProfileClick = onProfileClick
                )

                Spacer(modifier = Modifier.weight(0.4f))

                // Empty Cart Illustration
                Image(
                    painter = painterResource(id = R.drawable.emptyshoppingcart),
                    contentDescription = "Empty Cart Illustration",
                    modifier = Modifier.size(120.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Empty Cart Message
                Text(
                    text = "Your cart is currently empty!\nGo to home or search to find amazing deals.",
                    color = Navy,
                    fontSize = 19.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )

                Spacer(modifier = Modifier.weight(0.5f))
            }

            // Checkout Button positioned closer to the bottom bar on the right (Greyed-out / Disabled state)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(end = 16.dp, bottom = 16.dp),
                contentAlignment = Alignment.BottomEnd
            ) {
                Button(
                    onClick = onCheckoutClick,
                    enabled = false, // Disables interaction
                    colors = ButtonDefaults.buttonColors(
                        disabledContainerColor = Color(0xFFE0E0E0), // Muted grey background
                        disabledContentColor = Color(0xFF9E9E9E)    // Muted grey text/content color
                    ),
                    shape = RoundedCornerShape(16.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    modifier = Modifier.height(46.dp)
                ) {
                    Text(
                        text = "Checkout",
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

// ============================================================================
// TOP APP BAR ROW COMPONENT
// ============================================================================

@Composable
private fun CartTopAppBarRow(
    onTutorialClick: () -> Unit = {},
    onProfileClick: () -> Unit = {}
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
                    .clickable { isMenuExpanded = true },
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
                expanded = isMenuExpanded,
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

// ============================================================================
// BOTTOM BAR WITH OPAQUE CART BUTTON
// ============================================================================

@Composable
private fun CartDealsBottomBar(
    onCartClick: () -> Unit,
    onProfileClick: () -> Unit,
    interactive: Boolean = true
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
            CartNavigationCircle(icon = Icons.Default.Home, contentDescription = "Home", enabled = interactive) {}
            CartNavigationCircle(icon = Icons.Default.Search, contentDescription = "Search", enabled = interactive) {}
            Spacer(Modifier.width(62.dp))
            CartNavigationCircle(icon = Icons.Default.FavoriteBorder, contentDescription = "Favorites", enabled = interactive) {}
            CartNavigationCircle(icon = Icons.Default.PersonOutline, contentDescription = "Profile", enabled = interactive, onClick = onProfileClick)
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(62.dp),
            contentAlignment = Alignment.Center
        ) {
            FloatingActionButton(
                onClick = {
                    if (interactive) onCartClick()
                },
                modifier = Modifier.size(62.dp),
                shape = CircleShape,
                containerColor = MintBackground.copy(1.0f), // Fully opaque background color
                contentColor = White
            ) {
                Icon(
                    imageVector = Icons.Default.ShoppingCart,
                    contentDescription = "Cart",
                    tint = White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
private fun CartNavigationCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
// PREVIEW
// ============================================================================

@Preview(showBackground = true)
@Composable
fun CartScreenPreview() {
    CartScreen()
}