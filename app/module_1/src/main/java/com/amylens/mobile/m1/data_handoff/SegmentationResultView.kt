package com.amylens.mobile.m1.data_handoff

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Displays segmentation results and fires [onHandoffReady] when the user confirms.
 * Does NOT route directly to Module 2 — caller owns navigation.
 */
@Composable
fun SegmentationResultView(
    payload: AnalysisSessionPayload,
    onHandoffReady: (AnalysisSessionPayload) -> Unit
) {
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text  = "Segmentation Results",
            style = MaterialTheme.typography.headlineSmall
        )

        ResultRow(label = "Session ID",  value = payload.sessionId)
        ResultRow(label = "Dimensions",  value = "${payload.rawImageWidth} × ${payload.rawImageHeight}")
        ResultRow(label = "Pixels",      value = "${payload.processedPixelArray.size} px")
        ResultRow(label = "Confidence",  value = "%.2f%%".format(payload.calculatedConfidence * 100))

        errorMessage?.let { msg ->
            Text(
                text  = msg,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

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
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Confirm & Hand Off")
        }
    }
}

@Composable
private fun ResultRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}

/**
 * Companion-style object so tests can invoke validation logic directly
 * without spinning up the Compose runtime.
 */
object SegmentationResultView {
    /**
     * Validates [payload] and returns it unchanged if valid.
     * @throws IllegalArgumentException if [AnalysisSessionPayload.calculatedConfidence]
     *         is outside the range 0.00–1.00.
     */
    fun validateAndBuildPayload(payload: AnalysisSessionPayload): AnalysisSessionPayload {
        require(payload.calculatedConfidence in 0.0..1.0) {
            "calculatedConfidence must be in range 0.00–1.00, got ${payload.calculatedConfidence}"
        }
        return payload
    }
}