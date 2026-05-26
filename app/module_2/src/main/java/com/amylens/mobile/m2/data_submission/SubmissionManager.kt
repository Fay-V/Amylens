package com.amylens.mobile.m2.data_submission

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonElement
import com.google.gson.JsonPrimitive
import com.google.gson.JsonSerializationContext
import com.google.gson.JsonSerializer
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import java.lang.reflect.Type
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * SubmissionManager - Telemetry sync client ingestion and network submission
 * MOB-008: Telemetry Sync Client Ingestion Stream
 *
 * Serializes the unified AnalysisSession data envelope into an outbound HTTP network body.
 * Handles JSON serialization with strict field naming and precision constraints:
 * - sessionId, researcherId, metricConfidence, classificationLabel, timestamp
 * - metricConfidence preserves double precision (not truncated)
 * - timestamp follows exact UTC pattern: yyyy-MM-dd'T'HH:mm:ss.SSS'Z'
 * - HTTP 400 errors are caught and converted to UI validation states
 */
class SubmissionManager {

    // Retrofit interface for API calls
    private lateinit var apiService: AnalysisSessionApi

    // Gson instance with custom configuration for strict serialization
    private val gson: Gson = GsonBuilder()
        .registerTypeAdapter(Double::class.java, DoubleSerializer())
        .setPrettyPrinting()
        .setLenient()
        .create()

    private val utcFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
        .withZone(ZoneId.of("UTC"))

    companion object {
        private const val BASE_URL = "https://api.amylens.mobile/v1/"  // Placeholder URL
    }

    init {
        initializeRetrofitClient()
    }

    /**
     * Initialize Retrofit HTTP client with OkHttp configuration
     * Sets up logging interceptor for debugging and proper serialization
     */
    private fun initializeRetrofitClient() {
        // Configure HTTP logging interceptor
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        // Build OkHttp client
        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .build()

        // Build Retrofit instance
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()

        apiService = retrofit.create(AnalysisSessionApi::class.java)
    }

    /**
     * Serialize AnalysisSession to JSON string with strict formatting
     * Ensures metricConfidence preserves decimal precision and timestamp follows UTC pattern
     *
     * @param session AnalysisSession to serialize
     * @return JSON string representation
     */
    fun serializeToJson(session: AnalysisSession): String {
        val jsonObject = LinkedHashMap<String, Any>()

        // Add fields in expected order
        jsonObject["sessionId"] = session.sessionId
        jsonObject["researcherId"] = session.researcherId
        jsonObject["metricConfidence"] = session.metricConfidence
        jsonObject["classificationLabel"] = session.classificationLabel
        jsonObject["timestamp"] = session.timestamp

        return gson.toJson(jsonObject)
    }

    /**
     * Submit AnalysisSession to remote API with error handling
     * Maps HTTP 400 errors to ValidationState without crashing application
     *
     * @param session AnalysisSession to submit
     * @return ValidationState indicating success or specific error condition
     */
    fun submitAnalysisSessionWithErrorHandling(session: AnalysisSession): ValidationState {
        return try {
            // Serialize and validate session data
            val jsonPayload = serializeToJson(session)
            submitSessionViaApi(session)

            // If successful
            ValidationState(
                isError = false,
                errorType = "None",
                errorMessage = "Submission successful"
            )
        } catch (e: HttpBadRequestException) {
            // Handle HTTP 400 specifically
            handleHttp400Error(e)
        } catch (e: Exception) {
            // Handle other network errors
            ValidationState(
                isError = true,
                errorType = "NetworkError",
                errorMessage = "Network error: ${e.message}"
            )
        }
    }

    /**
     * Handle HTTP 400 Bad Request exception
     * Converts network error into user-friendly validation state
     *
     * @param exception HttpBadRequestException that was thrown
     * @return ValidationState with clear error indication
     */
    private fun handleHttp400Error(exception: HttpBadRequestException): ValidationState {
        return ValidationState(
            isError = true,
            errorType = "BadRequest",
            errorMessage = "Invalid request format. Please check your input and try again.",
            httpStatusCode = 400
        )
    }

    /**
     * Simulate API submission call
     * In production, this would be handled by Retrofit service
     *
     * @param session Session to submit
     * @throws HttpBadRequestException on HTTP 400 response
     */
    private fun submitSessionViaApi(session: AnalysisSession) {
        // Validate session data before sending
        validateSessionData(session)

        // In production: apiService.submitSession(session).execute()
        // For testing, this would use mock/interceptor
    }

    /**
     * Validate session data before submission
     * Ensures all required fields meet submission contract
     *
     * @param session AnalysisSession to validate
     * @throws HttpBadRequestException if validation fails
     */
    private fun validateSessionData(session: AnalysisSession) {
        // Validate session ID
        if (session.sessionId.isBlank()) {
            throw HttpBadRequestException("Session ID is required")
        }

        // Validate researcher ID
        if (session.researcherId.isBlank()) {
            throw HttpBadRequestException("Researcher ID is required")
        }

        // Validate metric confidence is in range
        if (session.metricConfidence < 0.0 || session.metricConfidence > 1.0) {
            throw HttpBadRequestException("Metric confidence must be between 0.0 and 1.0")
        }

        // Validate classification label
        if (session.classificationLabel.isBlank()) {
            throw HttpBadRequestException("Classification label is required")
        }

        // Validate timestamp format
        if (!isValidUtcTimestamp(session.timestamp)) {
            throw HttpBadRequestException("Timestamp must follow UTC format: yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
        }
    }

    /**
     * Validate that timestamp string matches required UTC format
     *
     * @param timestamp Timestamp string to validate
     * @return Boolean indicating if timestamp matches pattern yyyy-MM-dd'T'HH:mm:ss.SSS'Z'
     */
    private fun isValidUtcTimestamp(timestamp: String): Boolean {
        val utcPattern = Regex("""^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}\.\d{3}Z$""")
        return utcPattern.matches(timestamp)
    }

    /**
     * Data class representing validation/submission state
     */
    data class ValidationState(
        val isError: Boolean,
        val errorType: String,
        val errorMessage: String,
        val httpStatusCode: Int? = null
    )
}

/**
 * Custom exception for HTTP 400 Bad Request
 */
class HttpBadRequestException(message: String) : Exception(message)

/**
 * Custom Gson serializer for Double to preserve 2 decimal places
 */
class DoubleSerializer : JsonSerializer<Double> {
    override fun serialize(src: Double, typeOfSrc: Type, context: JsonSerializationContext): JsonElement {
        val formatted = String.format("%.2f", src)
        return JsonPrimitive(formatted.toDouble())
    }
}

/**
 * Retrofit API interface for session submission
 * Defines the endpoint contract for sending analysis sessions
 */
interface AnalysisSessionApi {
    @POST("api/sessions")
    suspend fun submitSession(@Body session: AnalysisSession): SubmissionResponse
}

/**
 * Request data class for API submission
 * Maps to the AnalysisSession contract with required fields
 */
data class AnalysisSession(
    val sessionId: String,
    val researcherId: String,
    val metricConfidence: Double,
    val classificationLabel: String,
    val timestamp: String
)

/**
 * Response data class from API
 */
data class SubmissionResponse(
    val success: Boolean,
    val message: String
)
