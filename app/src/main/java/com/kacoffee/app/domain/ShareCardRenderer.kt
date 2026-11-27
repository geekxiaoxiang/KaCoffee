package com.kacoffee.app.domain

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.kacoffee.app.R
import com.kacoffee.app.data.IntakeEntity
import com.kacoffee.app.data.JournalPhotoStore
import com.kacoffee.app.ui.DailySummary
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

data class MonthlyReceiptData(
    val monthLabel: String,
    val totalCups: Int,
    val totalMg: Int,
    val totalCost: Double,
    val avgDailyMg: Int,
    val dailyLimitMg: Int,
    val topDrinks: List<Pair<String, Int>>,
    val last7Days: List<DailySummary>
)

object ShareCardRenderer {
    const val CARD_WIDTH = 1080
    const val CARD_HEIGHT = 1380

    private val PIXEL_HEART_GRID = arrayOf(
        intArrayOf(0, 1, 1, 0, 0, 0, 1, 1, 0),
        intArrayOf(1, 2, 2, 1, 0, 1, 1, 1, 1),
        intArrayOf(1, 2, 1, 1, 1, 1, 1, 1, 3),
        intArrayOf(1, 1, 1, 1, 1, 1, 1, 3, 3),
        intArrayOf(0, 1, 1, 1, 1, 1, 3, 3, 0),
        intArrayOf(0, 0, 1, 1, 1, 3, 3, 0, 0),
        intArrayOf(0, 0, 0, 1, 3, 3, 0, 0, 0),
        intArrayOf(0, 0, 0, 0, 3, 0, 0, 0, 0)
    )

    private val MORANDI_TAG_BG = intArrayOf(
        0xFFE9F0E4.toInt(),
        0xFFF8ECD6.toInt(),
        0xFFF7E7E2.toInt(),
        0xFFE5EEF2.toInt()
    )
    private val MORANDI_TAG_TEXT = intArrayOf(
        0xFF496B3D.toInt(),
        0xFF9C5D18.toInt(),
        0xFF9E4C3E.toInt(),
        0xFF3E6478.toInt()
    )

    fun monthlyPersona(totalCups: Int, totalMg: Int): Pair<String, String> = when {
        totalCups == 0 -> "佛系养生观察员" to "本月滴咖未沾，睡眠质量稳如泰山"
        totalCups <= 8 && totalMg < 1200 -> "轻盈赏味生活家" to "偶尔小酌风味，把咖啡当作浪漫点缀"
        totalCups <= 22 && totalMg < 3600 -> "优雅续命控糖派" to "节奏稳健克制，提神与安眠双向拿捏"
        totalCups <= 40 -> "硬核打工续命官" to "工位离不开冰美式，效率与风味全都要"
        else -> "深烘咖啡因战神" to "血管里流淌浓缩液，记得多喝水早点睡"
    }

    /**
     * Aesthetic Xiaohongshu-style Loose-leaf Cream Grid Polaroid Journal Card (1080x1380)
     * with vintage walnut backdrop, pastel Washi tape, subtle tilted photo frame, Morandi stickers & pixel hearts.
     */
    fun renderPolaroidBitmap(context: Context, record: IntakeEntity): Bitmap {
        val bmp = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // 1. Vintage walnut wood-grain backdrop with warm cafe amber lamp glow
        drawWalnutBackdrop(context, canvas)

        // 2. Cream grid loose-leaf journal page card with soft drop shadow
        val cardRect = RectF(68f, 92f, CARD_WIDTH - 68f, CARD_HEIGHT - 126f)
        canvas.drawRoundRect(
            RectF(cardRect.left + 12f, cardRect.top + 18f, cardRect.right + 12f, cardRect.bottom + 18f),
            36f, 36f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#66000000") }
        )

        val paperClip = Path().apply { addRoundRect(cardRect, 34f, 34f, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(paperClip)
        canvas.drawRect(
            cardRect,
            Paint().apply {
                shader = LinearGradient(
                    0f, cardRect.top, 0f, cardRect.bottom,
                    Color.parseColor("#FBF5E9"), Color.parseColor("#F3E8D4"), Shader.TileMode.CLAMP
                )
            }
        )
        // Subtle notebook grid inside the journal page
        val gridPaint = Paint().apply { color = Color.parseColor("#88E5D6BD"); strokeWidth = 1.6f }
        var gx = cardRect.left + 44f
        while (gx < cardRect.right) {
            canvas.drawLine(gx, cardRect.top, gx, cardRect.bottom, gridPaint)
            gx += 44f
        }
        var gy = cardRect.top + 44f
        while (gy < cardRect.bottom) {
            canvas.drawLine(cardRect.left, gy, cardRect.right, gy, gridPaint)
            gy += 44f
        }
        // Left vintage notebook binder margin & punch holes
        val marginX = cardRect.left + 64f
        canvas.drawLine(marginX, cardRect.top, marginX, cardRect.bottom, Paint().apply { color = Color.parseColor("#55C88B63"); strokeWidth = 2.4f })
        val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#241710") }
        val holeRing = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#88C7A98B"); style = Paint.Style.STROKE; strokeWidth = 2.5f }
        for (i in 1..4) {
            val hy = cardRect.top + cardRect.height() * (i / 5f)
            canvas.drawCircle(cardRect.left + 30f, hy, 12f, holePaint)
            canvas.drawCircle(cardRect.left + 30f, hy, 12f, holeRing)
        }
        canvas.restore()

        // 3. Decorative translucent Sage Matcha Washi Tape pinned at top-center
        canvas.save()
        canvas.rotate(-2.4f, CARD_WIDTH / 2f, cardRect.top + 4f)
        val tapeRect = RectF(CARD_WIDTH / 2f - 128f, cardRect.top - 22f, CARD_WIDTH / 2f + 128f, cardRect.top + 28f)
        canvas.drawRoundRect(tapeRect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D4A8C49E") })
        canvas.drawLine(tapeRect.left + 16f, tapeRect.centerY(), tapeRect.right - 16f, tapeRect.centerY(), Paint().apply { color = Color.parseColor("#55FFFFFF"); strokeWidth = 3f })
        canvas.restore()

        // 4. Top Vintage Page Number & Date Header inside the page
        val contentL = cardRect.left + 94f
        val contentR = cardRect.right - 52f
        val dateStr = Instant.ofEpochMilli(record.timestampMillis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("MMM dd, yyyy · HH:mm", Locale.ENGLISH))
            .uppercase(Locale.ENGLISH)
        val noPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C77318")
            textSize = 28f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val dateHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7A6150")
            textSize = 24f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.MONOSPACE
        }
        canvas.drawText("COFFEE JOURNAL  ·  小确幸手账", contentL, cardRect.top + 74f, noPaint)
        canvas.drawText(dateStr, contentR, cardRect.top + 74f, dateHeaderPaint)

        // 5. Gently Tilted White-Border Polaroid Photo Frame
        val frameRect = RectF(contentL + 4f, cardRect.top + 104f, contentR - 4f, cardRect.top + 738f)
        val photoRect = RectF(frameRect.left + 20f, frameRect.top + 20f, frameRect.right - 20f, frameRect.bottom - 34f)
        val photoBmp = JournalPhotoStore.loadBitmap(record.photoPath, 1080)

        canvas.save()
        canvas.rotate(-1.1f, frameRect.centerX(), frameRect.centerY())
        canvas.drawRoundRect(
            RectF(frameRect.left + 8f, frameRect.top + 12f, frameRect.right + 8f, frameRect.bottom + 12f),
            20f, 20f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2A2B1C14") }
        )
        canvas.drawRoundRect(frameRect, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })

        val photoClip = Path().apply { addRoundRect(photoRect, 12f, 12f, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(photoClip)
        if (photoBmp != null) {
            drawCenterCrop(canvas, photoBmp, photoRect)
            photoBmp.recycle()
        } else {
            // Illustrated warm cafe bar + realistic watercolor drink art when user didn't attach a photo
            BitmapFactory.decodeResource(context.resources, R.drawable.bg_cafe_bar_hero)?.let { hero ->
                drawCenterCrop(canvas, hero, photoRect)
                hero.recycle()
            }
            val coverPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    photoRect.left, photoRect.top, photoRect.right, photoRect.bottom,
                    Color.parseColor("#B81D120C"), Color.parseColor("#CC140C08"), Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(photoRect, coverPaint)
            val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    photoRect.centerX(), photoRect.centerY() - 24f, 280f,
                    Color.parseColor("#48FFBE5C"), Color.TRANSPARENT, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(photoRect, halo)
            BitmapFactory.decodeResource(context.resources, drinkIconRes(record.kind))?.let { icon ->
                val sz = 350f
                val dst = RectF(photoRect.centerX() - sz / 2f, photoRect.centerY() - sz / 2f - 24f, photoRect.centerX() + sz / 2f, photoRect.centerY() + sz / 2f - 24f)
                canvas.drawBitmap(icon, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
                icon.recycle()
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FFBC57")
                textSize = 28f
                letterSpacing = 0.2f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("SWEET LITTLE MOMENT", photoRect.centerX(), photoRect.bottom - 52f, subPaint)
        }
        canvas.restore()

        // Vintage city stamp pinned to photo bottom-right
        if (record.city.isNotBlank()) {
            val stampText = "📍 ${record.city}"
            val stampTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FFFAF2")
                textSize = 28f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val tw = stampTextPaint.measureText(stampText)
            val stampRect = RectF(photoRect.right - tw - 50f, photoRect.bottom - 74f, photoRect.right - 20f, photoRect.bottom - 18f)
            canvas.drawRoundRect(stampRect, 26f, 26f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D9241812") })
            canvas.drawRoundRect(
                stampRect, 26f, 26f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFB84D"); style = Paint.Style.STROKE; strokeWidth = 2.5f }
            )
            canvas.drawText(stampText, stampRect.left + 18f, stampRect.centerY() + 10f, stampTextPaint)
        }
        canvas.restore()

        // 6. Journal Caption Section (Ink Typography + Pixel Hearts + Morandi Stickers + Quote Box)
        var curY = frameRect.bottom + 66f
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2B1C14")
            textSize = 48f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(record.displayName.take(15), contentL, curY, titlePaint)
        if (record.rating > 0) {
            drawPixelHearts(canvas, record.rating.coerceIn(1, 5), contentR - 204f, curY - 36f, 34f, 7f)
        }

        curY += 44f
        val brandShop = if (record.shopName.isNotBlank()) "${record.brand} · ${record.shopName}" else record.brand
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#7A6150"); textSize = 27f }
        canvas.drawText("$brandShop   ·   ${record.caffeineMg.toInt()} mg   ·   ¥${String.format("%.1f", record.price)}", contentL, curY, metaPaint)

        // Morandi pastel flavor stickers
        val tags = record.tagsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(4)
        if (tags.isNotEmpty()) {
            curY += 46f
            val chipTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 24f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            var chipX = contentL
            tags.forEachIndexed { idx, tag ->
                val txt = "# $tag"
                val w = chipTextPaint.measureText(txt) + 34f
                if (chipX + w <= contentR) {
                    canvas.drawRoundRect(
                        RectF(chipX, curY - 29f, chipX + w, curY + 13f),
                        16f, 16f,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MORANDI_TAG_BG[idx % MORANDI_TAG_BG.size] }
                    )
                    chipTextPaint.color = MORANDI_TAG_TEXT[idx % MORANDI_TAG_TEXT.size]
                    canvas.drawText(txt, chipX + 17f, curY, chipTextPaint)
                    chipX += w + 12f
                }
            }
        }

        // Translucent frosted quote paper box
        val noteContent = record.note.trim().ifBlank { "把每一杯好咖啡，都酿成日常里发光的小确幸。" }
        curY += 32f
        val noteBoxRect = RectF(contentL, curY, contentR, min(curY + 116f, cardRect.bottom - 26f))
        canvas.drawRoundRect(noteBoxRect, 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#AAFFFFFF") })
        canvas.drawRoundRect(
            noteBoxRect, 20f, 20f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E6D7BE"); style = Paint.Style.STROKE; strokeWidth = 2f }
        )
        val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3E2A1E"); textSize = 30f }
        val wrapped = wrapText("“$noteContent”", notePaint, noteBoxRect.width() - 44f, maxLines = 2)
        wrapped.forEachIndexed { idx, line ->
            canvas.drawText(line, noteBoxRect.left + 22f, noteBoxRect.top + 48f + idx * 42f, notePaint)
        }

        drawBrandFooter(canvas, CARD_HEIGHT - 62f)
        return bmp
    }

    /**
     * Trendy Vintage Thermal Monthly Coffee Bill (1080x1380)
     * with walnut wood backdrop, sawtooth edges, tilted "小幸运" stamp, warm copy & centered Code-128 barcode.
     */
    fun renderMonthlyReceiptBitmap(context: Context, data: MonthlyReceiptData): Bitmap {
        val bmp = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // 1. Vintage walnut wood backdrop
        drawWalnutBackdrop(context, canvas)

        // 2. Thermal Receipt Paper with Zig-Zag Sawtooth Top & Bottom Edges
        val left = 104f
        val right = CARD_WIDTH - 104f
        val top = 62f
        val bottom = 1236f
        val toothW = 24f
        val toothH = 16f

        val paperPath = Path().apply {
            moveTo(left, top + toothH)
            var x = left
            while (x < right) {
                val mid = min(x + toothW / 2f, right)
                val end = min(x + toothW, right)
                lineTo(mid, top)
                lineTo(end, top + toothH)
                x = end
            }
            lineTo(right, bottom - toothH)
            x = right
            while (x > left) {
                val mid = max(x - toothW / 2f, left)
                val end = max(x - toothW, left)
                lineTo(mid, bottom)
                lineTo(end, bottom - toothH)
                x = end
            }
            close()
        }

        canvas.save()
        canvas.translate(8f, 14f)
        canvas.drawPath(paperPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#66000000") })
        canvas.restore()
        canvas.drawPath(
            paperPath,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, top, 0f, bottom, Color.parseColor("#FCF6EC"), Color.parseColor("#F5EBDC"), Shader.TileMode.CLAMP)
            }
        )

        val innerL = left + 56f
        val innerR = right - 56f
        val centerX = CARD_WIDTH / 2f
        var y = top + 64f

        // Decorative tilted circular vintage "小幸运 PASS" stamp at top-right of receipt
        canvas.save()
        canvas.rotate(12f, innerR - 48f, top + 116f)
        val stampRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#55C77318")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawCircle(innerR - 48f, top + 116f, 54f, stampRing)
        canvas.drawCircle(innerR - 48f, top + 116f, 45f, Paint(stampRing).apply { strokeWidth = 1.8f })
        val stampTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#99C77318")
            textSize = 20f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("小幸运", innerR - 48f, top + 112f, stampTxt)
        canvas.drawText("PASS", innerR - 48f, top + 135f, Paint(stampTxt).apply { textSize = 15f; typeface = Typeface.MONOSPACE })
        canvas.restore()

        // 3. Receipt Header: Mascot + Title + Month
        BitmapFactory.decodeResource(context.resources, R.drawable.ic_bean_mascot)?.let { mascot ->
            val mSize = 78f
            canvas.drawBitmap(mascot, null, RectF(centerX - mSize / 2f, y - 20f, centerX + mSize / 2f, y - 20f + mSize), Paint(Paint.FILTER_BITMAP_FLAG))
            mascot.recycle()
        }
        y += 96f

        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2B1C14")
            textSize = 42f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText("KA COFFEE · 月度小幸运账单", centerX, y, headPaint)
        y += 34f
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7A6150")
            textSize = 23f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.MONOSPACE
        }
        canvas.drawText("${data.monthLabel}  ·  LUCKY CAFFEINE RECEIPT", centerX, y, subPaint)

        y += 26f
        drawDashedLine(canvas, innerL, innerR, y)
        y += 42f

        // 4. Core Receipt Metrics (2x2 summary grid)
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7A6150")
            textSize = 23f
            typeface = Typeface.MONOSPACE
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2B1C14")
            textSize = 44f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val accentPaint = Paint(valuePaint).apply { color = Color.parseColor("#C77318") }

        val col2X = centerX + 36f
        canvas.drawText("本月微甜相遇", innerL, y, labelPaint)
        canvas.drawText("本月快乐基金", col2X, y, labelPaint)
        y += 48f
        canvas.drawText("${data.totalCups} 杯", innerL, y, valuePaint)
        canvas.drawText("¥${String.format("%.1f", data.totalCost)}", col2X, y, accentPaint)

        y += 48f
        canvas.drawText("累计咖啡因", innerL, y, labelPaint)
        canvas.drawText("近 7 天日均", col2X, y, labelPaint)
        y += 48f
        canvas.drawText("${data.totalMg} mg", innerL, y, valuePaint)
        canvas.drawText("${data.avgDailyMg} mg", col2X, y, valuePaint)

        y += 30f
        drawDashedLine(canvas, innerL, innerR, y)
        y += 42f

        // 5. Top 3 Drinks List
        val secPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2B1C14")
            textSize = 26f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText("心头好 TOP 3", innerL, y, secPaint)
        y += 38f
        val rowL = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3E2B20"); textSize = 25f; typeface = Typeface.MONOSPACE }
        val rowR = Paint(rowL).apply { textAlign = Paint.Align.RIGHT; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD); color = Color.parseColor("#C77318") }

        if (data.topDrinks.isEmpty()) {
            canvas.drawText("暂无记录，去邂逅本月第一杯风味吧 ☕", innerL, y, labelPaint)
            y += 38f
        } else {
            data.topDrinks.take(3).forEachIndexed { idx, (name, count) ->
                canvas.drawText("0${idx + 1}  ${name.take(18)}", innerL, y, rowL)
                canvas.drawText("× $count 杯", innerR, y, rowR)
                y += 38f
            }
        }

        y += 12f
        drawDashedLine(canvas, innerL, innerR, y)
        y += 40f

        // 6. Mini 7-Day Bar Chart with Warm Gradient Bars
        canvas.drawText("近 7 天续命节拍 (上限 ${data.dailyLimitMg} mg)", innerL, y, secPaint)
        y += 22f
        val chartTop = y
        val chartH = 136f
        val maxVal = maxOf(data.dailyLimitMg, data.last7Days.maxOfOrNull { it.totalMg } ?: 0, 100)
        val slotW = (innerR - innerL) / max(1, data.last7Days.size)
        val barValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#7A6150"); textSize = 19f; textAlign = Paint.Align.CENTER }
        val barDayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3E2B20"); textSize = 21f; textAlign = Paint.Align.CENTER; typeface = Typeface.MONOSPACE }

        data.last7Days.forEachIndexed { i, day ->
            val cx = innerL + slotW * (i + 0.5f)
            val frac = (day.totalMg.toFloat() / maxVal).coerceIn(0.05f, 1f)
            val barH = frac * (chartH - 40f)
            val barBottom = chartTop + chartH - 22f
            val barPaintGrad = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, barBottom - barH, 0f, barBottom,
                    if (day.totalMg > data.dailyLimitMg) Color.parseColor("#F06A5E") else Color.parseColor("#F5AE46"),
                    if (day.totalMg > data.dailyLimitMg) Color.parseColor("#C94238") else Color.parseColor("#C77318"),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(RectF(cx - 20f, barBottom - barH, cx + 20f, barBottom), 10f, 10f, barPaintGrad)
            canvas.drawText("${day.totalMg}", cx, barBottom - barH - 8f, barValPaint)
            canvas.drawText(day.dateLabel, cx, chartTop + chartH + 4f, barDayPaint)
        }

        y = chartTop + chartH + 34f
        drawDashedLine(canvas, innerL, innerR, y)
        y += 46f

        // 7. Monthly Coffee Persona Stamp
        val (personaTitle, personaDesc) = monthlyPersona(data.totalCups, data.totalMg)
        val personaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C77318")
            textSize = 34f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("✨「$personaTitle」", centerX, y, personaPaint)
        y += 36f
        canvas.drawText(personaDesc, centerX, y, subPaint)

        // 8. Centered Dense Code-128 Style Thermal Receipt Barcode (cleanly inside paper margin)
        y += 34f
        val barPattern = intArrayOf(
            2, 1, 2, 2, 2, 2, 1, 2, 3, 1, 1, 2,
            2, 1, 1, 3, 2, 1, 1, 3, 1, 2, 2, 1,
            3, 1, 1, 2, 1, 2, 2, 2, 1, 1, 2, 2,
            1, 2, 2, 1, 3, 1, 2, 1, 2, 1, 2, 3,
            2, 1, 1, 2, 3, 1, 2
        )
        val unitW = 4.8f
        val totalBarcodeW = barPattern.sum() * unitW
        val barPaint = Paint().apply { color = Color.parseColor("#2B1C14") }
        var bx = centerX - totalBarcodeW / 2f
        val barHeight = 62f
        barPattern.forEachIndexed { idx, units ->
            val segW = units * unitW
            if (idx % 2 == 0) {
                canvas.drawRect(bx, y, bx + segW, y + barHeight, barPaint)
            }
            bx += segW
        }
        canvas.drawText(
            "KACOFFEE  ·  LITTLE HAPPINESS IN EVERY CUP",
            centerX,
            y + barHeight + 32f,
            Paint(subPaint).apply { textSize = 19f; letterSpacing = 0.08f }
        )

        drawBrandFooter(canvas, CARD_HEIGHT - 60f)
        return bmp
    }

    fun shareBitmap(context: Context, bitmap: Bitmap, filePrefix: String, chooserTitle: String): Boolean {
        return runCatching {
            val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
            val outFile = File(dir, "${filePrefix}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 94, fos)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val clipData = ClipData.newUri(context.contentResolver, chooserTitle, uri)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TITLE, chooserTitle)
                this.clipData = clipData
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            // Explicitly grant URI read permission so Android 10+ / HyperOS / MIUI ChooserActivity renders image thumbnail!
            val resInfos = context.packageManager.queryIntentActivities(sendIntent, PackageManager.MATCH_DEFAULT_ONLY)
            resInfos.forEach { info ->
                runCatching {
                    context.grantUriPermission(
                        info.activityInfo.packageName,
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
            val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
                this.clipData = clipData
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, filePrefix: String): Boolean {
        return runCatching {
            val fileName = "${filePrefix}_${System.currentTimeMillis()}.jpg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/KaCoffee")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
            } ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        }.getOrDefault(false)
    }

    private fun drawWalnutBackdrop(context: Context, canvas: Canvas) {
        val fullRect = RectF(0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat())
        val woodBmp = BitmapFactory.decodeResource(context.resources, R.drawable.bg_walnut_wood)
        if (woodBmp != null) {
            drawCenterCrop(canvas, woodBmp, fullRect)
            woodBmp.recycle()
            canvas.drawRect(
                fullRect,
                Paint().apply {
                    shader = LinearGradient(0f, 0f, 0f, CARD_HEIGHT.toFloat(), Color.parseColor("#66180F0A"), Color.parseColor("#99110A07"), Shader.TileMode.CLAMP)
                }
            )
        } else {
            canvas.drawRect(
                fullRect,
                Paint().apply {
                    shader = LinearGradient(0f, 0f, 0f, CARD_HEIGHT.toFloat(), Color.parseColor("#1D130E"), Color.parseColor("#110A07"), Shader.TileMode.CLAMP)
                }
            )
        }
        // Warm overhead cafe lamp glow
        canvas.drawRect(
            fullRect,
            Paint().apply {
                shader = RadialGradient(
                    CARD_WIDTH * 0.35f, CARD_HEIGHT * 0.16f, CARD_WIDTH * 0.85f,
                    Color.parseColor("#32FFB84D"), Color.TRANSPARENT, Shader.TileMode.CLAMP
                )
            }
        )
    }

    private fun drawCenterCrop(canvas: Canvas, src: Bitmap, dst: RectF) {
        val srcRatio = src.width.toFloat() / src.height.toFloat()
        val dstRatio = dst.width() / dst.height()
        val cropRect = if (srcRatio > dstRatio) {
            val newW = (src.height * dstRatio).toInt()
            val left = (src.width - newW) / 2
            Rect(left, 0, left + newW, src.height)
        } else {
            val newH = (src.width / dstRatio).toInt()
            val top = (src.height - newH) / 2
            Rect(0, top, src.width, top + newH)
        }
        canvas.drawBitmap(src, cropRect, dst, Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun drawPixelHearts(canvas: Canvas, rating: Int, startX: Float, startY: Float, heartSize: Float, gap: Float) {
        val cell = heartSize / 9f
        val p = Paint()
        for (i in 0 until 5) {
            val filled = i < rating
            val ox = startX + i * (heartSize + gap)
            for (r in 0 until 8) {
                for (c in 0 until 9) {
                    val v = PIXEL_HEART_GRID[r][c]
                    if (v == 0) continue
                    p.color = if (filled) {
                        when (v) {
                            2 -> Color.parseColor("#FFD6DA")
                            3 -> Color.parseColor("#C82838")
                            else -> Color.parseColor("#FF4D5A")
                        }
                    } else {
                        Color.parseColor("#D9C8BA")
                    }
                    canvas.drawRect(ox + c * cell, startY + r * cell, ox + (c + 1) * cell + 0.5f, startY + (r + 1) * cell + 0.5f, p)
                }
            }
        }
    }

    private fun drawDashedLine(canvas: Canvas, x1: Float, x2: Float, y: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBB8A8")
            strokeWidth = 3f
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(12f, 10f), 0f)
        }
        canvas.drawLine(x1, y, x2, y, paint)
    }

    private fun drawBrandFooter(canvas: Canvas, baselineY: Float) {
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBB8A8")
            textSize = 25f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("咖咖啡 KaCoffee  ·  工作日 2 秒防失眠，周末记下好风味", CARD_WIDTH / 2f, baselineY, footerPaint)
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float, maxLines: Int): List<String> {
        val lines = mutableListOf<String>()
        var remaining = text
        while (remaining.isNotEmpty() && lines.size < maxLines) {
            val count = paint.breakText(remaining, true, maxWidth, null)
            if (count <= 0) break
            val isLastLine = lines.size == maxLines - 1
            if (isLastLine && count < remaining.length) {
                lines.add(remaining.take((count - 1).coerceAtLeast(1)) + "…")
                break
            } else {
                lines.add(remaining.take(count))
                remaining = remaining.drop(count)
            }
        }
        return lines
    }

    private fun drinkIconRes(kind: String): Int = when (kind) {
        "latte" -> R.drawable.ic_drink_latte
        "tea" -> R.drawable.ic_drink_tea
        "coldbrew" -> R.drawable.ic_drink_coldbrew
        "pourover" -> R.drawable.ic_drink_pourover
        "energy" -> R.drawable.ic_drink_energy
        else -> R.drawable.ic_drink_americano
    }
}
