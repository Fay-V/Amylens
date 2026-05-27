package com.amylens.mobile.m2.offline_queue

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * QueueStatusBanner - Inline notification for pending offline uploads
 * MOB-009: Offline Data Resilience & Queueing
 */
@Composable
fun QueueStatusBanner(
    pendingCount: Int,
    onClick: () -> Unit
) {
    if (pendingCount > 0) {
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF333333)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    "You have $pendingCount pending uploads. Tap to view.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }
    }
}
