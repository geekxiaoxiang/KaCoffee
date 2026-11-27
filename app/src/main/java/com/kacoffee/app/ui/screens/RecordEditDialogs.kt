package com.kacoffee.app.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kacoffee.app.data.DrinkPreset
import com.kacoffee.app.data.IntakeEntity
import com.kacoffee.app.data.JournalPhotoStore
import com.kacoffee.app.data.QuickSlotDrink
import com.kacoffee.app.domain.CupLabelOcrRecognizer
import com.kacoffee.app.domain.OcrLabelParser
import com.kacoffee.app.domain.PhotoMetadataHelper
import com.kacoffee.app.ui.components.IllustratedDrinkIcon
import com.kacoffee.app.ui.components.PixelHeartRatingBar
import com.kacoffee.app.ui.theme.*
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val IMPRESSION_TAGS = listOf("果酸明亮", "坚果焦糖", "花香清透", "醇厚丝滑", "奶香平衡", "回购必点")
private val DRINK_KINDS = listOf(
    "americano" to "美式",
    "latte" to "拿铁",
    "tea" to "茶饮",
    "coldbrew" to "冷萃",
    "pourover" to "手冲",
    "energy" to "能量"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickSlotEditorSheet(
    slotIndex: Int,
    currentSlot: QuickSlotDrink,
    presets: List<DrinkPreset>,
    onDismiss: () -> Unit,
    onSave: (QuickSlotDrink) -> Unit
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = from library, 1 = custom
    val brands = remember(presets) { listOf("全部") + presets.map { it.brand }.distinct() }
    var selectedBrand by remember { mutableStateOf("全部") }

    var customName by remember(currentSlot) { mutableStateOf(currentSlot.shortName) }
    var customBrand by remember(currentSlot) { mutableStateOf(currentSlot.brand) }
    var customKind by remember(currentSlot) { mutableStateOf(currentSlot.kind) }
    var customMg by remember(currentSlot) { mutableStateOf(currentSlot.caffeineMg.toString()) }
    var customPrice by remember(currentSlot) { mutableStateOf(currentSlot.price.toString()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CardRoastSolid,
        contentColor = CreamText
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 28.dp)) {
            Text("编辑快捷槽位 #${slotIndex + 1}（${currentSlot.shortName}）", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = CreamText)
            Text("修改后将同步更新首页一键速记与桌面小组件", fontSize = 11.sp, color = LatteMuted)
            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(0 to "从饮品库替换", 1 to "自定义快捷饮品").forEach { (idx, label) ->
                    FilterChip(
                        selected = mode == idx,
                        onClick = { mode = idx },
                        label = { Text(label, fontSize = 12.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            if (mode == 0) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(brands) { b ->
                        FilterChip(selected = selectedBrand == b, onClick = { selectedBrand = b }, label = { Text(b) })
                    }
                }
                Spacer(Modifier.height(10.dp))
                val filtered = if (selectedBrand == "全部") presets else presets.filter { it.brand == selectedBrand }
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.id }) { drink ->
                        val isCurrent = currentSlot.id == drink.id
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = if (isCurrent) CardSoft else BgRoast),
                            border = BorderStroke(1.dp, if (isCurrent) HoneyGold else BorderWarm),
                            modifier = Modifier.fillMaxWidth().clickable {
                                onSave(QuickSlotDrink.fromPreset(drink))
                            }
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                IllustratedDrinkIcon(drink.kind, size = 34.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("${drink.brand} · ${drink.name}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CreamText)
                                    Text("简称：${drink.shortName} · ¥${drink.price}", fontSize = 11.sp, color = LatteMuted)
                                }
                                Text("${drink.caffeineMg} mg", fontWeight = FontWeight.ExtraBold, color = HoneyGold)
                            }
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it.take(8) },
                    label = { Text("快捷简称（最多 8 字）") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = customBrand,
                    onValueChange = { customBrand = it.take(12) },
                    label = { Text("品牌 / 来源") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customMg,
                        onValueChange = { customMg = it.filter(Char::isDigit) },
                        label = { Text("咖啡因 mg") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = customPrice,
                        onValueChange = { customPrice = it },
                        label = { Text("参考价 ¥") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text("选择饮品图标", fontSize = 12.sp, color = LatteMuted)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    DRINK_KINDS.forEach { (kindKey, label) ->
                        val sel = customKind == kindKey
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (sel) CardSoft else BgRoast)
                                .border(1.dp, if (sel) HoneyGold else BorderWarm, RoundedCornerShape(14.dp))
                                .clickable { customKind = kindKey }
                                .padding(vertical = 8.dp)
                        ) {
                            IllustratedDrinkIcon(kindKey, size = 30.dp)
                            Spacer(Modifier.height(2.dp))
                            Text(label, fontSize = 10.sp, color = if (sel) HoneyGold else LatteMuted)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        val mg = customMg.toIntOrNull()?.coerceAtLeast(1) ?: 100
                        val price = customPrice.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        onSave(
                            QuickSlotDrink(
                                id = "custom_slot_${slotIndex}_${System.currentTimeMillis()}",
                                shortName = customName.ifBlank { "常喝" },
                                brand = customBrand.ifBlank { "自定义" },
                                kind = customKind,
                                caffeineMg = mg,
                                price = price
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HoneyGold, contentColor = BgRoast)
                ) {
                    Text("保存该快捷饮品", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordDetailSheet(
    target: IntakeEntity?,
    presets: List<DrinkPreset>,
    journalOnlyMode: Boolean,
    onDismiss: () -> Unit,
    onSaveExisting: (IntakeEntity) -> Unit,
    onCreateJournal: (
        name: String,
        brand: String,
        shopName: String,
        kind: String,
        mg: Float,
        price: Double,
        timestampMillis: Long,
        countInIntake: Boolean,
        city: String,
        rating: Int,
        tagsCsv: String,
        note: String,
        photoPath: String
    ) -> Unit
) {
    val context = LocalContext.current
    val baseMg = remember(target) { target?.caffeineMg ?: 150f }

    var nameText by remember(target) { mutableStateOf(target?.displayName ?: "") }
    var brandText by remember(target) { mutableStateOf(target?.brand ?: "") }
    var shopNameText by remember(target) { mutableStateOf(target?.shopName ?: "") }
    var kindKey by remember(target) { mutableStateOf(target?.kind ?: "pourover") }
    var mgText by remember(target) { mutableStateOf((target?.caffeineMg?.roundToInt() ?: 150).toString()) }
    var priceText by remember(target) { mutableStateOf(String.format("%.1f", target?.price ?: 28.0)) }
    var timestampMillis by remember(target) { mutableLongStateOf(target?.timestampMillis ?: System.currentTimeMillis()) }

    var city by remember(target) { mutableStateOf(target?.city ?: "") }
    var note by remember(target) { mutableStateOf(target?.note ?: "") }
    var rating by remember(target) { mutableIntStateOf(if ((target?.rating ?: 0) > 0) target!!.rating.coerceIn(1, 5) else 4) }
    var selectedTags by remember(target) {
        mutableStateOf(
            (target?.tagsCsv ?: "").split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
        )
    }
    var photoPath by remember(target) { mutableStateOf(target?.photoPath ?: "") }
    var joinJournal by remember(target, journalOnlyMode) {
        mutableStateOf(journalOnlyMode || (target?.isJournal == true) || target == null)
    }
    // Requirement 1: New journal defaults to NOT counting in today's intake unless user checks the box
    var countInIntake by remember(target) {
        mutableStateOf(target?.countInIntake ?: false)
    }

    var isAnalyzingPhoto by remember { mutableStateOf(false) }
    var photoHint by remember { mutableStateOf<String?>(null) }

    val zone = remember { ZoneId.systemDefault() }
    val dateTimeFmt = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm") }
    val formattedDateTime = remember(timestampMillis) {
        Instant.ofEpochMilli(timestampMillis).atZone(zone).format(dateTimeFmt)
    }

    val photoPreview = remember(photoPath) { JournalPhotoStore.loadBitmap(photoPath, 720) }
    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            JournalPhotoStore.saveCompressedFromUri(context, uri)?.let { saved ->
                photoPath = saved
                joinJournal = true
            }
            // Requirement 4: Auto-extract EXIF timestamp + ML Kit Chinese OCR info from the picked photo
            if (target == null) {
                PhotoMetadataHelper.extractTakenTimestampMillis(context, uri)?.let { exifTs ->
                    timestampMillis = exifTs
                }
            }
            isAnalyzingPhoto = true
            photoHint = null
            CupLabelOcrRecognizer.recognizeFromUri(
                context = context,
                uri = uri,
                onSuccess = { text ->
                    isAnalyzingPhoto = false
                    val parsed = OcrLabelParser.parse(text, presets)
                    if (nameText.isBlank() || nameText == "今日好咖啡") nameText = parsed.displayName
                    if (brandText.isBlank() || brandText == "独立咖啡馆") brandText = parsed.brand
                    if (shopNameText.isBlank() && parsed.shopName.isNotBlank()) shopNameText = parsed.shopName
                    if (city.isBlank() && parsed.city.isNotBlank()) city = parsed.city
                    if (target == null) {
                        kindKey = parsed.kind
                        mgText = parsed.estimatedCaffeineMg.toString()
                        priceText = String.format("%.1f", parsed.estimatedPrice)
                    }
                    photoHint = "✨ 已从照片自动带出：${parsed.brand} · ${parsed.displayName}（可自由修改）"
                },
                onError = {
                    isAnalyzingPhoto = false
                    photoHint = "已添加照片（未检测到杯贴文字，其余信息可自由手填）"
                }
            )
        }
    }

    fun openDatePicker() {
        val current = Instant.ofEpochMilli(timestampMillis).atZone(zone).toLocalDateTime()
        DatePickerDialog(
            context,
            { _, y, m, d ->
                val updated = LocalDateTime.of(y, m + 1, d, current.hour, current.minute)
                timestampMillis = updated.atZone(zone).toInstant().toEpochMilli()
            },
            current.year,
            current.monthValue - 1,
            current.dayOfMonth
        ).show()
    }

    fun openTimePicker() {
        val current = Instant.ofEpochMilli(timestampMillis).atZone(zone).toLocalDateTime()
        TimePickerDialog(
            context,
            { _, h, min ->
                val updated = LocalDateTime.of(current.year, current.monthValue, current.dayOfMonth, h, min)
                timestampMillis = updated.atZone(zone).toInstant().toEpochMilli()
            },
            current.hour,
            current.minute,
            true
        ).show()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CardRoastSolid,
        contentColor = CreamText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = when {
                    target == null -> "记入我的咖啡手账"
                    journalOnlyMode -> "编辑咖啡手账"
                    else -> "饮用详情与手账编辑"
                },
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = CreamText
            )

            // Photo section at top in journal mode so adding a photo auto-fills the fields below!
            if (joinJournal) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("手账照片", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CreamText)
                            Text("添加杯贴/饮品照将自动识别并带出信息", fontSize = 11.sp, color = LatteMuted)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (photoPath.isNotBlank()) {
                                TextButton(onClick = { photoPath = ""; photoHint = null }) {
                                    Text("移除", fontSize = 12.sp, color = CoralRed)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    pickPhotoLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                border = BorderStroke(1.dp, HoneyGold.copy(alpha = 0.75f)),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = HoneyGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(if (photoPath.isBlank()) "添加照片" else "更换照片", fontSize = 12.sp, color = CreamText)
                            }
                        }
                    }
                    if (isAnalyzingPhoto) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = HoneyGold)
                            Text("正在离线识图并自动带出信息...", fontSize = 12.sp, color = HoneyGold)
                        }
                    }
                    photoHint?.let { hint ->
                        Text(hint, fontSize = 11.sp, color = if (hint.startsWith("✨")) SageGreen else LatteMuted)
                    }
                    if (photoPreview != null) {
                        Image(
                            bitmap = photoPreview.asImageBitmap(),
                            contentDescription = "手账照片预览",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, BorderWarm, RoundedCornerShape(16.dp))
                        )
                    }
                }
            }

            // Full editable drink info: name, brand, shopName, icon kind (Requirement 2)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = BgRoast),
                border = BorderStroke(1.dp, BorderWarm)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("饮品与消费信息（均可自由编辑）", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = HoneyGold)
                    OutlinedTextField(
                        value = nameText,
                        onValueChange = { nameText = it },
                        label = { Text("饮品名称（如：生椰拿铁 / 瑰夏手冲）") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = brandText,
                            onValueChange = { brandText = it },
                            label = { Text("品牌（如：瑞幸/古茗）") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = shopNameText,
                            onValueChange = { shopNameText = it },
                            label = { Text("店铺名（选填）") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Drink icon kind selector
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        DRINK_KINDS.forEach { (key, label) ->
                            val sel = kindKey == key
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) CardSoft else CardRoast)
                                    .border(1.dp, if (sel) HoneyGold else BorderWarm, RoundedCornerShape(12.dp))
                                    .clickable { kindKey = key }
                                    .padding(vertical = 6.dp)
                            ) {
                                IllustratedDrinkIcon(key, size = 24.dp)
                                Text(label, fontSize = 9.sp, color = if (sel) HoneyGold else LatteMuted)
                            }
                        }
                    }

                    // Intake mg quick portion chips + mg & price inputs
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("半杯" to (baseMg * 0.5f), "七分" to (baseMg * 0.75f), "整杯" to baseMg, "+浓缩" to (baseMg + 75f)).forEach { (label, v) ->
                            FilterChip(
                                selected = mgText.toIntOrNull() == v.roundToInt(),
                                onClick = { mgText = v.roundToInt().toString() },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = mgText,
                            onValueChange = { mgText = it.filter(Char::isDigit) },
                            label = { Text("实际摄入 mg") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it },
                            label = { Text("实付价格 ¥") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Requirement 6: Adjustable date & time selector
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = BgRoast),
                border = BorderStroke(1.dp, BorderWarm)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Schedule, contentDescription = null, tint = HoneyGold, modifier = Modifier.size(16.dp))
                            Text("饮用 / 记录时间", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CreamText)
                        }
                        Text(formattedDateTime, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = HoneyGold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { openDatePicker() },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, BorderWarm),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("改日期", fontSize = 12.sp, color = CreamText) }
                        OutlinedButton(
                            onClick = { openTimePicker() },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, HoneyGold.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("改时间", fontSize = 12.sp, color = HoneyGold) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "刚刚", 30 to "30分前", 60 to "1小时前", 120 to "2小时前").forEach { (mins, label) ->
                            FilterChip(
                                selected = false,
                                onClick = { timestampMillis = System.currentTimeMillis() - mins * 60_000L },
                                label = { Text(label, fontSize = 10.sp) }
                            )
                        }
                    }
                }
            }

            if (!journalOnlyMode && target != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("加入咖啡手账", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CreamText)
                        Text("记录风味印象、城市邮戳、像素红心评分与照片", fontSize = 11.sp, color = LatteMuted)
                    }
                    Switch(
                        checked = joinJournal,
                        onCheckedChange = { joinJournal = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = BgRoast, checkedTrackColor = HoneyGold)
                    )
                }
            }

            if (joinJournal) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("风味与印象", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CreamText)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(IMPRESSION_TAGS) { tag ->
                            val sel = tag in selectedTags
                            FilterChip(
                                selected = sel,
                                onClick = { selectedTags = if (sel) selectedTags - tag else selectedTags + tag },
                                label = { Text(tag, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("城市邮戳（如：上海 / 大理）") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("风味笔记 / 当刻心情") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("喜爱评分（$rating/5）", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CreamText)
                    PixelHeartRatingBar(
                        rating = rating,
                        heartSize = 26.dp,
                        onRatingChange = { rating = it }
                    )
                }
            }

            // Requirement 1: Checkbox — whether to also count this journal entry in Today's intake log
            if (journalOnlyMode || target == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(BgRoast)
                        .border(1.dp, if (countInIntake) HoneyGold.copy(alpha = 0.7f) else BorderWarm, RoundedCornerShape(14.dp))
                        .clickable { countInIntake = !countInIntake }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = countInIntake,
                        onCheckedChange = { countInIntake = it },
                        colors = CheckboxDefaults.colors(checkedColor = HoneyGold, checkmarkColor = BgRoast)
                    )
                    Spacer(Modifier.width(4.dp))
                    Column {
                        Text("同步加入今日饮用记录", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CreamText)
                        Text(
                            if (countInIntake) "将计入每日咖啡因统计、代谢曲线与桌面小组件" else "仅保存到手账收藏，不计入今日咖啡因摄入",
                            fontSize = 11.sp,
                            color = LatteMuted
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val mg = mgText.toFloatOrNull()?.coerceAtLeast(0f) ?: baseMg
                    val price = priceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: (target?.price ?: 0.0)
                    val tagsCsv = selectedTags.joinToString(",")
                    val finalName = nameText.trim().ifBlank { target?.displayName ?: "今日好咖啡" }
                    val finalBrand = brandText.trim().ifBlank { target?.brand ?: "独立咖啡馆" }
                    if (target != null) {
                        onSaveExisting(
                            target.copy(
                                displayName = finalName,
                                brand = finalBrand,
                                shopName = shopNameText.trim(),
                                kind = kindKey,
                                caffeineMg = mg,
                                price = price,
                                timestampMillis = timestampMillis,
                                isJournal = joinJournal,
                                countInIntake = countInIntake,
                                city = if (joinJournal) city.trim() else target.city,
                                rating = if (joinJournal) rating else target.rating,
                                tagsCsv = if (joinJournal) tagsCsv else target.tagsCsv,
                                note = if (joinJournal) note.trim() else target.note,
                                photoPath = if (joinJournal) photoPath else target.photoPath
                            )
                        )
                    } else {
                        onCreateJournal(
                            finalName,
                            finalBrand,
                            shopNameText.trim(),
                            kindKey,
                            mg,
                            price,
                            timestampMillis,
                            countInIntake,
                            city.trim(),
                            rating,
                            tagsCsv,
                            note.trim(),
                            photoPath
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = HoneyGold, contentColor = BgRoast)
            ) {
                Text(if (joinJournal) "保存手账" else "保存调整", fontWeight = FontWeight.Bold)
            }
        }
    }
}
