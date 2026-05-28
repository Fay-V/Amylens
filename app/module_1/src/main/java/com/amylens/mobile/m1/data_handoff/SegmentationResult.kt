package com.amylens.mobile.m1.data_handoff

/**
 * Output of [GrainSegmentor.segment].
 *
 * @param grainCount          Number of distinct grain regions detected via connected components.
 * @param labPixelArray       Flat CIELAB values: [L₀, a₀, b₀, L₁, a₁, b₁, …], length = width × height × 3.
 * @param conversionSuccess   True when the RGB → CIELAB conversion completed without error.
 * @param colorMappingSuccess True when every pixel was successfully mapped into the LAB range.
 */
data class SegmentationResult(
    val grainCount: Int,
    val labPixelArray: FloatArray,
    val conversionSuccess: Boolean,
    val colorMappingSuccess: Boolean
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SegmentationResult) return false
        return grainCount          == other.grainCount
            && conversionSuccess   == other.conversionSuccess
            && colorMappingSuccess == other.colorMappingSuccess
            && labPixelArray contentEquals other.labPixelArray
    }

    override fun hashCode(): Int {
        var result = grainCount
        result = 31 * result + labPixelArray.contentHashCode()
        result = 31 * result + conversionSuccess.hashCode()
        result = 31 * result + colorMappingSuccess.hashCode()
        return result
    }
}
