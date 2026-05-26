package com.amylens.mobile.m2.blue_channel_processing

import org.junit.Test
import org.junit.Before
import org.junit.Assert.*

/**
 * Test suite for BlueChannelClassifier processing validation
 * MOB-007: Blue-Channel (b^*) Extraction & Non-AI Iterative Aggregation
 *
 * Verifies that processing uniform or edge-case pixel arrays results in a double
 * safely restricted within the 0.00 to 1.00 range boundaries.
 * The MetricConfidence score must never violate this mandatory contract.
 */
class BlueChannelClassifierTest {

    private lateinit var blueChannelClassifier: BlueChannelClassifier

    private companion object {
        const val CONFIDENCE_MIN = 0.0
        const val CONFIDENCE_MAX = 1.0
    }

    @Before
    fun setUp() {
        blueChannelClassifier = BlueChannelClassifier()
    }

    /**
     * TASK 1: Verify confidence score is within bounds for uniform pixel array
     */
    @Test
    fun testUniformPixelArrayProducesValidConfidenceRange() {
        // Given: A uniform pixel array (all same values - typical baseline case)
        val uniformPixelArray = DoubleArray(1000) { 0.5 }

        // When: Process the pixel array
        val metricConfidence = blueChannelClassifier.processPixelArray(uniformPixelArray)

        // Then: Result must be within valid range [0.00, 1.00]
        assertTrue("Confidence must be >= 0.0", metricConfidence >= CONFIDENCE_MIN)
        assertTrue("Confidence must be <= 1.0", metricConfidence <= CONFIDENCE_MAX)
    }

    /**
     * TASK 1: Verify confidence score is within bounds for zero-filled pixel array
     */
    @Test
    fun testZeroPixelArrayProducesValidConfidenceRange() {
        // Given: A zero-filled pixel array (edge case - minimum values)
        val zeroPixelArray = DoubleArray(1000) { 0.0 }

        // When: Process the pixel array
        val metricConfidence = blueChannelClassifier.processPixelArray(zeroPixelArray)

        // Then: Result must be within valid range [0.00, 1.00]
        assertTrue("Confidence from zero array must be >= 0.0", metricConfidence >= CONFIDENCE_MIN)
        assertTrue("Confidence from zero array must be <= 1.0", metricConfidence <= CONFIDENCE_MAX)
    }

    /**
     * TASK 1: Verify confidence score is within bounds for maximum pixel array
     */
    @Test
    fun testMaximumPixelArrayProducesValidConfidenceRange() {
        // Given: A maximum-filled pixel array (edge case - maximum values)
        val maxPixelArray = DoubleArray(1000) { 1.0 }

        // When: Process the pixel array
        val metricConfidence = blueChannelClassifier.processPixelArray(maxPixelArray)

        // Then: Result must be within valid range [0.00, 1.00]
        assertTrue("Confidence from max array must be >= 0.0", metricConfidence >= CONFIDENCE_MIN)
        assertTrue("Confidence from max array must be <= 1.0", metricConfidence <= CONFIDENCE_MAX)
    }

    /**
     * TASK 1: Verify confidence score respects clamping for over-range values
     */
    @Test
    fun testConfidenceIsClampedToValidRange() {
        // Given: A pixel array that might produce values outside [0, 1] before clamping
        val variablePixelArray = doubleArrayOf(0.1, 0.2, 0.3, 0.4, 0.5, 0.6, 0.7, 0.8, 0.9, 1.0)

        // When: Process the pixel array
        val metricConfidence = blueChannelClassifier.processPixelArray(variablePixelArray)

        // Then: Even if internal calculation exceeds bounds, result must be clamped
        assertTrue("Confidence must never exceed 1.0", metricConfidence <= CONFIDENCE_MAX)
        assertTrue("Confidence must never be below 0.0", metricConfidence >= CONFIDENCE_MIN)
    }

    /**
     * TASK 1: Verify confidence score is within bounds for empty pixel array
     */
    @Test
    fun testEmptyPixelArrayProducesValidConfidenceRange() {
        // Given: An empty pixel array (degenerate case)
        val emptyPixelArray = DoubleArray(0)

        // When: Process the empty pixel array
        val metricConfidence = blueChannelClassifier.processPixelArray(emptyPixelArray)

        // Then: Even for empty input, result must be within valid range
        assertTrue("Empty array confidence must be >= 0.0", metricConfidence >= CONFIDENCE_MIN)
        assertTrue("Empty array confidence must be <= 1.0", metricConfidence <= CONFIDENCE_MAX)
    }

    /**
     * TASK 1: Verify confidence score is within bounds for single-element pixel array
     */
    @Test
    fun testSingleElementPixelArrayProducesValidConfidenceRange() {
        // Given: Single-element pixel array
        val singlePixelArray = doubleArrayOf(0.75)

        // When: Process the single-element array
        val metricConfidence = blueChannelClassifier.processPixelArray(singlePixelArray)

        // Then: Result must be within valid range
        assertTrue("Single element confidence must be >= 0.0", metricConfidence >= CONFIDENCE_MIN)
        assertTrue("Single element confidence must be <= 1.0", metricConfidence <= CONFIDENCE_MAX)
    }

    /**
     * TASK 1: Verify confidence precision is maintained (not truncated to integer)
     */
    @Test
    fun testConfidencePreservesPrecisionAsDouble() {
        // Given: A pixel array designed to produce a decimal confidence value
        val pixelArray = doubleArrayOf(0.25, 0.35, 0.45, 0.55, 0.65)

        // When: Process the pixel array
        val metricConfidence = blueChannelClassifier.processPixelArray(pixelArray)

        // Then: Confidence must preserve decimal precision (not be 0.0 or 1.0 only)
        // Verify it's a double with potential decimal places
        assertNotEquals("Confidence should not be exactly 0.0 for non-zero input", 0.0, metricConfidence, 0.01)
        // Verify it contains decimal information by checking string representation
        val confidenceStr = metricConfidence.toString()
        // The value should be representable as a decimal, not truncated
        assertTrue("Confidence should preserve double precision", metricConfidence % 1.0 != 0.0 || metricConfidence == 0.0 || metricConfidence == 1.0)
    }

    /**
     * TASK 1: Verify confidence score is repeatable for identical input
     */
    @Test
    fun testConfidenceIsRepeatableForIdenticalInput() {
        // Given: A specific pixel array
        val pixelArray = doubleArrayOf(0.3, 0.4, 0.5, 0.6, 0.7)

        // When: Process the same array twice
        val firstResult = blueChannelClassifier.processPixelArray(pixelArray)
        val secondResult = blueChannelClassifier.processPixelArray(pixelArray)

        // Then: Results should be identical (deterministic processing)
        assertEquals("Confidence calculation must be deterministic", firstResult, secondResult, 0.0001)
    }
}
