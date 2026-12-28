package com.mra7091.imagetotext

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.RectF
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import kotlin.concurrent.thread
import kotlin.math.roundToInt

class CropOverlayActivity : AppCompatActivity() {

    private var fullBitmap: Bitmap? = null
    private lateinit var imageView: ImageView
    private lateinit var overlayView: CropOverlayView
    private lateinit var extractBtn: Button
    private lateinit var cancelBtn: Button
    private var busy = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        fullBitmap = FrameHolder.take()
        if (fullBitmap == null) {
            Toast.makeText(this, "تصویری برای برش موجود نیست.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#0B1220"))
        }

        imageView = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            setImageBitmap(fullBitmap)
        }
        root.addView(
            imageView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        )

        overlayView = CropOverlayView(this)
        root.addView(
            overlayView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        )

        val hint = TextView(this).apply {
            text = "با انگشت دور متن موردنظر کادر بکشید"
            setTextColor(Color.WHITE)
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(32, 24, 32, 24)
            setBackgroundColor(Color.argb(180, 15, 23, 42))
        }
        root.addView(
            hint,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP,
            )
        )

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(32, 24, 32, 48)
            setBackgroundColor(Color.argb(195, 15, 23, 42))
        }

        cancelBtn = Button(this).apply {
            text = "لغو"
            setOnClickListener { finish() }
        }
        extractBtn = Button(this).apply {
            text = "استخراج متن"
            isEnabled = false
            setOnClickListener { runExtract() }
        }

        val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            setMargins(12, 0, 12, 0)
        }
        bar.addView(cancelBtn, lp)
        bar.addView(extractBtn, lp)

        root.addView(
            bar,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM,
            )
        )

        overlayView.onSelectionChanged = { rect ->
            if (!busy) extractBtn.isEnabled = rect != null
        }

        setContentView(root)
    }

    private fun cropSelectedBitmap(source: Bitmap, sel: RectF): Bitmap? {
        val vw = overlayView.width.toFloat()
        val vh = overlayView.height.toFloat()
        if (vw <= 0f || vh <= 0f) return null

        val sw = source.width.toFloat()
        val sh = source.height.toFloat()
        val scale = minOf(vw / sw, vh / sh)
        val drawW = sw * scale
        val drawH = sh * scale
        val offsetX = (vw - drawW) / 2f
        val offsetY = (vh - drawH) / 2f

        val left = ((sel.left - offsetX) / scale).roundToInt().coerceIn(0, source.width - 1)
        val top = ((sel.top - offsetY) / scale).roundToInt().coerceIn(0, source.height - 1)
        val right = ((sel.right - offsetX) / scale).roundToInt().coerceIn(left + 1, source.width)
        val bottom = ((sel.bottom - offsetY) / scale).roundToInt().coerceIn(top + 1, source.height)
        val cw = (right - left).coerceAtLeast(1)
        val ch = (bottom - top).coerceAtLeast(1)
        return Bitmap.createBitmap(source, left, top, cw, ch)
    }

    private fun runExtract() {
        if (busy) return
        val source = fullBitmap ?: return
        val sel = overlayView.getSelectionRect() ?: return
        val cropped = cropSelectedBitmap(source, sel) ?: return
        val settings = SettingsStore.load(this)

        busy = true
        extractBtn.isEnabled = false
        extractBtn.text = "در حال استخراج…"
        cancelBtn.isEnabled = false

        thread {
            try {
                val text = GeminiClient.extractText(
                    apiKey = settings.apiKey,
                    model = settings.model,
                    bitmap = cropped,
                    normalizePersian = settings.normalizePersian,
                )
                runOnUiThread {
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Extracted Text", text))
                    HistoryStore.add(this, text, settings.historyLimit)
                    Toast.makeText(this, "متن استخراج و کپی شد ✓", Toast.LENGTH_LONG).show()
                    finish()
                }
            } catch (e: OcrException) {
                runOnUiThread {
                    busy = false
                    extractBtn.isEnabled = true
                    extractBtn.text = "استخراج متن"
                    cancelBtn.isEnabled = true
                    Toast.makeText(this, e.userMessage, Toast.LENGTH_LONG).show()
                }
            } catch (_: Exception) {
                runOnUiThread {
                    busy = false
                    extractBtn.isEnabled = true
                    extractBtn.text = "استخراج متن"
                    cancelBtn.isEnabled = true
                    Toast.makeText(this, "خطا در استخراج متن. دوباره تلاش کنید.", Toast.LENGTH_LONG).show()
                }
            } finally {
                if (cropped !== source) cropped.recycle()
            }
        }
    }

    override fun onDestroy() {
        fullBitmap?.recycle()
        fullBitmap = null
        super.onDestroy()
    }
}
