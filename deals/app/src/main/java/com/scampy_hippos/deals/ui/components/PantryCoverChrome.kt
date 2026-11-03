package com.scampy_hippos.deals.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scampy_hippos.deals.R
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.SoftGreenHeader
import com.scampy_hippos.deals.ui.theme.White
import androidx.compose.ui.res.vectorResource
// --- Shared Header Bar (styling matches CanadaResourcesScreen.kt) ---
@Composable
fun PantryHeaderBar(
    title: String,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(110.dp)
            .shadow(elevation = 4.dp),
        color = SoftGreenHeader,
        shape = RectangleShape
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 20.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            // Solid Back Button with proper shadow placement
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .shadow(elevation = 12.dp, shape = RoundedCornerShape(14.dp))
                    .clip(RoundedCornerShape(14.dp))
                    .background(Purple)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }

            Spacer(modifier = Modifier.width(24.dp))

            Text(
                text = title,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Navy
            )
        }
    }
}

// --- Top Bar Buttons (menu + notifications, Cover app) ---
@Composable
fun PantryMenuButton(
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .shadow(elevation = 12.dp, shape = RoundedCornerShape(14.dp))
            .background(Purple, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Menu,
            contentDescription = "Menu",
            tint = Color.White,
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
fun PantryNotificationsButton(
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    // Shows a dot when there are notifications the user hasn't looked at
    hasUnseen: Boolean = false
) {
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .shadow(elevation = 12.dp, shape = CircleShape)
                .background(Purple, CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.NotificationsNone,
                contentDescription = if (hasUnseen) "Notifications, new" else "Notifications",
                tint = Color.White,
                modifier = Modifier.size(25.dp)
            )
        }
        if (hasUnseen) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(14.dp)
                    .background(Color.White, CircleShape)
                    .padding(2.dp)
                    .background(Color(0xFFE53935), CircleShape)
            )
        }
    }
}

@Composable
fun PantryAddButton(
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .shadow(elevation = 12.dp, shape = CircleShape)
            .background(Purple, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Add",
            tint = Color.White,
            modifier = Modifier.size(26.dp)
        )
    }
}

// --- Bottom Navigation Bar (Home / Search / Pantry / Profile + Recipes, Cover app) ---
@Composable
fun PantryBottomNavigationBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(SoftGreenHeader, shape = RoundedCornerShape(32.dp))
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PantryNavItem(icon = ImageVector.vectorResource(id = R.drawable.home), label = "Home", isSelected = selectedTab == 0) { onTabSelected(0) }
            PantryNavItem(icon = Icons.Default.Search, label = "Search", isSelected = selectedTab == 1) { onTabSelected(1) }

            // Spacer for center floating action button
            Spacer(modifier = Modifier.width(36.dp))

            PantryNavItem(icon = ImageVector.vectorResource(id = R.drawable.apple), label = "Pantry", isSelected = selectedTab == 3) { onTabSelected(3) }
            PantryNavItem(icon = ImageVector.vectorResource(id = R.drawable.user), label = "Profile", isSelected = selectedTab == 4) { onTabSelected(4) }
        }

        // Floating Center Button (Recipes)
        Column(
            modifier = Modifier
                .offset(y = (-4).dp)
                .clickable { onTabSelected(2) },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .shadow(elevation = 6.dp, shape = CircleShape)
                    .background(Purple, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = ImageVector.vectorResource(id = R.drawable.book),
                    contentDescription = "Recipes",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = "Recipes",
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                color = Navy
            )
        }
    }
}

@Composable
fun PantryNavItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (isSelected) White else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Navy,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = Navy
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 392, heightDp = 150, name = "Header Bar")
@Composable
fun PantryHeaderBarPreview() {
    MaterialTheme {
        PantryHeaderBar(title = "Preview Title")
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 392, heightDp = 150, name = "Bottom Navigation Bar")
@Composable
fun PantryBottomNavigationBarPreview() {
    MaterialTheme {
        PantryBottomNavigationBar(selectedTab = 0, onTabSelected = {})
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 150, heightDp = 80, name = "Top Bar Buttons")
@Composable
fun PantryTopBarButtonsPreview() {
    MaterialTheme {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            PantryMenuButton()
            PantryNotificationsButton()
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 80, heightDp = 80, name = "Add Button")
@Composable
fun PantryAddButtonPreview() {
    MaterialTheme {
        PantryAddButton()
    }
}
