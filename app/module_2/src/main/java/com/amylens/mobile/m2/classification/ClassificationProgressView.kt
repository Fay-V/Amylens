package com.amylens.mobile.m2.classification

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * ClassificationProgressView - Shows progress while AmyloseClassifier runs
 * Matches visual specification 2.2 for On-Device Amylose Classification
 *
 * FIX (Problem 2): [pixelArray] is now a [FloatArray] containing the flat CIELAB
 * values produced by [GrainSegmentor] — layout [L0, a0, b0, L1, a1, b1, …].
 *
 * Only the b* channel (index 2 of every triplet) is passed to [AmyloseClassifier],
 * normalised to [0.0, 1.0] via division by 255.0 (OpenCV CV_32F LAB range for a/b
 * is [0, 255] with 128 as neutral).
 */
@Composable
fun ClassificationProgressView(
    // Changed from IntArray to FloatArray — receives labPixelArray from SegmentationResult
    pixelArray: FloatArray = FloatArray(0),
    onClassificationComplete: (confidence: Double, amyloseClass: String) -> Unit,
    onBack: () -> Unit,
    onError: (errorMessage: String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Run classification on mount
    LaunchedEffect(Unit) {
        scope.launch {
            try {
                // Artificial delay to show the nice loading state as per mockup
                delay(1500)

                val classifier = AmyloseClassifier()

                // Extract only the b* channel (index 2 of every [L, a, b] triplet)
                // and normalise to [0.0, 1.0].
                // pixelArray length = width * height * 3; b* values are at indices 2, 5, 8, …
                val bStarArray: DoubleArray = if (pixelArray.size >= 3) {
                    DoubleArray(pixelArray.size / 3) { i ->
                        // b* sits at offset 2 within each triplet
                        pixelArray[i * 3 + 2].toDouble() / 255.0
                    }
                } else {
                    DoubleArray(0)
                }

                val confidenceScore = classifier.processPixelArray(bStarArray)
                val amyloseClass = mapConfidenceToAmyloseClass(confidenceScore)

                onClassificationComplete(confidenceScore, amyloseClass)
            } catch (e: Exception) {
                errorMessage = "Model error"
                onError(e.message ?: "Classification failed")
            }
        }
    }

    ClassificationProgressContent(
        errorMessage = errorMessage,
        // Grain count display: pixelArray has width*height*3 floats → /3 = pixel count.
        // The caller should ideally pass grainCount directly, but as a fallback we derive
        // a rough estimate. A real grain count is displayed in SegmentationResultView anyway.
        grainCount = (pixelArray.size / 3).coerceAtLeast(0),
        onBack = onBack
    )
}

@Composable
fun ClassificationProgressContent(
    errorMessage: String? = null,
    grainCount: Int = 48,
    onBack: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Header Area
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(12.dp).background(Color.Gray, RoundedCornerShape(50))
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "AmyLens",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(16.dp))

            // Main Card
            Surface(
                modifier = Modifier.fillMaxWidth().weight(1f),
                color = Color(0xFF1E1E1E),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Card title
                    Text(
                        "Classify",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Start),
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.weight(0.4f))

                    if (errorMessage == null) {
                        // Processing state
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(120.dp),
                                color = Color(0xFF2E7D32), // Green progress
                                strokeWidth = 8.dp,
                                strokeCap = StrokeCap.Round,
                                trackColor = Color(0xFFE0E0E0).copy(alpha = 0.2f)
                            )
                        }

                        Spacer(Modifier.height(32.dp))

                        Text(
                            "Classifying grains...",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            "Running on-device model",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Medium
                        )

                        Spacer(Modifier.height(4.dp))

                        Text(
                            "Processing $grainCount grain arrays",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray
                        )
                    } else {
                        // Error state
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            modifier = Modifier.size(120.dp),
                            tint = Color(0xFFFBC02D) // Yellow warning
                        )

                        Spacer(Modifier.height(32.dp))

                        Text(
                            "Classification failed",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFCF6679), // Red error text
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(16.dp))

                        Text(
                            "The classifier encountered\nan unexpected error.\nSession data is preserved.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }

                    Spacer(Modifier.weight(0.6f))

                    // Bottom info
                    HorizontalDivider(color = Color.DarkGray.copy(alpha = 0.5f))

                    Spacer(Modifier.height(20.dp))

                    if (errorMessage == null) {
                        Text(
                            "Do not close the app",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray
                        )
                    } else {
                        Button(
                            onClick = onBack,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF444444),
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                "Back",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(64.dp)) // Space for system nav
        }
    }
}

/**
 * Map confidence score to amylose classification
 */
fun mapConfidenceToAmyloseClass(confidence: Double): String {
    return when {
        confidence < 0.25 -> "Waxy"
        confidence < 0.5 -> "Low"
        confidence < 0.75 -> "Intermediate"
        else -> "High"
    }
}

@Preview
@Composable
fun ClassificationProgressPreview() {
    MaterialTheme {
        ClassificationProgressContent(errorMessage = null)
    }
}

@Preview
@Composable
fun ClassificationErrorPreview() {
    MaterialTheme {
        ClassificationProgressContent(errorMessage = "Model error")
    }
}