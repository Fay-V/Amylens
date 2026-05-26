package com.amylens.mobile.m1.validation

data class ValidationResult(
    val confidence: Double,
    val errors: List<String>
)

object ImageValidator {

    private const val DARK_THRESHOLD = 50
    private const val BRIGHT_THRESHOLD = 200
    private const val BLUR_VARIANCE_THRESHOLD = 100.0

    fun validate(pixels: IntArray, width: Int, height: Int): ValidationResult {
        val errors = mutableListOf<String>()

        val brightnessValues = pixels.map {
            val r = (it shr 16) and 0xFF
            val g = (it shr 8) and 0xFF
            val b = it and 0xFF
            (r + g + b) / 3.0
        }

        val avgBrightness = brightnessValues.average()

        if (avgBrightness < DARK_THRESHOLD) errors.add("TOO_DARK")
        if (avgBrightness > BRIGHT_THRESHOLD) errors.add("TOO_BRIGHT")

        val mean = brightnessValues.average()
        val variance = brightnessValues.map { (it - mean) * (it - mean) }.average()

        if (variance < BLUR_VARIANCE_THRESHOLD) errors.add("BLURRY")

        val confidence = if (errors.isEmpty()) 1.0 else 0.0

        return ValidationResult(
            confidence = confidence,
            errors = errors
        )
    }
}