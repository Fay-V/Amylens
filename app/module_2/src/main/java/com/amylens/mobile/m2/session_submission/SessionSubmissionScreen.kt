package com.amylens.mobile.m2.session_submission

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.content.Context
import com.amylens.mobile.m1.qr_and_device_setup.ServerConfigRepository
import com.amylens.mobile.m2.data_submission.SessionRequest
import com.amylens.mobile.m2.data_submission.SubmissionManager
import kotlinx.coroutines.launch
import java.time.Instant

/**
 * SessionSubmissionScreen - Handle session submission with three states
 * 
 * States:
 * - Sending: Shows spinner while POST /api/sessions is in flight
 * - Success: Shows checkmark and confirms submission was accepted
 * - Failed: Shows error message with retry option
 */
@Composable
fun SessionSubmissionScreen(
    sessionRequest: SessionRequest,
    onSuccess: () -> Unit,
    onRetry: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    var submissionState by remember { mutableStateOf<SubmissionState>(SubmissionState.Sending) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    // Submit on mount
    LaunchedEffect(Unit) {
        scope.launch {
            try {
                val submissionManager = SubmissionManager(context)
                val result = submissionManager.submitSession(sessionRequest)
                
                result.onSuccess { response ->
                    submissionState = SubmissionState.Success
                    // Auto-advance after 2 seconds
                    kotlinx.coroutines.delay(2000)
                    onSuccess()
                }
                result.onFailure { error ->
                    errorMessage = error.message ?: "Submission failed"
                    submissionState = SubmissionState.Failed
                }
            } catch (e: Exception) {
                errorMessage = e.message ?: "Unexpected error"
                submissionState = SubmissionState.Failed
            }
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        when (submissionState) {
            SubmissionState.Sending -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(64.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "Submitting Session...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White,
                        modifier = Modifier.padding(top = 24.dp)
                    )
                }
            }
            
            SubmissionState.Success -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "✓",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "Session Submitted",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                    Text(
                        "Your results have been sent to the backend.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.LightGray,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
            
            SubmissionState.Failed -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "✗",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        "Submission Failed",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                    Text(
                        errorMessage ?: "Unknown error occurred",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFFF8A8A),
                        modifier = Modifier.padding(top = 8.dp, start = 16.dp, end = 16.dp)
                    )
                    
                    Button(
                        onClick = onRetry,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp)
                            .height(56.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text("Retry", color = Color.White)
                    }
                }
            }
        }
    }
}

enum class SubmissionState {
    Sending,
    Success,
    Failed
}

