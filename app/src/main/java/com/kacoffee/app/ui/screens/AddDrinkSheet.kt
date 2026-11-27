package com.kacoffee.app.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.kacoffee.app.data.DrinkPreset
import com.kacoffee.app.data.QuickSlotDrink
import com.kacoffee.app.domain.CupLabelOcrRecognizer
import com.kacoffee.app.domain.OcrLabelParser
import com.kacoffee.app.ui.components.IllustratedDrinkIcon
import com.kacoffee.app.ui.theme.*
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDrinkSheet(
    presets: List<DrinkPreset>,
    initialMode: Int = 0,
    onDismiss: () -> Unit,
    onSaveCustomFavorite: (QuickSlotDrink) -> Unit = {},
    onConfirm: (drinkId: String, displayName: String, brand: String, kind: String, mg: Float, price: Double, ts: Long) -> Unit
) {
    val context = LocalContext.current
    val zone = remember { ZoneId.systemDefault() }
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }

    var mode by remember(initialMode) { mutableIntStateOf(initialMode) } // 0=preset, 1=ocr, 2=custom
    val brands = remember(presets) { listOf("全部") + presets.map { it.brand }.distinct() }
    var selectedBrand by remember { mutableStateOf("全部") }
    var selectedPreset by remember { mutableStateOf<DrinkPreset?>(null) }
    var extraShots by remember { mutableIntStateOf(0) }

    // Requirement 6: Shared adjustable intake time across all 3 modes (default = now)
    var selectedTimestamp by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var selectedOffsetKey by remember { mutableIntStateOf(0) } // 0=now, 30, 60, 120, -1=custom

    var ocrInput by remember { mutableStateOf("") }
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }
    var isRecognizing by remember { mutableStateOf(false) }
    var ocrStatusMessage by remember { mutableStateOf<String?>(null) }
    var ocrStatusIsError by remember { mutableStateOf(false) }

    var customName by remember { mutableStateOf("") }
    var customMg by remember { mutableStateOf("120") }
    var customPrice by remember { mutableStateOf("25") }
    var customKind by remember { mutableStateOf("americano") }
    var saveToMyFavorite by remember { mutableStateOf(false) }

    fun openTimePicker() {
        val dt = Instant.ofEpochMilli(selectedTimestamp).atZone(zone).toLocalDateTime()
        TimePickerDialog(
            context,
            { _, h, min ->
                val today = LocalDate.now(zone)
                selectedTimestamp = LocalDateTime.of(today.year, today.monthValue, today.dayOfMonth, h, min)
                    .atZone(zone).toInstant().toEpochMilli()
                selectedOffsetKey = -1
            },
            dt.hour,
            dt.minute,
            true
        ).show()
    }

    fun runOcr(uri: Uri) {
        isRecognizing = true
        ocrStatusMessage = null
        ocrStatusIsError = false
        CupLabelOcrRecognizer.recognizeFromUri(
            context = context,
            uri = uri,
            onSuccess = { text ->
                isRecognizing = false
                ocrInput = text
                ocrStatusMessage = "离线识图成功，已过滤取餐号并匹配饮品库"
                ocrStatusIsError = false
            },
            onError = { err ->
                isRecognizing = false
                ocrStatusMessage = err
                ocrStatusIsError = true
            }
        )
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCaptureUri
        if (success && uri != null) {
            runOcr(uri)
        } else {
            isRecognizing = false
        }
    }

    val launchCamera: () -> Unit = {
        runCatching { CupLabelOcrRecognizer.createCaptureUri(context) }
            .onSuccess { uri ->
                pendingCaptureUri = uri
                takePictureLauncher.launch(uri)
            }
            .onFailure { e ->
                ocrStatusMessage = "无法启动相机：${e.localizedMessage ?: "请稍后重试"}"
                ocrStatusIsError = true
            }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCamera()
        } else {
            ocrStatusMessage = "未授予相机权限，你也可以直接点击「相册选图」识别杯贴"
            ocrStatusIsError = true
        }
    }

    val pickVisualMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runOcr(uri)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CardRoastSolid,
        contentColor = CreamText
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 28.dp)) {
            Text("记一杯", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CreamText)
            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(0 to "选饮品", 1 to "拍照/杯贴识别", 2 to "自定义").forEach { (idx, label) ->
                    FilterChip(
                        selected = mode == idx,
                        onClick = { mode = idx },
                        label = { Text(label, fontSize = 12.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            // Shared Intake Time Picker Row (default = now, supports quick offsets or exact HH:mm)
            val chosenTimeStr = remember(selectedTimestamp) {
                Instant.ofEpochMilli(selectedTimestamp).atZone(zone).format(timeFmt)
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = HoneyGold, modifier = Modifier.size(16.dp))
                }
                items(listOf(0 to "刚刚", 30 to "30分前", 60 to "1小时前", 120 to "2小时前")) { (m, label) ->
                    FilterChip(
                        selected = selectedOffsetKey == m,
                        onClick = {
                            selectedOffsetKey = m
                            selectedTimestamp = System.currentTimeMillis() - m * 60_000L
                        },
                        label = { Text(label, fontSize = 11.sp) }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedOffsetKey == -1,
                        onClick = { openTimePicker() },
                        label = { Text(if (selectedOffsetKey == -1) "已选 $chosenTimeStr" else "自选 $chosenTimeStr", fontSize = 11.sp) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            when (mode) {
                0 -> {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(brands) { b ->
                            FilterChip(selected = selectedBrand == b, onClick = { selectedBrand = b; selectedPreset = null }, label = { Text(b) })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val filtered = if (selectedBrand == "全部") presets else presets.filter { it.brand == selectedBrand }
                    LazyColumn(modifier = Modifier.heightIn(max = 240.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filtered, key = { it.id }) { drink ->
                            val isSel = selectedPreset?.id == drink.id
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = if (isSel) CardSoft else BgRoast),
                                border = BorderStroke(1.dp, if (isSel) HoneyGold else BorderWarm),
                                modifier = Modifier.fillMaxWidth().clickable { selectedPreset = drink; extraShots = 0 }
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    IllustratedDrinkIcon(drink.kind, size = 34.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("${drink.brand} · ${drink.name}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CreamText)
                                        Text("${drink.defaultVolumeMl}ml · 参考价 ¥${drink.price}", fontSize = 11.sp, color = LatteMuted)
                                    }
                                    Text("${drink.caffeineMg} mg", fontWeight = FontWeight.ExtraBold, color = HoneyGold)
                                }
                            }
                        }
                    }
                    selectedPreset?.let { drink ->
                        Spacer(Modifier.height(10.dp))
                        val finalMg = drink.caffeineMg + extraShots * drink.caffeinePerExtraShotMg
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("加浓缩 (+${drink.caffeinePerExtraShotMg}mg/份)", fontSize = 12.sp, color = LatteMuted)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { if (extraShots > 0) extraShots-- }) { Text("-") }
                                Text("$extraShots 份", fontWeight = FontWeight.Bold, color = HoneyGold)
                                TextButton(onClick = { if (extraShots < 3) extraShots++ }) { Text("+") }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = {
                                val suffix = if (extraShots > 0) " (+${extraShots}浓缩)" else ""
                                val ts = if (selectedOffsetKey >= 0) System.currentTimeMillis() - selectedOffsetKey * 60_000L else selectedTimestamp
                                onConfirm(drink.id, drink.shortName + suffix, drink.brand, drink.kind, finalMg.toFloat(), drink.price, ts)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = HoneyGold, contentColor = BgRoast)
                        ) {
                            Text("记一杯 ($finalMg mg)", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                1 -> {
                    Text("拍摄杯贴或从相册选图，自动去编号、识别品牌/饮品/杯型并匹配饮品库：", fontSize = 12.sp, color = LatteMuted)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                if (granted) launchCamera() else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                            enabled = !isRecognizing,
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = HoneyGold, contentColor = BgRoast)
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("拍照识别", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                pickVisualMediaLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isRecognizing,
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, HoneyGold.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = CardSoft, contentColor = CreamText)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = HoneyGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("相册选图", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }

                    if (isRecognizing) {
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = HoneyGold)
                            Text("正在离线识别杯贴文字...", fontSize = 12.sp, color = HoneyGold)
                        }
                    }

                    ocrStatusMessage?.let { msg ->
                        Spacer(Modifier.height(8.dp))
                        Text(msg, fontSize = 12.sp, color = if (ocrStatusIsError) CoralRed else SageGreen)
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = ocrInput,
                        onValueChange = { ocrInput = it },
                        label = { Text("杯贴识别文本（可手动微调）") },
                        placeholder = { Text("例如：A028 古茗 鲜萃美式咖啡 大杯 ¥9.9") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = {
                            ocrInput = "取餐号 A028\n古茗\n云岭茉莉白轻乳茶 大杯 少冰\n¥15"
                            ocrStatusMessage = null
                        }) {
                            Text("填入示例杯贴测试", fontSize = 12.sp, color = LatteMuted)
                        }
                    }
                    if (ocrInput.isNotBlank()) {
                        val parsed = remember(ocrInput, presets) { OcrLabelParser.parse(ocrInput, presets) }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = BgRoast),
                            border = BorderStroke(1.dp, BorderWarm)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IllustratedDrinkIcon(parsed.kind, size = 38.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${parsed.brand} · ${parsed.displayName}", fontWeight = FontWeight.Bold, color = CreamText)
                                    Text(
                                        "${parsed.estimatedCaffeineMg} mg · ¥${String.format("%.1f", parsed.estimatedPrice)} (${parsed.confidenceTag})",
                                        fontSize = 12.sp,
                                        color = HoneyGold
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                val ts = if (selectedOffsetKey >= 0) System.currentTimeMillis() - selectedOffsetKey * 60_000L else selectedTimestamp
                                onConfirm(parsed.matchedDrinkId, parsed.displayName, parsed.brand, parsed.kind, parsed.estimatedCaffeineMg.toFloat(), parsed.estimatedPrice, ts)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = HoneyGold, contentColor = BgRoast)
                        ) {
                            Text("确认记一杯 (${parsed.estimatedCaffeineMg} mg)", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                else -> {
                    OutlinedTextField(value = customName, onValueChange = { customName = it }, label = { Text("饮品名称") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = customMg, onValueChange = { customMg = it.filter(Char::isDigit) }, label = { Text("咖啡因 mg") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = customPrice, onValueChange = { customPrice = it }, label = { Text("价格 ¥") }, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    val kindOptions = listOf("americano" to "美式", "latte" to "拿铁", "tea" to "茶饮", "coldbrew" to "冷萃", "pourover" to "手冲", "energy" to "能量")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        kindOptions.forEach { (k, label) ->
                            val sel = customKind == k
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) CardSoft else BgRoast)
                                    .border(1.dp, if (sel) HoneyGold else BorderWarm, RoundedCornerShape(12.dp))
                                    .clickable { customKind = k }
                                    .padding(vertical = 6.dp)
                            ) {
                                IllustratedDrinkIcon(k, size = 24.dp)
                                Text(label, fontSize = 9.sp, color = if (sel) HoneyGold else LatteMuted)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { saveToMyFavorite = !saveToMyFavorite }
                    ) {
                        Checkbox(
                            checked = saveToMyFavorite,
                            onCheckedChange = { saveToMyFavorite = it },
                            colors = CheckboxDefaults.colors(checkedColor = HoneyGold, checkmarkColor = BgRoast)
                        )
                        Text("同时保存到「我的常喝」（替换一键速记第 6 格）", fontSize = 12.sp, color = CreamText)
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val mg = customMg.toFloatOrNull() ?: 0f
                            val price = customPrice.toDoubleOrNull() ?: 0.0
                            val ts = if (selectedOffsetKey >= 0) System.currentTimeMillis() - selectedOffsetKey * 60_000L else selectedTimestamp
                            val finalName = customName.trim().ifBlank { "自定义饮品" }
                            if (mg > 0f) {
                                if (saveToMyFavorite) {
                                    onSaveCustomFavorite(
                                        QuickSlotDrink(
                                            id = "custom_fav_${System.currentTimeMillis()}",
                                            shortName = finalName.take(6),
                                            brand = "我的常喝",
                                            kind = customKind,
                                            caffeineMg = mg.toInt(),
                                            price = price
                                        )
                                    )
                                }
                                onConfirm("custom", finalName, "自定义", customKind, mg, price, ts)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = HoneyGold, contentColor = BgRoast)
                    ) {
                        Text("确认记录", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
