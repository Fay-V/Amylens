package com.amylens.mobile.m1.validation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val BgScreen = Color(0xFF121212)
private val TextPrimary = Color(0xFFEEEEEE)
private val TextMuted = Color(0xFF888888)
private val AccentGreen = Color(0xFF4CAF50)

@Composable
fun ValidationLoadingScreen(
    onValidationComplete: () -> Unit
) {
    var secondsElapsed by remember { mutableStateOf(0) }
    val maxSeconds = 5

    LaunchedEffect(Unit) {
        while (secondsElapsed < maxSeconds) {
            delay(1000L)
            secondsElapsed++
        }
        onValidationComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgScreen),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(64.dp),
                color = AccentGreen,
                strokeWidth = 4.dp
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Validating image...",
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
            Text(
                text = "Checking brightness, sharpness, and grains",
                color = TextMuted,
                fontSize = 13.sp
            )

            Spacer(Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { secondsElapsed / maxSeconds.toFloat() },
                modifier = Modifier.width(200.dp),
                color = AccentGreen,
                trackColor = Color(0xFF2C2C2C)
            )

            Text(
                text = "Max ${maxSeconds - secondsElapsed} seconds",
                color = TextMuted,
                fontSize = 11.sp
            )
        }
    }
}