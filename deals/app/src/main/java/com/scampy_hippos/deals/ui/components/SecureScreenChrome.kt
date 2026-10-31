// Shared screen chrome so individual screens don't have to re-implement the
// header bar or bottom navigation bar every time.
// Header sourced from CanadaResourcesScreen.kt, bottom bar sourced from MessagingHome.kt (placeholder nav, TO BE REPLACED LATER TO MATCH NEW SECURE HOMESCREEN!).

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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.FloatingActionButton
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
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.SoftGreenHeader
import com.scampy_hippos.deals.ui.theme.White

// --- Shared Header Bar (styling matches CanadaResourcesScreen.kt) ---
@Composable
fun AppHeaderBar(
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
                    contentDescription = "Back to Secure Home",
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

// --- Shared Bottom Navigation Bar (sourced from MessagingHome.kt) ---
@Composable
fun AppBottomNavigationBar(
    onClose: () -> Unit = {},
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
                .shadow(elevation = 8.dp, shape = RoundedCornerShape(20.dp))
                .background(SoftGreenHeader, shape = RoundedCornerShape(20.dp))
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Equal-weight slots keep icon-to-icon spacing identical on both sides,
            // and keep the middle spacer (and therefore the FAB) exactly centered.
            BottomNavItem(icon = Icons.Default.Home, label = "Home", isSelected = false, modifier = Modifier.weight(1f))
            BottomNavItem(icon = Icons.Default.Person, label = "Contacts", isSelected = false, modifier = Modifier.weight(1f))

            // Spacer for floating center button
            Spacer(modifier = Modifier.width(48.dp))

            BottomNavItem(icon = Icons.Default.Call, label = "Call", isSelected = false, modifier = Modifier.weight(1f))
            BottomNavItem(icon = Icons.Default.Person, label = "Profile", isSelected = false, modifier = Modifier.weight(1f))
        }

        // Floating Center Button (X)
        FloatingActionButton(
            onClick = onClose,
            shape = CircleShape,
            containerColor = Purple,
            contentColor = White,
            modifier = Modifier
                .size(56.dp)
                .offset(y = (-12).dp)
                .shadow(elevation = 12.dp, shape = CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close",
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun BottomNavItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .padding(horizontal = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isSelected) Purple else Navy,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = if (isSelected) Purple else Navy
        )
    }
}

// --- Top Bar Buttons (sourced from CoverHomeScreen.kt's TopAppBarRow) ---
@Composable
fun MenuButton(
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
fun NotificationsButton(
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
            imageVector = Icons.Default.NotificationsNone,
            contentDescription = "Notifications",
            tint = Color.White,
            modifier = Modifier.size(25.dp)
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 392, heightDp = 150, name = "Header Bar")
@Composable
fun AppHeaderBarPreview() {
    MaterialTheme {
        AppHeaderBar(title = "Preview Title")
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 392, heightDp = 150, name = "Bottom Navigation Bar")
@Composable
fun AppBottomNavigationBarPreview() {
    MaterialTheme {
        AppBottomNavigationBar()
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 150, heightDp = 80, name = "Top Bar Buttons")
@Composable
fun TopBarButtonsPreview() {
    MaterialTheme {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MenuButton()
            NotificationsButton()
        }
    }
}
