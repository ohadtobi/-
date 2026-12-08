package com.example

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kiosk.SystemPermissionChecker
import com.example.ui.MainScreenMode
import com.example.ui.MainViewModel
import com.example.ui.PinDialogPurpose
import com.example.ui.components.AdminMenuDialog
import com.example.ui.components.AdminPinDialog
import com.example.ui.components.RemovalInstructionsDialog
import com.example.ui.screens.KioskLauncherScreen
import com.example.ui.screens.SetupWizardScreen
import com.example.ui.screens.TamperGateScreen
import com.example.ui.theme.StoreDisplayLockTheme

class MainActivity : ComponentActivity() {

  private val viewModel: MainViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

    setContent {
      StoreDisplayLockTheme {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val lifecycleOwner = LocalLifecycleOwner.current
        val context = LocalContext.current
        val snackbarHostState = remember { SnackbarHostState() }
        val launchErrorMsg = stringResource(R.string.launcher_launch_error)

        // Refresh permissions and installed apps every time MainActivity resumes
        DisposableEffect(lifecycleOwner) {
          val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
              viewModel.refreshSystemState(reloadApps = true)
            }
          }
          lifecycleOwner.lifecycle.addObserver(observer)
          onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        // Toggle immersive fullscreen in Kiosk Launcher; restore bars in Wizard / Admin Pause
        val isAdminPaused = uiState.adminPauseRemainingSeconds > 0L
        val isImmersive = uiState.screenMode == MainScreenMode.KIOSK_LAUNCHER && !isAdminPaused
        LaunchedEffect(isImmersive) {
          updateSystemBars(immersive = isImmersive)
        }

        LaunchedEffect(uiState.launchErrorVisible) {
          if (uiState.launchErrorVisible) {
            snackbarHostState.showSnackbar(launchErrorMsg)
            viewModel.dismissLaunchError()
          }
        }

        // Back button does nothing in Kiosk Launcher or Tamper Gate; returns from manual Admin check
        BackHandler(enabled = true) {
          if (
            uiState.screenMode == MainScreenMode.SETUP_WIZARD &&
              uiState.isCheckingFromAdminMenu
          ) {
            viewModel.onReturnFromAdminCheckToLauncher()
          }
        }

        val roleLauncher =
          rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartActivityForResult(),
          ) {
            viewModel.refreshSystemState()
            if (!SystemPermissionChecker.isDefaultHome(context)) {
              safeStartActivity(SystemPermissionChecker.createHomeSettingsIntent())
            }
          }

        val adminLauncher =
          rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartActivityForResult(),
          ) {
            viewModel.refreshSystemState()
          }

        Scaffold(
          modifier = Modifier.fillMaxSize(),
          snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { innerPadding ->
          Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (uiState.screenMode) {
              MainScreenMode.SETUP_WIZARD -> {
                SetupWizardScreen(
                  permissionsStatus = uiState.permissionsStatus,
                  isFromAdminCheck = uiState.isCheckingFromAdminMenu,
                  onOpenHomeSettings = {
                    val roleIntent = SystemPermissionChecker.createHomeRoleRequestIntentOrNull(context)
                    if (roleIntent != null) {
                      roleLauncher.launch(roleIntent)
                    } else {
                      safeStartActivity(SystemPermissionChecker.createHomeSettingsIntent())
                    }
                  },
                  onOpenAccessibilitySettings = {
                    safeStartActivity(SystemPermissionChecker.createAccessibilitySettingsIntent())
                  },
                  onOpenOverlaySettings = {
                    safeStartActivity(SystemPermissionChecker.createOverlaySettingsIntent(context))
                  },
                  onOpenDeviceAdminSettings = {
                    adminLauncher.launch(SystemPermissionChecker.createDeviceAdminIntent(context))
                  },
                  onOpenBatteryOptimizationSettings = {
                    val batteryIntent = SystemPermissionChecker.createBatteryOptimizationIntent(context)
                    if (!safeStartActivity(batteryIntent)) {
                      safeStartActivity(SystemPermissionChecker.createBatterySettingsFallbackIntent())
                    }
                  },
                  onActivateLockClick = { viewModel.onActivateKioskClicked() },
                  onReturnToLauncherClick = { viewModel.onReturnFromAdminCheckToLauncher() },
                )
              }
              MainScreenMode.TAMPER_PIN_GATE -> {
                TamperGateScreen(
                  onUnlockClick = {
                    viewModel.openPinDialog(PinDialogPurpose.UNLOCK_TAMPERED_WIZARD)
                  },
                )
              }
              MainScreenMode.KIOSK_LAUNCHER -> {
                KioskLauncherScreen(
                  apps = uiState.installedApps,
                  isAdminPaused = isAdminPaused,
                  pauseRemainingSeconds = uiState.adminPauseRemainingSeconds,
                  onAppClick = { pkg -> viewModel.onAppTileClicked(pkg) },
                  onEndPauseNow = { viewModel.onEndAdminPauseNowClicked() },
                  onOpenAdminMenuFromBanner = { viewModel.onOpenAdminMenuFromBanner() },
                  onUserInteraction = { viewModel.onUserInteraction() },
                )
              }
            }

            // Physical top-left corner hidden tap target (7 taps within 3 seconds opens PIN pad)
            if (uiState.screenMode == MainScreenMode.KIOSK_LAUNCHER) {
              PhysicalTopLeftSecretZone(
                onTap = { viewModel.onSecretCornerTapped() },
              )
            }
          }
        }

        AdminPinDialog(
          state = uiState.pinDialog,
          onDigitClick = { digit -> viewModel.onPinDigitPressed(digit) },
          onBackspaceClick = { viewModel.onPinBackspace() },
          onClearClick = { viewModel.onPinClear() },
          onDismiss = { viewModel.dismissPinDialog() },
        )

        AdminMenuDialog(
          isVisible = uiState.showAdminMenuDialog,
          onOpenSettingsBriefly = { viewModel.onOpenSettingsBrieflyClicked() },
          onCheckPermissions = { viewModel.onCheckPermissionsClicked() },
          onRemoveLock = { viewModel.onRemoveLockClicked() },
          onDismiss = { viewModel.dismissAdminMenu() },
        )

        RemovalInstructionsDialog(
          isVisible = uiState.showRemovalInstructionsDialog,
          onOpenDefaultHomeSettings = {
            safeStartActivity(SystemPermissionChecker.createHomeSettingsIntent())
          },
          onDismiss = { viewModel.dismissRemovalInstructionsDialog() },
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    viewModel.refreshSystemState(reloadApps = true)
  }

  override fun onUserInteraction() {
    super.onUserInteraction()
    viewModel.onUserInteraction()
  }

  private fun updateSystemBars(immersive: Boolean) {
    WindowCompat.setDecorFitsSystemWindows(window, !immersive)
    val controller = WindowInsetsControllerCompat(window, window.decorView)
    if (immersive) {
      controller.systemBarsBehavior =
        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
      controller.hide(WindowInsetsCompat.Type.systemBars())
    } else {
      controller.show(WindowInsetsCompat.Type.systemBars())
    }
  }

  private fun safeStartActivity(intent: Intent): Boolean =
    try {
      startActivity(intent)
      true
    } catch (_: Exception) {
      false
    }
}

@Composable
private fun PhysicalTopLeftSecretZone(onTap: () -> Unit) {
  val secretZoneLabel = stringResource(R.string.cd_admin_secret_corner)
  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Box(modifier = Modifier.fillMaxSize()) {
      Box(
        modifier =
          Modifier
            .align(Alignment.TopStart)
            .size(120.dp)
            .semantics { contentDescription = secretZoneLabel }
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = onTap,
            )
            .testTag("admin_secret_corner"),
      )
    }
  }
}
