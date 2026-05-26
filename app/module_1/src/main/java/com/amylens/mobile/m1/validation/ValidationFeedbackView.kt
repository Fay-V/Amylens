package com.amylens.mobile.m1.validation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun ValidationFeedbackView(errors: List<String>) {
    if (errors.isEmpty()) return

    val message = when {
        errors.contains("TOO_DARK") -> "Image is too dark. Move to a brighter area."
        errors.contains("TOO_BRIGHT") -> "Image is too bright. Reduce glare."
        errors.contains("BLURRY") -> "Image is blurry. Hold the camera steady."
        errors.contains("NO_GRAINS") -> "No grains detected. Point the camera at the sample."
        else -> "Image quality check failed."
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFB00020))
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            color = Color.White
        )
    }
}