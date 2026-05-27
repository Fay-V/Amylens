package com.amylens.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.amylens.mobile.m1.NewSessionScreen
import com.amylens.mobile.m1.qr_and_device_setup.QRScannerScreen
import com.amylens.mobile.m1.validation.ValidationFeedbackView
import com.amylens.mobile.m1.data_handoff.SegmentationResultView
import com.amylens.mobile.m1.data_handoff.AnalysisSessionPayload
import com.amylens.mobile.m1.qr_and_device_setup.CameraCaptureScreen
import com.amylens.mobile.m1.qr_and_device_setup.DeviceSetupScreen
import com.amylens.mobile.m1.validation.ValidationLoadingScreen
import com.amylens.mobile.m1.data_handoff.SegmentationLoadingScreen
import com.amylens.mobile.m2.metadata_input.MetadataSelectionScreen
import com.amylens.mobile.m2.data_submission.SubmissionManager

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var currentScreen by remember { mutableStateOf("new_session") }
            var sessionPayload by remember { mutableStateOf<AnalysisSessionPayload?>(null) }

            when (currentScreen) {
                "qr_scan" -> DeviceSetupScreen(
                    onAuthorized = { currentScreen = "new_session" }
                )
                "camera_capture" -> CameraCaptureScreen(
                    onCaptureDone = { currentScreen = "validation_loading" },
                    onCancel = { currentScreen = "new_session" }
                )
                "validation_loading" -> ValidationLoadingScreen(
                    onValidationComplete = { currentScreen = "validation" }
                )
                "validation" -> ValidationFeedbackView(
                    errors = emptyList(),
                    onProceed = { currentScreen = "segmentation_loading" },
                    onRetry = { currentScreen = "camera_capture" }
                )
                "segmentation_loading" -> SegmentationLoadingScreen(
                    onSegmentationComplete = { currentScreen = "segmentation" }
                )
                "segmentation" -> sessionPayload?.let { payload ->
                    SegmentationResultView(
                        payload = payload,
                        onHandoffReady = { currentScreen = "metadata" }
                    )
                }
                "new_session" -> NewSessionScreen(
                    onCapture = { currentScreen = "camera_capture" },
                    onBack = { currentScreen = "qr_scan" }
                )
                "metadata" -> {
                    // TODO feat(module_2): wire MetadataSelectionScreen Composable here
                }
            }
        }
    }
}