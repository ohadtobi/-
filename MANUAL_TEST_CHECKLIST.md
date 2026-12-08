# Manual Test Checklist — Store Display Lock (32" Store Tablet)

Run every check on the target retail 32" tablet model using a signed build before store rollout.

---

## 1. Installation & First-Run Setup Wizard
- [ ] Install APK and verify **"Install unknown apps"** is turned back **OFF** afterward.
- [ ] Launch **Store Display Lock** and confirm full **Hebrew RTL** layout and large touch targets.
- [ ] Complete all 5 checklist steps and verify each turns **green** automatically upon returning:
  - [ ] Default Home app (`Store Display Lock`)
  - [ ] Accessibility Service enabled
  - [ ] Display over other apps enabled
  - [ ] Device Admin activated
  - [ ] Battery Optimization exemption granted
- [ ] Tap **"הפעל נעילה"** and confirm transition to the full-screen Kiosk Home grid.
- [ ] Confirm only installed apps from `KioskConfig.ALLOWED_PACKAGES` are shown, and tapping each launches it cleanly.

---

## 2. Kiosk Lockdown & Escape-Attempt Tests
While kiosk mode is active, try every escape path below and verify the tablet blocks it and returns immediately to **Store Display Lock**:

- [ ] **Settings**: Try opening system Settings (via an allowed app share/link/shortcut or hardware/keyboard shortcut) -> blocked immediately.
- [ ] **Google Play Store**: Try opening Play Store (e.g., "Rate app" or "Get more apps" link inside an allowed app) -> blocked immediately.
- [ ] **Browser**: Try opening Chrome / Samsung Internet / any web link inside an allowed app -> blocked immediately.
- [ ] **Downloads / File Managers**: Try launching Files / My Files / Downloads -> blocked immediately.
- [ ] **Package Installer**: Attempt to trigger an APK install or app info screen -> blocked immediately.
- [ ] **Camera**: Attempt to launch Camera (if not in `ALLOWED_PACKAGES`) -> blocked immediately.
- [ ] **Notification & Quick-Settings Shade**:
  - [ ] Swipe down from the very top edge of the screen -> blocked by the transparent top overlay strip.
  - [ ] Trigger notification shade via any gesture/shortcut -> immediately dismissed (`GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE` on Android 12+ / `GLOBAL_ACTION_BACK` on Android 8–11) and returned to kiosk Home.
- [ ] **Recent Apps (Overview)**: Press or swipe for Recents -> blocked and returned to kiosk Home.
- [ ] **Home & Back Buttons**:
  - [ ] Press **Back** on the kiosk Home screen -> does nothing.
  - [ ] Press **Home** inside an allowed app -> returns directly to **Store Display Lock** (no chooser dialog).
- [ ] **Screen Stay-On**: Leave tablet idle on kiosk Home -> screen remains awake (`FLAG_KEEP_SCREEN_ON`).

---

## 3. Idle Timeout, Admin Menu & Tamper Protection
- [ ] **Idle Timeout (3 min)**: Open an allowed app, do not touch the screen for 3 minutes -> tablet automatically returns to **Store Display Lock**.
- [ ] **Hidden Admin Gesture**: Tap the **physical top-left corner 7 times within 3 seconds** -> numeric PIN pad dialog opens.
- [ ] **Wrong PIN Lockout**: Enter an incorrect 6-digit PIN **3 times** -> 60-second lockout countdown activates and blocks further input until timer reaches 0.
- [ ] **Admin Pause ("פתח הגדרות לזמן קצר")**:
  - [ ] Enter correct PIN -> choose **"פתח הגדרות לזמן קצר"**.
  - [ ] Verify amber maintenance banner appears with 5:00 countdown, top status-bar swipe works, and Settings can be opened freely.
  - [ ] Wait for countdown to expire (or test **"חזור לנעילה עכשיו"**) -> enforcement and top overlay resume automatically and pull back from Settings.
- [ ] **Permission Revocation Tamper Gate**: During a brief admin pause, disable one permission (e.g., Overlay or Device Admin) and resume -> verify the app shows the **Tamper PIN Gate** instead of exposing the Setup Wizard without a PIN.

---

## 4. Reboot & Clean Removal
- [ ] **Reboot Persistence**: Power-cycle / reboot the tablet while locked -> after boot completes, **Store Display Lock** appears as the Home screen with enforcement active.
- [ ] **Clean Removal ("הסר נעילה")**:
  - [ ] Open Admin menu -> tap **"הסר נעילה"**.
  - [ ] Confirm Device Admin is deactivated and removal instructions open Default Home selection.
  - [ ] Switch default Home back to the tablet's stock launcher and uninstall **Store Display Lock** cleanly from Settings.
