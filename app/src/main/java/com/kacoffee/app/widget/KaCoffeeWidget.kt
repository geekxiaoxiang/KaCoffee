package com.kacoffee.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.*
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.kacoffee.app.MainActivity
import com.kacoffee.app.QuickOcrActivity
import com.kacoffee.app.R
import com.kacoffee.app.data.AppDatabase
import com.kacoffee.app.data.DrinkPresetLoader
import com.kacoffee.app.data.IntakeEntity
import com.kacoffee.app.data.QuickSlotDrink
import com.kacoffee.app.data.UserPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

private val SlotIndexKey = ActionParameters.Key<Int>("slot_index")
private val RefreshTickKey = longPreferencesKey("refresh_tick")
private val CachedTotalMgKey = intPreferencesKey("cached_total_mg")
private val CachedCupsKey = intPreferencesKey("cached_cups")

private fun drinkIconRes(kind: String): Int = when (kind) {
    "latte" -> R.drawable.ic_drink_latte
    "tea" -> R.drawable.ic_drink_tea
    "coldbrew" -> R.drawable.ic_drink_coldbrew
    "pourover" -> R.drawable.ic_drink_pourover
    "energy" -> R.drawable.ic_drink_energy
    else -> R.drawable.ic_drink_americano
}

object KaCoffeeWidgetUpdater {
    suspend fun refreshAll(context: Context) {
        val appCtx = context.applicationContext
        val dayStart = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val todayList = withContext(Dispatchers.IO) {
            AppDatabase.getInstance(appCtx).intakeDao().getTodaySync(dayStart)
        }
        val totalMg = todayList.sumOf { it.caffeineMg.toDouble() }.toInt()
        val cups = todayList.size
        val tick = System.currentTimeMillis()

        val manager = GlanceAppWidgetManager(appCtx)
        val ids = manager.getGlanceIds(KaCoffeeWidget::class.java)
        val widget = KaCoffeeWidget()
        ids.forEach { glanceId ->
            updateAppWidgetState(appCtx, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                prefs.toMutablePreferences().apply {
                    this[RefreshTickKey] = tick
                    this[CachedTotalMgKey] = totalMg
                    this[CachedCupsKey] = cups
                }
            }
            widget.update(appCtx, glanceId)
        }
    }
}

class KaCoffeeWidget : GlanceAppWidget() {
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appCtx = context.applicationContext
        val dao = AppDatabase.getInstance(appCtx).intakeDao()
        val presets = DrinkPresetLoader.loadFromAssets(appCtx)
        val dayStart = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val initialToday = withContext(Dispatchers.IO) { dao.getTodaySync(dayStart) }

        val directCameraIntent = Intent(appCtx, QuickOcrActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val openHomeIntent = Intent(appCtx, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

        provideContent {
            val prefs = currentState<Preferences>()
            val refreshTick = prefs[RefreshTickKey] ?: 0L

            // Reactive Room Flow guarantees immediate recomposition on insert/update/delete/clearToday
            val currentDayStart = remember(refreshTick) {
                LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
            val liveTodayRecords by remember(currentDayStart) {
                dao.observeSince(currentDayStart)
            }.collectAsState(initial = initialToday)

            val quickSlots: List<QuickSlotDrink> = remember(refreshTick) {
                UserPrefs(appCtx).loadQuickSlots(presets).take(6)
            }

            val totalMg = liveTodayRecords.sumOf { it.caffeineMg.toDouble() }.toInt()
            val cups = liveTodayRecords.size

            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(24.dp)
                    .background(Color(0xFF1D140F))
                    .padding(horizontal = 12.dp, vertical = 11.dp)
            ) {
                // Top Header: Big bold mg figure + mascot + cup count (spacious layout)
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                        .clickable(actionStartActivity(openHomeIntent)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            "今日已记",
                            style = TextStyle(color = ColorProvider(Color(0xFFCBB8A8)), fontSize = 12.sp)
                        )
                        Text(
                            "$totalMg mg",
                            style = TextStyle(
                                color = ColorProvider(Color(0xFFFFB84D)),
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }
                    Image(
                        provider = ImageProvider(R.drawable.ic_bean_mascot),
                        contentDescription = "小咖豆",
                        modifier = GlanceModifier.size(48.dp)
                    )
                    Spacer(GlanceModifier.width(7.dp))
                    Text(
                        "$cups 杯",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFFFFFAF2)),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }

                Spacer(GlanceModifier.height(6.dp))
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color(0xFF4A382B))
                ) {}
                Spacer(GlanceModifier.height(8.dp))

                // Bottom Single Row: Horizontal Pill "拍照" + 6 Quick-Log Icon Buttons in ONE row
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .height(44.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Horizontal pill Camera button (launches headless QuickOcrActivity, does NOT open MainActivity)
                    Row(
                        modifier = GlanceModifier
                            .width(74.dp)
                            .fillMaxHeight()
                            .cornerRadius(22.dp)
                            .background(Color(0xFFFFB84D))
                            .clickable(actionStartActivity(directCameraIntent))
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_camera_dark),
                            contentDescription = "拍照",
                            modifier = GlanceModifier.size(16.dp)
                        )
                        Spacer(GlanceModifier.width(4.dp))
                        Text(
                            "拍照",
                            style = TextStyle(
                                color = ColorProvider(Color(0xFF21130A)),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }

                    Spacer(GlanceModifier.width(6.dp))

                    // 6 Quick-Log Drink Buttons in ONE single row
                    Row(
                        modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        quickSlots.forEachIndexed { idx, slot ->
                            if (idx > 0) Spacer(GlanceModifier.width(4.dp))
                            Column(
                                modifier = GlanceModifier
                                    .defaultWeight()
                                    .fillMaxHeight()
                                    .cornerRadius(12.dp)
                                    .background(Color(0xFF2E221A))
                                    .clickable(
                                        actionRunCallback<QuickLogSlotAction>(
                                            actionParametersOf(SlotIndexKey to idx)
                                        )
                                    )
                                    .padding(vertical = 3.dp, horizontal = 1.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    provider = ImageProvider(drinkIconRes(slot.kind)),
                                    contentDescription = slot.shortName,
                                    modifier = GlanceModifier.size(22.dp)
                                )
                                Text(
                                    slot.shortName.take(2),
                                    style = TextStyle(
                                        color = ColorProvider(Color(0xFFFFFAF2)),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

class QuickLogSlotAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val appCtx = context.applicationContext
        val index = parameters[SlotIndexKey] ?: 0
        val presets = DrinkPresetLoader.loadFromAssets(appCtx)
        val slots = UserPrefs(appCtx).loadQuickSlots(presets)
        val chosen = slots.getOrNull(index) ?: slots.firstOrNull() ?: return

        withContext(Dispatchers.IO) {
            AppDatabase.getInstance(appCtx).intakeDao().insert(
                IntakeEntity(
                    drinkId = chosen.id,
                    displayName = chosen.shortName,
                    brand = chosen.brand,
                    kind = chosen.kind,
                    caffeineMg = chosen.caffeineMg.toFloat(),
                    price = chosen.price,
                    timestampMillis = System.currentTimeMillis()
                )
            )
        }
        KaCoffeeWidgetUpdater.refreshAll(appCtx)
    }
}

class KaCoffeeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = KaCoffeeWidget()
}
