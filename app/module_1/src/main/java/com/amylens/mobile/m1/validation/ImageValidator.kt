package com.amylens.mobile.m1.validation

import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfDouble
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc

data class ValidationResult(
    val confidence: Double,
    val errors: List<String>
)

object ImageValidator {

    // Brightness thresholds (0–255 mean pixel value)
    private const val DARK_THRESHOLD   = 50.0
    private const val BRIGHT_THRESHOLD = 200.0

    // Laplacian variance below this indicates blur
    private const val BLUR_LAPLACIAN_VARIANCE_THRESHOLD = 100.0

    // Std-dev below this on the gray channel means a flat, grain-free surface
    private const val GRAIN_STDDEV_THRESHOLD = 15.0

    /**
     * Validates an ARGB pixel array using OpenCV matrix operations.
     *
     * Error codes (in precedence order):
     *   TOO_DARK    – mean brightness below [DARK_THRESHOLD]
     *   TOO_BRIGHT  – mean brightness above [BRIGHT_THRESHOLD]
     *   BLURRY      – Laplacian variance below [BLUR_LAPLACIAN_VARIANCE_THRESHOLD]
     *   NO_GRAINS   – grayscale std-dev below [GRAIN_STDDEV_THRESHOLD]
     *
     * @return [ValidationResult] with confidence 1.0 when all checks pass, 0.0 on any failure.
     */
    fun validate(pixels: IntArray, width: Int, height: Int): ValidationResult {
        val errors = mutableListOf<String>()

        val grayMat = buildGrayMat(pixels, width, height)

        // ── Brightness check ─────────────────────────────────────────────────
        val meanVal    = MatOfDouble()
        val stdDevVal  = MatOfDouble()
        Core.meanStdDev(grayMat, meanVal, stdDevVal)

        val avgBrightness = meanVal.toArray()[0]
        val stdDev        = stdDevVal.toArray()[0]

        if (avgBrightness < DARK_THRESHOLD)   errors.add("TOO_DARK")
        if (avgBrightness > BRIGHT_THRESHOLD) errors.add("TOO_BRIGHT")

        // ── Blur check via Laplacian variance ────────────────────────────────
        val laplacianMat    = Mat()
        val laplacianMean   = MatOfDouble()
        val laplacianStdDev = MatOfDouble()

        Imgproc.Laplacian(grayMat, laplacianMat, CvType.CV_64F)
        Core.meanStdDev(laplacianMat, laplacianMean, laplacianStdDev)

        val laplacianVariance = laplacianStdDev.toArray()[0].let { it * it }
        if (laplacianVariance < BLUR_LAPLACIAN_VARIANCE_THRESHOLD) errors.add("BLURRY")

        // ── Grain presence check ─────────────────────────────────────────────
        // Only meaningful when image is not already flagged as flat by blur check.
        // A grain-free surface has near-zero std-dev across the entire channel.
        if (stdDev < GRAIN_STDDEV_THRESHOLD) errors.add("NO_GRAINS")

        // ── Release native resources ─────────────────────────────────────────
        grayMat.release()
        laplacianMat.release()

        // Confidence: 1.0 on perfect pass, 0.0 on any single failure (spec §MOB-004)
        val confidence = if (errors.isEmpty()) 1.0 else 0.0

        return ValidationResult(confidence = confidence, errors = errors)
    }

    /**
     * Converts an ARGB [IntArray] into an OpenCV single-channel (grayscale) [Mat]
     * using the standard luminance formula: Y = 0.299R + 0.587G + 0.114B.
     */
    private fun buildGrayMat(pixels: IntArray, width: Int, height: Int): Mat {
        val gray = Mat(height, width, CvType.CV_8UC1)
        val row  = ByteArray(width)

        for (y in 0 until height) {
            for (x in 0 until width) {
                val argb = pixels[y * width + x]
                val r    = (argb shr 16) and 0xFF
                val g    = (argb shr 8)  and 0xFF
                val b    =  argb         and 0xFF
                row[x]   = (0.299 * r + 0.587 * g + 0.114 * b).toInt().coerceIn(0, 255).toByte()
            }
            gray.put(y, 0, row)
        }

        return gray
    }
}