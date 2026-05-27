package com.amylens.mobile.m2.classification_loading

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.amylens.mobile.m2.BlueChannelClassifier
import kotlinx.coroutines.launch

/**
 * ClassificationLoadingScreen - Shows progress while BlueChannelClassifier runs
 * MOB-007: Blue-Channel (b^*) Extraction & Non-AI Iterative Aggregation
 * 
 * Displays a spinner and status while the ML classification model processes
 * the segmented rice grain image.
 */
@Composable
fun ClassificationLoadingScreen(
    pixelArray: DoubleArray = DoubleArray(0),
    onClassificationComplete: (confidence: Double, amyloseClass: String) -> Unit,
    onError: (errorMessage: String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    // Run classification on mount
    LaunchedEffect(Unit) {
        scope.launch {
            try {
                val classifier = BlueChannelClassifier()
                val confidenceScore = classifier.processPixelArray(pixelArray)
                
                // Map confidence score to amylose class
                val amyloseClass = mapConfidenceToAmyloseClass(confidenceScore)
                
                onClassificationComplete(confidenceScore, amyloseClass)
            } catch (e: Exception) {
                val error = e.message ?: "Classification failed"
                errorMessage = error
                onError(error)
            }
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        if (errorMessage != null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    "Classification Error",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.error
                )
                Text(
                    errorMessage!!,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(64.dp)
                )
                Text(
                    "Analyzing Rice Sample...",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(top = 24.dp)
                )
            }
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
