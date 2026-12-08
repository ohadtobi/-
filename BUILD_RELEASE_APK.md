# Build Instructions — Signed Release APK (`Store Display Lock`)

Follow these steps before distributing the APK to retail stores.

---

## 1. Configure Store Apps & Admin PIN (`KioskConfig.kt`)

Open `app/src/main/java/com/example/config/KioskConfig.kt`:

1. **Set `ALLOWED_PACKAGES`**: Replace the placeholder package IDs with the exact Android package names of the approved demo apps installed on your 32" tablets (for example, `com.sec.android.gallery3d`).
   > Tip: You can inspect installed package IDs on a test tablet via `adb shell pm list packages -3`.
2. **Change the Admin PIN**: Never ship the default test PIN (`123456`). Pick a strong 6-digit PIN and compute its lowercase SHA-256 hash:
   - **macOS / Linux**:
     ```bash
     printf '%s' '847291' | sha256sum
     ```
   - **Windows (PowerShell)**:
     ```powershell
     $bytes = [System.Text.Encoding]::UTF8.GetBytes("847291")
     ([System.BitConverter]::ToString(([System.Security.Cryptography.SHA256]::Create()).ComputeHash($bytes)) -replace "-","").ToLower()
     ```
   Paste the resulting 64-character hex string into `ADMIN_PIN_SHA256` in `KioskConfig.kt`. Never write the plain-text PIN into source code.
3. Optional: Adjust `IDLE_TIMEOUT_MINUTES` (default `3L`) or `ADMIN_PAUSE_MINUTES` (default `5L`).

---

## 2. Create a Release Signing Keystore (One-Time Setup)

Keep this keystore and its passwords backed up in a secure company vault — you will need the same keystore to sign future app updates.

```bash
keytool -genkeypair -v \
  -keystore my-upload-key.jks \
  -alias upload \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

Place `my-upload-key.jks` in the project root directory (or specify its absolute path via `KEYSTORE_PATH`). **Do not commit `.jks` files to version control.**

---

## 3. Build the Signed Release APK

### Option A: Command Line (Gradle)

Export your keystore credentials in your shell (matching `app/build.gradle.kts` `signingConfigs.release`) and run `assembleRelease`:

```bash
export KEYSTORE_PATH="$(pwd)/my-upload-key.jks"
export STORE_PASSWORD="YOUR_KEYSTORE_PASSWORD"
export KEY_PASSWORD="YOUR_KEY_PASSWORD"

./gradlew :app:assembleRelease
```

The signed release APK will be generated at:

```text
app/build/outputs/apk/release/app-release.apk
```

### Option B: Android Studio UI

1. Open the project in Android Studio.
2. Select **Build → Generate Signed Bundle / APK...** → **APK** → **Next**.
3. Choose `my-upload-key.jks`, enter the keystore password, key alias (`upload`), and key password.
4. Select the **release** build variant and click **Create**.

---

## 4. Pre-Rollout Verification

1. Verify the release APK has **no `INTERNET` permission** (and is properly signed):
   ```bash
   apkanalyzer manifest permissions app/build/outputs/apk/release/app-release.apk
   ```
   Confirm `android.permission.INTERNET` does **not** appear.
2. Install on a staging 32" tablet and run through `MANUAL_TEST_CHECKLIST.md` before rolling out to stores.
