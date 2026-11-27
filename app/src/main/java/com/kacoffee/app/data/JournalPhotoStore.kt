package com.kacoffee.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

object JournalPhotoStore {
    private const val MAX_DIM = 1280

    fun saveCompressedFromUri(context: Context, uri: Uri): String? {
        return runCatching {
            val dir = File(context.filesDir, "journal_photos").apply { mkdirs() }
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            val maxSide = max(opts.outWidth, opts.outHeight).coerceAtLeast(1)
            var sample = 1
            while (maxSide / sample > MAX_DIM * 2) sample *= 2

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            val scale = if (max(decoded.width, decoded.height) > MAX_DIM) {
                MAX_DIM.toFloat() / max(decoded.width, decoded.height).toFloat()
            } else 1f
            val finalBmp = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                ).also { if (it !== decoded) decoded.recycle() }
            } else decoded

            val outFile = File(dir, "journal_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                finalBmp.compress(Bitmap.CompressFormat.JPEG, 86, fos)
            }
            finalBmp.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    fun loadBitmap(path: String, maxSize: Int = 720): Bitmap? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, opts)
            val maxSide = max(opts.outWidth, opts.outHeight).coerceAtLeast(1)
            var sample = 1
            while (maxSide / sample > maxSize) sample *= 2
            BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull()
    }
}
