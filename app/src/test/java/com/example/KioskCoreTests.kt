package com.example

import android.content.SharedPreferences
import com.example.config.KioskConfig
import com.example.kiosk.KioskEnforcementDecision
import com.example.kiosk.KioskPolicyEvaluator
import com.example.kiosk.KioskStateRepository
import com.example.kiosk.PinVerificationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class KioskCoreTests {

  private lateinit var repository: KioskStateRepository

  @Before
  fun setUp() {
    repository = KioskStateRepository(InMemorySharedPreferences())
  }

  @Test
  fun kioskConfig_verifiesHashedPinWithoutPlaintext() {
    assertTrue(KioskConfig.verifyAdminPin("123456"))
    assertFalse(KioskConfig.verifyAdminPin("000000"))
    assertFalse(KioskConfig.verifyAdminPin("12345"))
    assertFalse(KioskConfig.verifyAdminPin("1234567"))
    assertFalse(KioskConfig.verifyAdminPin("abcdef"))
    assertEquals(64, KioskConfig.ADMIN_PIN_SHA256.length)
  }

  @Test
  fun pinLockout_triggersAfterThreeWrongAttemptsAndExpiresAfterSixtySeconds() {
    val startMs = 1_000_000L

    val first = repository.attemptAdminPin("000000", startMs)
    assertEquals(PinVerificationResult.WrongAttempt(attemptsRemaining = 2), first)

    val second = repository.attemptAdminPin("111111", startMs + 1_000L)
    assertEquals(PinVerificationResult.WrongAttempt(attemptsRemaining = 1), second)

    val third = repository.attemptAdminPin("222222", startMs + 2_000L)
    assertEquals(PinVerificationResult.LockedOut(remainingSeconds = 60L), third)

    val duringLockout = repository.attemptAdminPin("123456", startMs + 30_000L)
    assertTrue(duringLockout is PinVerificationResult.LockedOut)

    val afterLockout = repository.attemptAdminPin("123456", startMs + 63_000L)
    assertEquals(PinVerificationResult.Success, afterLockout)
  }

  @Test
  fun adminPause_temporarilyDisablesEnforcementAndAutoResumes() {
    val startMs = 5_000_000L
    repository.activateKiosk(startMs)
    assertTrue(repository.currentState().isEnforcementActive(startMs))

    repository.startAdminPause(startMs)
    assertFalse(repository.currentState().isEnforcementActive(startMs + 1_000L))
    assertTrue(repository.currentState().isAdminPaused(startMs + 60_000L))

    val afterPauseMs = startMs + KioskConfig.adminPauseMs + 1L
    assertTrue(repository.currentState().isEnforcementActive(afterPauseMs))
  }

  @Test
  fun policyEvaluator_blocksRestrictedAppsShadeAndRecents_allowsDemoAppsAndKeyguard() {
    val ownPkg = "com.aistudio.storedisplaylock.k7m4px"
    val allowedApps = setOf("com.example.gallery", "com.example.drawing")
    val imes = setOf("com.google.android.inputmethod.latin")

    assertEquals(
      KioskEnforcementDecision.ALLOW,
      KioskPolicyEvaluator.evaluate(
        eventPackage = ownPkg,
        eventClass = null,
        windowTitle = null,
        isEnforcementActive = true,
        isKeyguardLocked = false,
        ownPackageName = ownPkg,
        allowedPackages = allowedApps,
        allowedImePackages = imes,
      ),
    )
    assertEquals(
      KioskEnforcementDecision.ALLOW,
      KioskPolicyEvaluator.evaluate(
        eventPackage = "com.example.gallery",
        eventClass = null,
        windowTitle = null,
        isEnforcementActive = true,
        isKeyguardLocked = false,
        ownPackageName = ownPkg,
        allowedPackages = allowedApps,
        allowedImePackages = imes,
      ),
    )

    val blockedPackages =
      listOf(
        "com.android.settings",
        "com.android.vending",
        "com.android.chrome",
        "com.google.android.packageinstaller",
        "com.google.android.documentsui",
        "com.android.camera2",
      )
    for (pkg in blockedPackages) {
      assertEquals(
        "Expected $pkg to be blocked",
        KioskEnforcementDecision.RETURN_HOME,
        KioskPolicyEvaluator.evaluate(
          eventPackage = pkg,
          eventClass = null,
          windowTitle = null,
          isEnforcementActive = true,
          isKeyguardLocked = false,
          ownPackageName = ownPkg,
          allowedPackages = allowedApps,
          allowedImePackages = imes,
        ),
      )
    }

    assertEquals(
      KioskEnforcementDecision.DISMISS_SHADE_AND_RETURN_HOME,
      KioskPolicyEvaluator.evaluate(
        eventPackage = "com.android.systemui",
        eventClass = "com.android.systemui.shade.NotificationShadeWindowView",
        windowTitle = "Notification shade",
        isEnforcementActive = true,
        isKeyguardLocked = false,
        ownPackageName = ownPkg,
        allowedPackages = allowedApps,
        allowedImePackages = imes,
      ),
    )
    assertEquals(
      KioskEnforcementDecision.RETURN_HOME,
      KioskPolicyEvaluator.evaluate(
        eventPackage = "com.android.systemui",
        eventClass = "com.android.systemui.recents.RecentsActivity",
        windowTitle = "Recents",
        isEnforcementActive = true,
        isKeyguardLocked = false,
        ownPackageName = ownPkg,
        allowedPackages = allowedApps,
        allowedImePackages = imes,
      ),
    )

    assertEquals(
      KioskEnforcementDecision.ALLOW,
      KioskPolicyEvaluator.evaluate(
        eventPackage = "com.android.systemui",
        eventClass = "com.android.systemui.statusbar.phone.StatusBarKeyguardViewManager",
        windowTitle = null,
        isEnforcementActive = true,
        isKeyguardLocked = true,
        ownPackageName = ownPkg,
        allowedPackages = allowedApps,
        allowedImePackages = imes,
      ),
    )
    assertEquals(
      KioskEnforcementDecision.ALLOW,
      KioskPolicyEvaluator.evaluate(
        eventPackage = "com.android.settings",
        eventClass = null,
        windowTitle = null,
        isEnforcementActive = false,
        isKeyguardLocked = false,
        ownPackageName = ownPkg,
        allowedPackages = allowedApps,
        allowedImePackages = imes,
      ),
    )
  }

  private class InMemorySharedPreferences : SharedPreferences {
    private val map = linkedMapOf<String, Any?>()
    private val listeners = mutableSetOf<SharedPreferences.OnSharedPreferenceChangeListener>()

    override fun getAll(): MutableMap<String, *> = map.toMutableMap()

    override fun getString(key: String?, defValue: String?): String? =
      (map[key] as? String) ?: defValue

    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
      (map[key] as? MutableSet<String>) ?: defValues

    override fun getInt(key: String?, defValue: Int): Int = (map[key] as? Int) ?: defValue

    override fun getLong(key: String?, defValue: Long): Long = (map[key] as? Long) ?: defValue

    override fun getFloat(key: String?, defValue: Float): Float = (map[key] as? Float) ?: defValue

    override fun getBoolean(key: String?, defValue: Boolean): Boolean =
      (map[key] as? Boolean) ?: defValue

    override fun contains(key: String?): Boolean = map.containsKey(key)

    override fun edit(): SharedPreferences.Editor =
      object : SharedPreferences.Editor {
        private val pending = linkedMapOf<String, Any?>()
        private var clearRequested = false

        override fun putString(key: String?, value: String?): SharedPreferences.Editor = apply {
          if (key != null) pending[key] = value
        }

        override fun putStringSet(
          key: String?,
          values: MutableSet<String>?,
        ): SharedPreferences.Editor = apply {
          if (key != null) pending[key] = values
        }

        override fun putInt(key: String?, value: Int): SharedPreferences.Editor = apply {
          if (key != null) pending[key] = value
        }

        override fun putLong(key: String?, value: Long): SharedPreferences.Editor = apply {
          if (key != null) pending[key] = value
        }

        override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = apply {
          if (key != null) pending[key] = value
        }

        override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = apply {
          if (key != null) pending[key] = value
        }

        override fun remove(key: String?): SharedPreferences.Editor = apply {
          if (key != null) pending[key] = null
        }

        override fun clear(): SharedPreferences.Editor = apply { clearRequested = true }

        override fun commit(): Boolean {
          apply()
          return true
        }

        override fun apply() {
          if (clearRequested) map.clear()
          for ((k, v) in pending) {
            if (v == null) map.remove(k) else map[k] = v
            listeners.forEach { it.onSharedPreferenceChanged(this@InMemorySharedPreferences, k) }
          }
        }
      }

    override fun registerOnSharedPreferenceChangeListener(
      listener: SharedPreferences.OnSharedPreferenceChangeListener?,
    ) {
      if (listener != null) listeners.add(listener)
    }

    override fun unregisterOnSharedPreferenceChangeListener(
      listener: SharedPreferences.OnSharedPreferenceChangeListener?,
    ) {
      if (listener != null) listeners.remove(listener)
    }
  }
}
