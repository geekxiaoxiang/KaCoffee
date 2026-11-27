package com.kacoffee.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kacoffee.app.ui.theme.HoneyGold
import com.kacoffee.app.ui.theme.SageGreen

fun inferDrinkKindFromName(name: String): String = when {
    name.contains("拿铁") || name.contains("生椰") || name.contains("摩卡") || name.contains("澳白") || name.contains("卡布") -> "latte"
    name.contains("茶") || name.contains("抹茶") || name.contains("乌龙") || name.contains("茉莉") || name.contains("伯牙") -> "tea"
    name.contains("冷萃") || name.contains("冰滴") || name.contains("橙C") || name.contains("柠C") -> "coldbrew"
    name.contains("手冲") || name.contains("瑰夏") || name.contains("耶加") || name.contains("单品") || name.contains("V60") -> "pourover"
    name.contains("红牛") || name.contains("魔爪") || name.contains("东鹏") || name.contains("能量") || name.contains("气泡") -> "energy"
    else -> "americano"
}

@Composable
fun IllustratedDrinkIcon(
    kind: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cream = Color(0xFFFFF5E8)
        when (kind) {
            "latte" -> {
                val cup = Path().apply {
                    moveTo(w * 0.24f, h * 0.34f)
                    lineTo(w * 0.76f, h * 0.34f)
                    lineTo(w * 0.70f, h * 0.86f)
                    lineTo(w * 0.30f, h * 0.86f)
                    close()
                }
                drawPath(cup, Brush.verticalGradient(listOf(Color(0xFFF6DFC2), Color(0xFFD79E68), Color(0xFF7F4A26))))
                drawPath(cup, cream, style = Stroke(width = w * 0.04f))
                drawOval(Color(0xFFFFFDF9), topLeft = Offset(w * 0.24f, h * 0.22f), size = Size(w * 0.52f, h * 0.20f))
                drawCircle(Color(0xFFC97438), radius = w * 0.06f, center = Offset(w * 0.5f, h * 0.36f))
            }
            "tea" -> {
                drawArc(
                    color = cream,
                    startAngle = -90f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.62f, h * 0.44f),
                    size = Size(w * 0.24f, h * 0.24f),
                    style = Stroke(width = w * 0.07f, cap = StrokeCap.Round)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFF8C66D), Color(0xFFC97C2B))),
                    topLeft = Offset(w * 0.18f, h * 0.38f),
                    size = Size(w * 0.56f, h * 0.46f),
                    cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
                )
                drawRoundRect(
                    color = cream,
                    topLeft = Offset(w * 0.18f, h * 0.38f),
                    size = Size(w * 0.56f, h * 0.46f),
                    cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
                    style = Stroke(width = w * 0.045f)
                )
                drawOval(SageGreen, topLeft = Offset(w * 0.44f, h * 0.16f), size = Size(w * 0.22f, h * 0.14f))
            }
            "coldbrew" -> {
                drawLine(HoneyGold, Offset(w * 0.64f, h * 0.10f), Offset(w * 0.54f, h * 0.36f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF8C4E27), Color(0xFF281309))),
                    topLeft = Offset(w * 0.26f, h * 0.28f),
                    size = Size(w * 0.48f, h * 0.58f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
                )
                drawRoundRect(
                    color = cream,
                    topLeft = Offset(w * 0.26f, h * 0.28f),
                    size = Size(w * 0.48f, h * 0.58f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                    style = Stroke(width = w * 0.04f)
                )
                drawRoundRect(Color(0xBBFFF7EC), Offset(w * 0.34f, h * 0.38f), Size(w * 0.14f, w * 0.14f), CornerRadius(4f, 4f))
                drawRoundRect(Color(0x99FFF7EC), Offset(w * 0.52f, h * 0.45f), Size(w * 0.13f, w * 0.13f), CornerRadius(4f, 4f))
            }
            "pourover" -> {
                val dripper = Path().apply {
                    moveTo(w * 0.20f, h * 0.20f)
                    lineTo(w * 0.80f, h * 0.20f)
                    lineTo(w * 0.62f, h * 0.48f)
                    lineTo(w * 0.38f, h * 0.48f)
                    close()
                }
                val pot = Path().apply {
                    moveTo(w * 0.35f, h * 0.48f)
                    lineTo(w * 0.65f, h * 0.48f)
                    lineTo(w * 0.74f, h * 0.85f)
                    lineTo(w * 0.26f, h * 0.85f)
                    close()
                }
                drawPath(pot, Brush.verticalGradient(listOf(Color(0xFF7B4021), Color(0xFF35190C))))
                drawPath(pot, cream, style = Stroke(width = w * 0.04f))
                drawPath(dripper, Brush.verticalGradient(listOf(Color(0xFFF6C270), Color(0xFFC87A32))))
                drawPath(dripper, cream, style = Stroke(width = w * 0.04f))
                drawCircle(HoneyGold, radius = w * 0.04f, center = Offset(w * 0.50f, h * 0.58f))
            }
            "energy" -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFBC76B), Color(0xFFE59535), Color(0xFFB06218))),
                    topLeft = Offset(w * 0.30f, h * 0.20f),
                    size = Size(w * 0.40f, h * 0.66f),
                    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
                )
                drawRoundRect(
                    color = cream,
                    topLeft = Offset(w * 0.30f, h * 0.20f),
                    size = Size(w * 0.40f, h * 0.66f),
                    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                    style = Stroke(width = w * 0.04f)
                )
                val bolt = Path().apply {
                    moveTo(w * 0.53f, h * 0.34f)
                    lineTo(w * 0.42f, h * 0.53f)
                    lineTo(w * 0.51f, h * 0.53f)
                    lineTo(w * 0.47f, h * 0.70f)
                    lineTo(w * 0.59f, h * 0.50f)
                    lineTo(w * 0.50f, h * 0.50f)
                    close()
                }
                drawPath(bolt, Color(0xFF23140B))
            }
            else -> {
                drawArc(
                    color = cream,
                    startAngle = -90f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.62f, h * 0.42f),
                    size = Size(w * 0.24f, h * 0.24f),
                    style = Stroke(width = w * 0.07f, cap = StrokeCap.Round)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF6B3C22), Color(0xFF2D160B))),
                    topLeft = Offset(w * 0.18f, h * 0.36f),
                    size = Size(w * 0.56f, h * 0.48f),
                    cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
                )
                drawRoundRect(
                    color = cream,
                    topLeft = Offset(w * 0.18f, h * 0.36f),
                    size = Size(w * 0.56f, h * 0.48f),
                    cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
                    style = Stroke(width = w * 0.055f)
                )
                drawLine(HoneyGold, Offset(w * 0.36f, h * 0.24f), Offset(w * 0.39f, h * 0.12f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
                drawLine(HoneyGold, Offset(w * 0.48f, h * 0.22f), Offset(w * 0.51f, h * 0.10f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
            }
        }
    }
}
