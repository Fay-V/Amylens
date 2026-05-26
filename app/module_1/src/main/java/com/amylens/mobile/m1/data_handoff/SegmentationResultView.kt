package com.amylens.mobile.m1.data_handoff

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
private val BgStatBox   = Color(0xFF2C2C2C)
private val AccentGreen = Color(0xFF4CAF50)
private val TextPrimary = Color(0xFFEEEEEE)
private val TextMuted   = Color(0xFF888888)

@Composable
fun SegmentationResultView(
    payload: AnalysisSessionPayload,
    onHandoffReady: (AnalysisSessionPayload) -> Unit
) {
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgScreen)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = BgCard)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Segmentation complete",
                    color = AccentGreen,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                )
                Text(
                    text = "Grains extracted and converted to CIELAB",
                    color = TextMuted,
                    fontSize = 13.sp
                )

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatBox(label = "Grain count", value = payload.processedPixelArray.size.toString(), modifier = Modifier.weight(1f))
                    StatBox(label = "Color space",  value = "CIELAB", modifier = Modifier.weight(1f))
                }

                ResultRow(label = "Segmentation conversion", status = "Pass")
                ResultRow(label = "Color mapping",           status = "Pass")

                errorMessage?.let { msg ->
                    Text(text = msg, color = Color(0xFFCF6679), fontSize = 12.sp)
                }

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = {
                        try {
                            val validated = SegmentationResultView.validateAndBuildPayload(payload)
                            errorMessage = null
                            onHandoffReady(validated)
                        } catch (e: IllegalArgumentException) {
                            errorMessage = e.message ?: "Invalid payload"
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BgChip)
                ) {
                    Text("Proceed to classification", color = TextPrimary)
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
private fun ResultRow(label: String, status: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Text(text = label, color = TextMuted, fontSize = 13.sp)
        Box(
            modifier = Modifier
                .background(BgChip, RoundedCornerShape(4.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(text = status, color = AccentGreen, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

object SegmentationResultView {
    fun validateAndBuildPayload(payload: AnalysisSessionPayload): AnalysisSessionPayload {
        require(payload.calculatedConfidence in 0.0..1.0) {
            "calculatedConfidence must be in range 0.00–1.00, got ${payload.calculatedConfidence}"
        }
        return payload
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF121212, name = "Segmentation Complete", showSystemUi = true, device = Devices.PIXEL_5)
@Composable
private fun PreviewSegmentationComplete() {
    SegmentationResultView(
        payload = AnalysisSessionPayload(
            sessionId            = "session-001",
            rawImageWidth        = 1280,
            rawImageHeight       = 960,
            processedPixelArray  = IntArray(24),
            calculatedConfidence = 0.95
        ),
        onHandoffReady = {}
    )
}