package com.example.kiosk

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.config.KioskConfig

data class AllowedAppInfo(
  val packageName: String,
  val label: String,
  val icon: ImageBitmap?,
)

object KioskPackageResolver {

  fun loadInstalledAllowedApps(context: Context): List<AllowedAppInfo> {
    val pm = context.packageManager
    return KioskConfig.ALLOWED_PACKAGES.distinct().mapNotNull { packageName ->
      if (packageName == context.packageName) return@mapNotNull null
      val launchIntent = pm.getLaunchIntentForPackage(packageName) ?: return@mapNotNull null
      try {
        val appInfo =
          if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            pm.getApplicationInfo(
              packageName,
              PackageManager.ApplicationInfoFlags.of(0L),
            )
          } else {
            @Suppress("DEPRECATION")
            pm.getApplicationInfo(packageName, 0)
          }
        val label = pm.getApplicationLabel(appInfo).toString().ifBlank { packageName }
        val iconDrawable =
          runCatching { pm.getApplicationIcon(appInfo) }.getOrNull()
            ?: runCatching { pm.getActivityIcon(launchIntent) }.getOrNull()
        AllowedAppInfo(
          packageName = packageName,
          label = label,
          icon = iconDrawable?.toImageBitmap(),
        )
      } catch (_: PackageManager.NameNotFoundException) {
        null
      }
    }
  }

  fun launchAllowedApp(context: Context, packageName: String): Boolean {
    if (packageName !in KioskConfig.ALLOWED_PACKAGES) return false
    val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    return try {
      context.startActivity(intent)
      true
    } catch (_: Exception) {
      false
    }
  }

  private fun Drawable.toImageBitmap(): ImageBitmap {
    val width = intrinsicWidth.takeIf { it > 0 } ?: 144
    val height = intrinsicHeight.takeIf { it > 0 } ?: 144
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    return bitmap.asImageBitmap()
  }
}
