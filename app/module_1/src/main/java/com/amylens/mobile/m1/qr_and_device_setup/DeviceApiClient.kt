package com.amylens.mobile.m1.qr_and_device_setup

import android.content.Context
import com.google.gson.Gson
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit


import okhttp3.logging.HttpLoggingInterceptor

/**
 * Thin HTTP client for the two device endpoints called by Module 1:
 *   POST /api/devices/register  — first-run registration (idempotent)
 *   POST /api/devices/auth      — every-launch auth check
 */
object DeviceApiClient {

    private val JSON = "application/json; charset=utf-8".toMediaType()
    private val gson = Gson()

    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .addInterceptor { chain ->
            val original = chain.request()
            // Add standard headers to prevent server confusion and potential loops
            val request = original.newBuilder()
                .header("Accept", "application/json")
                .header("User-Agent", "AmyLens-Mobile/1.1")
                .method(original.method, original.body)
                .build()
            chain.proceed(request)
        }
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        })
        .build()

    // ── DTOs ──────────────────────────────────────────────────────────────

    data class DeviceRegistrationRequest(val ssaid: String, val deviceLabel: String)
    data class DeviceAuthRequest(val ssaid: String)

    // ── Results ────────────────────────────────────────────────────────────

    sealed class RegisterResult {
        object Success : RegisterResult()
        data class Error(val message: String) : RegisterResult()
    }

    sealed class AuthResult {
        object Approved : AuthResult()
        object Pending : AuthResult()
        object Denied : AuthResult()
        data class NetworkError(val message: String) : AuthResult()
    }

    // ── API calls ──────────────────────────────────────────────────────────

    /**
     * POST /api/devices/register
     */
    fun register(context: Context, hostUrl: String, ssaid: String, apiKey: String? = null): RegisterResult {
        val label = buildDeviceLabel()
        val body = gson.toJson(DeviceRegistrationRequest(ssaid, label))
            .toRequestBody(JSON)

        val requestBuilder = Request.Builder()
            .url("${hostUrl.trimEnd('/')}/api/devices/register")
            .post(body)
        
        if (!apiKey.isNullOrBlank()) {
            requestBuilder.header("X-API-KEY", apiKey)
        }

        return try {
            val response = http.newCall(requestBuilder.build()).execute()
            if (response.isSuccessful || response.code == 409) {
                RegisterResult.Success
            } else {
                RegisterResult.Error("HTTP ${response.code}: ${response.message}")
            }
        } catch (e: IOException) {
            RegisterResult.Error("Network error: ${e.message}")
        }
    }

    /**
     * POST /api/devices/auth
     */
    fun checkAuth(hostUrl: String, ssaid: String, apiKey: String? = null): AuthResult {
        val body = gson.toJson(DeviceAuthRequest(ssaid)).toRequestBody(JSON)

        val requestBuilder = Request.Builder()
            .url("${hostUrl.trimEnd('/')}/api/devices/auth")
            .post(body)
            
        if (!apiKey.isNullOrBlank()) {
            requestBuilder.header("X-API-KEY", apiKey)
        }

        return try {
            val response = http.newCall(requestBuilder.build()).execute()
            when (response.code) {
                200 -> AuthResult.Approved
                202 -> AuthResult.Pending
                403 -> AuthResult.Denied
                else -> AuthResult.NetworkError("HTTP ${response.code}: ${response.message}")
            }
        } catch (e: IOException) {
            AuthResult.NetworkError("Network error: ${e.message}")
        }
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private fun buildDeviceLabel(): String {
        val brand = android.os.Build.BRAND.replaceFirstChar { it.uppercase() }
        val model = android.os.Build.MODEL
        return "$brand $model"
    }
}