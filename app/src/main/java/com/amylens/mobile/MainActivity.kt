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
                "segmentation" -> sessionPayload?.let { payload ->
                    SegmentationResultView(
                        payload        = payload,
                        onHandoffReady = { currentScreen = "metadata" }
                    )
                }

                // ── Module 2 flow ───────────────────────────────────────────
                "metadata" -> {
                    // TODO feat(module_2): wire MetadataSelectionScreen Composable here
                }
            }
        }
    }
}