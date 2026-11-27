package com.kacoffee.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kacoffee.app.R
import com.kacoffee.app.domain.ShareCardRenderer
import com.kacoffee.app.ui.KaCoffeeUiState
import com.kacoffee.app.ui.components.IllustratedDrinkIcon
import com.kacoffee.app.ui.components.InkMuted
import com.kacoffee.app.ui.components.InkRoast
import com.kacoffee.app.ui.components.StampCaramel
import com.kacoffee.app.ui.components.TagBgPalette
import com.kacoffee.app.ui.components.TagTextPalette
import com.kacoffee.app.ui.components.VintageTicketBackground
import com.kacoffee.app.ui.components.VintageWoodCard
import com.kacoffee.app.ui.components.inferDrinkKindFromName
import com.kacoffee.app.ui.theme.*

@Composable
fun StatsScreen(
    state: KaCoffeeUiState,
    onExportReceipt: () -> Unit
) {
    val maxVal = maxOf(state.settings.dailyLimitMg, state.last7Days.maxOfOrNull { it.totalMg } ?: 0, 100)
    val avg = if (state.last7Days.isEmpty()) 0 else state.last7Days.sumOf { it.totalMg } / state.last7Days.size
    val (personaTitle, personaDesc) = ShareCardRenderer.monthlyPersona(state.monthCupCount, state.monthTotalMg)
    val monthText = state.monthLabel.ifBlank { "本月" }
    val happyLine = if (state.monthCupCount > 0) {
        "本月与 ${state.monthCupCount} 杯好风味相遇，用 ¥${String.format("%.1f", state.monthCost)} 买下 ${state.monthCupCount} 次微甜小确幸"
    } else {
        "新的一月刚开始，期待与第一杯心动风味不期而遇"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header with Trendy "小幸运月刊" Café Bar Hero Card
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1F140E)),
            border = BorderStroke(
                1.2.dp,
                Brush.verticalGradient(listOf(BrassGold.copy(alpha = 0.7f), BorderWarm.copy(alpha = 0.45f)))
            )
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(id = R.drawable.bg_cafe_bar_hero),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xE01A100A), Color(0xC81D130D), Color(0x901D130D))
                            )
                        )
                )
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = HoneyGold, modifier = Modifier.size(13.dp))
                                Text(
                                    "LUCKY COFFEE BILL · $monthText",
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = BrassGold,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text("我的咖啡小幸运账单", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = CreamText)
                        }
                        Button(
                            onClick = onExportReceipt,
                            colors = ButtonDefaults.buttonColors(containerColor = HoneyGold, contentColor = BgRoast),
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("月度小票", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                        }
                    }

                    // Persona Pill + Happy Quote + Cute Mascot
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0x8A140C08))
                            .border(1.dp, BrassGold.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_bean_mascot),
                            contentDescription = "小咖豆",
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(HoneyGold.copy(alpha = 0.20f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("✨ $personaTitle", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = HoneyGold)
                            }
                            Text(happyLine, fontSize = 12.sp, color = CreamText, lineHeight = 17.sp)
                            Text(personaDesc, fontSize = 10.sp, color = LatteMuted)
                        }
                    }
                }
            }
        }

        // 2. Vintage Double-Notched Cream Coffee Ticket Stub (Trendy Bill Summary!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
        ) {
            VintageTicketBackground(modifier = Modifier.matchParentSize())
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "KA COFFEE PASS · $monthText",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = InkMuted,
                        letterSpacing = 0.8.sp
                    )
                    Box(
                        modifier = Modifier
                            .rotate(-3f)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, StampCaramel.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text("小幸运认证", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = StampCaramel)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("本月微甜相遇", fontSize = 11.sp, color = InkMuted)
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("${state.monthCupCount}", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = InkRoast, lineHeight = 32.sp)
                            Spacer(Modifier.width(3.dp))
                            Text("杯", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InkMuted, modifier = Modifier.padding(bottom = 4.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("本月快乐基金", fontSize = 11.sp, color = InkMuted)
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("¥", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = StampCaramel, modifier = Modifier.padding(bottom = 4.dp))
                            Text(
                                String.format("%.1f", state.monthCost),
                                fontSize = 30.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = StampCaramel,
                                lineHeight = 32.sp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(26.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("本月累计咖啡因", fontSize = 11.sp, color = InkMuted)
                        Text("${state.monthTotalMg} mg", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = InkRoast)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("近 7 天日均摄入", fontSize = 11.sp, color = InkMuted)
                        Text("$avg mg / 天", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = InkRoast)
                    }
                }
            }
        }

        // 3. Soft Gradient 7-Day Caffeine Rhythm Card
        VintageWoodCard(cornerRadius = 24.dp) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("近 7 天续命节拍", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = CreamText)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x881A100B))
                            .border(0.8.dp, BrassGold.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text("每日上限 ${state.settings.dailyLimitMg} mg", fontSize = 10.sp, color = HoneyGold, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().height(176.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    state.last7Days.forEach { day ->
                        val frac = (day.totalMg.toFloat() / maxVal).coerceIn(0.05f, 1f)
                        val overLimit = day.totalMg > state.settings.dailyLimitMg
                        val barBrush = if (overLimit) {
                            Brush.verticalGradient(listOf(CoralRed, Color(0xFFD64C42)))
                        } else {
                            Brush.verticalGradient(listOf(HoneyGold, Color(0xFFD4812B)))
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Text(
                                "${day.totalMg}",
                                fontSize = 10.sp,
                                fontWeight = if (day.totalMg > 0) FontWeight.Bold else FontWeight.Normal,
                                color = if (overLimit) CoralRed else LatteMuted
                            )
                            Spacer(Modifier.height(5.dp))
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .fillMaxHeight(frac * 0.76f)
                                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                    .background(barBrush)
                            )
                            Spacer(Modifier.height(7.dp))
                            Text(day.dateLabel, fontSize = 11.sp, color = CreamText)
                        }
                    }
                }
            }
        }

        // 4. Top 3 Beloved Flavors with Realistic Watercolor Drink Icons & Proportional Warm Progress Bars
        if (state.topDrinks.isNotEmpty()) {
            val topMax = state.topDrinks.maxOf { it.second }.coerceAtLeast(1)
            VintageWoodCard(cornerRadius = 24.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("本月最偏爱 Top 3", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = CreamText)
                        Text("心头好风味榜", fontSize = 11.sp, color = BrassGold)
                    }
                    state.topDrinks.forEachIndexed { i, (name, count) ->
                        val ratio = (count.toFloat() / topMax).coerceIn(0.15f, 1f)
                        val kind = inferDrinkKindFromName(name)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF1D130E))
                                    .border(0.9.dp, BorderWarm, RoundedCornerShape(12.dp))
                                    .padding(3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                IllustratedDrinkIcon(kind, size = 34.dp)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(TagBgPalette[i % TagBgPalette.size]),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                "${i + 1}",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = TagTextPalette[i % TagTextPalette.size]
                                            )
                                        }
                                        Text(name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CreamText)
                                    }
                                    Text("$count 杯", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = HoneyGold)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF36261C))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(ratio)
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(Brush.horizontalGradient(listOf(HoneyGold, HoneyDeep)))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
