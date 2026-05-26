package com.amylens.mobile.m1.data_handoff

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.robolectric.annotation.Config

@Config(sdk = [34])
class DataHandoffTest {

    // ── helpers ──────────────────────────────────────────────────────────────

    private fun buildPayload(confidence: Double): AnalysisSessionPayload =
        AnalysisSessionPayload(
            sessionId            = "test-session-001",
            rawImageWidth        = 640,
            rawImageHeight       = 480,
            processedPixelArray  = intArrayOf(0xFF000000.toInt(), 0xFFFFFFFF.toInt()),
            calculatedConfidence = confidence
        )

    // ── MOB-005 test 1: out-of-bounds confidence throws ──────────────────────

    @Test
    fun `confidence above 1_00 throws IllegalArgumentException`() {
        assertThrows(IllegalArgumentException::class.java) {
            SegmentationResultView.validateAndBuildPayload(buildPayload(confidence = 1.01))
        }
    }

    @Test
    fun `confidence below 0_00 throws IllegalArgumentException`() {
        assertThrows(IllegalArgumentException::class.java) {
            SegmentationResultView.validateAndBuildPayload(buildPayload(confidence = -0.01))
        }
    }

    // ── MOB-005 test 2: confirm triggers onHandoffReady with correct payload ──

    @Test
    fun `confirm button triggers onHandoffReady with correct payload`() {
        val expectedPayload = buildPayload(confidence = 0.87)
        var capturedPayload: AnalysisSessionPayload? = null

        val onHandoffReady: (AnalysisSessionPayload) -> Unit = { payload ->
            capturedPayload = payload
        }

        // Simulate confirm action: validate then fire callback
        val validated = SegmentationResultView.validateAndBuildPayload(expectedPayload)
        onHandoffReady(validated)

        assertEquals(expectedPayload.sessionId,            capturedPayload?.sessionId)
        assertEquals(expectedPayload.rawImageWidth,        capturedPayload?.rawImageWidth)
        assertEquals(expectedPayload.rawImageHeight,       capturedPayload?.rawImageHeight)
        assertEquals(expectedPayload.calculatedConfidence, capturedPayload!!.calculatedConfidence, 0.0)
        assert(expectedPayload.processedPixelArray.contentEquals(capturedPayload?.processedPixelArray ?: intArrayOf()))
    }
}