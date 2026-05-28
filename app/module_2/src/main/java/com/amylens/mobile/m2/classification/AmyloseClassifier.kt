package com.amylens.mobile.m2.classification

/**
 * AmyloseClassifier — b* mean intensity scorer
 * MOB-007: Blue-Channel (b^*) Extraction & Non-AI Iterative Aggregation
 *
 * ## Scientific basis
 * Iodine (I₂/KI) staining produces a colour response that is directly proportional
 * to amylose chain length. The b* axis of CIELAB is the blue↔yellow axis:
 *
 *   Low amylose  (Waxy,  ~0 %)  → deep blue-purple stain  → low b*
 *   High amylose (~25 %+)       → pale brown/unstained     → high b*
 *
 * In OpenCV CV_32F LAB, b* is scaled to [0, 255] with 128 as neutral.
 * Dividing by 255 maps it to [0, 1].
 *
 * The confidence score is therefore: mean(b*) / 255
 *
 *   Score near 0.0 → very blue stain  → Waxy
 *   Score near 1.0 → unstained/yellow → High amylose
 *
 * ## Calibration note
 * The class boundary thresholds in [mapConfidenceToAmyloseClass] (0.25 / 0.50 / 0.75)
 * are placeholder values. They should be replaced with boundaries derived from b*
 * measurements on PhilRice certified reference varieties (e.g. NSIC Rc222 for Waxy,
 * IR64 for Low, PSB Rc18 for Intermediate, IR65 for High) once reference images are
 * available.
 *
 * ## Robustness steps
 * 1. Background suppression — pixels with b* ≤ [B_STAR_BACKGROUND_THRESHOLD] (normalised)
 *    are white paper/background and are excluded from the mean so they don't dilute the
 *    grain signal. Background paper has b* ≈ 128 (neutral) to slightly above; stained
 *    grains sit well below that, so a threshold just above neutral filters paper out.
 * 2. Outlier trimming — the top and bottom [TRIM_FRACTION] of sorted b* values are
 *    discarded before computing the mean, reducing the effect of specular highlights
 *    and image-edge artefacts on printed reference sheets.
 * 3. The result is clamped to [0.0, 1.0] as required by the MetricConfidence contract.
 */
class AmyloseClassifier {

    companion object {
        private const val CONFIDENCE_MIN = 0.0
        private const val CONFIDENCE_MAX = 1.0

        // Normalised b* threshold above which a pixel is treated as background (white paper).
        // 128/255 ≈ 0.502 is the neutral point; paper sits at or above this value.
        // Using 0.52 gives a small margin so near-neutral grain pixels are kept.
        private const val B_STAR_BACKGROUND_THRESHOLD = 0.52

        // Fraction of the sorted b* distribution to trim from each tail (0.05 = 5%).
        // Removes the brightest highlights and darkest shadows before computing the mean.
        private const val TRIM_FRACTION = 0.05
    }

    /**
     * Compute a MetricConfidence score from a normalised b* pixel array.
     *
     * @param pixelArray b* channel values, each in [0.0, 1.0], extracted from the
     *                   CIELAB FloatArray produced by GrainSegmentor (b* / 255.0).
     * @return MetricConfidence in [0.00, 1.00]. Higher = more yellow = higher amylose.
     */
    fun processPixelArray(pixelArray: DoubleArray): Double {
        if (pixelArray.isEmpty()) {
            // No data — return neutral so the result is not misclassified in either direction.
            return 0.5
        }

        // Step 1 — suppress background pixels (white paper, b* ≈ neutral or above)
        val grainPixels = pixelArray.filter { it < B_STAR_BACKGROUND_THRESHOLD }

        // If background suppression removed everything (e.g. blank white image),
        // fall back to the raw array so we don't divide by zero.
        val working = if (grainPixels.isEmpty()) pixelArray.toList() else grainPixels

        // Step 2 — trim outliers from both tails
        val trimmed = trimmedArray(working)

        // Step 3 — mean b* is the confidence score (already in [0, 1] after / 255)
        val score = trimmed.average()

        // Step 4 — clamp (should already be in range, but honours the contract)
        return score.coerceIn(CONFIDENCE_MIN, CONFIDENCE_MAX)
    }

    // ── Internal helpers ───────────────────────────────────────────────────────

    /**
     * Sort [values] and drop [TRIM_FRACTION] from each tail.
     * Returns the original list unchanged if it has fewer than 10 elements
     * (not enough to trim meaningfully).
     */
    private fun trimmedArray(values: List<Double>): List<Double> {
        if (values.size < 10) return values
        val sorted = values.sorted()
        val cutoff = (sorted.size * TRIM_FRACTION).toInt().coerceAtLeast(1)
        return sorted.subList(cutoff, sorted.size - cutoff)
    }
}