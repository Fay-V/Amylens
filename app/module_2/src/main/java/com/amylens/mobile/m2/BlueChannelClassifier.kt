package com.amylens.mobile.m2.blue_channel_processing

/**
 * BlueChannelClassifier - Blue-channel (b^*) extraction and iterative aggregation
 * MOB-007: Blue-Channel (b^*) Extraction & Non-AI Iterative Aggregation
 *
 * Processes the processedPixelArray unpacked directly from Module 1's memory payload container.
 * Refines the MetricConfidence score using a localized non-AI color classification loop.
 * The calculated final value is clamped to ensure it never violates the mandatory 0.00 to 1.00
 * range contract.
 */
class BlueChannelClassifier {

    companion object {
        private const val CONFIDENCE_MIN = 0.0
        private const val CONFIDENCE_MAX = 1.0
    }

    /**
     * Process pixel array through blue-channel classification algorithm
     *
     * Takes a processedPixelArray and applies iterative color classification math
     * to compute a MetricConfidence score. The result is guaranteed to be within
     * the [0.0, 1.0] range through mandatory clamping.
     *
     * @param pixelArray Array of pixel values to process (range expected 0.0-1.0)
     * @return MetricConfidence Double value strictly bounded [0.00, 1.00]
     */
    fun processPixelArray(pixelArray: DoubleArray): Double {
        // Handle empty array edge case
        if (pixelArray.isEmpty()) {
            return 0.5  // Return neutral confidence for empty input
        }

        // Step 1: Extract blue-channel intensity
        val blueIntensity = calculateBlueChannelIntensity(pixelArray)

        // Step 2: Apply non-AI iterative aggregation
        val aggregatedValue = iterativeAggregation(pixelArray, blueIntensity)

        // Step 3: Normalize and clamp to [0.0, 1.0] range
        val metricConfidence = clampToValidRange(aggregatedValue)

        return metricConfidence
    }

    /**
     * Calculate blue-channel intensity from pixel array
     * This represents the concentration of blue color information
     *
     * @param pixelArray Input pixel values
     * @return Normalized blue-channel intensity (may exceed [0, 1] before clamping)
     */
    private fun calculateBlueChannelIntensity(pixelArray: DoubleArray): Double {
        // Calculate mean of blue channel
        val mean = pixelArray.average()

        // Calculate standard deviation
        val variance = pixelArray.map { (it - mean) * (it - mean) }.average()
        val stdDev = kotlin.math.sqrt(variance)

        // Blue-channel intensity combines mean and variance information
        // Higher variance indicates more blue color diversity
        return mean + (stdDev * 0.3)
    }

    /**
     * Apply iterative aggregation loop to refine metric confidence
     * Non-AI mathematical processing using color classification principles
     *
     * @param pixelArray Original pixel array
     * @param blueIntensity Pre-calculated blue channel intensity
     * @return Aggregated confidence value (may exceed [0, 1] bounds)
     */
    private fun iterativeAggregation(pixelArray: DoubleArray, blueIntensity: Double): Double {
        var confidence = blueIntensity

        // Iterative refinement loop - multiple passes to converge on final value
        for (iteration in 0 until 3) {
            // Calculate adaptive weight based on pixel distribution
            val adaptiveWeight = calculateAdaptiveWeight(pixelArray, confidence)

            // Update confidence with weighted adjustment
            confidence = confidence * (1.0 - adaptiveWeight) + adaptiveWeight * blueIntensity
        }

        return confidence
    }

    /**
     * Calculate adaptive weight for iterative refinement
     *
     * @param pixelArray Pixel values
     * @param currentConfidence Current confidence estimate
     * @return Weight for next iteration (between 0.0 and 1.0)
     */
    private fun calculateAdaptiveWeight(pixelArray: DoubleArray, currentConfidence: Double): Double {
        // Count how many pixels differ significantly from current confidence
        val threshold = 0.1
        val divergentPixels = pixelArray.count { kotlin.math.abs(it - currentConfidence) > threshold }

        // Weight is inversely proportional to divergence
        val divergenceRatio = divergentPixels.toDouble() / pixelArray.size.coerceAtLeast(1)
        return 0.5 - (divergenceRatio * 0.25)  // Range [0.25, 0.5]
    }

    /**
     * Clamp confidence value to mandatory [0.0, 1.0] range
     * This is a CRITICAL step - ensures the MetricConfidence contract is never violated
     *
     * @param value Raw confidence value (may be outside valid range)
     * @return Clamped confidence value in [0.0, 1.0]
     */
    private fun clampToValidRange(value: Double): Double {
        return when {
            value < CONFIDENCE_MIN -> CONFIDENCE_MIN
            value > CONFIDENCE_MAX -> CONFIDENCE_MAX
            else -> value
        }
    }
}
