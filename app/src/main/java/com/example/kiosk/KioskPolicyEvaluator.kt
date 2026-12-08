package com.example.kiosk

enum class KioskEnforcementDecision {
  ALLOW,
  RETURN_HOME,
  DISMISS_SHADE_AND_RETURN_HOME,
}

/**
 * Pure policy engine deciding whether a foreground window/package event should be allowed or
 * blocked by [KioskAccessibilityService].
 */
object KioskPolicyEvaluator {

  private const val SYSTEM_UI_PACKAGE = "com.android.systemui"

  private val ALLOWED_SYSTEM_UI_KEYWORDS =
    listOf(
      "keyguard",
      "lockscreen",
      "bouncer",
      "volumedialog",
      "volume",
    )

  private val SHADE_KEYWORDS =
    listOf(
      "notificationshade",
      "notification_panel",
      "status_bar_expanded",
      "quicksettings",
      "qspanel",
      "shade",
      "notification panel",
      "quick settings",
      "התראות",
      "הגדרות מהירות",
    )

  private val RECENTS_KEYWORDS =
    listOf(
      "recents",
      "overview",
      "fallbackrecents",
      "אפליקציות אחרונות",
    )

  fun evaluate(
    eventPackage: String?,
    eventClass: String?,
    windowTitle: String?,
    isEnforcementActive: Boolean,
    isKeyguardLocked: Boolean,
    ownPackageName: String,
    allowedPackages: Set<String>,
    allowedImePackages: Set<String>,
  ): KioskEnforcementDecision {
    if (!isEnforcementActive || isKeyguardLocked) {
      return KioskEnforcementDecision.ALLOW
    }

    val pkg = eventPackage?.trim().orEmpty()
    if (pkg.isEmpty()) {
      return KioskEnforcementDecision.ALLOW
    }

    if (pkg == ownPackageName || pkg in allowedPackages || pkg in allowedImePackages) {
      return KioskEnforcementDecision.ALLOW
    }

    if (pkg == SYSTEM_UI_PACKAGE) {
      val clsLower = eventClass.orEmpty().lowercase()
      val titleLower = windowTitle.orEmpty().lowercase()
      val combined = "$clsLower $titleLower"

      if (ALLOWED_SYSTEM_UI_KEYWORDS.any { combined.contains(it) }) {
        return KioskEnforcementDecision.ALLOW
      }
      if (RECENTS_KEYWORDS.any { combined.contains(it) }) {
        return KioskEnforcementDecision.RETURN_HOME
      }
      if (SHADE_KEYWORDS.any { combined.contains(it) }) {
        return KioskEnforcementDecision.DISMISS_SHADE_AND_RETURN_HOME
      }
      // Block any other unexpected SystemUI panel/overlay while locked
      return KioskEnforcementDecision.DISMISS_SHADE_AND_RETURN_HOME
    }

    // Covers Settings, Google Play Store, browsers, package installer, file managers, camera,
    // third-party launchers/recents, and any unapproved app.
    return KioskEnforcementDecision.RETURN_HOME
  }
}
