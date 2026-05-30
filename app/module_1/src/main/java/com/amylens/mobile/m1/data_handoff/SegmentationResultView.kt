package com.amylens.mobile.m1.data_handoff

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable

private val BgScreen    = Color(0xFF121212)
private val BgCard      = Color(0xFF1E1E1E)
private val BgChip      = Color(0xFF2C2C2C)
private val BgStatBox   = Color(0xFF2C2C2C)
private val AccentGreen = Color(0xFF4CAF50)
private val AccentRed   = Color(0xFFCF6679)
private val TextPrimary = Color(0xFFEEEEEE)
private val TextMuted   = Color(0xFF888888)

/**
 * Module 1 exit boundary view — MOB-005.
 *
 * Displays the real output of [GrainSegmentor] and exposes [onHandoffReady]
 * for the root application shell to route the [AnalysisSessionPayload] to
 * Module 2 without any direct Module 2 import.
 *
 * Status rows reflect actual [SegmentationResult] flags — nothing is hardcoded.
 *
 * @param payload         The immutable session container from the validation step.
 * @param segmentation    The real segmentation output from [GrainSegmentor.segment].
 * @param onHandoffReady  Generic callback; the app shell wires this to Module 2 entry.
 */
@Composable
fun SegmentationResultView(
    payload: AnalysisSessionPayload,
    segmentation: SegmentationResult,
    onHandoffReady: (AnalysisSessionPayload) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgScreen)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = 40.dp,
                    start = 16.dp,
                    end = 16.dp,
                    bottom = 0.dp
                ),
            shape  = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = BgCard)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text       = "Segmentation complete",
                    color      = AccentGreen,
                    fontWeight = FontWeight.SemiBold,
                    fontSize   = 16.sp
                )
                Text(
                    text     = "Grains extracted and converted to CIELAB",
                    color    = TextMuted,
                    fontSize = 13.sp
                )

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatBox(
                        label    = "Grain count",
                        value    = segmentation.grainCount.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    StatBox(
                        label    = "Color space",
                        value    = "CIELAB",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Status rows driven by real SegmentationResult flags — not hardcoded
                ResultRow(
                    label  = "Segmentation conversion",
                    passed = segmentation.conversionSuccess
                )
                ResultRow(
                    label  = "Color mapping",
                    passed = segmentation.colorMappingSuccess
                )

                Spacer(Modifier.height(4.dp))

                // The payload is already validated by AnalysisSessionPayload.init — no
                // try/catch needed here. IllegalArgumentException cannot be thrown by
                // onHandoffReady; it would only have been thrown at payload construction time.
                Button(
                    onClick  = { onHandoffReady(payload) },
                    modifier = Modifier.fillMaxWidth(),
                    shape    = RoundedCornerShape(8.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = AccentGreen)
                ) {
                    Text("Proceed to classification", color = Color.Black)
                }
            }
        }
    }
}

@Composable
private fun StatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(BgStatBox, RoundedCornerShape(8.dp))
            .padding(12.dp)
    ) {
        Text(text = label, color = TextMuted, fontSize = 11.sp)
        Spacer(Modifier.height(4.dp))
        Text(text = value, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 20.sp)
    }
}

@Composable
private fun ResultRow(label: String, passed: Boolean) {
    Row(
        modifier              = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Text(text = label, color = TextMuted, fontSize = 13.sp)
        Box(
            modifier = Modifier
                .background(BgChip, RoundedCornerShape(4.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text       = if (passed) "Pass" else "Fail",
                color      = if (passed) AccentGreen else AccentRed,
                fontSize   = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// ── Previews ──────────────────────────────────────────────────────────────────

private val previewPayload = AnalysisSessionPayload(
    sessionId            = "session-001",
    rawImageWidth        = 1280,
    rawImageHeight       = 960,
    processedPixelArray  = IntArray(24),
    calculatedConfidence = 0.95
)

@Preview(showBackground = true, backgroundColor = 0xFF121212, name = "Segmentation – Pass", showSystemUi = true, device = Devices.PIXEL_5)
@Composable
private fun PreviewPass() {
    SegmentationResultView(
        payload      = previewPayload,
        segmentation = SegmentationResult(
            grainCount          = 42,
            labPixelArray       = FloatArray(24 * 3) { 128f },
            conversionSuccess   = true,
            colorMappingSuccess = true
        ),
        onHandoffReady = {}
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF121212, name = "Segmentation – Conversion failed", showSystemUi = true, device = Devices.PIXEL_5)
@Composable
private fun PreviewConversionFail() {
    SegmentationResultView(
        payload      = previewPayload,
        segmentation = SegmentationResult(
            grainCount          = 0,
            labPixelArray       = FloatArray(0),
            conversionSuccess   = false,
            colorMappingSuccess = false
        ),
        onHandoffReady = {}
    )
}