package com.kacoffee.app.domain

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import java.io.File

object CupLabelOcrRecognizer {
    private val recognizer by lazy {
        TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
    }

    fun createCaptureUri(context: Context): Uri {
        val dir = File(context.cacheDir, "ocr_captures").apply { mkdirs() }
        val photoFile = File(dir, "cup_label_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
    }

    fun recognizeFromUri(
        context: Context,
        uri: Uri,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val image = runCatching { InputImage.fromFilePath(context, uri) }.getOrElse { e ->
            onError("无法读取所选图片：${e.localizedMessage ?: "请重试"}")
            return
        }
        recognizer.process(image)
            .addOnSuccessListener { result ->
                val normalized = OcrLabelParser.normalizeOcrText(result.text)
                if (normalized.isBlank()) {
                    onError("未识别到清晰杯贴文字，可重新拍摄或手动输入")
                } else {
                    onSuccess(normalized)
                }
            }
            .addOnFailureListener { e ->
                onError("离线识图失败：${e.localizedMessage ?: "请重试或手动输入"}")
            }
    }
}
