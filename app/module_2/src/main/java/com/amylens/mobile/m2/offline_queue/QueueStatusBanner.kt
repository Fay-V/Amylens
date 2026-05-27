package com.amylens.mobile.m2.offline_queue

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * QueueStatusBanner - Inline notification for pending offline uploads
 * Matches visual specification 2.5 (Left)
 */
@Composable
fun QueueStatusBanner(
    pendingCount: Int,
    onClick: () -> Unit
) {
    if (pendingCount > 0) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            onClick = onClick,
            color = Color(0xFF423B00), // Dark yellow background
            shape = RoundedCornerShape(8.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        "$pendingCount uploads pending",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFFFEB3B),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Will sync when WIFI reconnects",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFFEB3B).copy(alpha = 0.7f),
                        fontSize = 10.sp
                    )
                }
                Text(
                    "View →",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFFFEB3B),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
