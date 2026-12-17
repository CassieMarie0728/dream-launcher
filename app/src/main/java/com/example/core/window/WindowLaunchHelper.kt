package com.example.core.window

import android.app.ActivityOptions
import android.content.Context
import android.graphics.Rect
import android.os.Build
import android.os.Bundle

object WindowLaunchHelper {

    private const val WINDOWING_MODE_FREEFORM = 5
    private const val KEY_ACTIVITY_WINDOWING_MODE = "android.activity.windowingMode"

    fun computeFreeformBounds(screenWidthPx: Int, screenHeightPx: Int): Rect {
        val safeW = screenWidthPx.coerceAtLeast(480)
        val safeH = screenHeightPx.coerceAtLeast(640)
        val winW = (safeW * 0.78f).toInt().coerceAtLeast(360).coerceAtMost(safeW)
        val winH = (safeH * 0.64f).toInt().coerceAtLeast(420).coerceAtMost(safeH)
        val left = ((safeW - winW) / 2).coerceAtLeast(0)
        val top = ((safeH - winH) / 2).coerceAtLeast(0)
        return Rect(left, top, left + winW, top + winH)
    }

    fun buildFreeformActivityOptionsBundle(context: Context): Bundle? {
        return runCatching {
            val metrics = context.resources.displayMetrics
            val bounds = computeFreeformBounds(metrics.widthPixels, metrics.heightPixels)
            val options = ActivityOptions.makeBasic()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                options.setLaunchBounds(bounds)
            }
            runCatching {
                val method = options.javaClass.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType)
                method.invoke(options, WINDOWING_MODE_FREEFORM)
            }
            options.toBundle().apply {
                putInt(KEY_ACTIVITY_WINDOWING_MODE, WINDOWING_MODE_FREEFORM)
            }
        }.getOrNull()
    }
}
