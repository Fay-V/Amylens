package com.amylens.mobile.m1.qr_and_device_setup

import android.content.Context
import android.provider.Settings

/**
 * Stores and retrieves the server host URL (scanned from QR) and
 * the device SSAID (read from Android Settings). Both are persisted
 * in SharedPreferences and used by all network calls in Module 1 and 2.
 */
object ServerConfigRepository {

    private const val PREFS_NAME = "amylens_config"
    private const val KEY_HOST_URL = "host_url"

    // ── Host URL (comes from QR scan) ──────────────────────────────────────

    fun isValidHostUrl(url: String): Boolean {
        if (url.isBlank()) return false
        return (url.startsWith("http://") || url.startsWith("https://"))
                && url.length > "https://".length
    }

    fun saveHostUrl(context: Context, url: String) {
        prefs(context).edit().putString(KEY_HOST_URL, url).apply()
    }

    fun getHostUrl(context: Context): String? =
        prefs(context).getString(KEY_HOST_URL, null)

    fun isConfigured(context: Context): Boolean =
        getHostUrl(context) != null

    // ── SSAID (read-only, provided by Android) ─────────────────────────────

    /**
     * Returns the Android SSAID for this device.
     * Stable within an app until uninstall on API < 26; stable per-app on API 26+.
     * Never blank on a real device.
     */
    fun getSsaid(context: Context): String =
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
            ?: "unknown-device"

    // ── Internal ───────────────────────────────────────────────────────────

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}