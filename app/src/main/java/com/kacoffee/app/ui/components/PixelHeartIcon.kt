package com.kacoffee.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kacoffee.app.ui.theme.PixelHeartDark
import com.kacoffee.app.ui.theme.PixelHeartHighlight
import com.kacoffee.app.ui.theme.PixelHeartRed

// 9x8 crisp retro pixel heart matrix:
// 0 = empty, 1 = main fill, 2 = specular highlight, 3 = bottom-right shade
private val PIXEL_HEART_GRID = arrayOf(
    intArrayOf(0, 1, 1, 0, 0, 0, 1, 1, 0),
    intArrayOf(1, 2, 2, 1, 0, 1, 1, 1, 1),
    intArrayOf(1, 2, 1, 1, 1, 1, 1, 1, 3),
    intArrayOf(1, 1, 1, 1, 1, 1, 1, 3, 3),
    intArrayOf(0, 1, 1, 1, 1, 1, 3, 3, 0),
    intArrayOf(0, 0, 1, 1, 1, 3, 3, 0, 0),
    intArrayOf(0, 0, 0, 1, 3, 3, 0, 0, 0),
    intArrayOf(0, 0, 0, 0, 3, 0, 0, 0, 0)
)

@Composable
fun PixelHeartIcon(
    filled: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val cols = 9
        val rows = 8
        val cell = minOf(this.size.width / cols, this.size.height / rows)
        val offsetX = (this.size.width - cell * cols) / 2f
        val offsetY = (this.size.height - cell * rows) / 2f

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val code = PIXEL_HEART_GRID[r][c]
                if (code == 0) continue
                val color = if (filled) {
                    when (code) {
                        2 -> PixelHeartHighlight
                        3 -> PixelHeartDark
                        else -> PixelHeartRed
                    }
                } else {
                    when (code) {
                        3 -> Color(0xFF47372E)
                        else -> Color(0xFF604B3E)
                    }
                }
                drawRect(
                    color = color,
                    topLeft = Offset(offsetX + c * cell, offsetY + r * cell),
                    size = Size(cell + 0.5f, cell + 0.5f)
                )
            }
        }
    }
}

@Composable
fun PixelHeartRatingBar(
    rating: Int,
    modifier: Modifier = Modifier,
    heartSize: Dp = 22.dp,
    onRatingChange: ((Int) -> Unit)? = null
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(if (onRatingChange != null) 6.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        (1..5).forEach { n ->
            val filled = n <= rating
            if (onRatingChange != null) {
                Box(
                    modifier = Modifier
                        .clickable { onRatingChange(n) }
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    PixelHeartIcon(filled = filled, size = heartSize)
                }
            } else {
                PixelHeartIcon(filled = filled, size = heartSize)
            }
        }
    }
}
