package com.amylens.mobile.m1.qr_and_device_setup

import android.content.Context
import com.google.gson.Gson
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit


/**
 * Thin HTTP client for the two device endpoints called by Module 1:
 *   POST /api/devices/register  — first-run registration (idempotent)
 *   POST /api/devices/auth      — every-launch auth check
 *
 * Uses plain OkHttp (no Retrofit) so it can be called from a coroutine
 * without needing the full Retrofit + suspend plumbing in module_1.
 * Module 2's SubmissionManager already has Retrofit; this stays lightweight.
 */
object DeviceApiClient {

    private val JSON = "application/json; charset=utf-8".toMediaType()
    private val gson = Gson()

    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    // ── DTOs (mirror the backend records exactly) ──────────────────────────

    data class DeviceRegistrationRequest(val ssaid: String, val deviceLabel: String)
    data class DeviceAuthRequest(val ssaid: String)
    data class DeviceAuthResponse(val status: String) // "APPROVED" | "PENDING" | "DENIED"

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
     * Safe to call multiple times — backend returns the existing record if
     * the SSAID is already registered.
     *
     * @param context  used only to derive the device label from Build info
     * @param hostUrl  base URL, e.g. "https://amylens.example.com"
     * @param ssaid    from ServerConfigRepository.getSsaid()
     */
    fun register(context: Context, hostUrl: String, ssaid: String): RegisterResult {
        val label = buildDeviceLabel()
        val body = gson.toJson(DeviceRegistrationRequest(ssaid, label))
            .toRequestBody(JSON)

        val request = Request.Builder()
            .url("${hostUrl.trimEnd('/')}/api/devices/register")
            .post(body)
            .build()

        return try {
            val response = http.newCall(request).execute()
            if (response.isSuccessful || response.code == 409) {
                // 201 Created or 200 OK (already registered) → both fine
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
     * Returns APPROVED (200), PENDING (202), or DENIED (403).
     *
     * @param hostUrl  base URL, e.g. "https://amylens.example.com"
     * @param ssaid    from ServerConfigRepository.getSsaid()
     */
    fun checkAuth(hostUrl: String, ssaid: String): AuthResult {
        val body = gson.toJson(DeviceAuthRequest(ssaid)).toRequestBody(JSON)

        val request = Request.Builder()
            .url("${hostUrl.trimEnd('/')}/api/devices/auth")
            .post(body)
            .build()

        return try {
            val response = http.newCall(request).execute()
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