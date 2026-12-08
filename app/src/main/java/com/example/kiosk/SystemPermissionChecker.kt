package com.example.kiosk

import android.accessibilityservice.AccessibilityServiceInfo
import android.annotation.SuppressLint
import android.app.admin.DevicePolicyManager
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import com.example.R

data class KioskPermissionsStatus(
  val isDefaultHome: Boolean = false,
  val isAccessibilityEnabled: Boolean = false,
  val canDrawOverlays: Boolean = false,
  val isDeviceAdminActive: Boolean = false,
  val isIgnoringBatteryOptimizations: Boolean = false,
) {
  val grantedCount: Int
    get() =
      listOf(
          isDefaultHome,
          isAccessibilityEnabled,
          canDrawOverlays,
          isDeviceAdminActive,
          isIgnoringBatteryOptimizations,
        )
        .count { it }

  val totalCount: Int
    get() = 5

  val allGranted: Boolean
    get() = grantedCount == totalCount
}

object SystemPermissionChecker {

  fun checkAll(context: Context): KioskPermissionsStatus =
    KioskPermissionsStatus(
      isDefaultHome = isDefaultHome(context),
      isAccessibilityEnabled = isAccessibilityEnabled(context),
      canDrawOverlays = canDrawOverlays(context),
      isDeviceAdminActive = isDeviceAdminActive(context),
      isIgnoringBatteryOptimizations = isIgnoringBatteryOptimizations(context),
    )

  fun isDefaultHome(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val roleManager = context.getSystemService(RoleManager::class.java)
      if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
        if (roleManager.isRoleHeld(RoleManager.ROLE_HOME)) {
          return true
        }
      }
    }
    val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val resolveInfo =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.packageManager.resolveActivity(
          homeIntent,
          PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
        )
      } else {
        @Suppress("DEPRECATION")
        context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
      }
    return resolveInfo?.activityInfo?.packageName == context.packageName
  }

  fun isAccessibilityEnabled(context: Context): Boolean {
    val expectedComponent = ComponentName(context, KioskAccessibilityService::class.java)
    val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    if (am != null) {
      val enabledServices =
        am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
      val matchedViaManager =
        enabledServices.any { info ->
          val serviceInfo = info.resolveInfo?.serviceInfo
          serviceInfo?.packageName == expectedComponent.packageName &&
            serviceInfo.name == expectedComponent.className
        }
      if (matchedViaManager) return true
    }

    val enabledSetting =
      Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
      ) ?: return false

    val fullName = expectedComponent.flattenToString()
    val shortName = expectedComponent.flattenToShortString()
    return enabledSetting
      .split(':')
      .any { entry ->
        entry.equals(fullName, ignoreCase = true) || entry.equals(shortName, ignoreCase = true)
      }
  }

  fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

  fun isDeviceAdminActive(context: Context): Boolean {
    val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
      ?: return false
    val adminComponent = ComponentName(context, KioskDeviceAdminReceiver::class.java)
    return dpm.isAdminActive(adminComponent)
  }

  fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
      ?: return false
    return powerManager.isIgnoringBatteryOptimizations(context.packageName)
  }

  fun deactivateDeviceAdmin(context: Context) {
    val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
      ?: return
    val adminComponent = ComponentName(context, KioskDeviceAdminReceiver::class.java)
    if (dpm.isAdminActive(adminComponent)) {
      dpm.removeActiveAdmin(adminComponent)
    }
  }

  fun createHomeRoleRequestIntentOrNull(context: Context): Intent? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val roleManager = context.getSystemService(RoleManager::class.java)
      if (
        roleManager != null &&
          roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
          !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
      ) {
        return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
      }
    }
    return null
  }

  fun createHomeSettingsIntent(): Intent =
    Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

  fun createAccessibilitySettingsIntent(): Intent =
    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

  fun createOverlaySettingsIntent(context: Context): Intent =
    Intent(
      Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
      Uri.parse("package:${context.packageName}"),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

  fun createDeviceAdminIntent(context: Context): Intent {
    val adminComponent = ComponentName(context, KioskDeviceAdminReceiver::class.java)
    return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
      putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
      putExtra(
        DevicePolicyManager.EXTRA_ADD_EXPLANATION,
        context.getString(R.string.device_admin_description),
      )
    }
  }

  @SuppressLint("BatteryLife")
  fun createBatteryOptimizationIntent(context: Context): Intent =
    Intent(
      Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
      Uri.parse("package:${context.packageName}"),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

  fun createBatterySettingsFallbackIntent(): Intent =
    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
