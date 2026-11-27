package com.kacoffee.app.domain

import android.content.Context
import android.media.ExifInterface
import android.net.Uri
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object PhotoMetadataHelper {
    private val exifFormatter = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss")

    fun extractTakenTimestampMillis(context: Context, uri: Uri): Long? {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                val raw = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                    ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
                    ?: return@use null
                val ldt = LocalDateTime.parse(raw.trim(), exifFormatter)
                ldt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
        }.getOrNull()
    }
}
