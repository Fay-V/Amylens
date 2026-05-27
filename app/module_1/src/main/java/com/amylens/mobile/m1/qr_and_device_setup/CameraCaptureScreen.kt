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

private val BgScreen = Color(0xFF121212)
private val BgChip = Color(0xFF2C2C2C)
private val TextPrimary = Color(0xFFEEEEEE)
private val TextMuted = Color(0xFF888888)
private val AccentGreen = Color(0xFF4CAF50)

@Composable
fun CameraCaptureScreen(
    onCaptureDone: () -> Unit,
    onCancel: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgScreen)
    ) {
        // Camera preview fills the background
        CameraPreviewView(
            modifier = Modifier.fillMaxSize(),
            onHostUrlScanned = {}
        )

        // Dotted alignment frame in the center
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

        // Instruction text
        Text(
            text = "Align sample within frame",
            color = TextPrimary.copy(alpha = 0.8f),
            fontSize = 13.sp,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = 160.dp)
        )

        // Bottom controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Capture button
            Button(
                onClick = onCaptureDone,
                modifier = Modifier.size(64.dp),
                shape = RoundedCornerShape(32.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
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