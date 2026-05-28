package com.amylens.mobile.m1.qr_and_device_setup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val BgScreen    = Color(0xFF121212)
private val TextPrimary = Color(0xFFEEEEEE)
private val TextMuted   = Color(0xFF888888)

@Composable
fun CameraCaptureScreen(
    onCaptureDone: (pixels: IntArray, width: Int, height: Int) -> Unit,
    onCancel: () -> Unit
) {
    val captureRequested = remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgScreen)
    ) {
        CameraPreviewView(
            modifier          = Modifier.fillMaxSize(),
            onQrCodeScanned   = {},
            captureRequested  = captureRequested,
            onFrameCaptured   = { pixels, width, height ->
                onCaptureDone(pixels, width, height)
            }
        )

        Box(
            modifier = Modifier
                .size(260.dp)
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