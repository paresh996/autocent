package com.pennywiseai.tracker.data.demo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import com.pennywiseai.tracker.data.preferences.UserPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DemoModeManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val demoDataStore: DemoDataStore
) {
    private val scope = CoroutineScope(Dispatchers.Default)

    val isDemoModeActive: StateFlow<Boolean> = userPreferencesRepository.isDemoModeEnabled
        .stateIn(scope, SharingStarted.Eagerly, false)

    val isDemoActive: Boolean
        get() = isDemoModeActive.value

    init {
        scope.launch {
            kotlinx.coroutines.flow.combine(
                userPreferencesRepository.isDemoModeEnabled,
                userPreferencesRepository.baseCurrency
            ) { isEnabled, currency ->
                isEnabled to currency
            }.collect { (isEnabled, currency) ->
                if (isEnabled) {
                    demoDataStore.initDemoData(currency, ensureDemoReceipt(currency))
                }
            }
        }
    }

    suspend fun enableDemoMode() {
        val currency = userPreferencesRepository.baseCurrency.first()
        demoDataStore.initDemoData(currency, ensureDemoReceipt(currency))
        userPreferencesRepository.setDemoModeEnabled(true)
    }

    suspend fun disableDemoMode() {
        userPreferencesRepository.setDemoModeEnabled(false)
    }

    private fun ensureDemoReceipt(currency: String): String? = runCatching {
        val dir = File(context.filesDir, "receipts").apply { mkdirs() }
        val fileName = "demo_receipt_sweetgreen.jpg"
        val outFile = File(dir, fileName)
        if (!outFile.exists()) {
            val w = 720
            val h = 960
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1B5E20")
                textSize = 44f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#212121")
                textSize = 30f
            }
            val muted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#757575")
                textSize = 24f
            }
            val line = Paint().apply {
                color = Color.parseColor("#E0E0E0")
                strokeWidth = 2f
            }
            canvas.drawText("SWEETGREEN", 60f, 120f, title)
            canvas.drawText("Sample Receipt (Demo Mode)", 60f, 165f, muted)
            canvas.drawLine(60f, 210f, w - 60f, 210f, line)
            canvas.drawText("Warm Bowl Lunch", 60f, 290f, body)
            canvas.drawText("$currency 15.95", 500f, 290f, body)
            canvas.drawText("Sparkling Water", 60f, 355f, body)
            canvas.drawText("$currency 2.55", 500f, 355f, body)
            canvas.drawLine(60f, 415f, w - 60f, 415f, line)
            val total = Paint(body).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textSize = 34f }
            canvas.drawText("TOTAL", 60f, 490f, total)
            canvas.drawText("$currency 18.50", 480f, 490f, total)
            canvas.drawLine(60f, 540f, w - 60f, 540f, line)
            canvas.drawText("Paid via Chase Card •••• 4321", 60f, 610f, muted)
            canvas.drawText("Thank you for visiting!", 60f, 670f, muted)
            outFile.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out) }
            bitmap.recycle()
        }
        "receipts/$fileName"
    }.getOrNull()
}
