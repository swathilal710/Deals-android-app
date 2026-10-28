package com.scampy_hippos.deals.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A custom vertical scrollbar indicator that binds to a [ScrollState].
 * Displays a visible scroll thumb along the right edge of the screen that tracks scroll position.
 */
@Composable
fun VerticalScrollbar(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    width: Dp = 6.dp,
    color: Color = Color(0xFFB0B0B0),
    trackColor: Color = Color.Transparent,
    paddingValues: Dp = 4.dp
) {
    val maxValue = scrollState.maxValue
    val value = scrollState.value
    val viewportSize = scrollState.viewportSize

    val density = LocalDensity.current
    val totalSize = (maxValue + viewportSize).toFloat()
    val visibleRatio = if (totalSize > 0f) {
        (viewportSize.toFloat() / totalSize).coerceIn(0.15f, 0.75f)
    } else {
        0.35f
    }

    val scrollFraction = if (maxValue > 0) {
        (value.toFloat() / maxValue.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .width(width + (paddingValues * 2))
            .padding(horizontal = paddingValues)
            .background(trackColor)
    ) {
        val trackHeightPx = constraints.maxHeight.toFloat()
        val thumbHeightPx = (trackHeightPx * visibleRatio).coerceAtLeast(40f * density.density)
        val maxOffsetYPx = (trackHeightPx - thumbHeightPx).coerceAtLeast(0f)
        val thumbOffsetYPx = (maxOffsetYPx * scrollFraction).coerceIn(0f, maxOffsetYPx)

        val thumbHeightDp = with(density) { thumbHeightPx.toDp() }
        val thumbOffsetYDp = with(density) { thumbOffsetYPx.toDp() }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(thumbHeightDp)
                .offset(y = thumbOffsetYDp)
                .background(color, RoundedCornerShape(3.dp))
        )
    }
}
