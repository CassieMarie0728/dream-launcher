package com.example.core.widgets

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.MotionEvent
import android.view.ViewConfiguration
import com.example.core.data.local.HomeItemEntity
import kotlin.math.ceil

class BlackoutAppWidgetHostView(
    context: Context,
    private val onLongPress: () -> Unit
) : AppWidgetHostView(context) {

    private var longPressTriggered = false
    private var downX = 0f
    private var downY = 0f
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private val longPressRunnable = Runnable {
        longPressTriggered = true
        performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
        onLongPress()
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                longPressTriggered = false
                downX = ev.x
                downY = ev.y
                postDelayed(longPressRunnable, ViewConfiguration.getLongPressTimeout().toLong())
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = kotlin.math.abs(ev.x - downX)
                val dy = kotlin.math.abs(ev.y - downY)
                if (dx > touchSlop || dy > touchSlop) {
                    removeCallbacks(longPressRunnable)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longPressRunnable)
                if (longPressTriggered) {
                    return true
                }
            }
        }
        return false
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
            removeCallbacks(longPressRunnable)
        }
        return if (longPressTriggered) true else super.onTouchEvent(event)
    }
}

class BlackoutWidgetHostManager(private val context: Context) {

    companion object {
        const val HOST_ID = 0x424C4B4F
    }

    val appWidgetManager: AppWidgetManager? = try {
        AppWidgetManager.getInstance(context)
    } catch (_: Exception) {
        null
    }

    private var longPressCallbacks = mutableMapOf<Int, () -> Unit>()

    val appWidgetHost: AppWidgetHost = object : AppWidgetHost(context, HOST_ID) {
        override fun onCreateView(
            context: Context,
            appWidgetId: Int,
            appWidget: AppWidgetProviderInfo?
        ): AppWidgetHostView {
            return BlackoutAppWidgetHostView(context) {
                longPressCallbacks[appWidgetId]?.invoke()
            }
        }
    }

    fun registerLongPressCallback(appWidgetId: Int, onLongPress: () -> Unit) {
        longPressCallbacks[appWidgetId] = onLongPress
    }

    fun unregisterLongPressCallback(appWidgetId: Int) {
        longPressCallbacks.remove(appWidgetId)
    }

    fun startListening() {
        try {
            appWidgetHost.startListening()
        } catch (_: Exception) {
        }
    }

    fun stopListening() {
        try {
            appWidgetHost.stopListening()
        } catch (_: Exception) {
        }
    }

    fun allocateAppWidgetId(): Int {
        return appWidgetHost.allocateAppWidgetId()
    }

    fun deleteAppWidgetId(appWidgetId: Int) {
        try {
            longPressCallbacks.remove(appWidgetId)
            appWidgetHost.deleteAppWidgetId(appWidgetId)
        } catch (_: Exception) {
        }
    }

    fun getInstalledProviders(): List<AppWidgetProviderInfo> {
        return try {
            appWidgetManager?.installedProviders?.sortedBy {
                it.loadLabel(context.packageManager).lowercase()
            } ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun getAppWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? {
        return try {
            appWidgetManager?.getAppWidgetInfo(appWidgetId)
        } catch (_: Exception) {
            null
        }
    }

    fun tryBindWidget(appWidgetId: Int, provider: ComponentName): Boolean {
        return try {
            appWidgetManager?.bindAppWidgetIdIfAllowed(appWidgetId, provider) == true
        } catch (_: Exception) {
            false
        }
    }

    fun createBindIntent(appWidgetId: Int, provider: ComponentName): Intent {
        return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
        }
    }

    fun launchConfigureActivity(activity: Activity, appWidgetId: Int, requestCode: Int): Boolean {
        return try {
            appWidgetHost.startAppWidgetConfigureActivityForResult(
                activity,
                appWidgetId,
                0,
                requestCode,
                null
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    fun createHostView(appWidgetId: Int, info: AppWidgetProviderInfo): AppWidgetHostView? {
        return try {
            appWidgetHost.createView(context, appWidgetId, info)
        } catch (_: Exception) {
            null
        }
    }

    fun updateWidgetSize(appWidgetId: Int, widthDp: Int, heightDp: Int) {
        try {
            val options = Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
            }
            appWidgetManager?.updateAppWidgetOptions(appWidgetId, options)
        } catch (_: Exception) {
        }
    }

    fun estimateSpan(
        info: AppWidgetProviderInfo,
        gridCols: Int,
        gridRows: Int,
        cellWidthDp: Float = 68f,
        cellHeightDp: Float = 86f
    ): Pair<Int, Int> {
        val cols = ceil((info.minWidth + 8f) / cellWidthDp).toInt().coerceIn(1, gridCols)
        val rows = ceil((info.minHeight + 8f) / cellHeightDp).toInt().coerceIn(1, gridRows)
        return cols to rows
    }
}

object GridCollisionHelper {
    fun canPlaceOrResize(
        itemsOnPage: List<HomeItemEntity>,
        ignoreItemId: String?,
        gridRows: Int,
        gridCols: Int,
        targetRow: Int,
        targetCol: Int,
        rowSpan: Int,
        colSpan: Int
    ): Boolean {
        if (targetRow < 0 || targetCol < 0) return false
        if (targetRow + rowSpan > gridRows || targetCol + colSpan > gridCols) return false

        for (item in itemsOnPage) {
            if (item.itemId == ignoreItemId) continue
            val r1 = item.gridRow
            val r2 = item.gridRow + item.rowSpan
            val c1 = item.gridCol
            val c2 = item.gridCol + item.colSpan

            val rowsOverlap = targetRow < r2 && (targetRow + rowSpan) > r1
            val colsOverlap = targetCol < c2 && (targetCol + colSpan) > c1
            if (rowsOverlap && colsOverlap) return false
        }
        return true
    }

    fun findBestSlotForSpan(
        itemsOnPage: List<HomeItemEntity>,
        gridRows: Int,
        gridCols: Int,
        preferredRow: Int,
        preferredCol: Int,
        desiredRowSpan: Int,
        desiredColSpan: Int
    ): Quad? {
        val rSpan = desiredRowSpan.coerceIn(1, gridRows)
        val cSpan = desiredColSpan.coerceIn(1, gridCols)

        // 1. Check preferred slot
        val clampedRow = preferredRow.coerceIn(0, gridRows - rSpan)
        val clampedCol = preferredCol.coerceIn(0, gridCols - cSpan)
        if (canPlaceOrResize(itemsOnPage, null, gridRows, gridCols, clampedRow, clampedCol, rSpan, cSpan)) {
            return Quad(clampedRow, clampedCol, rSpan, cSpan)
        }

        // 2. Scan all cells for desired span
        for (r in 0..(gridRows - rSpan)) {
            for (c in 0..(gridCols - cSpan)) {
                if (canPlaceOrResize(itemsOnPage, null, gridRows, gridCols, r, c, rSpan, cSpan)) {
                    return Quad(r, c, rSpan, cSpan)
                }
            }
        }

        // 3. Fallback: try shrinking span down to 1x1 so it still fits
        for (tryRSpan in rSpan downTo 1) {
            for (tryCSpan in cSpan downTo 1) {
                for (r in 0..(gridRows - tryRSpan)) {
                    for (c in 0..(gridCols - tryCSpan)) {
                        if (canPlaceOrResize(itemsOnPage, null, gridRows, gridCols, r, c, tryRSpan, tryCSpan)) {
                            return Quad(r, c, tryRSpan, tryCSpan)
                        }
                    }
                }
            }
        }
        return null
    }

    data class Quad(val row: Int, val col: Int, val rowSpan: Int, val colSpan: Int)
}
