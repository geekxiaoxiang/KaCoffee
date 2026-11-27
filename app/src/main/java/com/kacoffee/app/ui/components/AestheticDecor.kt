package com.kacoffee.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kacoffee.app.R
import com.kacoffee.app.ui.theme.BorderWarm
import com.kacoffee.app.ui.theme.BrassGold
import com.kacoffee.app.ui.theme.CardRoast

// Vintage warm cream paper, kraft & Morandi Washi tape palette across the whole app
val PaperCream = Color(0xFFFCF6EA)
val PaperCreamDeep = Color(0xFFF3E6CE)
val PaperKraft = Color(0xFFE7D4B5)
val PaperGridLine = Color(0xFFE5D4B8)
val InkRoast = Color(0xFF2B1A11)
val InkMuted = Color(0xFF7B604C)
val StampCaramel = Color(0xFFC26C14)

val WashiPalette = listOf(
    Color(0xCCA2C198), // Sage Matcha Washi
    Color(0xCCF2C578), // Honey Butter Washi
    Color(0xCCE9B1A4), // Dusty Peach Washi
    Color(0xCCA4BDCE)  // Misty Sky Washi
)
val TagBgPalette = listOf(
    Color(0xFFE8F0E3), // Soft Matcha
    Color(0xFFF9EBD2), // Warm Caramel Milk
    Color(0xFFF8E5DF), // Blush Oat
    Color(0xFFE4EEF3)  // Cool Mist
)
val TagTextPalette = listOf(
    Color(0xFF47693B),
    Color(0xFF9C5B14),
    Color(0xFF9E4B3C),
    Color(0xFF3C6378)
)

/**
 * Full-screen authentic vintage dark walnut wood tabletop backdrop with soft amber café lamp vignette.
 * Gives the entire app tangible café warmth, wood grain nostalgia, and cozy lighting depth.
 */
@Composable
fun VintageCafeBackdrop(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.bg_walnut_wood),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Moody warm espresso-lamp vignette for comfortable readability across all cards
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0x70150D08),
                        Color(0x88130C08),
                        Color(0x9E100A07)
                    )
                )
            )
            // Soft overhead Edison lamp warm amber halo (top-left)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x28FFBE5C), Color(0x0EE08A30), Color.Transparent),
                    center = Offset(size.width * 0.22f, size.height * 0.08f),
                    radius = size.width * 0.90f
                )
            )
            // Subtle warm edge glow bottom-right
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x1AE09342), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.86f),
                    radius = size.width * 0.65f
                )
            )
        }
    }
}

/**
 * Lacquered dark-walnut card with antique brass top-highlight border for cohesive vintage café UI.
 */
@Composable
fun VintageWoodCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Card(
        modifier = modifier,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = CardRoast),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(BrassGold.copy(alpha = 0.58f), BorderWarm.copy(alpha = 0.55f))
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x22FFB85C), Color(0x00000000), Color(0x26090503))
                    )
                ),
            content = content
        )
    }
}

/**
 * Delicate antique brass hairline divider fading softly on both ends.
 */
@Composable
fun BrassDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        BrassGold.copy(alpha = 0.55f),
                        BrassGold.copy(alpha = 0.55f),
                        Color.Transparent
                    )
                )
            )
    )
}

/**
 * Cream vintage notebook grid paper background with metallic loose-leaf rings & translucent Washi tape.
 */
@Composable
fun JournalPaperCanvas(
    washiColor: Color,
    useBinderClip: Boolean = false,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        // Warm cream cotton paper gradient
        drawRect(
            brush = Brush.verticalGradient(listOf(PaperCream, PaperCreamDeep))
        )

        // Fine notebook grid lines (16dp grid)
        val gridPx = 16.dp.toPx()
        var gx = gridPx
        while (gx < size.width) {
            drawLine(PaperGridLine.copy(alpha = 0.55f), Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
            gx += gridPx
        }
        var gy = gridPx
        while (gy < size.height) {
            drawLine(PaperGridLine.copy(alpha = 0.55f), Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
            gy += gridPx
        }

        // Left vertical binder margin line
        val marginX = 24.dp.toPx()
        drawLine(
            color = Color(0x5AC88B63),
            start = Offset(marginX, 0f),
            end = Offset(marginX, size.height),
            strokeWidth = 1.4f
        )

        // Left loose-leaf punch holes + subtle metallic silver binder ring clips
        val holeCount = if (size.height > 250.dp.toPx()) 4 else 3
        val holeX = 11.dp.toPx()
        val holeRadius = 4.2.dp.toPx()
        for (i in 1..holeCount) {
            val hy = size.height * (i.toFloat() / (holeCount + 1f))
            drawCircle(color = Color(0xFF281A12), radius = holeRadius, center = Offset(holeX, hy))
            drawCircle(
                color = Color(0x88D7BFA4),
                radius = holeRadius,
                center = Offset(holeX, hy),
                style = Stroke(width = 1.3f)
            )
            // Tiny metallic silver binder ring bridging from left edge into the hole
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFFB5A99B), Color(0xFFF3ECE4), Color(0xFF8C7E70))
                ),
                topLeft = Offset(0f, hy - 2.dp.toPx()),
                size = Size(holeX + 1.5.dp.toPx(), 4.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }

        if (useBinderClip) {
            // Retro metal binder clip (长尾夹) clamped at top-center
            val clipW = 34.dp.toPx()
            val clipH = 14.dp.toPx()
            val cx = size.width * 0.5f
            drawRoundRect(
                color = Color(0xFF9C422B), // Vintage terracotta metal clip
                topLeft = Offset(cx - clipW / 2f, 0f),
                size = Size(clipW, clipH),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            drawLine(
                color = Color(0x66FFFFFF),
                start = Offset(cx - clipW / 2f + 4.dp.toPx(), 3.dp.toPx()),
                end = Offset(cx + clipW / 2f - 4.dp.toPx(), 3.dp.toPx()),
                strokeWidth = 1.6f
            )
            drawCircle(
                color = Color(0xFFEADBC8),
                radius = 2.2.dp.toPx(),
                center = Offset(cx - 8.dp.toPx(), clipH - 4.dp.toPx())
            )
            drawCircle(
                color = Color(0xFFEADBC8),
                radius = 2.2.dp.toPx(),
                center = Offset(cx + 8.dp.toPx(), clipH - 4.dp.toPx())
            )
        } else {
            // Decorative translucent Washi tape strip pinned near top-center (slightly tilted)
            val tapeW = 78.dp.toPx()
            val tapeH = 15.dp.toPx()
            rotate(degrees = -2.2f, pivot = Offset(size.width * 0.5f, 8.dp.toPx())) {
                drawRoundRect(
                    color = washiColor,
                    topLeft = Offset((size.width - tapeW) / 2f, 2.dp.toPx()),
                    size = Size(tapeW, tapeH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.38f),
                    start = Offset((size.width - tapeW) / 2f + 6.dp.toPx(), 9.5.dp.toPx()),
                    end = Offset((size.width + tapeW) / 2f - 6.dp.toPx(), 9.5.dp.toPx()),
                    strokeWidth = 1.5f
                )
            }
        }
    }
}

/**
 * Mini thermal café cup-label sticker badge taped onto journal pages (inspired by coffee cup labels).
 */
@Composable
fun CupLabelSticker(
    code: String,
    brand: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFFFFFDF8))
            .border(1.dp, Color(0xFFD6C3A5), RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Tiny thermal barcode stripes
        Canvas(modifier = Modifier.size(width = 14.dp, height = 12.dp)) {
            val bars = listOf(0f to 2.2f, 3.6f to 1.2f, 6.2f to 2.6f, 10.2f to 1.4f, 12.6f to 1.2f)
            bars.forEach { (xDp, wDp) ->
                drawRect(
                    color = InkRoast,
                    topLeft = Offset(xDp.dp.toPx(), 0f),
                    size = Size(wDp.dp.toPx(), size.height)
                )
            }
        }
        Text(
            text = "$code · ${brand.take(4)}",
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.ExtraBold,
            color = InkRoast
        )
    }
}

/**
 * Vintage double-notched ticket stub backdrop for the monthly coffee bill summary.
 */
@Composable
fun VintageTicketBackground(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val notchR = 11.dp.toPx()
        val midY = size.height * 0.54f
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, midY - notchR)
            arcTo(
                rect = androidx.compose.ui.geometry.Rect(
                    size.width - notchR, midY - notchR,
                    size.width + notchR, midY + notchR
                ),
                startAngleDegrees = -90f,
                sweepAngleDegrees = -180f,
                forceMoveTo = false
            )
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            lineTo(0f, midY + notchR)
            arcTo(
                rect = androidx.compose.ui.geometry.Rect(
                    -notchR, midY - notchR,
                    notchR, midY + notchR
                ),
                startAngleDegrees = 90f,
                sweepAngleDegrees = -180f,
                forceMoveTo = false
            )
            close()
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(listOf(PaperCream, PaperCreamDeep))
        )
        // Subtle vintage inner frame border
        drawRoundRect(
            color = Color(0x55B99264),
            topLeft = Offset(7.dp.toPx(), 7.dp.toPx()),
            size = Size(size.width - 14.dp.toPx(), size.height - 14.dp.toPx()),
            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
            style = Stroke(width = 1.dp.toPx())
        )
        // Dashed tear line across the middle
        val dashW = 7.dp.toPx()
        val gapW = 5.dp.toPx()
        var dx = notchR + 10.dp.toPx()
        while (dx < size.width - notchR - 10.dp.toPx()) {
            drawLine(
                color = Color(0xFFD0BE9F),
                start = Offset(dx, midY),
                end = Offset((dx + dashW).coerceAtMost(size.width - notchR - 10.dp.toPx()), midY),
                strokeWidth = 1.6f
            )
            dx += dashW + gapW
        }
    }
}
