package com.amylens.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.amylens.mobile.m1.NewSessionScreen
import com.amylens.mobile.m1.qr_and_device_setup.DeviceSetupScreen
import com.amylens.mobile.m1.qr_and_device_setup.ServerConfigRepository
import com.amylens.mobile.m1.validation.ValidationFeedbackView
import com.amylens.mobile.m1.data_handoff.SegmentationResultView
import com.amylens.mobile.m1.data_handoff.AnalysisSessionPayload
import com.amylens.mobile.m1.qr_and_device_setup.CameraCaptureScreen
import com.amylens.mobile.m1.validation.ValidationLoadingScreen
import com.amylens.mobile.m1.data_handoff.SegmentationLoadingScreen
import com.amylens.mobile.m2.metadata_ui.MetadataSelectionScreen
import com.amylens.mobile.m2.metadata_ui.MetadataSelectionInput
import com.amylens.mobile.m2.classification.ClassificationProgressView
import com.amylens.mobile.m2.classification.ResultScreen
import com.amylens.mobile.m2.submission_and_sync.SessionSubmissionScreen
import com.amylens.mobile.m2.submission_and_sync.SessionRequest
import com.amylens.mobile.m2.offline_queue.OfflineQueueScreen
import com.amylens.mobile.m2.offline_queue.QueueItem
import java.time.Instant

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // DEV ONLY — pre-seed host URL for emulator so QR scan is skipped.
        // 10.0.2.2 is the emulator's alias for the host machine's localhost.
        // Remove this block before release.
        if (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0
            && !ServerConfigRepository.isConfigured(this)) {
            ServerConfigRepository.saveHostUrl(this, "http://10.0.2.2:8080")
        }

        // Determine where to start:
        //   - No host URL saved → first run, go to QR setup
        //   - Host URL saved    → check auth on every launch (spec requirement)
        val startScreen = if (ServerConfigRepository.isConfigured(this)) {
            "auth_check"   // host URL exists — re-verify auth before entering the app
        } else {
            "qr_scan"      // first run — need to scan QR to get host URL
        }

        setContent {
            val scope = rememberCoroutineScope()
            var currentScreen by remember { mutableStateOf(startScreen) }
            var sessionPayload by remember { mutableStateOf<AnalysisSessionPayload?>(null) }
            
            // Module 2 state tracking
            var metadata by remember { mutableStateOf<MetadataSelectionInput?>(null) }
            var classificationConfidence by remember { mutableStateOf(0.0) }
            var amyloseClass by remember { mutableStateOf("") }
            var classificationPixelArray by remember { mutableStateOf(IntArray(0)) }
            var resultVariety by remember { mutableStateOf("") }
            var resultGrainCount by remember { mutableStateOf(0) }

            when (currentScreen) {

                // ── Auth check on every launch ──────────────────────────────
                "auth_check" -> DeviceSetupScreen(
                    onAuthorized = { currentScreen = "new_session" }
                )

                // ── First-run QR setup ──────────────────────────────────────
                "qr_scan" -> DeviceSetupScreen(
                    onAuthorized = { currentScreen = "new_session" }
                )

                // ── Module 1 flow ───────────────────────────────────────────
                "new_session" -> NewSessionScreen(
                    onCapture = { currentScreen = "camera_capture" },
                    onBack    = { currentScreen = "qr_scan" }
                )
                "camera_capture" -> CameraCaptureScreen(
                    onCaptureDone = { currentScreen = "validation_loading" },
                    onCancel      = { currentScreen = "new_session" }
                )
                "validation_loading" -> ValidationLoadingScreen(
                    onValidationComplete = { currentScreen = "validation" }
                )
                "validation" -> ValidationFeedbackView(
                    errors    = emptyList(),
                    onProceed = { currentScreen = "segmentation_loading" },
                    onRetry   = { currentScreen = "camera_capture" }
                )
                "segmentation_loading" -> SegmentationLoadingScreen(
                    onSegmentationComplete = { currentScreen = "segmentation" }
                )
                "segmentation" -> {
                    // Mock payload if null for testing
                    val payload = sessionPayload ?: AnalysisSessionPayload(
                        sessionId = "mock-id",
                        rawImageWidth = 100,
                        rawImageHeight = 100,
                        processedPixelArray = IntArray(100) { 128 },
                        calculatedConfidence = 0.95
                    )
                    
                    SegmentationResultView(
                        payload        = payload,
                        onHandoffReady = { 
                            classificationPixelArray = payload.processedPixelArray
                            resultGrainCount = 42 // Mock grain count
                            currentScreen = "metadata" 
                        }
                    )
                }

                // ── Module 2 flow ───────────────────────────────────────────
                "metadata" -> {
                    MetadataSelectionScreen(
                        onRunClassifier = { metadataInput ->
                            metadata = metadataInput
                            resultVariety = metadataInput.variety
                            currentScreen = "classification_loading"
                        },
                        onViewQueue = {
                            currentScreen = "offline_queue"
                        }
                    )
                }
                
                "classification_loading" -> {
                    ClassificationProgressView(
                        pixelArray = classificationPixelArray,
                        onClassificationComplete = { confidence, amyloseClassResult ->
                            classificationConfidence = confidence
                            amyloseClass = amyloseClassResult
                            currentScreen = "result_display"
                        },
                        onBack = { currentScreen = "metadata" },
                        onError = { error ->
                            // Optional: handle background error if needed
                        }
                    )
                }
                
                "result_display" -> {
                    ResultScreen(
                        amyloseClass = amyloseClass,
                        confidenceScore = classificationConfidence,
                        variety = resultVariety,
                        grainCount = resultGrainCount,
                        onRetake = { currentScreen = "camera_capture" },
                        onSubmit = { currentScreen = "session_submission" }
                    )
                }
                
                "session_submission" -> {
                    val sessionRequest = metadata?.let {
                        SessionRequest(
                            deviceSsaid = ServerConfigRepository.getSsaid(this@MainActivity),
                            userName = it.researcherName,
                            variety = it.variety,
                            amyloseClass = amyloseClass,
                            confidenceScore = classificationConfidence,
                            capturedAt = Instant.now().toString(),
                            submittedAt = Instant.now().toString(),
                            trialStage = it.trialStage,
                            season = it.season,
                            imageHash = sessionPayload?.sessionId ?: "mock-hash"
                        )
                    }
                    
                    if (sessionRequest != null) {
                        SessionSubmissionScreen(
                            sessionRequest = sessionRequest,
                            onSuccess = { currentScreen = "new_session" },
                            onViewQueue = { currentScreen = "offline_queue" }
                        )
                    }
                }
                
                "offline_queue" -> {
                    OfflineQueueScreen(
                        pendingSessions = listOf(
                            QueueItem("Session #004", "Medium", "91", "4 min"),
                            QueueItem("Session #003", "High", "88", "8 min"),
                            QueueItem("Session #003", "Waxy", "72", status = "halted")
                        ),
                        isWifiConnected = false, // Mock state
                        onBack = { currentScreen = "new_session" }
                    )
                }
            }
        }
    }
}