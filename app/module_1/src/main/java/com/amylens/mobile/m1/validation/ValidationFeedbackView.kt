package com.amylens.mobile.m1.validation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val BgScreen    = Color(0xFF121212)
private val BgCard      = Color(0xFF1E1E1E)
private val BgChip      = Color(0xFF2C2C2C)
private val AccentGreen = Color(0xFF4CAF50)
private val AccentRed   = Color(0xFFCF6679)
private val TextPrimary = Color(0xFFEEEEEE)
private val TextMuted   = Color(0xFF888888)

/**
 * Renders a card summarising image quality checks.
 *
 * Metric rows reflect the ordered error codes emitted by [ImageValidator]:
 *   TOO_DARK, TOO_BRIGHT → Brightness fail
 *   BLURRY               → Sharpness fail   (Grain check skipped when image is blurry)
 *   NO_GRAINS            → Grain fail        (only reachable after Brightness + Sharpness pass)
 */
@Composable
fun ValidationFeedbackView(
    errors: List<String>,
    onProceed: () -> Unit = {},
    onRetry: () -> Unit = {}
) {
    val accepted        = errors.isEmpty()
    val rejectionReason = errors.toRejectionReason()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgScreen)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape  = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = BgCard)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text       = if (accepted) "Image accepted" else "Image rejected",
                    color      = if (accepted) AccentGreen else AccentRed,
                    fontWeight = FontWeight.SemiBold,
                    fontSize   = 16.sp
                )
                if (accepted) {
                    Text(text = "Image passes all quality checks.", color = TextMuted, fontSize = 13.sp)
                } else {
                    Text(text = "Reason: $rejectionReason", color = TextMuted, fontSize = 13.sp)
                }

                Spacer(Modifier.height(4.dp))

                val brightnessError = errors.contains("TOO_DARK") || errors.contains("TOO_BRIGHT")
                val blurryError     = errors.contains("BLURRY")

                MetricRow(
                    label  = "Brightness",
                    status = if (brightnessError) MetricStatus.FAIL else MetricStatus.PASS
                )
                MetricRow(
                    label  = "Sharpness",
                    status = when {
                        blurryError     -> MetricStatus.FAIL
                        // Brightness failure means sharpness was never reached
                        brightnessError -> MetricStatus.SKIPPED
                        else            -> MetricStatus.PASS
                    }
                )
                MetricRow(
                    label  = "Grain presence",
                    status = when {
                        errors.contains("NO_GRAINS")          -> MetricStatus.FAIL
                        // Upstream failure means grain check was never reached
                        brightnessError || blurryError        -> MetricStatus.SKIPPED
                        else                                  -> MetricStatus.PASS
                    }
                )

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick  = if (accepted) onProceed else onRetry,
                    modifier = Modifier.fillMaxWidth(),
                    shape    = RoundedCornerShape(8.dp),
                    colors   = ButtonDefaults.buttonColors(
                        containerColor = if (accepted) AccentGreen else BgChip
                    )
                ) {
                    Text(
                        text  = if (accepted) "Proceed to classification" else "Try another image",
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

private enum class MetricStatus { PASS, FAIL, SKIPPED }

@Composable
private fun MetricRow(label: String, status: MetricStatus) {
    Row(
        modifier            = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment   = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Text(text = label, color = TextMuted, fontSize = 13.sp)
        StatusChip(status)
    }
}

@Composable
private fun StatusChip(status: MetricStatus) {
    val (text, color) = when (status) {
        MetricStatus.PASS    -> "Pass"    to AccentGreen
        MetricStatus.FAIL    -> "Fail"    to AccentRed
        MetricStatus.SKIPPED -> "Skipped" to TextMuted
    }
    Box(
        modifier = Modifier
            .background(BgChip, RoundedCornerShape(4.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text = text, color = color, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

private fun List<String>.toRejectionReason(): String = when {
    contains("TOO_DARK")   -> "TOO_DARK – image is underexposed"
    contains("TOO_BRIGHT") -> "TOO_BRIGHT – image is overexposed"
    contains("BLURRY")     -> "BLURRY – image is out of focus"
    contains("NO_GRAINS")  -> "NO_GRAINS – no grains detected"
    else                   -> "Unknown validation failure"
}

// ── Previews ──────────────────────────────────────────────────────────────────

@Preview(showBackground = true, backgroundColor = 0xFF121212, name = "Accepted", showSystemUi = true, device = Devices.PIXEL_5)
@Composable
private fun PreviewAccepted() { ValidationFeedbackView(errors = emptyList()) }

@Preview(showBackground = true, backgroundColor = 0xFF121212, name = "Rejected – Too Dark", showSystemUi = true, device = Devices.PIXEL_5)
@Composable
private fun PreviewTooDark() { ValidationFeedbackView(errors = listOf("TOO_DARK")) }

@Preview(showBackground = true, backgroundColor = 0xFF121212, name = "Rejected – Too Bright", showSystemUi = true, device = Devices.PIXEL_5)
@Composable
private fun PreviewTooBright() { ValidationFeedbackView(errors = listOf("TOO_BRIGHT")) }

@Preview(showBackground = true, backgroundColor = 0xFF121212, name = "Rejected – Blurry", showSystemUi = true, device = Devices.PIXEL_5)
@Composable
private fun PreviewBlurry() { ValidationFeedbackView(errors = listOf("BLURRY")) }

@Preview(showBackground = true, backgroundColor = 0xFF121212, name = "Rejected – No Grains", showSystemUi = true, device = Devices.PIXEL_5)
@Composable
private fun PreviewNoGrains() { ValidationFeedbackView(errors = listOf("NO_GRAINS")) }