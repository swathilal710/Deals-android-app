package com.scampy_hippos.deals.ui.tutorial

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scampy_hippos.deals.ui.theme.Lavender
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleMint
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.SoftBlue
import com.scampy_hippos.deals.ui.theme.White
import com.scampy_hippos.deals.ui.coverapp.CoverTutorialHighlight
import com.scampy_hippos.deals.ui.coverapp.CoverTutorialPreview
import com.scampy_hippos.deals.ui.coverapp.DealsTutorialHighlight
import com.scampy_hippos.deals.ui.coverapp.DealsTutorialPreview
//import com.scampy_hippos.deals.ui.theme.ExitPink

// ============================================================================
// DATA TYPES
// ============================================================================

data class TutorialPageData(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val categoryBadge: String? = null,
    val coverHighlight: CoverTutorialHighlight? = null,
    val dealsHighlight: DealsTutorialHighlight? = null
)

//Cover Grocery Tutorial Pages
val CoverTutorialPages = listOf(
    TutorialPageData(
        title = "All the Best Deals",
        description = "Explore top weekly discounts on produce, bakery, home essentials, and everyday groceries in one place.",
        icon = Icons.Default.ShoppingBag,
        categoryBadge = "Step 1 of 3",
        coverHighlight = CoverTutorialHighlight.CATEGORIES
    ),
    TutorialPageData(
        title = "Search & Add to Cart",
        description = "Quickly search for items, browse categories, and add groceries directly into your shopping cart.",
        icon = Icons.Default.Search,
        categoryBadge = "Step 2 of 3",
        coverHighlight = CoverTutorialHighlight.SEARCH
    ),
    TutorialPageData(
        title = "Checkout & Sign In",
        description = "Review your shopping cart and proceed to checkout or sign in to access exclusive member savings.",
        icon = Icons.Default.ShoppingCart,
        categoryBadge = "Step 3 of 3",
        coverHighlight = CoverTutorialHighlight.CART
    )
)

//DEALS Secure Tutorial Pages
val DealsTutorialPages = listOf(
    TutorialPageData(
        title = "Secure Documents",
        description = "Safely upload, view, and store sensitive document files and photos directly into the app.",
        icon = Icons.Default.Description,
        categoryBadge = "Feature 1",
        dealsHighlight = DealsTutorialHighlight.DOCUMENTS
    ),
    TutorialPageData(
        title = "Trusted Contacts",
        description = "Set up trusted emergency contacts for quick communication whenever assistance is needed.",
        icon = Icons.Default.People,
        categoryBadge = "Feature 2",
        dealsHighlight = DealsTutorialHighlight.CONTACTS
    ),
    TutorialPageData(
        title = "Alerts/Notifications",
        //might change description later
        description = "Keep up with any alerts or notifications.",
        icon = Icons.Default.People,
        categoryBadge = "Feature 3",
        dealsHighlight = DealsTutorialHighlight.ALERTS
    ),
    TutorialPageData(
        title = "Movable Quick Exit",
        description = "Tap or drag the floating quick-exit button anytime to immediately return to the cover app.",
        icon = Icons.AutoMirrored.Filled.ExitToApp,
        categoryBadge = "Feature 4",
        dealsHighlight = DealsTutorialHighlight.QUICK_EXIT
    )
)

// ============================================================================
// MAIN TUTORIAL SCREEN
// ============================================================================

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun TutorialScreen(
    pages: List<TutorialPageData> = CoverTutorialPages,
    showAuthButtons: Boolean = true,    //Cover: true, DEALS: false
    onLoginClick: () -> Unit = {},
    onGetStartedClick: () -> Unit = {},
    onCloseClick: (() -> Unit)? = null
) {
    var currentPage by remember { mutableIntStateOf(0) }
    val totalPages = pages.size
    val isLastPage = currentPage == totalPages - 1

    //Theme Palette for Tutorial Screens
    //Cover Grocery Tutorial: Pale Mint theme
    //DEALS Secure Tutorial: Soft Blue
    val backgroundColor =
        if (showAuthButtons) PaleMint
        else SoftBlue
    val contentTextColor =
        if (showAuthButtons) Navy
        else White
    val descriptionTextColor =
        if (showAuthButtons) Navy.copy(alpha = 0.85f)
        else White.copy(alpha = 0.85f)
    val closeButtonBg =
        if (showAuthButtons) Navy.copy(alpha = 0.25f)
        //if (showAuthButtons) ExitPink.copy(alpha = 0.20f)
        else White.copy(alpha = 0.2f)
    val closeButtonIconTint =
        if (showAuthButtons) Navy
        else White

    val secondaryBtnTextColor =
        if (showAuthButtons) Navy.copy(alpha = 0.85f)
        else White.copy(alpha = 0.85f)
    val primaryBtnContainer =
        if (showAuthButtons) Navy
        else PaleMint
    val primaryBtnContent =
        if (showAuthButtons) White
        else Navy

    val dotSelectedColor =
        if (showAuthButtons) Navy
        else PaleMint
    val dotUnselectedColor =
        if (showAuthButtons) Navy.copy(alpha = 0.25f)
        else White.copy(alpha = 0.35f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .padding(horizontal = 24.dp, vertical = 50.dp)
    ) {
        //Top-left Back Arrow Button
        IconButton(
            onClick = {
                //Handle back button click: if not on first page, decrement currentPage
                if (currentPage > 0) {
                    currentPage--
                    //else close tutorial
                } else {
                    onCloseClick?.invoke()
                }
            },
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(40.dp)
                .background(closeButtonBg, CircleShape)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = closeButtonIconTint
            )
        }

        if (onCloseClick != null) {
            IconButton(
                onClick = onCloseClick,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(40.dp)
                    .background(closeButtonBg, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close Tutorial",
                    tint = closeButtonIconTint
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 28.dp, bottom = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            //page animation
            AnimatedContent(
                targetState = currentPage,
                transitionSpec = {
                    //animation: slide in from right for new page, slide out to left
                    if (targetState > initialState) {
                        (slideInHorizontally { width -> width } + fadeIn()) togetherWith
                                (slideOutHorizontally { width -> -width } + fadeOut())
                        //else: slide in from left for new page, slide out to right
                    } else {
                        (slideInHorizontally { width -> -width } + fadeIn()) togetherWith
                                (slideOutHorizontally { width -> width } + fadeOut())
                    }
                },

                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "TutorialPageTransition"
                //page indicator: 0-based index of current page
            ) { pageIndex ->
                val page = pages[pageIndex]
                TutorialPageItem(
                    page = page,
                    textColor = contentTextColor,
                    descriptionColor = descriptionTextColor
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PageIndicatorDots(
                    totalPages = totalPages,
                    currentPage = currentPage,
                    selectedColor = dotSelectedColor,
                    unselectedColor = dotUnselectedColor
                )

                Spacer(modifier = Modifier.height(28.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    //if not on last page, show skip and next buttons
                    if (!isLastPage) {
                        TextButton(
                            onClick = { currentPage = totalPages - 1 }
                        ) {
                            Text(
                                text = "Skip",
                                color = secondaryBtnTextColor,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Button(
                            onClick = {
                                if (currentPage < totalPages - 1) {
                                    currentPage++
                                }
                            },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryBtnContainer,
                                contentColor = primaryBtnContent
                            )
                        ) {
                            Text(
                                text = "Next",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        //else: show login and get started(create account) buttons
                    } else if (showAuthButtons) {
                        TextButton(
                            onClick = onLoginClick
                        ) {
                            Text(
                                text = "Login",
                                color = secondaryBtnTextColor,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        //Create Account Button
                        Button(
                            onClick = onGetStartedClick,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryBtnContainer,
                                contentColor = primaryBtnContent
                            ),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(
                                text = "Get started",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        //if on last page, show back and get started buttons
                        //no skip for last page
                    } else {
                        TextButton(
                            onClick = {
                                if (currentPage > 0) currentPage--
                            }
                        ) {
                            Text(
                                text = "Back",
                                color = secondaryBtnTextColor,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Button(
                            onClick = {
                                onGetStartedClick()
                                onCloseClick?.invoke()
                            },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryBtnContainer,
                                contentColor = primaryBtnContent
                            ),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(
                                text = "Got it",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// ITEM COMPONENTS & MINI INTERFACE PREVIEWS
// ============================================================================

@Composable
private fun TutorialPageItem(
    page: TutorialPageData,
    textColor: Color = White,
    descriptionColor: Color = White.copy(alpha = 0.85f)
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            //horizontal column padding for icon
            .padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        //Icon, Title, Description
        if (page.coverHighlight != null) {
            CoverTutorialPreview(
                highlight = page.coverHighlight,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(350.dp)
            )
        } else if (page.dealsHighlight != null) {
            DealsTutorialPreview(
                highlight = page.dealsHighlight,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(450.dp)
            )
        } else {
            //
            Box(
                modifier = Modifier
                    .size(200.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Lavender.copy(alpha = 0.6f),
                                Purple.copy(alpha = 0.3f),
                                Color.Transparent
                            )
                        )
                    )
                    .border(
                        2.dp,
                        White.copy(alpha = 0.3f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(130.dp)
                        .background(
                            White.copy(alpha = 0.15f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = page.icon,
                        contentDescription = page.title,
                        tint = White,
                        modifier = Modifier.size(72.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        // Title
        Text(
            text = page.title,
            color = textColor,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        //Spacer(modifier = Modifier.height(10.dp))

        // Description
        Text(
            text = page.description,
            color = descriptionColor,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Composable
//Description: Page Indicator Dots
private fun PageIndicatorDots(
    totalPages: Int,
    currentPage: Int,
    selectedColor: Color = PaleMint,
    unselectedColor: Color = White.copy(alpha = 0.35f)
) {
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        //for each page, draw a dot
        //if current page, draw selected dot, else unselected
        for (i in 0 until totalPages) { //if (i < totalPages): draw all dots
            val isSelected = i == currentPage
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .height(8.dp)
                    .width(if (isSelected) 24.dp else 8.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) selectedColor else unselectedColor
                    )
            )
        }
    }
}

// ============================================================================
// PREVIEW
// ============================================================================

@Preview(showBackground = true)
@Composable
fun TutorialScreenCoverPreview() {
    TutorialScreen(
        pages = CoverTutorialPages,
        onLoginClick = {},
        onGetStartedClick = {}
    )
}

@Preview(showBackground = true)
@Composable
fun TutorialScreenDealsPreview() {
    TutorialScreen(
        pages = DealsTutorialPages,
        showAuthButtons = false,
        onGetStartedClick = {}
    )
}

