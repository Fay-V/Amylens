package com.amylens.mobile.m1

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
private val BgChip = Color(0xFF2C2C2C)
private val TextPrimary = Color(0xFFEEEEEE)
private val TextMuted = Color(0xFF888888)
private val AccentGreen = Color(0xFF4CAF50)

@Composable
fun NewSessionScreen(
    onCapture: () -> Unit,
    onBack: () -> Unit
) {
    var imageSelected by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgScreen)
            .padding(16.dp)
    ) {
        // Top bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("← Back", color = TextMuted, fontSize = 13.sp)
            }
            Spacer(Modifier.weight(1f))
            Text("AmyLens", color = TextPrimary, fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(12.dp))

        Text("New session", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Spacer(Modifier.height(4.dp))
        Text("Capture or select an image.", color = TextMuted, fontSize = 13.sp)

        Spacer(Modifier.height(16.dp))

        // Image preview area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(BgCard, RoundedCornerShape(12.dp))
                .border(1.dp, BgChip, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (!imageSelected) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("□", color = TextMuted, fontSize = 36.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("No image selected", color = TextMuted, fontSize = 13.sp)
                    Text("Min. 150×150 JPEG", color = TextMuted, fontSize = 11.sp)
                }
            } else {
                Text("Image preview here", color = TextMuted, fontSize = 13.sp)
            }
        }

        Spacer(Modifier.height(16.dp))

        // Capture and Picker buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onCapture,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BgChip)
            ) {
                Text("⊙ Capture", color = TextPrimary)
            }
            Button(
                onClick = { /* picker - not implemented yet */ },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BgChip),
                enabled = false
            ) {
                Text("⊞ Picker", color = TextMuted)
            }
        }

        Spacer(Modifier.height(12.dp))

        // Continue button
        Button(
            onClick = { /* proceed to validation */ },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BgChip),
            enabled = imageSelected
        ) {
            Text("Continue", color = if (imageSelected) TextPrimary else TextMuted)
        }
    }
}