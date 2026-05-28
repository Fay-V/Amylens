package com.amylens.mobile.m2.submission_and_sync

import android.content.Context
import com.amylens.mobile.m1.qr_and_device_setup.ServerConfigRepository
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import com.google.gson.Gson
import com.google.gson.GsonBuilder

/**
 * Retrofit API service definitions for Module 2 endpoints
 */
interface AmylensApiService {
    
    /**
     * Fetch researcher/user list for the device
     */
    @GET("/api/devices/{ssaid}/users")
    suspend fun getDeviceUsers(@Path("ssaid") ssaid: String): UsersResponse
    
    /**
     * Fetch available rice varieties
     */
    @GET("/api/varieties")
    suspend fun getVarieties(): VarietiesResponse
    
    /**
     * Submit a session result
     */
    @POST("/api/sessions")
    suspend fun submitSession(@Body request: SessionRequest): SessionResponse
}

/**
 * Response models
 */
data class UsersResponse(
    val users: List<String> = emptyList()
)

data class VarietiesResponse(
    val varieties: List<String> = emptyList()
)

data class SessionResponse(
    val id: String? = null,
    val status: String? = null,
    val message: String? = null
)

/**
 * Request model for session submission
 */
data class SessionRequest(
    val deviceSsaid: String,
    val userName: String,
    val variety: String,
    val amyloseClass: String,  // "Waxy | Low | Intermediate | High"
    val confidenceScore: Double,
    val capturedAt: String,  // ISO-8601 format
    val submittedAt: String,  // ISO-8601 format
    val trialStage: String,  // "OYT | PYT | MET | NCT"
    val season: String,  // "Dry | Wet"
    val imageHash: String
)

/**
 * Retrofit client factory
 */
object ApiClientFactory {
    
    fun createApiService(context: Context, baseUrl: String): AmylensApiService {
        val httpClient = OkHttpClient.Builder()
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            })
            .addInterceptor { chain ->
                val original = chain.request()
                val apiKey = ServerConfigRepository.getApiKey(context) ?: ""
                
                val request = original.newBuilder()
                    .header("X-API-KEY", apiKey)
                    .method(original.method, original.body)
                    .build()
                
                chain.proceed(request)
            }
            .build()
        
        val gson = GsonBuilder()
            .setLenient()
            .create()
        
        val retrofit = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
        
        return retrofit.create(AmylensApiService::class.java)
    }
}
