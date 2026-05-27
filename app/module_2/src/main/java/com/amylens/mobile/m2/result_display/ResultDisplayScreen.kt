package com.amylens.mobile.m2.result_display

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
import androidx.compose.ui.unit.dp

/**
 * ResultDisplayScreen - Show classification results with confidence score
 * 
 * Displays:
 * - Amylose classification (Waxy, Low, Intermediate, High)
 * - Confidence score as progress bar
 * - Warning flag if confidence < 85%
 * - Grain count estimate
 * - Variety name
 * - Retake button (back to camera_capture)
 * - Submit button (to session submission)
 */
@Composable
fun ResultDisplayScreen(
    amyloseClass: String,
    confidenceScore: Double,  // 0.0 to 1.0
    variety: String,
    grainCount: Int = 0,
    onRetake: () -> Unit,
    onSubmit: () -> Unit
) {
    val confidencePercent = (confidenceScore * 100).toInt()
    val isLowConfidence = confidenceScore < 0.85
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.Top
    ) {
        // Header
        Text(
            "Classification Results",
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
            modifier = Modifier.padding(bottom = 24.dp)
        )
        
        // Amylose class result card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            color = Color(0xFF222222),
            shape = RoundedCornerShape(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Amylose Class",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.LightGray
                )
                Text(
                    amyloseClass,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
        
        // Confidence score with progress bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            color = Color(0xFF222222),
            shape = RoundedCornerShape(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    "Confidence Score",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.LightGray
                )
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { confidenceScore.toFloat() },
                        modifier = Modifier
                            .weight(1f)
                            .height(12.dp),
                        color = if (isLowConfidence) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        trackColor = Color(0xFF444444)
                    )
                    Text(
                        "$confidencePercent%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.width(40.dp)
                    )
                }
                
                // Low confidence warning
                if (isLowConfidence) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        color = Color(0xFF332222),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            "⚠ Low confidence (${confidencePercent}%). Consider retaking.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFF8A8A),
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }
        }
        
        // Variety and grain count card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            color = Color(0xFF222222),
            shape = RoundedCornerShape(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Variety",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.LightGray
                        )
                        Text(
                            variety,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    
                    if (grainCount > 0) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                "Grains Detected",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.LightGray
                            )
                            Text(
                                "$grainCount",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.weight(1f))
        
        // Buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onRetake,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Color.White
                ),
                border = BorderStroke(
                    1.dp,
                    Color.Gray
                )
            ) {
                Text("Retake")
            }
            
            Button(
                onClick = onSubmit,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text("Submit", color = Color.White)
            }
        }
    }
}
