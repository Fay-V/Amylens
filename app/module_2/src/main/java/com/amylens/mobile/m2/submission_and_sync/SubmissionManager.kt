package com.amylens.mobile.m2.submission_and_sync

import android.content.Context
import com.amylens.mobile.m1.qr_and_device_setup.ServerConfigRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * SubmissionManager - Session submission client
 * MOB-008: Telemetry Sync Client Ingestion Stream
 *
 * Submits the unified SessionRequest data envelope to the backend.
 * Handles dynamic host URL resolution via ServerConfigRepository.
 */
class SubmissionManager(private val context: Context? = null) {
    
    private val utcFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
        .withZone(ZoneId.of("UTC"))
    
    /**
     * Submit a session result to the backend
     * Resolves host URL dynamically from ServerConfigRepository
     * 
     * @param request The session data to submit
     * @return Result containing SessionResponse or an error
     */
    suspend fun submitSession(request: SessionRequest): Result<SessionResponse> {
        val ctx = context ?: throw IllegalStateException("Context required for network operations")
        return withContext(Dispatchers.IO) {
            try {
                val baseUrl = ServerConfigRepository.getHostUrl(ctx)
                    ?: throw IllegalStateException("No host URL configured")
                
                val apiService = ApiClientFactory.createApiService(ctx, baseUrl)
                val response = apiService.submitSession(request)
                
                Result.success(response)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
    
    /**
     * Format an Instant to the required UTC string pattern
     */
    fun formatTimestamp(instant: Instant = Instant.now()): String {
        return instant.atZone(ZoneId.of("UTC"))
            .format(utcFormatter)
    }

    /**
     * Helper to format confidence values with specific precision if needed
     */
    fun formatConfidence(confidence: Double): String {
        return String.format(Locale.US, "%.3f", confidence)
    }
}
