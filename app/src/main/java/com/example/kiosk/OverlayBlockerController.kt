package com.example.kiosk

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager

/**
 * Singleton manager for the transparent top touch-blocking overlay strip (TYPE_APPLICATION_OVERLAY).
 * Using a singleton prevents duplicate overlay windows when synced from both MainActivity and
 * KioskAccessibilityService.
 */
object OverlayBlockerController {

  private const val MIN_STRIP_HEIGHT_DP = 44f

  private val mainHandler = Handler(Looper.getMainLooper())
  private var blockerView: View? = null
  private var attachedAppContext: Context? = null

  fun syncOverlayState(context: Context, shouldBlock: Boolean) {
    val appContext = context.applicationContext
    if (Looper.myLooper() == Looper.getMainLooper()) {
      applyOverlayState(appContext, shouldBlock)
    } else {
      mainHandler.post { applyOverlayState(appContext, shouldBlock) }
    }
  }

  fun release() {
    val ctx = attachedAppContext ?: return
    syncOverlayState(ctx, false)
  }

  @SuppressLint("ClickableViewAccessibility")
  private fun applyOverlayState(appContext: Context, shouldBlock: Boolean) {
    val wm = appContext.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return
    if (!shouldBlock || !Settings.canDrawOverlays(appContext)) {
      removeOverlayLocked(wm)
      return
    }

    if (blockerView != null) return

    val stripHeightPx = computeStripHeightPx(appContext)
    val view =
      View(appContext).apply {
        setBackgroundColor(Color.TRANSPARENT)
        isClickable = true
        isFocusable = false
        setOnTouchListener { _, _ -> true }
      }

    val params =
      WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        stripHeightPx,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
          WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
          WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
      ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = 0
        y = 0
      }

    try {
      wm.addView(view, params)
      blockerView = view
      attachedAppContext = appContext
    } catch (_: Exception) {
      blockerView = null
    }
  }

  private fun removeOverlayLocked(wm: WindowManager) {
    val existing = blockerView ?: return
    blockerView = null
    try {
      wm.removeViewImmediate(existing)
    } catch (_: Exception) {
      // Ignore if view was already detached
    }
  }

  private fun computeStripHeightPx(appContext: Context): Int {
    val minHeightPx =
      TypedValue.applyDimension(
          TypedValue.COMPLEX_UNIT_DIP,
          MIN_STRIP_HEIGHT_DP,
          appContext.resources.displayMetrics,
        )
        .toInt()
    val statusBarResId =
      appContext.resources.getIdentifier("status_bar_height", "dimen", "android")
    val statusBarHeightPx =
      if (statusBarResId > 0) appContext.resources.getDimensionPixelSize(statusBarResId) else 0
    return maxOf(minHeightPx, statusBarHeightPx + minHeightPx / 2)
  }
}
