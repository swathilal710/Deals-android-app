package com.scampy_hippos.deals.ui.coverapp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.scampy_hippos.deals.data.model.FavoriteRecipeEntity
import com.scampy_hippos.deals.data.model.RecipeNotificationEntity
import com.scampy_hippos.deals.data.model.toFavoriteEntity
import com.scampy_hippos.deals.ui.theme.Lavender
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleLavenderCard
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.viewmodel.coverVM.RecipeNotificationsViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

// ============================================================================
// NOTIFICATIONS SCREEN
// Opened from the bell on every cover screen. Each push notification ("You have a new recipe
// suggestion") leaves a random recipe here, newest first. Stored on the phone only.
// ============================================================================

@Composable
fun NotificationsScreen(
    onHomeClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onRecipesClick: () -> Unit = {},
    onPantryClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onTutorialClick: () -> Unit = {},
    onRecipeClick: (FavoriteRecipeEntity) -> Unit = {},
    notificationsViewModel: RecipeNotificationsViewModel? =
        if (LocalInspectionMode.current) null else hiltViewModel()
) {
    val notifications by notificationsViewModel?.notifications?.collectAsState()
        ?: remember { mutableStateOf(emptyList<RecipeNotificationEntity>()) }
    val isFetching by notificationsViewModel?.isFetching?.collectAsState()
        ?: remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { notificationsViewModel?.onScreenOpened() }

    NotificationsScreenContent(
        notifications = notifications,
        isFetching = isFetching,
        onHomeClick = onHomeClick,
        onSearchClick = onSearchClick,
        onRecipesClick = onRecipesClick,
        onPantryClick = onPantryClick,
        onProfileClick = onProfileClick,
        onTutorialClick = onTutorialClick,
        onRecipeClick = onRecipeClick,
        onRetry = { notificationsViewModel?.fetchMissingRecipes() },
        onRemove = { notificationsViewModel?.remove(it.id) },
        onClearAll = { notificationsViewModel?.clearAll() }
    )
}

@Composable
fun NotificationsScreenContent(
    notifications: List<RecipeNotificationEntity>,
    isFetching: Boolean = false,
    now: Long = System.currentTimeMillis(),
    onHomeClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onRecipesClick: () -> Unit = {},
    onPantryClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onTutorialClick: () -> Unit = {},
    onRecipeClick: (FavoriteRecipeEntity) -> Unit = {},
    onRetry: () -> Unit = {},
    onRemove: (RecipeNotificationEntity) -> Unit = {},
    onClearAll: () -> Unit = {}
) {
    // No Scaffold: the green bottom bar floats over the content, like the other cover screens
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .background(Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Already here, so the bell does nothing
            CoverTopAppBarRow(
                onTutorialClick = onTutorialClick,
                onProfileClick = onProfileClick
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Notifications",
                    color = Navy,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                if (notifications.isNotEmpty()) {
                    TextButton(onClick = onClearAll) {
                        Text("Clear all", color = Purple, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (notifications.isEmpty()) {
                Spacer(modifier = Modifier.weight(0.4f))

                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .background(Lavender.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsNone,
                        contentDescription = null,
                        tint = Purple,
                        modifier = Modifier.size(64.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "No notifications yet!\nNew recipe suggestions will show up here.",
                    color = Navy,
                    fontSize = 19.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )

                Spacer(modifier = Modifier.weight(0.6f))
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    // Room for the floating bottom bar below the last row
                    contentPadding = PaddingValues(top = 8.dp, bottom = 100.dp)
                ) {
                    items(notifications, key = { it.id }) { notification ->
                        NotificationRow(
                            notification = notification,
                            timeLabel = receivedLabel(notification.receivedAt, now),
                            isFetching = isFetching,
                            onClick = {
                                if (notification.isPending) onRetry()
                                else onRecipeClick(notification.toFavoriteEntity())
                            },
                            onRemove = { onRemove(notification) }
                        )
                    }
                }
            }
        }

        CoverBottomBar(
            selectedTab = CoverTab.NONE,
            onHomeClick = onHomeClick,
            onSearchClick = onSearchClick,
            onRecipesClick = onRecipesClick,
            onPantryClick = onPantryClick,
            onProfileClick = onProfileClick,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

// ============================================================================
// NOTIFICATION ROW
// ============================================================================

@Composable
private fun NotificationRow(
    notification: RecipeNotificationEntity,
    timeLabel: String,
    isFetching: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PaleLavenderCard),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NotificationThumbnail(notification)

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "New recipe suggestion · $timeLabel",
                    color = Purple,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = when {
                        !notification.isPending -> notification.title.ifBlank { "Untitled recipe" }
                        isFetching -> "Finding a recipe for you…"
                        else -> "Couldn't load this recipe. Tap to try again."
                    },
                    color = Navy,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val details = listOf(notification.category, notification.area)
                    .filter { it.isNotBlank() && it != "Unknown" }
                if (details.isNotEmpty()) {
                    Text(
                        text = details.joinToString(" · "),
                        color = Navy.copy(alpha = 0.7f),
                        fontSize = 13.sp
                    )
                }
            }

            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Remove notification",
                    tint = Navy.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
private fun NotificationThumbnail(notification: RecipeNotificationEntity) {
    val modifier = Modifier
        .size(56.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(Lavender.copy(alpha = 0.35f))

    if (notification.thumbnail.isBlank()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Restaurant, contentDescription = null, tint = Purple)
        }
    } else {
        AsyncImage(
            model = notification.thumbnail,
            contentDescription = notification.title,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

/** "Just now", "5 min ago", "3 h ago", "Yesterday", then the date ("Oct 28"). */
internal fun receivedLabel(receivedAt: Long, now: Long): String {
    val elapsed = (now - receivedAt).coerceAtLeast(0)
    return when {
        elapsed < TimeUnit.MINUTES.toMillis(1) -> "Just now"
        elapsed < TimeUnit.HOURS.toMillis(1) -> "${TimeUnit.MILLISECONDS.toMinutes(elapsed)} min ago"
        elapsed < TimeUnit.DAYS.toMillis(1) -> "${TimeUnit.MILLISECONDS.toHours(elapsed)} h ago"
        elapsed < TimeUnit.DAYS.toMillis(2) -> "Yesterday"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(receivedAt))
    }
}

// ============================================================================
// PREVIEW
// ============================================================================

@Preview(showBackground = true)
@Composable
fun NotificationsScreenPreview() {
    NotificationsScreen()
}

@Preview(showBackground = true, name = "Notifications With Suggestions")
@Composable
fun NotificationsScreenWithItemsPreview() {
    val now = System.currentTimeMillis()
    NotificationsScreenContent(
        now = now,
        notifications = listOf(
            RecipeNotificationEntity(id = 3, receivedAt = now - 60_000L * 4),
            RecipeNotificationEntity(
                id = 2, receivedAt = now - 60_000L * 60 * 3, mealId = "52772", title = "Teriyaki Chicken Casserole",
                category = "Chicken", area = "Japanese", seen = true
            ),
            RecipeNotificationEntity(
                id = 1, receivedAt = now - 60_000L * 60 * 30, mealId = "52959", title = "Baked salmon with fennel & tomatoes",
                category = "Seafood", area = "British", seen = true
            )
        )
    )
}
