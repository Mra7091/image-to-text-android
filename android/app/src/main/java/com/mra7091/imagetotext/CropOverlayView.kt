package com.mra7091.imagetotext

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class CropOverlayView(context: Context) : View(context) {

    var onSelectionChanged: ((RectF?) -> Unit)? = null

    private val dimPaint = Paint().apply {
        color = Color.argb(135, 11, 18, 32)
        style = Paint.Style.FILL
    }
    private val clearPaint = Paint().apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    }
    private val borderPaint = Paint().apply {
        color = Color.parseColor("#2563EB")
        style = Paint.Style.STROKE
        strokeWidth = 6f
        isAntiAlias = true
    }

    private var startX = 0f
    private var startY = 0f
    private var dragging = false
    private val selection = RectF()
    private var hasSelection = false

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }

    fun getSelectionRect(): RectF? {
        return if (hasSelection && selection.width() >= 24f && selection.height() >= 24f) {
            RectF(selection)
        } else {
            null
        }
    }

    fun clearSelection() {
        hasSelection = false
        selection.setEmpty()
        onSelectionChanged?.invoke(null)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), dimPaint)
        if (hasSelection) {
            canvas.drawRoundRect(selection, 12f, 12f, clearPaint)
            canvas.drawRoundRect(selection, 12f, 12f, borderPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x.coerceIn(0f, width.toFloat())
        val y = event.y.coerceIn(0f, height.toFloat())
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = x
                startY = y
                dragging = true
                hasSelection = true
                selection.set(x, y, x, y)
                onSelectionChanged?.invoke(null)
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!dragging) return false
                selection.set(min(startX, x), min(startY, y), max(startX, x), max(startY, y))
                onSelectionChanged?.invoke(getSelectionRect())
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                dragging = false
                if (abs(selection.width()) < 24f || abs(selection.height()) < 24f) {
                    clearSelection()
                } else {
                    onSelectionChanged?.invoke(getSelectionRect())
                    invalidate()
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
