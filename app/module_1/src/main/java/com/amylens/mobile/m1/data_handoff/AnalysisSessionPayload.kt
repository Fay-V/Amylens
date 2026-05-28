package com.amylens.mobile.m1.data_handoff

data class AnalysisSessionPayload(
    val sessionId: String,
    val rawImageWidth: Int,
    val rawImageHeight: Int,
    val processedPixelArray: IntArray,
    val calculatedConfidence: Double // Range: 0.00 to 1.00
) {
    init {
        require(calculatedConfidence in 0.0..1.0) {
            "calculatedConfidence must be in range 0.00–1.00, got $calculatedConfidence"
        }
    }

    // IntArray doesn't get structural equals/hashCode from data class — override explicitly
    // so payload comparisons in tests and downstream code behave correctly.
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AnalysisSessionPayload) return false
        return sessionId            == other.sessionId &&
                rawImageWidth        == other.rawImageWidth &&
                rawImageHeight       == other.rawImageHeight &&
                calculatedConfidence == other.calculatedConfidence &&
                processedPixelArray.contentEquals(other.processedPixelArray)
    }

    override fun hashCode(): Int {
        var result = sessionId.hashCode()
        result = 31 * result + rawImageWidth
        result = 31 * result + rawImageHeight
        result = 31 * result + processedPixelArray.contentHashCode()
        result = 31 * result + calculatedConfidence.hashCode()
        return result
    }
}