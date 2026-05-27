package com.amylens.mobile.m2.classification

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * ResultScreen - Show classification results with confidence score
 * Matches visual specification 2.3 for Result Display
 */
@Composable
fun ResultScreen(
    amyloseClass: String,
    confidenceScore: Double,  // 0.0 to 1.0
    variety: String,
    grainCount: Int = 0,
    onRetake: () -> Unit,
    onSubmit: () -> Unit
) {
    val confidencePercent = (confidenceScore * 100).toInt()
    val isLowConfidence = confidencePercent < 85
    val barColor = if (isLowConfidence) Color(0xFFFFC107) else Color(0xFF2196F3)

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
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        "Results",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 20.dp)
                    )

                    // Amylose Class Card
                    ResultDataCard(label = "Amylose class", value = amyloseClass)

                    Spacer(Modifier.height(12.dp))

                    // Confidence Score Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFF333333))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Confidence score",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.Gray
                            )
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "$confidencePercent",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "/100",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.Gray,
                                    modifier = Modifier.padding(bottom = 4.dp, start = 2.dp)
                                )
                            }
                            
                            Spacer(Modifier.height(8.dp))
                            
                            LinearProgressIndicator(
                                progress = { confidenceScore.toFloat() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp),
                                color = barColor,
                                trackColor = Color(0xFF333333),
                                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                            )

                            if (isLowConfidence) {
                                Text(
                                    "Below 85 — will be flagged for server review",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFFC107).copy(alpha = 0.8f),
                                    modifier = Modifier.padding(top = 8.dp),
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Variety Card
                    ResultDataCard(label = "Variety", value = variety)

                    Spacer(Modifier.height(12.dp))

                    // Grain Count Card
                    ResultDataCard(label = "Grain count", value = "$grainCount")

                    Spacer(Modifier.weight(1f))
                    Spacer(Modifier.height(32.dp))

                    // Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Button(
                            onClick = onRetake,
                            modifier = Modifier.weight(1f).height(64.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF444444),
                                contentColor = Color.White
                            )
                        ) {
                            Text("Retake", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }

                        Button(
                            onClick = onSubmit,
                            modifier = Modifier.weight(1f).height(64.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF444444),
                                contentColor = Color.White
                            )
                        ) {
                            Text("Submit", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                    }
                }
            }
            
            Spacer(Modifier.height(64.dp))
        }
    }
}

@Composable
fun ResultDataCard(label: String, value: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, Color(0xFF333333))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = Color.Gray
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Preview
@Composable
fun ResultScreenNormalPreview() {
    MaterialTheme {
        ResultScreen(
            amyloseClass = "Medium",
            confidenceScore = 0.91,
            variety = "NSIC Rc 222",
            grainCount = 48,
            onRetake = {},
            onSubmit = {}
        )
    }
}

@Preview
@Composable
fun ResultScreenFlaggedPreview() {
    MaterialTheme {
        ResultScreen(
            amyloseClass = "Waxy",
            confidenceScore = 0.72,
            variety = "NSIC Rc 160",
            grainCount = 31,
            onRetake = {},
            onSubmit = {}
        )
    }
}
