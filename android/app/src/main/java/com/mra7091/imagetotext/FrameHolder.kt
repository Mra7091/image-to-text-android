package com.mra7091.imagetotext

import android.graphics.Bitmap

/** Short-lived in-memory holder for passing a single captured frame between service and overlay. */
object FrameHolder {
    @Volatile
    var bitmap: Bitmap? = null

    fun take(): Bitmap? {
        val b = bitmap
        bitmap = null
        return b
    }

    fun clear() {
        bitmap?.recycle()
        bitmap = null
    }
}
