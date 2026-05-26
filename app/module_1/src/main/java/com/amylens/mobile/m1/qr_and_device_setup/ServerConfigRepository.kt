package com.amylens.mobile.m1.qr_and_device_setup

import android.content.Context

object ServerConfigRepository {

    private const val PREFS_NAME = "amylens_config"
    private const val KEY_HOST_URL = "host_url"

    fun isValidHostUrl(url: String): Boolean {
        if (url.isBlank()) return false
        return (url.startsWith("http://") || url.startsWith("https://"))
                && url.length > "https://".length
    }

    fun saveHostUrl(context: Context, url: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_HOST_URL, url).apply()
    }

    fun getHostUrl(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_HOST_URL, null)
    }
}