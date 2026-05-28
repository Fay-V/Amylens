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
    private const val KEY_API_KEY = "api_key"

    // ── Configuration (comes from QR scan) ─────────────────────────────────

    /**
     * Validates if a string looks like a valid host or URL
     */
    fun isValidHostUrl(url: String): Boolean {
        if (url.isBlank()) return false
        val clean = url.trim()
        // Accept if it starts with protocol or contains a domain dot
        return clean.startsWith("http://") || clean.startsWith("https://") || clean.contains(".")
    }

    /**
     * Sanitizes a URL to ensure it is a base host with a protocol.
     * Uses robust URI parsing to extract only the scheme, host, and port.
     */
    fun sanitizeUrl(url: String): String {
        var input = url.trim()
        if (input.isBlank()) return ""
        
        // Ensure protocol exists for parsing
        if (!input.startsWith("http://") && !input.startsWith("https://")) {
            input = "https://$input"
        }
        
        return try {
            val uri = java.net.URI(input)
            val scheme = uri.scheme ?: "https"
            val host = uri.host ?: input.substringBefore('/').substringBefore(':')
            val port = if (uri.port != -1) ":${uri.port}" else ""
            
            // Reconstruct a clean base URL: protocol://host[:port]
            "$scheme://$host$port".trimEnd('/')
        } catch (e: Exception) {
            // Fallback for malformed inputs: strip after the first single slash (path start)
            val protocolPart = if (input.contains("://")) input.substringBefore("://") + "://" else "https://"
            val addressPart = input.substringAfter("://").substringBefore("/")
            (protocolPart + addressPart).trimEnd('/')
        }
    }

    /**
     * Saves both the host URL and the API key to local storage
     */
    fun saveConfig(context: Context, hostUrl: String, apiKey: String) {
        val sanitizedUrl = sanitizeUrl(hostUrl)
        require(isValidHostUrl(sanitizedUrl)) { "Invalid host URL: $sanitizedUrl" }
        
        prefs(context).edit()
            .putString(KEY_HOST_URL, sanitizedUrl)
            .putString(KEY_API_KEY, apiKey)
            .apply()
    }

    /**
     * Shortcut to save only host URL (legacy/internal use)
     */
    fun saveHostUrl(context: Context, url: String) {
        val sanitized = sanitizeUrl(url)
        prefs(context).edit().putString(KEY_HOST_URL, sanitized).apply()
    }

    fun getHostUrl(context: Context): String? =
        prefs(context).getString(KEY_HOST_URL, null)

    fun getApiKey(context: Context): String? =
        prefs(context).getString(KEY_API_KEY, null)

    fun isConfigured(context: Context): Boolean =
        getHostUrl(context) != null && getApiKey(context) != null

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