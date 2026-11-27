package com.kacoffee.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kacoffee.app.R
import com.kacoffee.app.data.IntakeEntity
import com.kacoffee.app.data.JournalPhotoStore
import com.kacoffee.app.ui.KaCoffeeUiState
import com.kacoffee.app.ui.components.CupLabelSticker
import com.kacoffee.app.ui.components.IllustratedDrinkIcon
import com.kacoffee.app.ui.components.InkMuted
import com.kacoffee.app.ui.components.InkRoast
import com.kacoffee.app.ui.components.JournalPaperCanvas
import com.kacoffee.app.ui.components.PixelHeartRatingBar
import com.kacoffee.app.ui.components.StampCaramel
import com.kacoffee.app.ui.components.SwipeableDeleteCard
import com.kacoffee.app.ui.components.TagBgPalette
import com.kacoffee.app.ui.components.TagTextPalette
import com.kacoffee.app.ui.components.WashiPalette
import com.kacoffee.app.ui.theme.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun JournalScreen(
    state: KaCoffeeUiState,
    onNewJournal: () -> Unit,
    onEditJournal: (IntakeEntity) -> Unit,
    onDeleteJournal: (IntakeEntity) -> Unit,
    onSharePolaroid: (IntakeEntity) -> Unit
) {
    val dateFmt = remember { DateTimeFormatter.ofPattern("MMM dd · HH:mm", Locale.ENGLISH) }
    val cities = remember(state.journalRecords) {
        val list = state.journalRecords.map { it.city.trim() }.filter { it.isNotBlank() }.distinct()
        if (list.isEmpty()) emptyList() else listOf("全部") + list
    }
    val cityCount = remember(state.journalRecords) {
        state.journalRecords.map { it.city.trim() }.filter { it.isNotBlank() }.distinct().size
    }
    var selectedCity by remember { mutableStateOf("全部") }
    val filteredRecords = remember(state.journalRecords, selectedCity) {
        if (selectedCity == "全部" || selectedCity !in cities) {
            state.journalRecords
        } else {
            state.journalRecords.filter { it.city.trim() == selectedCity }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 6.dp, bottom = 108.dp)
    ) {
        // 1. Vintage Café Scrapbook Cover Header Card (with warm bar glow & antique brass trim)
        item {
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = HoneyGold, modifier = Modifier.size(13.dp))
                                    Text(
                                        "COFFEE SCRAPBOOK · 咖啡拼贴手账",
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = BrassGold,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
                                Text("我的咖啡小手账", fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = CreamText)
                                Text(
                                    "夹起每一张杯贴、木桌与微风里的小确幸",
                                    fontSize = 11.sp,
                                    color = LatteMuted,
                                    fontStyle = FontStyle.Italic
                                )
                            }
                            Button(
                                onClick = onNewJournal,
                                colors = ButtonDefaults.buttonColors(containerColor = HoneyGold, contentColor = BgRoast),
                                shape = RoundedCornerShape(20.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("+ 记手账", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                JournalMiniBadge("已收藏 ${state.journalRecords.size} 页")
                                if (cityCount > 0) {
                                    JournalMiniBadge("足迹 $cityCount 城")
                                }
                            }
                            if (state.journalRecords.isNotEmpty()) {
                                Text("点按编辑 · 左滑删除", fontSize = 10.sp, color = LatteMuted)
                            }
                        }
                    }
                }
            }
        }

        // 2. City Stamp Filter Strip
        if (cities.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(cities) { city ->
                        val active = selectedCity == city
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (active) HoneyGold else CardRoast)
                                .border(1.dp, if (active) HoneyGold else BrassGold.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                .clickable { selectedCity = city }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (city == "全部") "全部收集 (${state.journalRecords.size})" else "📍 $city",
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) BgRoast else CreamText
                            )
                        }
                    }
                }
            }
        }

        // 3. Empty State: Cream Loose-leaf First Page Invitation
        if (filteredRecords.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.dp, Color(0xFFD4BE9B), RoundedCornerShape(24.dp))
                ) {
                    JournalPaperCanvas(washiColor = WashiPalette[0], useBinderClip = true, modifier = Modifier.matchParentSize())
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 36.dp, end = 22.dp, top = 34.dp, bottom = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CupLabelSticker(code = "No.001", brand = "咖咖啡")
                        Spacer(Modifier.height(12.dp))
                        Image(painterResource(id = R.drawable.ic_bean_mascot), contentDescription = null, modifier = Modifier.size(64.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("翻开你的第一页咖啡手账", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = InkRoast)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "周末探店、旅行偶遇或喝到心头好时，点右上角「+ 记手账」贴上照片，会自动识别品牌与饮品信息哦。",
                            fontSize = 12.sp,
                            color = InkMuted,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        } else {
            // 4. Magazine Collage Loose-leaf Cream Grid Paper Pages (Metal Binder Clips + Washi Tape + Cup Labels + Realistic Drink Art)
            itemsIndexed(filteredRecords, key = { _, item -> item.id }) { index, r ->
                val pageNumber = (filteredRecords.size - index).coerceAtLeast(1)
                val dateStr = Instant.ofEpochMilli(r.timestampMillis).atZone(ZoneId.systemDefault()).format(dateFmt).uppercase(Locale.ENGLISH)
                val photoBmp = remember(r.photoPath) { JournalPhotoStore.loadBitmap(r.photoPath, 960) }
                val tags = remember(r.tagsCsv) { r.tagsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() } }
                val brandAndShop = if (r.shopName.isNotBlank()) "${r.brand} · ${r.shopName}" else r.brand
                val washiColor = WashiPalette[index % WashiPalette.size]
                val useClip = index % 2 == 1

                SwipeableDeleteCard(
                    itemKey = r.id,
                    cornerRadius = 22.dp,
                    onClick = { onEditJournal(r) },
                    onDelete = { onDeleteJournal(r) }
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        JournalPaperCanvas(
                            washiColor = washiColor,
                            useBinderClip = useClip,
                            modifier = Modifier.matchParentSize()
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 34.dp, end = 16.dp, top = 24.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Top Thermal Cup-Label Sticker + Date Stamp Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CupLabelSticker(
                                        code = "No.${String.format("%03d", pageNumber)}",
                                        brand = r.brand.ifBlank { "咖啡" }
                                    )
                                    if (!r.countInIntake) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFFEBE0CC))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text("随笔收藏", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = InkMuted)
                                        }
                                    }
                                }
                                Text(
                                    text = dateStr,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = InkMuted
                                )
                            }

                            // Tilted White-Frame Polaroid Photo Sticker with Corner Masking Tape
                            if (photoBmp != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp)
                                        .rotate(if (index % 2 == 0) -0.9f else 0.9f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White)
                                            .border(1.dp, Color(0xFFE2D1B6), RoundedCornerShape(14.dp))
                                            .padding(start = 7.dp, end = 7.dp, top = 7.dp, bottom = 12.dp)
                                    ) {
                                        Box {
                                            Image(
                                                bitmap = photoBmp.asImageBitmap(),
                                                contentDescription = r.displayName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(176.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                            )
                                            if (r.city.isNotBlank()) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(8.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(Color(0xD9241812))
                                                        .border(1.dp, HoneyGold.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                                ) {
                                                    Text("📍 ${r.city}", fontSize = 10.sp, color = CreamText, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                    // Translucent masking tape strip on top-left corner of the photo
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .offset(x = 12.dp, y = (-5).dp)
                                            .rotate(-18f)
                                            .size(width = 44.dp, height = 12.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(WashiPalette[(index + 1) % WashiPalette.size])
                                    )
                                }
                            }

                            // Drink Header with Classic Hand-Drawn Cup Icon in Vintage Dark-Roast Stamp Badge
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF281A12))
                                        .border(0.9.dp, BrassGold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    IllustratedDrinkIcon(r.kind, size = 38.dp)
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = r.displayName,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = InkRoast
                                    )
                                    Text(
                                        text = "$brandAndShop · ${r.caffeineMg.toInt()}mg · ¥${String.format("%.1f", r.price)}",
                                        fontSize = 11.sp,
                                        color = InkMuted
                                    )
                                }
                                if (r.city.isNotBlank() && photoBmp == null) {
                                    Box(
                                        modifier = Modifier
                                            .rotate(3f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFFF6E7CE))
                                            .border(1.dp, StampCaramel.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    ) {
                                        Text("📍 ${r.city}", fontSize = 11.sp, color = StampCaramel, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            // Soft Morandi Pastel Flavor Stickers
                            if (tags.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    itemsIndexed(tags) { tIdx, tag ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(TagBgPalette[tIdx % TagBgPalette.size])
                                                .padding(horizontal = 9.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = "# $tag",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TagTextPalette[tIdx % TagTextPalette.size]
                                            )
                                        }
                                    }
                                }
                            }

                            // Notebook Handwritten-Feel Quote Area
                            if (r.note.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0x94FFFFFF))
                                        .border(1.dp, Color(0xFFE7D9C2), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = "“${r.note}”",
                                        fontSize = 13.sp,
                                        color = Color(0xFF3E2A1E),
                                        lineHeight = 19.sp
                                    )
                                }
                            }

                            // Bottom Bar: Pixel Red Heart Rating + Polaroid Share Stamp
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (r.rating > 0) {
                                    PixelHeartRatingBar(rating = r.rating, heartSize = 19.dp)
                                } else {
                                    Text("未评分", fontSize = 11.sp, color = InkMuted)
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFF281A12))
                                            .border(0.8.dp, BrassGold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                            .clickable { onSharePolaroid(r) }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = "分享拍立得", tint = HoneyGold, modifier = Modifier.size(13.dp))
                                        Text("拍立得", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = HoneyGold)
                                    }
                                    Text("编辑 ›", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = InkMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JournalMiniBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x8A1A100B))
            .border(0.8.dp, BrassGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = CreamText)
    }
}
