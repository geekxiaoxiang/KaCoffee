package com.kacoffee.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kacoffee.app.data.IntakeEntity
import com.kacoffee.app.data.QuickSlotDrink
import com.kacoffee.app.domain.CupLabelOcrRecognizer
import com.kacoffee.app.domain.MonthlyReceiptData
import com.kacoffee.app.domain.OcrLabelParser
import com.kacoffee.app.domain.ShareCardRenderer
import com.kacoffee.app.ui.KaCoffeeViewModel
import com.kacoffee.app.ui.components.VintageCafeBackdrop
import com.kacoffee.app.ui.screens.*
import com.kacoffee.app.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val pendingOpenMode = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleLaunchIntent(intent)
        setContent {
            KaCoffeeTheme {
                KaCoffeeApp(
                    pendingOpenMode = pendingOpenMode.value,
                    onConsumeOpenMode = { pendingOpenMode.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent == null) return
        val mode = intent.getStringExtra(EXTRA_OPEN_MODE)
            ?: if (intent.action == ACTION_OPEN_OCR) OPEN_MODE_OCR else null
        if (mode == OPEN_MODE_OCR) {
            pendingOpenMode.value = OPEN_MODE_OCR
            intent.removeExtra(EXTRA_OPEN_MODE)
        }
    }

    companion object {
        const val ACTION_OPEN_OCR = "com.kacoffee.app.ACTION_OPEN_OCR"
        const val EXTRA_OPEN_MODE = "com.kacoffee.app.EXTRA_OPEN_MODE"
        const val OPEN_MODE_OCR = "ocr"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KaCoffeeApp(
    vm: KaCoffeeViewModel = viewModel(),
    pendingOpenMode: String? = null,
    onConsumeOpenMode: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val state by vm.uiState.collectAsState()

    var currentTab by remember { mutableIntStateOf(0) }
    var showAddSheet by remember { mutableStateOf(false) }
    var addSheetInitialMode by remember { mutableIntStateOf(0) }

    var editingSlot by remember { mutableStateOf<Pair<Int, QuickSlotDrink>?>(null) }
    var detailTarget by remember { mutableStateOf<IntakeEntity?>(null) }
    var detailJournalOnly by remember { mutableStateOf(false) }
    var showDetailSheet by remember { mutableStateOf(false) }
    var sharePreview by remember { mutableStateOf<SharePreviewPayload?>(null) }

    // Direct one-tap camera OCR state (no secondary sheet!)
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }
    var isOcrRecognizing by remember { mutableStateOf(false) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCaptureUri
        if (!success || uri == null) {
            isOcrRecognizing = false
            return@rememberLauncherForActivityResult
        }
        isOcrRecognizing = true
        CupLabelOcrRecognizer.recognizeFromUri(
            context = context,
            uri = uri,
            onSuccess = { text ->
                isOcrRecognizing = false
                val parsed = OcrLabelParser.parse(text, state.presets)
                vm.addIntake(
                    drinkId = parsed.matchedDrinkId,
                    displayName = parsed.displayName,
                    brand = parsed.brand,
                    kind = parsed.kind,
                    caffeineMg = parsed.estimatedCaffeineMg.toFloat(),
                    price = parsed.estimatedPrice,
                    shopName = parsed.shopName
                )
                scope.launch {
                    snackbarHostState.showSnackbar("已拍照记入：${parsed.brand} · ${parsed.displayName} (+${parsed.estimatedCaffeineMg}mg)")
                }
            },
            onError = { err ->
                isOcrRecognizing = false
                scope.launch { snackbarHostState.showSnackbar(err) }
            }
        )
    }

    val launchDirectCamera: () -> Unit = {
        runCatching { CupLabelOcrRecognizer.createCaptureUri(context) }
            .onSuccess { uri ->
                pendingCaptureUri = uri
                takePictureLauncher.launch(uri)
            }
            .onFailure {
                scope.launch { snackbarHostState.showSnackbar("无法启动相机，请重试") }
            }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchDirectCamera()
        } else {
            scope.launch { snackbarHostState.showSnackbar("需要相机权限才能随手拍杯贴识别") }
        }
    }

    val triggerDirectCameraOcr: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) launchDirectCamera() else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    LaunchedEffect(pendingOpenMode) {
        if (pendingOpenMode == MainActivity.OPEN_MODE_OCR) {
            currentTab = 0
            onConsumeOpenMode()
            triggerDirectCameraOcr()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        VintageCafeBackdrop(modifier = Modifier.fillMaxSize())
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = 82.dp)
                )
            },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_bean_mascot),
                                contentDescription = "咖咖啡",
                                modifier = Modifier.size(32.dp)
                            )
                            Column {
                                Text(
                                    "咖咖啡",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 19.sp,
                                    color = CreamText,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    "KACOFFEE · ROAST & JOURNAL",
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = BrassGold,
                                    letterSpacing = 1.2.sp
                                )
                            }
                        }
                    },
                    actions = {
                        Box(
                            modifier = Modifier
                                .padding(end = 14.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0x99241710))
                                .border(1.dp, BrassGold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = when (currentTab) {
                                    0 -> "吧台今日"
                                    1 -> "风味手账"
                                    2 -> "小幸运账"
                                    else -> "咖啡档案"
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = HoneyGold
                            )
                        }
                    }
                )
            }
        ) { padding ->
            Box(modifier = Modifier.padding(padding)) {
                when (currentTab) {
                    0 -> HomeScreen(
                        state = state,
                        isOcrRecognizing = isOcrRecognizing,
                        onDirectCameraOcr = triggerDirectCameraOcr,
                        onOpenPicker = { addSheetInitialMode = 0; showAddSheet = true },
                        onQuickAdd = { d ->
                            vm.addIntake(d.id, d.shortName, d.brand, d.kind, d.caffeineMg.toFloat(), d.price)
                        },
                        onEditQuickSlot = { idx, slot -> editingSlot = idx to slot },
                        onRecordClick = { rec ->
                            detailTarget = rec
                            detailJournalOnly = false
                            showDetailSheet = true
                        },
                        onUpgradeJournal = { rec ->
                            detailTarget = rec
                            detailJournalOnly = true
                            showDetailSheet = true
                        },
                        onDelete = { vm.deleteIntake(it) }
                    )
                    1 -> JournalScreen(
                        state = state,
                        onNewJournal = {
                            detailTarget = null
                            detailJournalOnly = true
                            showDetailSheet = true
                        },
                        onEditJournal = { rec ->
                            detailTarget = rec
                            detailJournalOnly = true
                            showDetailSheet = true
                        },
                        onDeleteJournal = { vm.deleteIntake(it) },
                        onSharePolaroid = { rec ->
                            scope.launch {
                                val bmp = withContext(Dispatchers.Default) {
                                    runCatching { ShareCardRenderer.renderPolaroidBitmap(context, rec) }.getOrNull()
                                }
                                if (bmp != null) {
                                    sharePreview?.bitmap?.recycle()
                                    sharePreview = SharePreviewPayload(bmp, "polaroid", "分享咖啡拍立得")
                                } else {
                                    snackbarHostState.showSnackbar("生成拍立得分享图失败，请重试")
                                }
                            }
                        }
                    )
                    2 -> StatsScreen(
                        state = state,
                        onExportReceipt = {
                            scope.launch {
                                val avg = if (state.last7Days.isEmpty()) 0 else state.last7Days.sumOf { it.totalMg } / state.last7Days.size
                                val receiptData = MonthlyReceiptData(
                                    monthLabel = state.monthLabel.ifBlank { "本月" },
                                    totalCups = state.monthCupCount,
                                    totalMg = state.monthTotalMg,
                                    totalCost = state.monthCost,
                                    avgDailyMg = avg,
                                    dailyLimitMg = state.settings.dailyLimitMg,
                                    topDrinks = state.topDrinks,
                                    last7Days = state.last7Days
                                )
                                val bmp = withContext(Dispatchers.Default) {
                                    runCatching { ShareCardRenderer.renderMonthlyReceiptBitmap(context, receiptData) }.getOrNull()
                                }
                                if (bmp != null) {
                                    sharePreview?.bitmap?.recycle()
                                    sharePreview = SharePreviewPayload(bmp, "receipt", "分享月度续命小票")
                                } else {
                                    snackbarHostState.showSnackbar("生成月度小票失败，请重试")
                                }
                            }
                        }
                    )
                    3 -> SettingsScreen(
                        settings = state.settings,
                        cutoffLabel = state.cutoffLabel,
                        onUpdate = { vm.updateSettings(it) },
                        onClearToday = { vm.clearToday() },
                        onExportBackupToUri = { uri ->
                            scope.launch {
                                val ok = runCatching {
                                    val jsonText = vm.buildBackupJson()
                                    withContext(Dispatchers.IO) {
                                        context.contentResolver.openOutputStream(uri)?.use { out ->
                                            out.write(jsonText.toByteArray(Charsets.UTF_8))
                                        } ?: error("无法打开写入流")
                                    }
                                }.isSuccess
                                snackbarHostState.showSnackbar(if (ok) "本地 JSON 备份导出成功" else "导出失败，请检查文件权限")
                            }
                        },
                        onImportBackupFromUri = { uri ->
                            scope.launch {
                                val result = runCatching {
                                    val raw = withContext(Dispatchers.IO) {
                                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                                            ?: error("无法读取文件")
                                    }
                                    vm.importBackupJson(raw).getOrThrow()
                                }
                                snackbarHostState.showSnackbar(
                                    result.fold(
                                        onSuccess = { added -> "备份恢复成功，已新增合并 $added 条记录" },
                                        onFailure = { "导入失败：JSON 格式无效或文件不可读" }
                                    )
                                )
                            }
                        }
                    )
                }
            }
        }

        // Floating Lacquered Walnut & Antique Brass 4-Tab Dock (keeping exact beloved icons!)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xF22D1D14), Color(0xFA1B110B))
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(BrassGold.copy(alpha = 0.65f), BorderWarm.copy(alpha = 0.45f))
                    ),
                    shape = RoundedCornerShape(28.dp)
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val tabs = listOf(
                Triple(0, "今日", Icons.Rounded.LocalCafe),
                Triple(1, "手账", Icons.Rounded.Book),
                Triple(2, "洞察", Icons.Rounded.AutoGraph),
                Triple(3, "我的", Icons.Rounded.Person)
            )
            tabs.forEach { (idx, label, icon) ->
                val selected = currentTab == idx
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            if (selected) {
                                Brush.verticalGradient(
                                    listOf(HoneyGold.copy(alpha = 0.24f), HoneyDeep.copy(alpha = 0.10f))
                                )
                            } else {
                                Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                            }
                        )
                        .then(
                            if (selected) Modifier.border(0.8.dp, BrassGold.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                            else Modifier
                        )
                        .clickable { currentTab = idx }
                        .padding(vertical = 6.dp)
                ) {
                    Icon(icon, contentDescription = label, tint = if (selected) HoneyGold else LatteMuted, modifier = Modifier.size(22.dp))
                    Text(label, fontSize = 10.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = if (selected) HoneyGold else LatteMuted)
                }
            }
        }
    }

    if (showAddSheet) {
        AddDrinkSheet(
            presets = state.presets,
            initialMode = addSheetInitialMode,
            onDismiss = { showAddSheet = false },
            onSaveCustomFavorite = { slot ->
                vm.updateQuickSlot(5, slot)
                scope.launch { snackbarHostState.showSnackbar("已保存「${slot.shortName}」到一键速记第 6 格") }
            },
            onConfirm = { id, name, brand, kind, mg, price, ts ->
                vm.addIntake(id, name, brand, kind, mg, price, ts)
                showAddSheet = false
            }
        )
    }

    editingSlot?.let { (slotIdx, currentSlot) ->
        QuickSlotEditorSheet(
            slotIndex = slotIdx,
            currentSlot = currentSlot,
            presets = state.presets,
            onDismiss = { editingSlot = null },
            onSave = { updated ->
                vm.updateQuickSlot(slotIdx, updated)
                editingSlot = null
                scope.launch { snackbarHostState.showSnackbar("已更新快捷槽位：${updated.shortName}") }
            }
        )
    }

    if (showDetailSheet) {
        RecordDetailSheet(
            target = detailTarget,
            presets = state.presets,
            journalOnlyMode = detailJournalOnly,
            onDismiss = { showDetailSheet = false },
            onSaveExisting = { updated ->
                vm.updateRecord(updated)
                showDetailSheet = false
            },
            onCreateJournal = { name, brand, shopName, kind, mg, price, ts, countInIntake, city, rating, tagsCsv, note, photoPath ->
                vm.addIntake(
                    drinkId = "journal",
                    displayName = name,
                    brand = brand,
                    kind = kind,
                    caffeineMg = mg,
                    price = price,
                    timestampMillis = ts,
                    isJournal = true,
                    city = city,
                    rating = rating,
                    tagsCsv = tagsCsv,
                    note = note,
                    photoPath = photoPath,
                    shopName = shopName,
                    countInIntake = countInIntake
                )
                showDetailSheet = false
            }
        )
    }

    sharePreview?.let { payload ->
        ShareCardPreviewDialog(
            payload = payload,
            onDismiss = {
                payload.bitmap.recycle()
                sharePreview = null
            },
            onSaveToGallery = {
                scope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        ShareCardRenderer.saveBitmapToGallery(context, payload.bitmap, payload.filePrefix)
                    }
                    snackbarHostState.showSnackbar(if (ok) "已保存到系统相册（Pictures/KaCoffee）" else "保存失败，请直接点击系统分享")
                }
            },
            onSystemShare = {
                scope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        ShareCardRenderer.shareBitmap(context, payload.bitmap, payload.filePrefix, payload.title)
                    }
                    if (!ok) snackbarHostState.showSnackbar("调起系统分享失败，请重试")
                }
            }
        )
    }
}

private data class SharePreviewPayload(
    val bitmap: Bitmap,
    val filePrefix: String,
    val title: String
)

@Composable
private fun ShareCardPreviewDialog(
    payload: SharePreviewPayload,
    onDismiss: () -> Unit,
    onSaveToGallery: () -> Unit,
    onSystemShare: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = CardRoastSolid),
            border = BorderStroke(1.2.dp, BrassGold.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(payload.title, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = CreamText)
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = LatteMuted)
                    }
                }

                Image(
                    bitmap = payload.bitmap.asImageBitmap(),
                    contentDescription = payload.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, BorderWarm, RoundedCornerShape(18.dp))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onSaveToGallery,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.75f)),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFF1A100B), contentColor = CreamText)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = HoneyGold, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("保存相册", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Button(
                        onClick = onSystemShare,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HoneyGold, contentColor = BgRoast)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("立即分享", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
