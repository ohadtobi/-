package com.example.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.config.KioskConfig
import com.example.kiosk.AllowedAppInfo
import com.example.kiosk.KioskPackageResolver
import com.example.kiosk.KioskPermissionsStatus
import com.example.kiosk.KioskPersistedState
import com.example.kiosk.KioskStateRepository
import com.example.kiosk.OverlayBlockerController
import com.example.kiosk.PinVerificationResult
import com.example.kiosk.SystemPermissionChecker
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class MainScreenMode {
  SETUP_WIZARD,
  TAMPER_PIN_GATE,
  KIOSK_LAUNCHER,
}

enum class PinDialogPurpose {
  OPEN_ADMIN_MENU,
  UNLOCK_TAMPERED_WIZARD,
}

data class PinDialogState(
  val isVisible: Boolean = false,
  val purpose: PinDialogPurpose = PinDialogPurpose.OPEN_ADMIN_MENU,
  val enteredPin: String = "",
  val attemptsRemaining: Int? = null,
  val lockoutRemainingSeconds: Long = 0L,
)

data class MainUiState(
  val permissionsStatus: KioskPermissionsStatus = KioskPermissionsStatus(),
  val persistedState: KioskPersistedState = KioskPersistedState(),
  val installedApps: List<AllowedAppInfo> = emptyList(),
  val screenMode: MainScreenMode = MainScreenMode.SETUP_WIZARD,
  val isCheckingFromAdminMenu: Boolean = false,
  val adminPauseRemainingSeconds: Long = 0L,
  val pinDialog: PinDialogState = PinDialogState(),
  val showAdminMenuDialog: Boolean = false,
  val showRemovalInstructionsDialog: Boolean = false,
  val launchErrorVisible: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val appContext = application.applicationContext
  private val repository = KioskStateRepository(appContext)

  private val _uiState = MutableStateFlow(MainUiState())
  val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

  private var adminVerifiedWizardForTamper = false
  private var adminOpenedChecklistManually = false
  private val cornerTapTimestamps = ArrayDeque<Long>()

  init {
    refreshSystemState(reloadApps = true)
    startLiveClockLoop()
  }

  fun refreshSystemState(reloadApps: Boolean = false) {
    val now = System.currentTimeMillis()
    repository.clearExpiredLockoutIfNeeded(now)

    val permissions = SystemPermissionChecker.checkAll(appContext)
    val persisted = repository.currentState()
    val apps =
      if (reloadApps || _uiState.value.installedApps.isEmpty()) {
        KioskPackageResolver.loadInstalledAllowedApps(appContext)
      } else {
        _uiState.value.installedApps
      }

    if (!persisted.isKioskActivated) {
      adminVerifiedWizardForTamper = false
    }
    if (permissions.allGranted && persisted.isKioskActivated) {
      adminVerifiedWizardForTamper = false
    }

    val screenMode =
      when {
        adminOpenedChecklistManually -> MainScreenMode.SETUP_WIZARD
        !persisted.isKioskActivated -> MainScreenMode.SETUP_WIZARD
        !permissions.allGranted && !adminVerifiedWizardForTamper -> MainScreenMode.TAMPER_PIN_GATE
        !permissions.allGranted && adminVerifiedWizardForTamper -> MainScreenMode.SETUP_WIZARD
        else -> MainScreenMode.KIOSK_LAUNCHER
      }

    val shouldBlockStatusBar =
      screenMode == MainScreenMode.KIOSK_LAUNCHER && persisted.isEnforcementActive(now)
    OverlayBlockerController.syncOverlayState(appContext, shouldBlockStatusBar)

    _uiState.update { current ->
      current.copy(
        permissionsStatus = permissions,
        persistedState = persisted,
        installedApps = apps,
        screenMode = screenMode,
        isCheckingFromAdminMenu = adminOpenedChecklistManually,
        adminPauseRemainingSeconds = persisted.remainingPauseSeconds(now),
        pinDialog =
          current.pinDialog.copy(
            lockoutRemainingSeconds = persisted.remainingLockoutSeconds(now),
          ),
      )
    }
  }

  fun onUserInteraction() {
    repository.touchInteraction()
  }

  fun onSecretCornerTapped() {
    val nowElapsed = SystemClock.elapsedRealtime()
    cornerTapTimestamps.addLast(nowElapsed)
    while (
      cornerTapTimestamps.isNotEmpty() &&
        nowElapsed - cornerTapTimestamps.first() > KioskConfig.SECRET_TAP_WINDOW_MS
    ) {
      cornerTapTimestamps.removeFirst()
    }
    if (cornerTapTimestamps.size >= KioskConfig.SECRET_TAP_COUNT) {
      cornerTapTimestamps.clear()
      openPinDialog(PinDialogPurpose.OPEN_ADMIN_MENU)
    }
  }

  fun openPinDialog(purpose: PinDialogPurpose) {
    val now = System.currentTimeMillis()
    repository.clearExpiredLockoutIfNeeded(now)
    val lockoutRemaining = repository.currentState().remainingLockoutSeconds(now)
    _uiState.update {
      it.copy(
        pinDialog =
          PinDialogState(
            isVisible = true,
            purpose = purpose,
            enteredPin = "",
            attemptsRemaining = null,
            lockoutRemainingSeconds = lockoutRemaining,
          ),
      )
    }
  }

  fun dismissPinDialog() {
    _uiState.update { it.copy(pinDialog = PinDialogState(isVisible = false)) }
  }

  fun onPinDigitPressed(digit: Int) {
    val currentDialog = _uiState.value.pinDialog
    if (!currentDialog.isVisible) return
    val now = System.currentTimeMillis()
    val lockoutRemaining = repository.currentState().remainingLockoutSeconds(now)
    if (lockoutRemaining > 0L) {
      _uiState.update {
        it.copy(pinDialog = currentDialog.copy(lockoutRemainingSeconds = lockoutRemaining))
      }
      return
    }

    val updatedPin = currentDialog.enteredPin + digit.toString()
    if (updatedPin.length < KioskConfig.PIN_LENGTH) {
      _uiState.update {
        it.copy(
          pinDialog =
            currentDialog.copy(
              enteredPin = updatedPin,
              attemptsRemaining = null,
            ),
        )
      }
      return
    }

    when (val result = repository.attemptAdminPin(updatedPin, now)) {
      is PinVerificationResult.Success -> {
        val purpose = currentDialog.purpose
        _uiState.update { it.copy(pinDialog = PinDialogState(isVisible = false)) }
        when (purpose) {
          PinDialogPurpose.OPEN_ADMIN_MENU -> {
            _uiState.update { it.copy(showAdminMenuDialog = true) }
          }
          PinDialogPurpose.UNLOCK_TAMPERED_WIZARD -> {
            adminVerifiedWizardForTamper = true
            refreshSystemState()
          }
        }
      }
      is PinVerificationResult.WrongAttempt -> {
        _uiState.update {
          it.copy(
            pinDialog =
              currentDialog.copy(
                enteredPin = "",
                attemptsRemaining = result.attemptsRemaining,
                lockoutRemainingSeconds = 0L,
              ),
          )
        }
      }
      is PinVerificationResult.LockedOut -> {
        _uiState.update {
          it.copy(
            pinDialog =
              currentDialog.copy(
                enteredPin = "",
                attemptsRemaining = null,
                lockoutRemainingSeconds = result.remainingSeconds,
              ),
          )
        }
      }
    }
  }

  fun onPinBackspace() {
    val currentDialog = _uiState.value.pinDialog
    if (!currentDialog.isVisible || currentDialog.enteredPin.isEmpty()) return
    _uiState.update {
      it.copy(
        pinDialog = currentDialog.copy(enteredPin = currentDialog.enteredPin.dropLast(1)),
      )
    }
  }

  fun onPinClear() {
    val currentDialog = _uiState.value.pinDialog
    if (!currentDialog.isVisible) return
    _uiState.update {
      it.copy(pinDialog = currentDialog.copy(enteredPin = "", attemptsRemaining = null))
    }
  }

  fun dismissAdminMenu() {
    _uiState.update { it.copy(showAdminMenuDialog = false) }
  }

  fun onActivateKioskClicked() {
    val permissions = SystemPermissionChecker.checkAll(appContext)
    if (!permissions.allGranted) {
      refreshSystemState()
      return
    }
    adminOpenedChecklistManually = false
    adminVerifiedWizardForTamper = false
    repository.activateKiosk()
    refreshSystemState(reloadApps = true)
  }

  fun onReturnFromAdminCheckToLauncher() {
    adminOpenedChecklistManually = false
    refreshSystemState()
  }

  fun onOpenSettingsBrieflyClicked() {
    repository.startAdminPause()
    adminOpenedChecklistManually = false
    _uiState.update { it.copy(showAdminMenuDialog = false) }
    refreshSystemState()
  }

  fun onEndAdminPauseNowClicked() {
    repository.endAdminPauseNow()
    refreshSystemState(reloadApps = true)
  }

  fun onCheckPermissionsClicked() {
    adminOpenedChecklistManually = true
    _uiState.update { it.copy(showAdminMenuDialog = false) }
    refreshSystemState()
  }

  fun onOpenAdminMenuFromBanner() {
    openPinDialog(PinDialogPurpose.OPEN_ADMIN_MENU)
  }

  fun onRemoveLockClicked() {
    SystemPermissionChecker.deactivateDeviceAdmin(appContext)
    repository.deactivateKioskForRemoval()
    adminOpenedChecklistManually = false
    adminVerifiedWizardForTamper = false
    OverlayBlockerController.syncOverlayState(appContext, false)
    _uiState.update {
      it.copy(
        showAdminMenuDialog = false,
        showRemovalInstructionsDialog = true,
      )
    }
    refreshSystemState()
  }

  fun dismissRemovalInstructionsDialog() {
    _uiState.update { it.copy(showRemovalInstructionsDialog = false) }
  }

  fun onAppTileClicked(packageName: String) {
    repository.touchInteraction()
    val launched = KioskPackageResolver.launchAllowedApp(appContext, packageName)
    if (!launched) {
      _uiState.update { it.copy(launchErrorVisible = true) }
    }
  }

  fun dismissLaunchError() {
    _uiState.update { it.copy(launchErrorVisible = false) }
  }

  private fun startLiveClockLoop() {
    viewModelScope.launch {
      while (isActive) {
        delay(1_000L)
        val now = System.currentTimeMillis()
        val state = _uiState.value
        val persisted = repository.currentState()

        val needsPermissionRefresh =
          state.screenMode == MainScreenMode.SETUP_WIZARD ||
            state.screenMode == MainScreenMode.TAMPER_PIN_GATE
        if (needsPermissionRefresh) {
          refreshSystemState()
        } else {
          val pauseRemaining = persisted.remainingPauseSeconds(now)
          val lockoutRemaining = persisted.remainingLockoutSeconds(now)
          if (lockoutRemaining == 0L && persisted.pinLockoutUntilMs > 0L) {
            repository.clearExpiredLockoutIfNeeded(now)
          }
          val shouldBlock =
            state.screenMode == MainScreenMode.KIOSK_LAUNCHER && persisted.isEnforcementActive(now)
          OverlayBlockerController.syncOverlayState(appContext, shouldBlock)

          _uiState.update { current ->
            current.copy(
              persistedState = persisted,
              adminPauseRemainingSeconds = pauseRemaining,
              pinDialog = current.pinDialog.copy(lockoutRemainingSeconds = lockoutRemaining),
            )
          }
        }
      }
    }
  }
}
