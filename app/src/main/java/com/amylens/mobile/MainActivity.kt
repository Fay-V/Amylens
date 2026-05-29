package com.amylens.mobile

import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.amylens.mobile.m1.NewSessionScreen
import com.amylens.mobile.m1.data_handoff.AnalysisSessionPayload
import com.amylens.mobile.m1.data_handoff.SegmentationLoadingScreen
import com.amylens.mobile.m1.data_handoff.SegmentationResult
import com.amylens.mobile.m1.data_handoff.SegmentationResultView
import com.amylens.mobile.m1.qr_and_device_setup.CameraCaptureScreen
import com.amylens.mobile.m1.qr_and_device_setup.DeviceSetupScreen
import com.amylens.mobile.m1.qr_and_device_setup.ServerConfigRepository
import com.amylens.mobile.m1.validation.ValidationFeedbackView
import com.amylens.mobile.m1.validation.ValidationLoadingScreen
import com.amylens.mobile.m2.classification.ClassificationProgressView
import com.amylens.mobile.m2.classification.ResultScreen
import com.amylens.mobile.m2.metadata_ui.MetadataSelectionInput
import com.amylens.mobile.m2.metadata_ui.MetadataSelectionScreen
import com.amylens.mobile.m2.offline_queue.OfflineQueueScreen
import com.amylens.mobile.m2.offline_queue.QueueItem
import com.amylens.mobile.m2.submission_and_sync.SessionRequest
import com.amylens.mobile.m2.submission_and_sync.SessionSubmissionScreen
import com.amylens.mobile.m2.submission_and_sync.SubmissionManager
import org.opencv.android.OpenCVLoader

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // DEV ONLY — pre-seed host URL for emulator so QR scan is skipped.
        // Pre-seed production URL for development convenience.
        // Migrate from old local emulator address to production.
        // Remove this block before release.
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            val savedUrl = ServerConfigRepository.getHostUrl(this)
            if (!ServerConfigRepository.isConfigured(this) || savedUrl?.contains("10.0.2.2") == true) {
                ServerConfigRepository.saveConfig(this, "https://amylens-backend.onrender.com", "dev-api-key")
            }
        }

        // Initialize OpenCV (do this once, early)
        if (!OpenCVLoader.initLocal()) {
            Log.e("MainActivity", "OpenCV initialization failed!")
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
            // The coroutine scope is kept for future use (e.g., background tasks)
            val _scope = rememberCoroutineScope()
            var currentScreen by remember { mutableStateOf(startScreen) }
            var sessionPayload by remember { mutableStateOf<AnalysisSessionPayload?>(null) }

            // Module 2 state tracking
            var metadata by remember { mutableStateOf<MetadataSelectionInput?>(null) }
            var classificationConfidence by remember { mutableDoubleStateOf(0.0) }
            var amyloseClass by remember { mutableStateOf("") }
            var classificationPixelArray by remember { mutableStateOf(IntArray(0)) }
            // FIX: holds CIELAB FloatArray from segmentation for the classifier
            var labPixelArray by remember { mutableStateOf(FloatArray(0)) }
            var resultVariety by remember { mutableStateOf("") }
            var resultGrainCount by remember { mutableIntStateOf(0) }

            var capturedPixels by remember { mutableStateOf<IntArray?>(null) }
            var capturedWidth by remember { mutableIntStateOf(0) }
            var capturedHeight by remember { mutableIntStateOf(0) }

            var segmentationResult by remember { mutableStateOf<SegmentationResult?>(null) }

            var validationErrors by remember { mutableStateOf<List<String>>(emptyList()) }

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
                    onBack    = { currentScreen = "qr_scan" },
                    onSkipCapture = { pixels, width, height ->
                        capturedPixels = pixels
                        capturedWidth = width
                        capturedHeight = height
                        currentScreen = "validation_loading"
                    }
                )
                "camera_capture" -> CameraCaptureScreen(
                    onCaptureDone = { pixels, width, height ->
                        capturedPixels = pixels
                        capturedWidth = width
                        capturedHeight = height
                        currentScreen = "validation_loading"
                    },
                    onCancel = { currentScreen = "new_session" }
                )
                "validation_loading" -> {
                    val px = capturedPixels
                    if (px != null) {
                        ValidationLoadingScreen(
                            pixels  = px,
                            width   = capturedWidth,
                            height  = capturedHeight,
                            onValidationComplete = { result ->
                                validationErrors = result.errors
                                sessionPayload = AnalysisSessionPayload(
                                    sessionId            = java.util.UUID.randomUUID().toString(),
                                    rawImageWidth        = capturedWidth,
                                    rawImageHeight       = capturedHeight,
                                    processedPixelArray  = px,
                                    calculatedConfidence = result.confidence
                                )
                                currentScreen = "validation"
                            }
                        )
                    }
                }
                "validation" -> ValidationFeedbackView(
                    errors    = validationErrors,
                    onProceed = {
                        // Only advance if the validator found no errors.
                        // ValidationFeedbackView should disable the proceed
                        // button when errors exist, but this guard ensures
                        // navigation is never skipped even if the UI allows it.
                        if (validationErrors.isEmpty()) {
                            currentScreen = "segmentation_loading"
                        } else {
                            currentScreen = "camera_capture"
                        }
                    },
                    onRetry   = { currentScreen = "camera_capture" }
                )
                "segmentation_loading" -> {
                    val payload = sessionPayload
                    if (payload != null) {
                        SegmentationLoadingScreen(
                            payload                = payload,
                            onSegmentationComplete = { result ->
                                segmentationResult = result
                                currentScreen = "segmentation"
                            }
                        )
                    }
                }
                "segmentation" -> {
                    val payload = sessionPayload
                    val segmentation = segmentationResult
                    if (payload != null && segmentation != null) {
                        SegmentationResultView(
                            payload        = payload,
                            segmentation   = segmentation,
                            onHandoffReady = { handoffPayload ->
                                // FIX: pass CIELAB FloatArray, not raw ARGB IntArray
                                labPixelArray = segmentation.labPixelArray
                                resultGrainCount = segmentation.grainCount
                                currentScreen = "metadata"
                            }
                        )
                    }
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
                        pixelArray = labPixelArray,
                        onClassificationComplete = { confidence, amyloseClassResult ->
                            classificationConfidence = confidence
                            amyloseClass = amyloseClassResult
                            currentScreen = "result_display"
                        },
                        onBack = { currentScreen = "metadata" },
                        onError = { _ ->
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
                    val submissionManager = remember { SubmissionManager(this@MainActivity) }
                    val sessionRequest = metadata?.let {
                        val imageHash = sessionPayload?.processedPixelArray?.let { px ->
                            submissionManager.generateImageHash(px)
                        } ?: "mock-hash"
                        
                        // Round confidence to 2 decimal places (matching successful samples)
                        val roundedConfidence = submissionManager.formatConfidence(classificationConfidence).toDoubleOrNull() ?: classificationConfidence

                        val deviceId = ServerConfigRepository.getSsaid(this@MainActivity)

                        SessionRequest(
                            deviceSsaid = deviceId,
                            userName = it.researcherName,
                            variety = it.variety,
                            amyloseClass = amyloseClass,
                            confidenceScore = roundedConfidence,
                            capturedAt = submissionManager.formatTimestamp(),
                            submittedAt = submissionManager.formatTimestamp(),
                            trialStage = it.trialStage,
                            season = it.season,
                            imageHash = imageHash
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