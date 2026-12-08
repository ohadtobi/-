package com.example.kiosk

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.UserManager
import com.example.MainActivity

/**
 * Fallback boot receiver alongside CATEGORY_HOME to ensure Store Display Lock returns to the front
 * after device restart or package replacement.
 */
class BootCompletedReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    if (
      action != Intent.ACTION_BOOT_COMPLETED &&
        action != Intent.ACTION_LOCKED_BOOT_COMPLETED &&
        action != Intent.ACTION_MY_PACKAGE_REPLACED
    ) {
      return
    }

    val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
    if (userManager != null && !userManager.isUserUnlocked) {
      return
    }

    val repository = runCatching { KioskStateRepository(context) }.getOrNull() ?: return
    if (!repository.currentState().isKioskActivated) return

    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        addFlags(
          Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        )
      }
    runCatching { context.startActivity(launchIntent) }
  }
}
