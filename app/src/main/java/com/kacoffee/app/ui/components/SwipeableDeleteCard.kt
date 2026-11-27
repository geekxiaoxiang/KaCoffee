package com.kacoffee.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.kacoffee.app.ui.theme.BorderWarm
import com.kacoffee.app.ui.theme.CardRoast
import com.kacoffee.app.ui.theme.CoralRed
import kotlin.math.roundToInt

@Composable
fun SwipeableDeleteCard(
    itemKey: Any,
    cornerRadius: Dp = 18.dp,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val density = LocalDensity.current
    val revealWidthPx = with(density) { 78.dp.toPx() }
    var rawOffset by remember(itemKey) { mutableFloatStateOf(0f) }
    var isDragging by remember(itemKey) { mutableStateOf(false) }
    val animatedOffset by animateFloatAsState(
        targetValue = rawOffset,
        animationSpec = tween(durationMillis = if (isDragging) 0 else 180, easing = FastOutSlowInEasing),
        label = "swipe_delete_offset"
    )
    val shape = RoundedCornerShape(cornerRadius)

    val revealedPx = (-animatedOffset).coerceAtLeast(0f)
    val revealedDp = with(density) { revealedPx.toDp() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(shape)
    ) {
        // Revealed iOS-style red trash button — ONLY rendered in the exposed right gap (never bleeds through!)
        if (revealedPx > 2f) {
            val pillWidth = (revealedDp - 6.dp).coerceAtLeast(0.dp)
            val iconAlpha = ((revealedPx - 24f) / 36f).coerceIn(0f, 1f)
            if (pillWidth > 2.dp) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(pillWidth)
                        .fillMaxHeight()
                        .clip(shape)
                        .background(CoralRed)
                        .clickable { onDelete() },
                    contentAlignment = Alignment.Center
                ) {
                    if (iconAlpha > 0.05f) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "删除",
                            tint = Color.White.copy(alpha = iconAlpha),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // Foreground draggable card
        Card(
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = CardRoast),
            border = BorderStroke(1.dp, BorderWarm),
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        rawOffset = (rawOffset + delta).coerceIn(-revealWidthPx, 0f)
                    },
                    onDragStarted = { isDragging = true },
                    onDragStopped = {
                        isDragging = false
                        rawOffset = if (rawOffset < -revealWidthPx * 0.4f) -revealWidthPx else 0f
                    }
                )
                .clickable {
                    if (rawOffset < -10f) {
                        rawOffset = 0f
                    } else {
                        onClick()
                    }
                },
            content = content
        )
    }
}
