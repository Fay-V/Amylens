package com.amylens.mobile.m1.qr_and_device_setup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val BgScreen = Color(0xFF121212)
private val BgCard = Color(0xFF1E1E1E)
private val AccentGreen = Color(0xFF4CAF50)
private val TextPrimary = Color(0xFFEEEEEE)
private val TextMuted = Color(0xFF888888)
private val BtnColor = Color(0xFF2C2C2C)

sealed class DeviceSetupState {
    object Idle : DeviceSetupState()
    object Scanning : DeviceSetupState()
    object Authorized : DeviceSetupState()
    object Unauthorized : DeviceSetupState()
}

@Composable
fun DeviceSetupScreen(
    onAuthorized: () -> Unit
) {
    var state by remember { mutableStateOf<DeviceSetupState>(DeviceSetupState.Idle) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgScreen)
            .padding(16.dp)
    ) {
        when (state) {
            is DeviceSetupState.Idle -> IdleSetupView(
                onScanClick = { state = DeviceSetupState.Scanning }
            )
            is DeviceSetupState.Scanning -> QRScannerScreen(
                onHostUrlScanned = { url ->
                    if (url.isNotBlank()) {
                        state = DeviceSetupState.Authorized
                    } else {
                        state = DeviceSetupState.Unauthorized
                    }
                }
            )
            is DeviceSetupState.Authorized -> AuthorizedView(
                onProceed = onAuthorized
            )
            is DeviceSetupState.Unauthorized -> UnauthorizedView(
                onRetry = { state = DeviceSetupState.Idle }
            )
        }
    }
}

@Composable
private fun IdleSetupView(onScanClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "Device Setup",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Scan QR code from Lead dashboard.",
                color = TextMuted,
                fontSize = 13.sp
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .background(BgCard, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Point camera at QR code.",
                color = TextMuted,
                fontSize = 13.sp
            )
        }

        Button(
            onClick = onScanClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BtnColor)
        ) {
            Text("Scan QR Code", color = TextPrimary)
        }
    }
}

@Composable
private fun AuthorizedView(onProceed: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("✓", color = AccentGreen, fontSize = 48.sp)
        Spacer(Modifier.height(16.dp))
        Text("Device authorized", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
        Spacer(Modifier.height(4.dp))
        Text("Camera enabled. Ready to start.", color = TextMuted, fontSize = 13.sp)
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onProceed,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BtnColor)
        ) {
            Text("Scan QR Code", color = TextPrimary)
        }
    }
}

@Composable
private fun UnauthorizedView(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("✕", color = Color(0xFFCF6679), fontSize = 48.sp)
        Spacer(Modifier.height(16.dp))
        Text("Device not authorized", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Your device is not registered on the server. Please consult your Team Lead for registration.",
            color = TextMuted,
            fontSize = 13.sp
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BtnColor)
        ) {
            Text("Retry", color = TextPrimary)
        }
    }
}

@Composable
private fun TopBarWithBack(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = onBack) {
            Text("← Back", color = TextMuted, fontSize = 13.sp)
        }
    }
}