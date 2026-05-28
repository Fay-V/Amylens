package com.amylens.mobile.m1.data_handoff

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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val BgScreen    = Color(0xFF121212)
private val TextPrimary = Color(0xFFEEEEEE)
private val TextMuted   = Color(0xFF888888)
private val AccentGreen = Color(0xFF4CAF50)

/**
 * Displays a loading screen while [GrainSegmentor.segment] runs off the main thread.
 *
 * Progress is driven by a real elapsed-time ticker; completion is driven by the
 * segmentation coroutine, not a fixed sleep.
 *
 * @param payload                 The validated [AnalysisSessionPayload] from Module 1 validation.
 * @param timeoutSeconds          Maximum seconds to display this screen (default 5).
 * @param onSegmentationComplete  Called on the main thread with the real [SegmentationResult].
 */
@Composable
fun SegmentationLoadingScreen(
    payload: AnalysisSessionPayload,
    timeoutSeconds: Int = 5,
    onSegmentationComplete: (SegmentationResult) -> Unit
) {
    var secondsElapsed by remember { mutableStateOf(0) }

    // ── Run real segmentation on the CPU dispatcher ───────────────────────────
    LaunchedEffect(payload) {
        val result = withContext(Dispatchers.Default) {
            GrainSegmentor.segment(
                pixels = payload.processedPixelArray,
                width  = payload.rawImageWidth,
                height = payload.rawImageHeight
            )
        }
        onSegmentationComplete(result)
    }

    // ── Tick the progress bar so the user sees forward movement ──────────────
    LaunchedEffect(Unit) {
        while (secondsElapsed < timeoutSeconds) {
            kotlinx.coroutines.delay(1_000L)
            secondsElapsed++
        }
    }

    Box(
        modifier          = Modifier
            .fillMaxSize()
            .background(BgScreen),
        contentAlignment  = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator(
                modifier    = Modifier.size(64.dp),
                color       = AccentGreen,
                strokeWidth = 4.dp
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text       = "Segmenting grains…",
                color      = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize   = 16.sp
            )
            Text(
                text     = "Converting to CIELAB",
                color    = TextMuted,
                fontSize = 13.sp
            )

            Spacer(Modifier.height(8.dp))

            LinearProgressIndicator(
                progress   = { (secondsElapsed / timeoutSeconds.toFloat()).coerceIn(0f, 1f) },
                modifier   = Modifier.width(200.dp),
                color      = AccentGreen,
                trackColor = Color(0xFF2C2C2C)
            )

            val remaining = (timeoutSeconds - secondsElapsed).coerceAtLeast(0)
            Text(
                text     = "Max $remaining second${if (remaining == 1) "" else "s"}",
                color    = TextMuted,
                fontSize = 11.sp
            )
        }
    }
}