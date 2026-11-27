package com.kacoffee.app.ui.screens

import android.app.TimePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kacoffee.app.R
import com.kacoffee.app.data.UserSettings
import com.kacoffee.app.ui.components.BrassDivider
import com.kacoffee.app.ui.components.VintageWoodCard
import com.kacoffee.app.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: UserSettings,
    cutoffLabel: String,
    onUpdate: (UserSettings) -> Unit,
    onClearToday: () -> Unit,
    onExportBackupToUri: (android.net.Uri) -> Unit,
    onImportBackupFromUri: (android.net.Uri) -> Unit
) {
    val context = LocalContext.current

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackupToUri(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBackupFromUri(uri)
    }

    val brassSliderColors = SliderDefaults.colors(
        thumbColor = HoneyGold,
        activeTrackColor = HoneyGold,
        inactiveTrackColor = Color(0xFF4A3527)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Vintage Barista Member Dossier Header Card
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1F140E)),
            border = BorderStroke(
                1.2.dp,
                Brush.verticalGradient(listOf(BrassGold.copy(alpha = 0.72f), BorderWarm.copy(alpha = 0.45f)))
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0x99261810))
                                .border(1.dp, BrassGold.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_bean_mascot),
                                contentDescription = "小咖豆",
                                modifier = Modifier.size(46.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = HoneyGold, modifier = Modifier.size(13.dp))
                                Text(
                                    "BARISTA DOSSIER · 个人咖啡档案",
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = BrassGold,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text("我的咖啡馆设置", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = CreamText)
                            Text("定制专属代谢节奏，工作日提神，夜晚安眠", fontSize = 11.sp, color = LatteMuted)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        DossierStatChip("上限 ${settings.dailyLimitMg}mg", Modifier.weight(1f))
                        DossierStatChip("睡前 ${String.format("%02d:%02d", settings.bedtimeHour, settings.bedtimeMinute)}", Modifier.weight(1f))
                        DossierStatChip("半衰 ${String.format("%.1f", settings.halfLifeHours)}h", Modifier.weight(1f))
                    }
                }
            }
        }

        // 2. Vintage Roaster Calibration Card (Caffeine Limit, Bedtime, Half-Life & Safe Line)
        VintageWoodCard(cornerRadius = 24.dp) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "METABOLISM · 咖啡因代谢标尺",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = BrassGold,
                    letterSpacing = 0.8.sp
                )

                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("每日咖啡因上限", fontWeight = FontWeight.Bold, color = CreamText)
                        Text("${settings.dailyLimitMg} mg", fontWeight = FontWeight.ExtraBold, color = HoneyGold)
                    }
                    Slider(
                        value = settings.dailyLimitMg.toFloat(),
                        onValueChange = { onUpdate(settings.copy(dailyLimitMg = (it / 25f).roundToInt() * 25)) },
                        valueRange = 100f..600f,
                        colors = brassSliderColors
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PresetLimitPill(
                            label = "敏感 / 孕期 200mg",
                            active = settings.dailyLimitMg == 200,
                            onClick = { onUpdate(settings.copy(dailyLimitMg = 200)) },
                            modifier = Modifier.weight(1f)
                        )
                        PresetLimitPill(
                            label = "成人参考 400mg",
                            active = settings.dailyLimitMg == 400,
                            onClick = { onUpdate(settings.copy(dailyLimitMg = 400)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                BrassDivider()

                // Visual Bedtime TimePickerDialog (P2)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = HoneyGold, modifier = Modifier.size(18.dp))
                            Text(
                                "目标睡觉时间：${String.format("%02d:%02d", settings.bedtimeHour, settings.bedtimeMinute)}",
                                fontWeight = FontWeight.Bold,
                                color = CreamText
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text("按此推算建议 $cutoffLabel 前喝完最后一杯", fontSize = 11.sp, color = LatteMuted)
                    }
                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, m -> onUpdate(settings.copy(bedtimeHour = h, bedtimeMinute = m)) },
                                settings.bedtimeHour,
                                settings.bedtimeMinute,
                                true
                            ).show()
                        },
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.8f)),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0x881A100B))
                    ) {
                        Text("调整", color = HoneyGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                BrassDivider()

                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("个人代谢半衰期", fontWeight = FontWeight.Bold, color = CreamText)
                        Text("${String.format("%.1f", settings.halfLifeHours)} 小时", fontWeight = FontWeight.ExtraBold, color = HoneyGold)
                    }
                    Slider(
                        value = settings.halfLifeHours.toFloat(),
                        onValueChange = { onUpdate(settings.copy(halfLifeHours = (it * 2f).roundToInt() / 2.0)) },
                        valueRange = 3f..8f,
                        colors = brassSliderColors
                    )
                }

                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("睡前安全线", fontWeight = FontWeight.Bold, color = CreamText)
                        Text("${settings.bedtimeSafeThresholdMg} mg", fontWeight = FontWeight.ExtraBold, color = SageGreen)
                    }
                    Slider(
                        value = settings.bedtimeSafeThresholdMg.toFloat(),
                        onValueChange = { onUpdate(settings.copy(bedtimeSafeThresholdMg = (it / 10f).roundToInt() * 10)) },
                        valueRange = 20f..100f,
                        colors = brassSliderColors
                    )
                }
            }
        }

        // 3. Vintage Archive Local JSON Backup / Restore Card (SAF)
        VintageWoodCard(cornerRadius = 24.dp) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "ARCHIVE · 本地珍藏备份",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = BrassGold,
                    letterSpacing = 0.8.sp
                )
                Text("本地数据备份与恢复", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = CreamText)
                Text("导出完整记录、手账、设置与 6 格常喝为 JSON 文件；导入时会自动去重合并。", fontSize = 11.sp, color = LatteMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            val stamp = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                            exportLauncher.launch("kacoffee_backup_$stamp.json")
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HoneyGold, contentColor = BgRoast)
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("导出备份", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0x881A100B))
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = HoneyGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("导入恢复", color = CreamText, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        // 4. Clear Today Action & Reference Footer
        OutlinedButton(
            onClick = onClearToday,
            modifier = Modifier.fillMaxWidth().height(46.dp),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, CoralRed.copy(alpha = 0.65f)),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0x661D100C))
        ) {
            Text("清空今日饮用记录（保留纯手账）", color = CoralRed, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }

        Text(
            "参考说明：每日 400 mg 参考上限源自 FDA 建议，平均 5 小时半衰期源自 Examine.com。桌面小组件长按手机桌面添加「咖咖啡」即可使用。",
            fontSize = 11.sp,
            color = LatteMuted,
            lineHeight = 16.sp
        )
    }
}

@Composable
private fun DossierStatChip(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x8A140C08))
            .border(0.8.dp, BrassGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CreamText)
    }
}

@Composable
private fun PresetLimitPill(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) HoneyGold.copy(alpha = 0.22f) else Color(0x70180F0A))
            .border(1.dp, if (active) HoneyGold else BorderWarm, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) HoneyGold else CreamText
        )
    }
}
