package com.pisa.app.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.pisa.app.core.designsystem.theme.PisaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

/**
 * A fast scrollbar handle displayed on the right edge of a list when scrolling.
 * Rendered as a round handle with up and down arrows.
 * Allows fast-scrolling by dragging the handle vertically. Only the handle takes touches, so the list
 * underneath stays tappable and scrollable while the scrollbar is shown.
 *
 * @param state the [LazyListState] of the scrollable list.
 * @param totalItemsCount total number of items in the list.
 * @param modifier optional [Modifier] for positioning/sizing.
 */
@Composable
fun FastScrollbar(
    state: LazyListState,
    totalItemsCount: Int,
    modifier: Modifier = Modifier,
) {
    var isDragging by remember { mutableStateOf(false) }
    var isVisible by remember { mutableStateOf(false) }

    LaunchedEffect(state.isScrollInProgress, isDragging) {
        if (state.isScrollInProgress || isDragging) {
            isVisible = true
        } else {
            delay(1200.milliseconds)
            isVisible = false
        }
    }

    val scrollInfo = remember(state, totalItemsCount) {
        derivedStateOf {
            val visibleItems = state.layoutInfo.visibleItemsInfo
            val canScroll = totalItemsCount > visibleItems.size && visibleItems.isNotEmpty()
            val firstIndex = state.firstVisibleItemIndex
            val firstOffset = state.firstVisibleItemScrollOffset
            val itemHeight = visibleItems.firstOrNull()?.size ?: 1
            val exactIndex = firstIndex + (firstOffset.toFloat() / itemHeight.coerceAtLeast(1))
            val maxFirstIndex = (totalItemsCount - visibleItems.size).coerceAtLeast(1)
            val fraction = (exactIndex / maxFirstIndex).coerceIn(0f, 1f)
            canScroll to fraction
        }
    }
    val (canScroll, scrollFraction) = scrollInfo.value

    val alpha by animateFloatAsState(
        targetValue = if (isVisible && canScroll) 1f else 0f,
        animationSpec = tween(durationMillis = 300),
    )

    if (alpha <= 0f && !isDragging) return

    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var containerHeightPx by remember { mutableFloatStateOf(0f) }
    // Thumb top while dragging: the thumb follows the finger exactly and the list follows the thumb.
    var dragTopPx by remember { mutableFloatStateOf(0f) }

    val thumbSizeDp = 36.dp
    val thumbSizePx = with(density) { thumbSizeDp.toPx() }

    val maxTopPx = (containerHeightPx - thumbSizePx).coerceAtLeast(0f)
    val thumbTopPx = if (isDragging) dragTopPx else scrollFraction * maxTopPx

    // Read by the long-lived gesture handler without restarting it (which would cancel a drag).
    val currentMaxTopPx by rememberUpdatedState(maxTopPx)
    val currentThumbTopPx by rememberUpdatedState(thumbTopPx)
    val currentTotalItemsCount by rememberUpdatedState(totalItemsCount)

    // Inverse of the thumb position computed in scrollInfo, so thumb and finger stay together.
    fun scrollToThumb(topPx: Float) {
        val visibleItems = state.layoutInfo.visibleItemsInfo
        val count = currentTotalItemsCount
        if (count <= 0 || visibleItems.isEmpty()) return
        val fraction = (topPx / currentMaxTopPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val exactIndex = fraction * (count - visibleItems.size).coerceAtLeast(1)
        val index = exactIndex.toInt().coerceIn(0, count - 1)
        val offset = ((exactIndex - index) * visibleItems.first().size).roundToInt()
        scope.launch { state.scrollToItem(index, offset) }
    }

    val colorScheme = MaterialTheme.colorScheme
    val handleGradient = remember(colorScheme) {
        Brush.linearGradient(
            listOf(
                colorScheme.primary,
                colorScheme.tertiary,
            ),
        )
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(44.dp)
            .alpha(alpha)
            .onGloballyPositioned { containerHeightPx = it.size.height.toFloat() },
        contentAlignment = Alignment.TopEnd,
    ) {
        Box(
            modifier = Modifier
                .padding(end = 4.dp)
                .offset { IntOffset(0, thumbTopPx.roundToInt()) }
                .size(thumbSizeDp)
                .background(handleGradient, CircleShape)
                .pointerInput(state) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            dragTopPx = currentThumbTopPx
                            isDragging = true
                        },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            dragTopPx = (dragTopPx + dragAmount).coerceIn(0f, currentMaxTopPx)
                            scrollToThumb(dragTopPx)
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            UpDownArrowIcon(
                color = colorScheme.onPrimary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** Small up and down chevron icon. */
@Composable
private fun UpDownArrowIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = 2.dp.toPx()

        val path = Path().apply {
            // Up arrow chevron
            moveTo(w * 0.2f, h * 0.38f)
            lineTo(w * 0.5f, h * 0.15f)
            lineTo(w * 0.8f, h * 0.38f)

            // Down arrow chevron
            moveTo(w * 0.2f, h * 0.62f)
            lineTo(w * 0.5f, h * 0.85f)
            lineTo(w * 0.8f, h * 0.62f)
        }

        drawPath(
            path = path,
            color = color,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Preview
@Composable
private fun FastScrollbarPreview() {
    PisaTheme {
        val state = rememberLazyListState()
        Box(modifier = Modifier.fillMaxSize()) {
            FastScrollbar(
                state = state,
                totalItemsCount = 50,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}
