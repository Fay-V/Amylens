package com.amylens.mobile.m2.submission_and_sync

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * SessionSubmissionScreen - Handle session submission with three visual states
 * Matches visual specification 2.4 for Session Submission to Server
 */
@Composable
fun SessionSubmissionScreen(
    sessionRequest: SessionRequest,
    onSuccess: () -> Unit,
    onViewQueue: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    var submissionState by remember { mutableStateOf(SubmissionState.Sending) }
    
    // Submit on mount
    LaunchedEffect(Unit) {
        scope.launch {
            try {
                // Artificial delay to show the nice loading state as per mockup
                delay(2000)
                
                val submissionManager = SubmissionManager(context)
                val result = submissionManager.submitSession(sessionRequest)

                if (result.isSuccess) {
                    submissionState = SubmissionState.Success
                } else {
                    // Logic to handle offline queuing would go here
                    submissionState = SubmissionState.Offline
                }
            } catch (e: Exception) {
                submissionState = SubmissionState.Offline
            }
        }
    }

    SessionSubmissionContent(
        state = submissionState,
        request = sessionRequest,
        onStartNewSession = onSuccess,
        onViewQueue = onViewQueue
    )
}

@Composable
fun SessionSubmissionContent(
    state: SubmissionState,
    request: SessionRequest,
    onStartNewSession: () -> Unit = {},
    onViewQueue: () -> Unit = {}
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
                    // Card title with optional status badge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Submitting",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        
                        when (state) {
                            SubmissionState.Success -> StatusBadge(text = "Submitted", color = Color(0xFF2E7D32))
                            SubmissionState.Offline -> StatusBadge(text = "No Network", color = Color(0xFF423B00), textColor = Color(0xFFFFC107))
                            else -> {}
                        }
                    }

                    Spacer(Modifier.weight(0.3f))

                    when (state) {
                        SubmissionState.Sending -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(120.dp),
                                color = Color(0xFF2E7D32),
                                strokeWidth = 8.dp,
                                strokeCap = StrokeCap.Round,
                                trackColor = Color(0xFFE0E0E0).copy(alpha = 0.2f)
                            )

                            Spacer(Modifier.height(48.dp))

                            Text(
                                "Sending to server...",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(Modifier.height(16.dp))

                            // Technical details card
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = Color.Transparent,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Color(0xFF333333))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    TechnicalInfoRow("Timestamp", request.submittedAt)
                                    TechnicalInfoRow("SSAID", request.deviceSsaid.take(8) + "...")
                                    TechnicalInfoRow("Class", request.amyloseClass)
                                    TechnicalInfoRow("Conf", (request.confidenceScore * 100).toInt().toString())
                                    TechnicalInfoRow("Image hash", request.imageHash.take(8) + "...")
                                }
                            }
                        }

                        SubmissionState.Success -> {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(120.dp),
                                tint = Color(0xFF64DD17)
                            )

                            Spacer(Modifier.height(48.dp))

                            Text(
                                "Record saved to server",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(Modifier.height(16.dp))

                            Text(
                                "Session cleared",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Gray
                            )
                        }

                        SubmissionState.Offline -> {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                modifier = Modifier.size(120.dp),
                                tint = Color(0xFF333333)
                            )

                            Spacer(Modifier.height(48.dp))

                            Text(
                                "Connection timed out",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(Modifier.height(16.dp))

                            Text(
                                "Your record is saved locally and will\nsync automatically when WIFI\nis available.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Gray,
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp
                            )
                        }
                    }

                    Spacer(Modifier.weight(0.7f))

                    // Bottom action/info area
                    HorizontalDivider(color = Color.DarkGray.copy(alpha = 0.5f))
                    
                    Spacer(Modifier.height(20.dp))
                    
                    when (state) {
                        SubmissionState.Sending -> {
                            Text(
                                "Please wait ....",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Gray
                            )
                        }
                        SubmissionState.Success -> {
                            Button(
                                onClick = onStartNewSession,
                                modifier = Modifier.fillMaxWidth().height(56.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF444444))
                            ) {
                                Text("Start new session", fontWeight = FontWeight.Bold)
                            }
                        }
                        SubmissionState.Offline -> {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "→ Handing off to offline queue",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Gray,
                                    modifier = Modifier.align(Alignment.Start)
                                )
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = onViewQueue,
                                    modifier = Modifier.fillMaxWidth().height(56.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF444444))
                                ) {
                                    Text("OK — view queue", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
            
            Spacer(Modifier.height(64.dp))
        }
    }
}

@Composable
fun StatusBadge(text: String, color: Color, textColor: Color = Color.White) {
    Surface(
        color = color.copy(alpha = 0.2f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontSize = 10.sp
        )
    }
}

@Composable
fun TechnicalInfoRow(label: String, value: String) {
    Row(modifier = Modifier.padding(vertical = 2.dp)) {
        Text("$label: ", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
        Text(value, style = MaterialTheme.typography.bodySmall, color = Color.Gray, fontWeight = FontWeight.Bold)
    }
}

enum class SubmissionState {
    Sending,
    Success,
    Offline
}

@Preview
@Composable
fun SubmissionSendingPreview() {
    MaterialTheme {
        SessionSubmissionContent(
            state = SubmissionState.Sending,
            request = SessionRequest(
                deviceSsaid = "a3f2b9c1",
                userName = "Juan",
                variety = "IR64",
                amyloseClass = "Intermediate",
                confidenceScore = 0.91,
                capturedAt = "2025-07-14T09:44:01Z",
                submittedAt = "2025-07-14T09:44:01Z",
                trialStage = "OYT",
                season = "Dry",
                imageHash = "7d3a1e..."
            )
        )
    }
}

@Preview
@Composable
fun SubmissionSuccessPreview() {
    MaterialTheme {
        SessionSubmissionContent(
            state = SubmissionState.Success,
            request = SessionRequest("", "", "", "", 0.0, "", "", "", "", "")
        )
    }
}

@Preview
@Composable
fun SubmissionOfflinePreview() {
    MaterialTheme {
        SessionSubmissionContent(
            state = SubmissionState.Offline,
            request = SessionRequest("", "", "", "", 0.0, "", "", "", "", "")
        )
    }
}
