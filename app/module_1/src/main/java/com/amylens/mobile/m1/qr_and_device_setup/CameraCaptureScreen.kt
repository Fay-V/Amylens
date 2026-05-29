package com.amylens.mobile.m1.qr_and_device_setup

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

private val BgScreen    = Color(0xFF121212)
private val TextPrimary = Color(0xFFEEEEEE)
private val TextMuted   = Color(0xFF888888)

// The overlay box the user frames the sample inside.
// This value is passed to CameraPreviewView so the captured bitmap is cropped
// to exactly this region — background and desk are never passed downstream.
private val ROI_SIZE_DP = 260.dp

@Composable
fun CameraCaptureScreen(
    onCaptureDone: (pixels: IntArray, width: Int, height: Int) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val captureRequested = remember { mutableStateOf(false) }
    val density = LocalDensity.current

    // ── Permission Handling ────────────────────────────────────────────────
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    // Request permission immediately if not granted
    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Convert the overlay dp size to pixels once so CameraPreviewView can crop
    // the bitmap to exactly this region.
    val roiSizePx = with(density) { ROI_SIZE_DP.roundToPx() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgScreen)
    ) {
        if (hasCameraPermission) {
            CameraPreviewView(
                modifier         = Modifier.fillMaxSize(),
                onQrCodeScanned  = {},
                captureRequested = captureRequested,
                roiSizePx        = roiSizePx,
                onFrameCaptured  = { pixels, width, height ->
                    onCaptureDone(pixels, width, height)
                }
            )
        } else {
            // Permission missing view
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Camera permission is required", color = TextPrimary)
                Button(
                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
                ) {
                    Text("Grant Permission")
                }
                TextButton(onClick = onCancel) {
                    Text("Cancel", color = TextMuted)
                }
            }
        }

        // Visual overlay — must match ROI_SIZE_DP exactly so the user knows what
        // area will be captured.
        Box(
            modifier = Modifier
                .size(ROI_SIZE_DP)
                .align(Alignment.Center)
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(4.dp)
                )
        )

        Text(
            text     = "Align sample within frame",
            color    = TextPrimary.copy(alpha = 0.8f),
            fontSize = 13.sp,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = 160.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(
                onClick  = { captureRequested.value = true },
                modifier = Modifier.size(64.dp),
                shape    = RoundedCornerShape(32.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = Color.White),
                contentPadding = PaddingValues(0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(Color.White, RoundedCornerShape(26.dp))
                )
            }

            TextButton(onClick = onCancel) {
                Text("Cancel", color = TextMuted, fontSize = 15.sp)
            }
        }
    }
}