package com.scampy_hippos.deals.ui.coverapp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.scampy_hippos.deals.ui.components.PantryBottomNavigationBar
import com.scampy_hippos.deals.ui.components.PantryMenuButton
import com.scampy_hippos.deals.ui.components.PantryNotificationsButton
import com.scampy_hippos.deals.viewmodel.coverVM.RecipeNotificationsViewModel

// ============================================================================
// Shared top and bottom bars for the cover app's screens (CoverApp v2 style).
// ============================================================================

/** Bottom-bar tabs, in PantryBottomNavigationBar's order. NONE highlights nothing. */
internal object CoverTab {
    const val NONE = -1
    const val HOME = 0
    const val SEARCH = 1
    const val RECIPES = 2
    const val PANTRY = 3
    const val PROFILE = 4
}

/** Gap between the top of the safe area and the menu / notification buttons, as on CoverHomeScreen. */
internal val CoverTopBarTopPadding = 12.dp

/**
 * Menu (App Tutorial, Account / Sign In) on the left, notifications on the right (with a dot
 * while there are recipe suggestions the user hasn't seen).
 * Put it first on the screen, straight under the safe-drawing padding with no spacer above, so
 * the buttons sit at the same height on every cover screen.
 */
@Composable
internal fun CoverTopAppBarRow(
    onTutorialClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    notificationsViewModel: RecipeNotificationsViewModel? =
        if (LocalInspectionMode.current) null else hiltViewModel()
) {
    var isMenuExpanded by remember { mutableStateOf(false) }
    val unseenCount by notificationsViewModel?.unseenCount?.collectAsState()
        ?: remember { mutableIntStateOf(0) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = CoverTopBarTopPadding),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            PantryMenuButton(onClick = { isMenuExpanded = true })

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
                    leadingIcon = { Icon(Icons.Default.PersonOutline, contentDescription = null) }
                )
                DropdownMenuItem(
                    text = { Text("Account / Sign In") },
                    onClick = {
                        isMenuExpanded = false
                        onProfileClick()
                    },
                    leadingIcon = { Icon(Icons.Default.PersonOutline, contentDescription = null) }
                )
            }
        }

        PantryNotificationsButton(onClick = onNotificationsClick, hasUnseen = unseenCount > 0)
    }
}

/**
 * The floating green bottom bar, with each tab going where its label says.
 * Profile is a hidden entrance to the safety app.
 * Overlay it at the bottom of a Box with windowInsetsPadding(WindowInsets.safeDrawing) (not a
 * Scaffold slot), so it sits at the same height on every screen, and leave ~100dp of bottom padding
 * in scrolling content so nothing ends up hidden behind it.
 */
@Composable
internal fun CoverBottomBar(
    selectedTab: Int,
    onHomeClick: () -> Unit,
    onSearchClick: () -> Unit,
    onRecipesClick: () -> Unit,
    onPantryClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    PantryBottomNavigationBar(
        selectedTab = selectedTab,
        onTabSelected = { tab ->
            when (tab) {
                CoverTab.HOME -> onHomeClick()
                CoverTab.SEARCH -> onSearchClick()
                CoverTab.RECIPES -> onRecipesClick()
                CoverTab.PANTRY -> onPantryClick()
                CoverTab.PROFILE -> onProfileClick()
            }
        },
        modifier = modifier
    )
}
