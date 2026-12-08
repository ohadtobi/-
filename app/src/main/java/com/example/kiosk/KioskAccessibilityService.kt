package com.example.kiosk

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import android.view.inputmethod.InputMethodManager
import com.example.MainActivity
import com.example.config.KioskConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Main kiosk enforcement service.
 *
 * Monitors window/app transitions, dismisses the notification/quick-settings shade and recents,
 * blocks Settings/Play Store/browsers/installers/file managers/camera, manages the top overlay
 * strip lifecycle, auto-resumes after admin pause, and enforces the idle timeout.
 */
class KioskAccessibilityService : AccessibilityService() {

  private lateinit var stateRepository: KioskStateRepository
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var tickerJob: Job? = null

  private var lastForegroundPackage: String? = null
  private var lastEnforcementAtMs: Long = 0L
  private var wasAdminPaused: Boolean = false

  override fun onServiceConnected() {
    super.onServiceConnected()
    stateRepository = KioskStateRepository(this)
    syncOverlayFromState()
    startTickerLoop()
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    if (event == null || !::stateRepository.isInitialized) return

    val now = System.currentTimeMillis()

    when (event.eventType) {
      AccessibilityEvent.TYPE_VIEW_CLICKED,
      AccessibilityEvent.TYPE_VIEW_SCROLLED,
      AccessibilityEvent.TYPE_TOUCH_INTERACTION_START -> {
        stateRepository.touchInteraction(now)
        return
      }
    }

    val state = stateRepository.currentState()
    val enforcementActive = state.isEnforcementActive(now)
    OverlayBlockerController.syncOverlayState(this, enforcementActive)

    if (!enforcementActive) return

    val eventPkg = event.packageName?.toString()
    if (!eventPkg.isNullOrBlank() && eventPkg != SYSTEM_UI_PACKAGE) {
      lastForegroundPackage = eventPkg
    }

    val decision =
      KioskPolicyEvaluator.evaluate(
        eventPackage = eventPkg,
        eventClass = event.className?.toString(),
        windowTitle = event.text.joinToString(" "),
        isEnforcementActive = true,
        isKeyguardLocked = isKeyguardLocked(),
        ownPackageName = packageName,
        allowedPackages = KioskConfig.ALLOWED_PACKAGES.toSet(),
        allowedImePackages = getEnabledImePackages(),
      )

    if (decision != KioskEnforcementDecision.ALLOW) {
      executeEnforcement(decision, now)
      return
    }

    if (event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED) {
      checkInteractiveWindows(now)
    }
  }

  override fun onInterrupt() {
    // Required AccessibilityService callback.
  }

  override fun onDestroy() {
    tickerJob?.cancel()
    serviceScope.cancel()
    OverlayBlockerController.release()
    super.onDestroy()
  }

  private fun startTickerLoop() {
    tickerJob?.cancel()
    tickerJob =
      serviceScope.launch {
        while (isActive) {
          delay(TICK_INTERVAL_MS)
          val now = System.currentTimeMillis()
          val state = stateRepository.currentState()
          val currentlyPaused = state.isAdminPaused(now)
          if (wasAdminPaused && !currentlyPaused) {
            stateRepository.touchInteraction(now)
          }
          wasAdminPaused = currentlyPaused

          val enforcementActive = state.isEnforcementActive(now)
          OverlayBlockerController.syncOverlayState(
            this@KioskAccessibilityService,
            enforcementActive,
          )

          if (!state.isKioskActivated) continue

          if (enforcementActive) {
            checkInteractiveWindows(now)
            val updatedState = stateRepository.currentState()
            val fgPkg = currentRootPackage() ?: lastForegroundPackage
            if (fgPkg != null && fgPkg != packageName) {
              val idleElapsed = now - updatedState.lastInteractionMs
              if (updatedState.lastInteractionMs > 0L && idleElapsed >= KioskConfig.idleTimeoutMs) {
                stateRepository.touchInteraction(now)
                bringKioskHomeToFront()
              }
            }
          }
        }
      }
  }

  private fun checkInteractiveWindows(now: Long) {
    val activeWindows = windows ?: return
    val keyguardLocked = isKeyguardLocked()
    val imePackages = getEnabledImePackages()
    val allowedSet = KioskConfig.ALLOWED_PACKAGES.toSet()

    for (window in activeWindows) {
      if (
        window.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD ||
          window.type == AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY
      ) {
        continue
      }
      val root = window.root ?: continue
      val pkg = root.packageName?.toString()
      // Passive StatusBar / NavigationBar windows are TYPE_SYSTEM and unfocused; only block
      // SystemUI system windows when they become active/focused (shade, quick settings, recents).
      if (
        pkg == SYSTEM_UI_PACKAGE &&
          window.type == AccessibilityWindowInfo.TYPE_SYSTEM &&
          !window.isActive &&
          !window.isFocused
      ) {
        continue
      }
      val title = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) window.title?.toString() else null
      val decision =
        KioskPolicyEvaluator.evaluate(
          eventPackage = pkg,
          eventClass = null,
          windowTitle = title,
          isEnforcementActive = true,
          isKeyguardLocked = keyguardLocked,
          ownPackageName = packageName,
          allowedPackages = allowedSet,
          allowedImePackages = imePackages,
        )
      if (decision != KioskEnforcementDecision.ALLOW) {
        executeEnforcement(decision, now)
        break
      }
    }
  }

  private fun executeEnforcement(decision: KioskEnforcementDecision, now: Long) {
    if (now - lastEnforcementAtMs < ENFORCEMENT_DEBOUNCE_MS) return
    lastEnforcementAtMs = now

    when (decision) {
      KioskEnforcementDecision.ALLOW -> Unit
      KioskEnforcementDecision.DISMISS_SHADE_AND_RETURN_HOME -> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
        } else {
          performGlobalAction(GLOBAL_ACTION_BACK)
        }
        bringKioskHomeToFront()
      }
      KioskEnforcementDecision.RETURN_HOME -> {
        performGlobalAction(GLOBAL_ACTION_HOME)
        bringKioskHomeToFront()
      }
    }
  }

  private fun bringKioskHomeToFront() {
    val intent =
      Intent(this, MainActivity::class.java).apply {
        addFlags(
          Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        )
      }
    try {
      startActivity(intent)
    } catch (_: Exception) {
      performGlobalAction(GLOBAL_ACTION_HOME)
    }
  }

  private fun syncOverlayFromState() {
    val now = System.currentTimeMillis()
    val enforcementActive = stateRepository.currentState().isEnforcementActive(now)
    OverlayBlockerController.syncOverlayState(this, enforcementActive)
  }

  private fun currentRootPackage(): String? = rootInActiveWindow?.packageName?.toString()

  private fun isKeyguardLocked(): Boolean {
    val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return false
    return km.isKeyguardLocked
  }

  private fun getEnabledImePackages(): Set<String> {
    val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
      ?: return emptySet()
    return imm.enabledInputMethodList.mapNotNull { it.packageName }.toSet()
  }

  companion object {
    private const val SYSTEM_UI_PACKAGE = "com.android.systemui"
    private const val TICK_INTERVAL_MS = 1_000L
    private const val ENFORCEMENT_DEBOUNCE_MS = 180L
  }
}
