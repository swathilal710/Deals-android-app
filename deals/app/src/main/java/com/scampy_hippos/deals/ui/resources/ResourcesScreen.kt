package com.scampy_hippos.deals.ui.resources

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun ResourcesScreen(
    onBack: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit = {},
    onCategoryClick: (String) -> Unit = {},
    onCloseClick: () -> Unit = {}
) {
    CanadaResourcesScreen(
        onBack = onBack
    )
}

@Preview(
    name = "24/7 Resources Light Mode",
    showBackground = true,
    showSystemUi = true
)
@Composable
fun ResourcesScreenPreview() {
    ResourcesScreen(
        onBack = {},
        onSearchQueryChange = {},
        onCategoryClick = {},
        onCloseClick = {}
    )
}
