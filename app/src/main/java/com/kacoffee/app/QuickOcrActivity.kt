package com.kacoffee.app

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.kacoffee.app.data.AppDatabase
import com.kacoffee.app.data.DrinkPresetLoader
import com.kacoffee.app.data.IntakeEntity
import com.kacoffee.app.domain.CupLabelOcrRecognizer
import com.kacoffee.app.domain.OcrLabelParser
import com.kacoffee.app.widget.KaCoffeeWidgetUpdater
import kotlinx.coroutines.launch

/**
 * Transparent headless activity launched directly from the desktop widget's camera button.
 * Opens the system camera immediately without showing MainActivity, runs offline Chinese ML Kit OCR,
 * strips pickup/order codes, matches the local drink preset database, logs into Room, refreshes widgets,
 * and finishes silently with a Toast confirmation.
 */
class QuickOcrActivity : ComponentActivity() {
    private var captureUri: Uri? = null

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = captureUri
        if (!success || uri == null) {
            finish()
            return@registerForActivityResult
        }
        CupLabelOcrRecognizer.recognizeFromUri(
            context = this,
            uri = uri,
            onSuccess = { text ->
                val presets = DrinkPresetLoader.loadFromAssets(applicationContext)
                val parsed = OcrLabelParser.parse(text, presets)
                lifecycleScope.launch {
                    val dao = AppDatabase.getInstance(applicationContext).intakeDao()
                    dao.insert(
                        IntakeEntity(
                            drinkId = parsed.matchedDrinkId,
                            displayName = parsed.displayName,
                            brand = parsed.brand,
                            kind = parsed.kind,
                            caffeineMg = parsed.estimatedCaffeineMg.toFloat(),
                            price = parsed.estimatedPrice,
                            timestampMillis = System.currentTimeMillis(),
                            shopName = parsed.shopName
                        )
                    )
                    runCatching { KaCoffeeWidgetUpdater.refreshAll(applicationContext) }
                    Toast.makeText(
                        applicationContext,
                        "已拍照记入：${parsed.brand} · ${parsed.displayName} (+${parsed.estimatedCaffeineMg}mg)",
                        Toast.LENGTH_LONG
                    ).show()
                    finish()
                }
            },
            onError = { err ->
                Toast.makeText(applicationContext, err, Toast.LENGTH_LONG).show()
                finish()
            }
        )
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCamera()
        } else {
            Toast.makeText(applicationContext, "需要相机权限才能直接拍杯贴识别", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchCamera()
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchCamera() {
        runCatching { CupLabelOcrRecognizer.createCaptureUri(this) }
            .onSuccess { uri ->
                captureUri = uri
                takePictureLauncher.launch(uri)
            }
            .onFailure {
                Toast.makeText(applicationContext, "无法启动相机，请重试", Toast.LENGTH_SHORT).show()
                finish()
            }
    }
}
