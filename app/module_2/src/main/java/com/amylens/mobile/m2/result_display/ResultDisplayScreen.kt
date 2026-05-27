package com.amylens.mobile.m2.result_display

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
            .padding(16.dp)
            .verticalScroll(androidx.compose.foundation.rememberScrollState()),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Classification Results",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(bottom = 24.dp)
        )
        
        // Amylose class result
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Amylose Class",
                    style = MaterialTheme.typography.labelLarge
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
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    "Confidence Score",
                    style = MaterialTheme.typography.labelLarge
                )
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LinearProgressIndicator(
                        progress = { confidenceScore.toFloat() },
                        modifier = Modifier
                            .weight(1f)
                            .height(16.dp),
                        color = if (isLowConfidence) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Text(
                        "$confidencePercent%",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
                
                // Low confidence warning
                if (isLowConfidence) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            "⚠ Low confidence. Consider retaking.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }
        }
        
        // Variety and grain count
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    "Variety: $variety",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (grainCount > 0) {
                    Text(
                        "Grains Detected: $grainCount",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 8.dp)
                    )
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
                    .height(48.dp)
            ) {
                Text("Retake")
            }
            
            Button(
                onClick = onSubmit,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text("Submit")
            }
        }
    }
}
