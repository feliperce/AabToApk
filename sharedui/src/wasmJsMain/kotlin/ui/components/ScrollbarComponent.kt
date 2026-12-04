package ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
actual fun PlatformVerticalScrollbar(
    scrollState: ScrollState,
    modifier: Modifier
) {
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .width(6.dp)
    ) {
        val maxValue = scrollState.maxValue
        if (!constraints.hasBoundedHeight || constraints.maxHeight <= 0 || maxValue <= 0 || maxValue == Int.MAX_VALUE) {
            return@BoxWithConstraints
        }

        val trackHeightPx = constraints.maxHeight.toFloat()
        val denominator = trackHeightPx + maxValue.toFloat()
        if (denominator <= 0f) return@BoxWithConstraints

        val viewportFraction = (trackHeightPx / denominator).coerceIn(0.12f, 1f)
        val thumbHeightPx = (trackHeightPx * viewportFraction).coerceAtLeast(32f).coerceAtMost(trackHeightPx)
        val scrollableTrackPx = (trackHeightPx - thumbHeightPx).coerceAtLeast(0f)
        val scrollFraction = (scrollState.value.toFloat() / maxValue.toFloat()).coerceIn(0f, 1f)
        val rawOffset = scrollableTrackPx * scrollFraction
        val thumbOffsetY = if (rawOffset.isFinite()) rawOffset.roundToInt() else 0

        Box(
            modifier = Modifier
                .offset { IntOffset(0, thumbOffsetY) }
                .width(6.dp)
                .height(with(density) { thumbHeightPx.toDp() })
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f))
        )
    }
}

@Composable
actual fun PlatformVerticalScrollbar(
    lazyListState: LazyListState,
    modifier: Modifier
) {
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .width(6.dp)
    ) {
        val layoutInfo = lazyListState.layoutInfo
        val totalItems = layoutInfo.totalItemsCount
        val visibleItems = layoutInfo.visibleItemsInfo.size
        if (!constraints.hasBoundedHeight || constraints.maxHeight <= 0 || totalItems <= visibleItems || totalItems <= 0) {
            return@BoxWithConstraints
        }

        val trackHeightPx = constraints.maxHeight.toFloat()
        val viewportFraction = (visibleItems.toFloat() / totalItems.toFloat()).coerceIn(0.12f, 1f)
        val thumbHeightPx = (trackHeightPx * viewportFraction).coerceAtLeast(32f).coerceAtMost(trackHeightPx)
        val scrollableTrackPx = (trackHeightPx - thumbHeightPx).coerceAtLeast(0f)
        val maxFirstIndex = (totalItems - visibleItems).coerceAtLeast(1)
        val scrollFraction = (lazyListState.firstVisibleItemIndex.toFloat() / maxFirstIndex.toFloat()).coerceIn(0f, 1f)
        val rawOffset = scrollableTrackPx * scrollFraction
        val thumbOffsetY = if (rawOffset.isFinite()) rawOffset.roundToInt() else 0

        Box(
            modifier = Modifier
                .offset { IntOffset(0, thumbOffsetY) }
                .width(6.dp)
                .height(with(density) { thumbHeightPx.toDp() })
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f))
        )
    }
}
