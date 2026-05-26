package com.amylens.mobile.m2.data_submission

import org.junit.Test
import org.junit.Before
import org.junit.Assert.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Test suite for SubmissionManager serialization and network error handling
 * MOB-008: Telemetry Sync Client Ingestion Stream
 *
 * TASK 1: Serialization Tests - Verify JSON output preserves double precision
 * and timestamp matches literal UTC pattern: yyyy-MM-dd'T'HH:mm:ss.SSS'Z'
 *
 * TASK 2: Error Handling Tests - Verify HTTP 400 errors convert to UI validation
 * states without crashing the application
 */
class SubmissionManagerTest {

    private lateinit var submissionManager: SubmissionManager

    private companion object {
        const val SAMPLE_SESSION_ID = "session-2024-001"
        const val SAMPLE_RESEARCHER_ID = "researcher-123"
        const val VALID_METRIC_CONFIDENCE_HIGH = 1.00
        const val VALID_METRIC_CONFIDENCE_MID = 0.80
        const val VALID_METRIC_CONFIDENCE_LOW = 0.00
        const val VALID_METRIC_CONFIDENCE_DECIMAL = 0.547
        const val SAMPLE_CLASSIFICATION_LABEL = "Positive"
        val UTC_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneId.of("UTC"))
    }

    @Before
    fun setUp() {
        submissionManager = SubmissionManager()
    }

    // ================== TASK 1: Serialization Tests ==================

    /**
     * TASK 1: Verify metricConfidence with value 1.00 is preserved as 1.00 (not truncated to 1)
     */
    @Test
    fun testSerializeMetricConfidenceFullValue() {
        // Given: AnalysisSession with metricConfidence of 1.00
        val analysisSession = AnalysisSession(
            sessionId = SAMPLE_SESSION_ID,
            researcherId = SAMPLE_RESEARCHER_ID,
            metricConfidence = VALID_METRIC_CONFIDENCE_HIGH,
            classificationLabel = SAMPLE_CLASSIFICATION_LABEL,
            timestamp = getCurrentUtcTimestamp()
        )

        // When: Serialize to JSON
        val jsonString = submissionManager.serializeToJson(analysisSession)

        // Then: Verify metricConfidence is 1.00 (with decimal) not integer 1
        assertTrue("JSON must contain 1.00 for full confidence", 
            jsonString.contains("\"metricConfidence\":1.00") || 
            jsonString.contains("\"metricConfidence\": 1.00"))
        assertFalse("JSON must not truncate 1.00 to 1", 
            jsonString.contains("\"metricConfidence\":1,") ||
            jsonString.contains("\"metricConfidence\": 1,") ||
            jsonString.contains("\"metricConfidence\":1}") ||
            jsonString.contains("\"metricConfidence\": 1}"))
    }

    /**
     * TASK 1: Verify metricConfidence with value 0.80 preserves decimal precision
     */
    @Test
    fun testSerializeMetricConfidenceDecimalValue() {
        // Given: AnalysisSession with metricConfidence of 0.80
        val analysisSession = AnalysisSession(
            sessionId = SAMPLE_SESSION_ID,
            researcherId = SAMPLE_RESEARCHER_ID,
            metricConfidence = VALID_METRIC_CONFIDENCE_MID,
            classificationLabel = SAMPLE_CLASSIFICATION_LABEL,
            timestamp = getCurrentUtcTimestamp()
        )

        // When: Serialize to JSON
        val jsonString = submissionManager.serializeToJson(analysisSession)

        // Then: Verify metricConfidence preserves 0.80 (not compressed to 0.8)
        assertTrue("JSON must contain 0.80 with both decimal places", 
            jsonString.contains("\"metricConfidence\":0.80") ||
            jsonString.contains("\"metricConfidence\": 0.80"))
    }

    /**
     * TASK 1: Verify metricConfidence with value 0.00 is preserved (not truncated to 0)
     */
    @Test
    fun testSerializeMetricConfidenceZeroValue() {
        // Given: AnalysisSession with metricConfidence of 0.00
        val analysisSession = AnalysisSession(
            sessionId = SAMPLE_SESSION_ID,
            researcherId = SAMPLE_RESEARCHER_ID,
            metricConfidence = VALID_METRIC_CONFIDENCE_LOW,
            classificationLabel = SAMPLE_CLASSIFICATION_LABEL,
            timestamp = getCurrentUtcTimestamp()
        )

        // When: Serialize to JSON
        val jsonString = submissionManager.serializeToJson(analysisSession)

        // Then: Verify metricConfidence is 0.00 (not truncated to integer 0)
        assertTrue("JSON must contain 0.00 for zero confidence",
            jsonString.contains("\"metricConfidence\":0.00") ||
            jsonString.contains("\"metricConfidence\": 0.00"))
    }

    /**
     * TASK 1: Verify metricConfidence with arbitrary decimal is preserved
     */
    @Test
    fun testSerializeMetricConfidenceArbitraryDecimal() {
        // Given: AnalysisSession with metricConfidence of 0.547
        val analysisSession = AnalysisSession(
            sessionId = SAMPLE_SESSION_ID,
            researcherId = SAMPLE_RESEARCHER_ID,
            metricConfidence = VALID_METRIC_CONFIDENCE_DECIMAL,
            classificationLabel = SAMPLE_CLASSIFICATION_LABEL,
            timestamp = getCurrentUtcTimestamp()
        )

        // When: Serialize to JSON
        val jsonString = submissionManager.serializeToJson(analysisSession)

        // Then: Verify metricConfidence preserves 0.547 exactly
        assertTrue("JSON must preserve arbitrary decimal values like 0.547",
            jsonString.contains("\"metricConfidence\":0.547") ||
            jsonString.contains("\"metricConfidence\": 0.547"))
    }

    /**
     * TASK 1: Verify timestamp follows exact UTC pattern: yyyy-MM-dd'T'HH:mm:ss.SSS'Z'
     */
    @Test
    fun testSerializeTimestampFormatCompliance() {
        // Given: AnalysisSession with a specific timestamp
        val timestamp = "2024-05-26T14:30:45.123Z"  // Matches yyyy-MM-dd'T'HH:mm:ss.SSS'Z'
        val analysisSession = AnalysisSession(
            sessionId = SAMPLE_SESSION_ID,
            researcherId = SAMPLE_RESEARCHER_ID,
            metricConfidence = VALID_METRIC_CONFIDENCE_MID,
            classificationLabel = SAMPLE_CLASSIFICATION_LABEL,
            timestamp = timestamp
        )

        // When: Serialize to JSON
        val jsonString = submissionManager.serializeToJson(analysisSession)

        // Then: Verify timestamp is present in exact UTC format
        assertTrue("JSON must contain timestamp in yyyy-MM-dd'T'HH:mm:ss.SSS'Z' format",
            jsonString.contains("\"timestamp\":\"2024-05-26T14:30:45.123Z\"") ||
            jsonString.contains("\"timestamp\": \"2024-05-26T14:30:45.123Z\""))
    }

    /**
     * TASK 1: Verify all required JSON fields are present
     */
    @Test
    fun testSerializeContainsAllRequiredFields() {
        // Given: Complete AnalysisSession object
        val analysisSession = AnalysisSession(
            sessionId = SAMPLE_SESSION_ID,
            researcherId = SAMPLE_RESEARCHER_ID,
            metricConfidence = VALID_METRIC_CONFIDENCE_MID,
            classificationLabel = SAMPLE_CLASSIFICATION_LABEL,
            timestamp = getCurrentUtcTimestamp()
        )

        // When: Serialize to JSON
        val jsonString = submissionManager.serializeToJson(analysisSession)

        // Then: Verify all required keys are present
        assertTrue("JSON must contain sessionId field", jsonString.contains("\"sessionId\""))
        assertTrue("JSON must contain researcherId field", jsonString.contains("\"researcherId\""))
        assertTrue("JSON must contain metricConfidence field", jsonString.contains("\"metricConfidence\""))
        assertTrue("JSON must contain classificationLabel field", jsonString.contains("\"classificationLabel\""))
        assertTrue("JSON must contain timestamp field", jsonString.contains("\"timestamp\""))
    }

    // ================== TASK 2: Error Handling Tests ==================

    /**
     * TASK 2: Verify HTTP 400 Bad Request is caught and converted to UI validation state
     */
    @Test
    fun testHttp400ErrorConvertsToValidationState() {
        // Given: A submission that will trigger HTTP 400
        val analysisSession = AnalysisSession(
            sessionId = SAMPLE_SESSION_ID,
            researcherId = SAMPLE_RESEARCHER_ID,
            metricConfidence = VALID_METRIC_CONFIDENCE_MID,
            classificationLabel = SAMPLE_CLASSIFICATION_LABEL,
            timestamp = getCurrentUtcTimestamp()
        )

        // When: Submit the session and mock HTTP 400 response
        val validationState = submissionManager.submitAnalysisSessionWithErrorHandling(analysisSession)

        // Then: Verify it returns a validation error state (not a crash)
        assertNotNull("Should return a validation state for HTTP 400", validationState)
        assertTrue("Validation state should indicate submission error", validationState.isError)
        assertEquals("Error message should be user-friendly", 
            "Invalid request format. Please check your input and try again.", 
            validationState.errorMessage)
    }

    /**
     * TASK 2: Verify application does not crash on HTTP 400 error
     */
    @Test
    fun testHttp400DoesNotCrashApplication() {
        // Given: A submission scenario
        val analysisSession = AnalysisSession(
            sessionId = SAMPLE_SESSION_ID,
            researcherId = SAMPLE_RESEARCHER_ID,
            metricConfidence = VALID_METRIC_CONFIDENCE_MID,
            classificationLabel = SAMPLE_CLASSIFICATION_LABEL,
            timestamp = getCurrentUtcTimestamp()
        )

        // When: Submit with potential HTTP 400
        var exceptionThrown = false
        var result: SubmissionManager.ValidationState? = null
        try {
            result = submissionManager.submitAnalysisSessionWithErrorHandling(analysisSession)
        } catch (e: Exception) {
            exceptionThrown = true
        }

        // Then: No exception should be thrown
        assertFalse("Application must not crash on HTTP 400", exceptionThrown)
        assertNotNull("A validation state should be returned", result)
    }

    /**
     * TASK 2: Verify HTTP 400 is distinguishable from other network errors
     */
    @Test
    fun testHttp400SpecificErrorHandling() {
        // Given: A submission that triggers HTTP 400
        val analysisSession = AnalysisSession(
            sessionId = SAMPLE_SESSION_ID,
            researcherId = SAMPLE_RESEARCHER_ID,
            metricConfidence = VALID_METRIC_CONFIDENCE_MID,
            classificationLabel = SAMPLE_CLASSIFICATION_LABEL,
            timestamp = getCurrentUtcTimestamp()
        )

        // When: Submit and catch the error
        val validationState = submissionManager.submitAnalysisSessionWithErrorHandling(analysisSession)

        // Then: Verify error type is specifically "BadRequest"
        assertEquals("Should identify error as BadRequest (400)",
            "BadRequest",
            validationState.errorType)
    }

    /**
     * TASK 2: Verify UI validation flag is set to true on HTTP 400 error
     */
    @Test
    fun testValidationFlagSetOnHttp400() {
        // Given: A problematic submission
        val analysisSession = AnalysisSession(
            sessionId = SAMPLE_SESSION_ID,
            researcherId = SAMPLE_RESEARCHER_ID,
            metricConfidence = VALID_METRIC_CONFIDENCE_MID,
            classificationLabel = SAMPLE_CLASSIFICATION_LABEL,
            timestamp = getCurrentUtcTimestamp()
        )

        // When: Submit with error handling
        val validationState = submissionManager.submitAnalysisSessionWithErrorHandling(analysisSession)

        // Then: Validation flag should indicate submission error
        assertTrue("UI validation flag must be set to true on HTTP 400", validationState.isError)
    }

    // ================== Helper Methods ==================

    private fun getCurrentUtcTimestamp(): String {
        val instant = Instant.now()
        return instant.atZone(ZoneId.of("UTC")).format(UTC_FORMATTER)
    }
}

/**
 * Data class representing an AnalysisSession
 */
data class AnalysisSession(
    val sessionId: String,
    val researcherId: String,
    val metricConfidence: Double,
    val classificationLabel: String,
    val timestamp: String
)
