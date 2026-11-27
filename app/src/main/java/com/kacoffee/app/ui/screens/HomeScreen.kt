package com.kacoffee.app.ui.screens

import android.graphics.Paint
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kacoffee.app.R
import com.kacoffee.app.data.IntakeEntity
import com.kacoffee.app.data.QuickSlotDrink
import com.kacoffee.app.domain.CaffeineCalculator
import com.kacoffee.app.ui.KaCoffeeUiState
import com.kacoffee.app.ui.components.BrassDivider
import com.kacoffee.app.ui.components.IllustratedDrinkIcon
import com.kacoffee.app.ui.components.VintageWoodCard
import com.kacoffee.app.ui.theme.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.ceil
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    state: KaCoffeeUiState,
    isOcrRecognizing: Boolean = false,
    onDirectCameraOcr: () -> Unit,
    onOpenPicker: () -> Unit,
    onQuickAdd: (QuickSlotDrink) -> Unit,
    onEditQuickSlot: (Int, QuickSlotDrink) -> Unit,
    onRecordClick: (IntakeEntity) -> Unit,
    onUpgradeJournal: (IntakeEntity) -> Unit,
    onDelete: (IntakeEntity) -> Unit
) {
    val ratio = (state.todayTotalMg.toFloat() / state.settings.dailyLimitMg.coerceAtLeast(1)).coerceIn(0f, 1f)
    val sleepRisk = state.bedtimeRemainingMg > state.settings.bedtimeSafeThresholdMg
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val quickDrinks = state.quickSlots.take(6)

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 6.dp, bottom = 108.dp)
    ) {
        // 1. Atmospheric Vintage Café Bar Hero Card (Real Edison lamp & walnut bar photography + brass frame)
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1D120C)),
                border = BorderStroke(
                    1.2.dp,
                    Brush.verticalGradient(listOf(BrassGold.copy(alpha = 0.72f), BorderWarm.copy(alpha = 0.45f)))
                )
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Moody vintage Edison-lamp espresso bar backdrop
                    Image(
                        painter = painterResource(id = R.drawable.bg_cafe_bar_hero),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    // Protective warm espresso scrim so text & mascot stay crisp and warm
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xD8160D08),
                                        Color(0xB81A100A),
                                        Color(0x6E1B110B)
                                    )
                                )
                            )
                    )

                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FloatingBeanMascot(modifier = Modifier.size(96.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "TODAY'S ROAST · 今日已记",
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = BrassGold,
                                    letterSpacing = 0.9.sp
                                )
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        "${state.todayTotalMg}",
                                        fontSize = 46.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = HoneyGold,
                                        lineHeight = 48.sp
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "mg",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = HoneyGold,
                                        modifier = Modifier.padding(bottom = 7.dp)
                                    )
                                }
                                Text(
                                    "已喝 ${state.todayRecords.size} 杯 · 每日目标 ${state.settings.dailyLimitMg} mg",
                                    fontSize = 12.sp,
                                    color = CreamText.copy(alpha = 0.85f)
                                )
                                Spacer(Modifier.height(9.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x883C291E))
                                        .border(0.6.dp, BrassGold.copy(alpha = 0.35f), CircleShape)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(ratio)
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(
                                                if (state.todayTotalMg > state.settings.dailyLimitMg) {
                                                    Brush.horizontalGradient(listOf(CoralRed, Color(0xFFD94A3D)))
                                                } else {
                                                    Brush.horizontalGradient(listOf(HoneyGold, HoneyDeep))
                                                }
                                            )
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        BrassDivider()
                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0x8A180F0A))
                                    .border(0.8.dp, BorderWarm.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    "● 体内剩余 ${state.currentRemainingMg} mg",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CreamText
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1.15f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0x8A180F0A))
                                    .border(
                                        0.8.dp,
                                        (if (sleepRisk) CoralRed else SageGreen).copy(alpha = 0.55f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    "● 睡前(${String.format("%02d:%02d", state.settings.bedtimeHour, state.settings.bedtimeMinute)}) ${state.bedtimeRemainingMg} mg",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (sleepRisk) CoralRed else SageGreen
                                )
                            }
                        }
                        if (sleepRisk) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "预计睡前剩余高于 ${state.settings.bedtimeSafeThresholdMg} mg，今晚可能影响入睡。",
                                fontSize = 11.sp,
                                color = CoralRed
                            )
                        }
                    }
                }
            }
        }

        // 2. Dual Tactile Café Bar Action Buttons: Direct Camera OCR + "记一杯"
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFFFFC972), HoneyGold, HoneyDeep))
                        )
                        .border(1.dp, Color(0xAAFFE4B2), RoundedCornerShape(18.dp))
                        .clickable(enabled = !isOcrRecognizing, onClick = onDirectCameraOcr),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isOcrRecognizing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFF21130A))
                            Spacer(Modifier.width(8.dp))
                            Text("识图中...", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color(0xFF21130A))
                        } else {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color(0xFF21130A), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("拍照识别", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color(0xFF21130A))
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.verticalGradient(listOf(Color(0xEB2F2017), Color(0xEB1F140E)))
                        )
                        .border(
                            1.2.dp,
                            Brush.verticalGradient(listOf(BrassGold.copy(alpha = 0.85f), BorderWarm)),
                            RoundedCornerShape(18.dp)
                        )
                        .clickable(onClick = onOpenPicker),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocalCafe, contentDescription = null, tint = HoneyGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("记一杯", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = CreamText)
                    }
                }
            }
        }

        // 3. Vintage Cream-Parchment Café Menu Board (6 Realistic Hand-Painted Drinks on Wooden Coasters!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("今日吧台速记", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = CreamText)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x66261912))
                            .border(0.8.dp, BrassGold.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("长按换饮品", fontSize = 10.sp, color = HoneyGold)
                    }
                }
                Text("${state.cutoffLabel} 前喝完更安眠", fontSize = 11.sp, color = LatteMuted)
            }
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                quickDrinks.chunked(3).forEachIndexed { rowIdx, rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        rowItems.forEachIndexed { colIdx, drink ->
                            val slotIdx = rowIdx * 3 + colIdx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        Brush.verticalGradient(listOf(Color(0xE82A1D15), Color(0xEB1E130D)))
                                    )
                                    .border(
                                        1.dp,
                                        Brush.verticalGradient(listOf(BrassGold.copy(alpha = 0.55f), BorderWarm.copy(alpha = 0.55f))),
                                        RoundedCornerShape(20.dp)
                                    )
                                    .combinedClickable(
                                        onClick = { onQuickAdd(drink) },
                                        onLongClick = { onEditQuickSlot(slotIdx, drink) }
                                    )
                                    .padding(vertical = 11.dp, horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    IllustratedDrinkIcon(drink.kind, size = 48.dp)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        drink.shortName,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = CreamText,
                                        maxLines = 1
                                    )
                                    Text(
                                        "+${drink.caffeineMg}mg",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = HoneyGold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Today Records (Vintage Café Bar Order Slips)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("今日记录 (${state.todayRecords.size})", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = CreamText)
                if (state.todayRecords.isNotEmpty()) {
                    Text("点按调量 · 左滑删除", fontSize = 11.sp, color = LatteMuted)
                }
            }
        }

        if (state.todayRecords.isEmpty()) {
            item {
                VintageWoodCard(cornerRadius = 20.dp) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("今天还没喝第一杯呢，点上方手绘饮品卡 1 秒记好", color = LatteMuted, fontSize = 12.sp)
                    }
                }
            }
        } else {
            items(state.todayRecords, key = { it.id }) { rec ->
                val timeStr = Instant.ofEpochMilli(rec.timestampMillis).atZone(ZoneId.systemDefault()).format(timeFmt)
                SwipeableIntakeRow(
                    record = rec,
                    timeStr = timeStr,
                    onClick = { onRecordClick(rec) },
                    onJournalClick = { onUpgradeJournal(rec) },
                    onDelete = { onDelete(rec) }
                )
            }
        }

        // 5. 24h Vintage Roaster Decay Curve Card
        item {
            VintageWoodCard(cornerRadius = 24.dp) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("24 小时咖啡因衰减曲线", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = CreamText)
                            Text("半衰期 ${String.format("%.1f", state.settings.halfLifeHours)} 小时 · 绿虚线为个人睡前安全线", fontSize = 11.sp, color = LatteMuted)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    DecayCurveCanvas(
                        points = state.curvePoints,
                        nowMillis = state.nowMillis,
                        bedtimeMillis = state.bedtimeMillis,
                        safeThresholdMg = state.settings.bedtimeSafeThresholdMg.toDouble()
                    )
                }
            }
        }
    }
}

@Composable
private fun SwipeableIntakeRow(
    record: IntakeEntity,
    timeStr: String,
    onClick: () -> Unit,
    onJournalClick: () -> Unit,
    onDelete: () -> Unit
) {
    val density = LocalDensity.current
    val revealWidthPx = with(density) { 74.dp.toPx() }
    var rawOffset by remember(record.id) { mutableFloatStateOf(0f) }
    var isDragging by remember(record.id) { mutableStateOf(false) }
    val animatedOffset by animateFloatAsState(
        targetValue = rawOffset,
        animationSpec = tween(durationMillis = if (isDragging) 0 else 180, easing = FastOutSlowInEasing),
        label = "swipe_offset"
    )

    val revealedPx = (-animatedOffset).coerceAtLeast(0f)
    val revealedDp = with(density) { revealedPx.toDp() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(20.dp))
    ) {
        // Revealed Delete Action — ONLY rendered in the exposed right gap while swiped left (never bleeds through translucent card!)
        if (revealedPx > 2f) {
            val pillWidth = (revealedDp - 6.dp).coerceAtLeast(0.dp)
            val iconAlpha = ((revealedPx - 24f) / 36f).coerceIn(0f, 1f)
            if (pillWidth > 2.dp) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(pillWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(18.dp))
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

        // Foreground Lacquered Walnut Order Card with Warm Cream Drink Medallion
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardRoast),
            border = BorderStroke(
                1.dp,
                Brush.horizontalGradient(listOf(BrassGold.copy(alpha = 0.55f), BorderWarm.copy(alpha = 0.55f)))
            ),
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
                }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF1D130E))
                        .border(0.9.dp, BorderWarm, RoundedCornerShape(14.dp))
                        .padding(3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    IllustratedDrinkIcon(record.kind, size = 36.dp)
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(record.displayName, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = CreamText)
                    Text(
                        "$timeStr · ${record.brand} · ¥${String.format("%.1f", record.price)}",
                        fontSize = 11.sp,
                        color = LatteMuted
                    )
                }
                Text("${record.caffeineMg.toInt()} mg", fontWeight = FontWeight.ExtraBold, color = HoneyGold, fontSize = 14.sp)
                Spacer(Modifier.width(4.dp))
                IconButton(onClick = onJournalClick, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = if (record.isJournal) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (record.isJournal) "已入账" else "加入手账",
                        tint = if (record.isJournal) HoneyGold else LatteMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DecayCurveCanvas(
    points: List<CaffeineCalculator.CurvePoint>,
    nowMillis: Long,
    bedtimeMillis: Long,
    safeThresholdMg: Double
) {
    val density = LocalDensity.current
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(178.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xC8160E0A))
            .border(0.8.dp, BrassGold.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(horizontal = 8.dp, vertical = 10.dp)
    ) {
        if (points.size < 2) return@Canvas
        val leftPad = with(density) { 34.dp.toPx() }
        val rightPad = with(density) { 10.dp.toPx() }
        val topPad = with(density) { 10.dp.toPx() }
        val bottomPad = with(density) { 24.dp.toPx() }

        val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
        val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

        val peakData = points.maxOf { it.remainingMg }
        val rawMax = maxOf(200.0, safeThresholdMg * 2.5, peakData * 1.12)
        val niceMax = (ceil(rawMax / 100.0) * 100.0).coerceAtLeast(200.0)
        val midVal = (niceMax / 2.0).toInt()

        val minT = points.first().timestampMillis
        val maxT = points.last().timestampMillis
        val spanT = (maxT - minT).coerceAtLeast(1L).toFloat()

        val labelPaint = Paint().apply {
            isAntiAlias = true
            color = 0xFFD2BFA9.toInt()
            textSize = with(density) { 10.sp.toPx() }
            textAlign = Paint.Align.RIGHT
        }

        // Y-axis gridlines & labels (0, mid, max)
        listOf(0.0 to "0", niceMax / 2.0 to "$midVal", niceMax to "${niceMax.toInt()}").forEach { (mgVal, text) ->
            val y = topPad + plotH * (1f - (mgVal / niceMax).toFloat())
            drawLine(
                color = BrassGold.copy(alpha = 0.25f),
                start = Offset(leftPad, y),
                end = Offset(leftPad + plotW, y),
                strokeWidth = 1.2f
            )
            drawContext.canvas.nativeCanvas.drawText(
                text,
                leftPad - with(density) { 6.dp.toPx() },
                y + with(density) { 3.5.dp.toPx() },
                labelPaint
            )
        }

        // X-axis time ruler labels: 06:00, 12:00, 18:00, 00:00, 06:00
        val xLabels = listOf("06:00", "12:00", "18:00", "00:00", "06:00")
        val xPaint = Paint().apply {
            isAntiAlias = true
            color = 0xFFD2BFA9.toInt()
            textSize = with(density) { 10.sp.toPx() }
        }
        xLabels.forEachIndexed { i, lbl ->
            val frac = i / (xLabels.size - 1f)
            val x = leftPad + plotW * frac
            xPaint.textAlign = when (i) {
                0 -> Paint.Align.LEFT
                xLabels.lastIndex -> Paint.Align.RIGHT
                else -> Paint.Align.CENTER
            }
            drawLine(
                color = BrassGold.copy(alpha = 0.35f),
                start = Offset(x, topPad + plotH),
                end = Offset(x, topPad + plotH + with(density) { 4.dp.toPx() }),
                strokeWidth = 1.4f
            )
            drawContext.canvas.nativeCanvas.drawText(
                lbl,
                x,
                topPad + plotH + with(density) { 17.dp.toPx() },
                xPaint
            )
        }

        // Safe threshold dashed green line
        val safeY = topPad + plotH * (1f - (safeThresholdMg / niceMax).toFloat().coerceIn(0f, 1f))
        drawLine(
            color = SageGreen.copy(alpha = 0.85f),
            start = Offset(leftPad, safeY),
            end = Offset(leftPad + plotW, safeY),
            strokeWidth = 2.4f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
        )

        // Subtle bedtime vertical marker
        if (bedtimeMillis in minT..maxT) {
            val bedX = leftPad + ((bedtimeMillis - minT) / spanT) * plotW
            drawLine(
                color = CoralRed.copy(alpha = 0.5f),
                start = Offset(bedX, topPad),
                end = Offset(bedX, topPad + plotH),
                strokeWidth = 1.8f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 7f))
            )
        }

        // Build curve stroke & warm amber fill path
        val linePath = Path()
        val fillPath = Path()
        points.forEachIndexed { idx, pt ->
            val x = leftPad + ((pt.timestampMillis - minT) / spanT) * plotW
            val y = topPad + plotH * (1f - (pt.remainingMg / niceMax).toFloat().coerceIn(0f, 1f))
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, topPad + plotH)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (idx == points.lastIndex) {
                fillPath.lineTo(x, topPad + plotH)
                fillPath.close()
            }
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(HoneyGold.copy(alpha = 0.28f), Color.Transparent),
                startY = topPad,
                endY = topPad + plotH
            )
        )
        drawPath(
            path = linePath,
            brush = Brush.horizontalGradient(listOf(HoneyGold, HoneyDeep)),
            style = Stroke(width = 5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Current-time glowing dot marker on the curve
        if (nowMillis in minT..maxT) {
            val nowIdx = points.indices.minByOrNull { kotlin.math.abs(points[it].timestampMillis - nowMillis) } ?: 0
            val pt = points[nowIdx]
            val nx = leftPad + ((pt.timestampMillis - minT) / spanT) * plotW
            val ny = topPad + plotH * (1f - (pt.remainingMg / niceMax).toFloat().coerceIn(0f, 1f))
            drawCircle(color = HoneyGold.copy(alpha = 0.30f), radius = 12f, center = Offset(nx, ny))
            drawCircle(color = HoneyGold, radius = 6.5f, center = Offset(nx, ny))
            drawCircle(color = CreamText, radius = 2.5f, center = Offset(nx, ny))
        }
    }
}

@Composable
private fun FloatingBeanMascot(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "bean_float")
    val offsetY by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bean_offset_y"
    )
    val tiltDeg by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bean_tilt"
    )
    val breatheScale by infiniteTransition.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bean_scale"
    )
    val dropProgress = ((offsetY + 5f) / 10f).coerceIn(0f, 1f)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        HoneyGold.copy(alpha = 0.22f + 0.08f * (1f - dropProgress)),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.46f),
                    radius = size.minDimension * 0.54f
                )
            )
            val shadowWidth = size.width * (0.42f + 0.14f * dropProgress)
            val shadowHeight = size.height * (0.09f + 0.03f * dropProgress)
            drawOval(
                color = Color.Black.copy(alpha = 0.26f + 0.20f * dropProgress),
                topLeft = Offset((size.width - shadowWidth) / 2f, size.height * 0.86f),
                size = Size(shadowWidth, shadowHeight)
            )
        }
        Image(
            painter = painterResource(id = R.drawable.ic_bean_mascot),
            contentDescription = "小咖豆",
            modifier = Modifier
                .fillMaxSize(0.86f)
                .graphicsLayer {
                    translationY = offsetY.dp.toPx()
                    rotationZ = tiltDeg
                    scaleX = breatheScale
                    scaleY = breatheScale
                }
        )
    }
}
