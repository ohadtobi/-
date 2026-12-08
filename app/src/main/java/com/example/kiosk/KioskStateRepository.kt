package com.example.kiosk

import android.content.Context
import android.content.SharedPreferences
import com.example.config.KioskConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class KioskPersistedState(
  val isKioskActivated: Boolean = false,
  val adminPauseUntilMs: Long = 0L,
  val failedPinAttempts: Int = 0,
  val pinLockoutUntilMs: Long = 0L,
  val lastInteractionMs: Long = 0L,
) {
  fun isAdminPaused(nowMs: Long): Boolean = adminPauseUntilMs > nowMs

  fun isEnforcementActive(nowMs: Long): Boolean = isKioskActivated && !isAdminPaused(nowMs)

  fun remainingPauseSeconds(nowMs: Long): Long {
    val diff = adminPauseUntilMs - nowMs
    return if (diff > 0L) (diff + 999L) / 1_000L else 0L
  }

  fun remainingLockoutSeconds(nowMs: Long): Long {
    val diff = pinLockoutUntilMs - nowMs
    return if (diff > 0L) (diff + 999L) / 1_000L else 0L
  }
}

sealed interface PinVerificationResult {
  data object Success : PinVerificationResult

  data class WrongAttempt(val attemptsRemaining: Int) : PinVerificationResult

  data class LockedOut(val remainingSeconds: Long) : PinVerificationResult
}

/**
 * Local-only persistence for kiosk activation state, admin pause countdown, PIN lockout, and
 * idle interaction timestamp. Uses SharedPreferences so Activity and AccessibilityService stay
 * synchronized across process/lifecycle events without any database or network.
 */
class KioskStateRepository(private val prefs: SharedPreferences) {

  constructor(context: Context) :
    this(context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE))

  private val _state = MutableStateFlow(readSnapshot())
  val state: StateFlow<KioskPersistedState> = _state.asStateFlow()

  private val prefsListener =
    SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> _state.value = readSnapshot() }

  init {
    prefs.registerOnSharedPreferenceChangeListener(prefsListener)
  }

  fun currentState(): KioskPersistedState {
    val snapshot = readSnapshot()
    _state.value = snapshot
    return snapshot
  }

  fun activateKiosk(nowMs: Long = System.currentTimeMillis()) {
    prefs.edit().apply {
      putBoolean(KEY_KIOSK_ACTIVATED, true)
      putLong(KEY_ADMIN_PAUSE_UNTIL_MS, 0L)
      putLong(KEY_LAST_INTERACTION_MS, nowMs)
      apply()
    }
    _state.value = readSnapshot()
  }

  fun deactivateKioskForRemoval() {
    prefs.edit().apply {
      putBoolean(KEY_KIOSK_ACTIVATED, false)
      putLong(KEY_ADMIN_PAUSE_UNTIL_MS, 0L)
      apply()
    }
    _state.value = readSnapshot()
  }

  fun startAdminPause(nowMs: Long = System.currentTimeMillis()) {
    val pauseUntil = nowMs + KioskConfig.adminPauseMs
    prefs.edit().apply {
      putLong(KEY_ADMIN_PAUSE_UNTIL_MS, pauseUntil)
      apply()
    }
    _state.value = readSnapshot()
  }

  fun endAdminPauseNow(nowMs: Long = System.currentTimeMillis()) {
    prefs.edit().apply {
      putLong(KEY_ADMIN_PAUSE_UNTIL_MS, 0L)
      putLong(KEY_LAST_INTERACTION_MS, nowMs)
      apply()
    }
    _state.value = readSnapshot()
  }

  fun touchInteraction(nowMs: Long = System.currentTimeMillis()) {
    val current = prefs.getLong(KEY_LAST_INTERACTION_MS, 0L)
    if (nowMs - current >= INTERACTION_WRITE_THROTTLE_MS) {
      prefs.edit().putLong(KEY_LAST_INTERACTION_MS, nowMs).apply()
      _state.value = readSnapshot()
    }
  }

  fun attemptAdminPin(
    candidatePin: String,
    nowMs: Long = System.currentTimeMillis(),
  ): PinVerificationResult {
    val current = readSnapshot()
    val lockoutRemaining = current.remainingLockoutSeconds(nowMs)
    if (lockoutRemaining > 0L) {
      return PinVerificationResult.LockedOut(lockoutRemaining)
    }

    if (KioskConfig.verifyAdminPin(candidatePin)) {
      prefs.edit().apply {
        putInt(KEY_FAILED_PIN_ATTEMPTS, 0)
        putLong(KEY_PIN_LOCKOUT_UNTIL_MS, 0L)
        apply()
      }
      _state.value = readSnapshot()
      return PinVerificationResult.Success
    }

    val nextAttempts = current.failedPinAttempts + 1
    return if (nextAttempts >= KioskConfig.MAX_PIN_ATTEMPTS) {
      val lockoutUntil = nowMs + KioskConfig.pinLockoutMs
      prefs.edit().apply {
        putInt(KEY_FAILED_PIN_ATTEMPTS, 0)
        putLong(KEY_PIN_LOCKOUT_UNTIL_MS, lockoutUntil)
        apply()
      }
      _state.value = readSnapshot()
      PinVerificationResult.LockedOut(KioskConfig.PIN_LOCKOUT_SECONDS)
    } else {
      prefs.edit().putInt(KEY_FAILED_PIN_ATTEMPTS, nextAttempts).apply()
      _state.value = readSnapshot()
      PinVerificationResult.WrongAttempt(KioskConfig.MAX_PIN_ATTEMPTS - nextAttempts)
    }
  }

  fun clearExpiredLockoutIfNeeded(nowMs: Long = System.currentTimeMillis()) {
    val lockoutUntil = prefs.getLong(KEY_PIN_LOCKOUT_UNTIL_MS, 0L)
    if (lockoutUntil in 1..nowMs) {
      prefs.edit().putLong(KEY_PIN_LOCKOUT_UNTIL_MS, 0L).apply()
      _state.value = readSnapshot()
    }
  }

  private fun readSnapshot(): KioskPersistedState =
    KioskPersistedState(
      isKioskActivated = prefs.getBoolean(KEY_KIOSK_ACTIVATED, false),
      adminPauseUntilMs = prefs.getLong(KEY_ADMIN_PAUSE_UNTIL_MS, 0L),
      failedPinAttempts = prefs.getInt(KEY_FAILED_PIN_ATTEMPTS, 0),
      pinLockoutUntilMs = prefs.getLong(KEY_PIN_LOCKOUT_UNTIL_MS, 0L),
      lastInteractionMs = prefs.getLong(KEY_LAST_INTERACTION_MS, 0L),
    )

  companion object {
    private const val PREFS_NAME = "store_display_lock_prefs"
    private const val KEY_KIOSK_ACTIVATED = "kiosk_activated"
    private const val KEY_ADMIN_PAUSE_UNTIL_MS = "admin_pause_until_ms"
    private const val KEY_FAILED_PIN_ATTEMPTS = "failed_pin_attempts"
    private const val KEY_PIN_LOCKOUT_UNTIL_MS = "pin_lockout_until_ms"
    private const val KEY_LAST_INTERACTION_MS = "last_interaction_ms"
    private const val INTERACTION_WRITE_THROTTLE_MS = 1_500L
  }
}
