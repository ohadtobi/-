package com.example.config

import java.nio.charset.StandardCharsets
import java.security.MessageDigest

/**
 * Built-in configuration for Store Display Lock.
 *
 * Edit this file before building the release APK for your retail stores:
 * 1. Replace [ALLOWED_PACKAGES] with the exact Android package names of the demo apps installed
 *    on the store tablets.
 * 2. Replace [ADMIN_PIN_SHA256] with the SHA-256 hex digest of your 6-digit store admin PIN.
 *    Never store the plain-text PIN in source code!
 *    To generate a SHA-256 hash on Linux/macOS:
 *      printf '%s' 'YOUR_6_DIGIT_PIN' | sha256sum
 */
object KioskConfig {

  /**
   * Package names of approved demo apps displayed on the kiosk Home grid and permitted by the
   * Accessibility enforcement service. Only apps from this list that are actually installed on
   * the tablet will appear on the Home screen.
   *
   * Placeholder sample package IDs below — replace with your actual store demo app package IDs.
   */
  val ALLOWED_PACKAGES: List<String> =
    listOf(
      "com.example.gallery",
      "com.example.drawing",
      "com.example.notes",
      "com.example.showcase",
    )

  /**
   * SHA-256 hash (lowercase hex) of the 6-digit Admin PIN.
   * Default initial testing PIN: 123456 (CHANGE BEFORE STORE ROLLOUT).
   * Generated via: printf '%s' '123456' | sha256sum
   */
  const val ADMIN_PIN_SHA256: String =
    "8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92"

  /** Minutes of inactivity before the tablet automatically returns to the kiosk Home screen. */
  const val IDLE_TIMEOUT_MINUTES: Long = 3L

  /** Minutes that enforcement pauses when an admin taps "פתח הגדרות לזמן קצר". */
  const val ADMIN_PAUSE_MINUTES: Long = 5L

  /** Required PIN length. */
  const val PIN_LENGTH: Int = 6

  /** Number of consecutive wrong PIN attempts before triggering a lockout. */
  const val MAX_PIN_ATTEMPTS: Int = 3

  /** Lockout duration in seconds after [MAX_PIN_ATTEMPTS] failed attempts. */
  const val PIN_LOCKOUT_SECONDS: Long = 60L

  /** Hidden admin corner gesture: number of taps required inside [SECRET_TAP_WINDOW_MS]. */
  const val SECRET_TAP_COUNT: Int = 7

  /** Time window in milliseconds for the [SECRET_TAP_COUNT] corner taps. */
  const val SECRET_TAP_WINDOW_MS: Long = 3_000L

  val idleTimeoutMs: Long
    get() = IDLE_TIMEOUT_MINUTES * 60_000L

  val adminPauseMs: Long
    get() = ADMIN_PAUSE_MINUTES * 60_000L

  val pinLockoutMs: Long
    get() = PIN_LOCKOUT_SECONDS * 1_000L

  fun verifyAdminPin(candidatePin: String): Boolean {
    if (candidatePin.length != PIN_LENGTH || !candidatePin.all { it.isDigit() }) {
      return false
    }
    val candidateDigest = sha256Bytes(candidatePin)
    val expectedDigest = hexToBytes(ADMIN_PIN_SHA256)
    return expectedDigest != null && MessageDigest.isEqual(candidateDigest, expectedDigest)
  }

  fun sha256Hex(input: String): String =
    sha256Bytes(input).joinToString(separator = "") { byte -> "%02x".format(byte) }

  private fun sha256Bytes(input: String): ByteArray =
    MessageDigest.getInstance("SHA-256").digest(input.toByteArray(StandardCharsets.UTF_8))

  private fun hexToBytes(hex: String): ByteArray? {
    if (hex.length % 2 != 0) return null
    return ByteArray(hex.length / 2) { index ->
      val high = Character.digit(hex[index * 2], 16)
      val low = Character.digit(hex[index * 2 + 1], 16)
      if (high < 0 || low < 0) return null
      ((high shl 4) or low).toByte()
    }
  }
}
