package com.amylens.mobile.m2.offline_queue

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amylens.mobile.m2.submission_and_sync.SessionRequest

/**
 * OfflineQueueScreen - Display and manage pending session uploads
 * Matches visual specification 2.5 (Middle and Right)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineQueueScreen(
    pendingSessions: List<QueueItem>,
    isWifiConnected: Boolean = false,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Header Area
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(12.dp).background(Color.Gray, RoundedCornerShape(50))
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "AmyLens",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(16.dp))

            // Main Card
            Surface(
                modifier = Modifier.fillMaxWidth().weight(1f),
                color = Color(0xFF1E1E1E),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Pending uploads",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Offline queue",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        
                        val statusText = if (isWifiConnected) "All clear" else "${pendingSessions.size} pending"
                        val statusColor = if (isWifiConnected) Color(0xFF2E7D32) else Color(0xFF423B00)
                        val textColor = if (isWifiConnected) Color(0xFF64DD17) else Color(0xFFFFEB3B)
                        
                        Surface(
                            color = statusColor,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                statusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = textColor,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(24.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(pendingSessions) { item ->
                            QueueListItem(item, isWifiConnected)
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                    HorizontalDivider(color = Color.DarkGray.copy(alpha = 0.5f))
                    Spacer(Modifier.height(20.dp))

                    val footerText = if (isWifiConnected) 
                        "WIFI reconnected — backoff bypassed — queue flushed" 
                    else 
                        "Background sync active — WIFI searching"

                    Text(
                        footerText,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    
                    Spacer(Modifier.height(16.dp))
                    
                    Button(
                        onClick = onBack,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF444444))
                    ) {
                        Text("Back", fontWeight = FontWeight.Bold)
                    }
                }
            }
            
            Spacer(Modifier.height(64.dp))
        }
    }
}

@Composable
fun QueueListItem(item: QueueItem, isSynced: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val dotColor = when {
            isSynced -> Color(0xFF64DD17)
            item.status == "halted" -> Color(0xFFCF6679)
            else -> Color(0xFFFFC107)
        }
        
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(dotColor, RoundedCornerShape(50))
        )
        
        Spacer(Modifier.width(12.dp))
        
        Column(modifier = Modifier.weight(1f)) {
            Text(
                item.sessionId,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            val subText = when {
                isSynced -> "Synced — purged"
                item.status == "halted" -> "403 — halted"
                else -> "Retry in ${item.retryIn}"
            }
            val subTextColor = if (item.status == "halted") Color(0xFFCF6679) else Color.Gray
            Text(
                subText,
                style = MaterialTheme.typography.labelSmall,
                color = subTextColor,
                fontSize = 10.sp
            )
        }
        
        Column(horizontalAlignment = Alignment.End) {
            Text(
                item.amyloseClass,
                style = MaterialTheme.typography.labelSmall,
                color = Color.Gray,
                fontSize = 10.sp
            )
            Text(
                item.confidence,
                style = MaterialTheme.typography.labelSmall,
                color = Color.Gray,
                fontSize = 10.sp
            )
        }
    }
}

data class QueueItem(
    val sessionId: String,
    val amyloseClass: String,
    val confidence: String,
    val retryIn: String = "",
    val status: String = "pending"
)

@Preview
@Composable
fun OfflineQueuePendingPreview() {
    MaterialTheme {
        OfflineQueueScreen(
            pendingSessions = listOf(
                QueueItem("Session #004", "Medium", "91", "4 min"),
                QueueItem("Session #003", "High", "88", "8 min"),
                QueueItem("Session #003", "Waxy", "72", status = "halted")
            ),
            isWifiConnected = false,
            onBack = {}
        )
    }
}

@Preview
@Composable
fun OfflineQueueSyncedPreview() {
    MaterialTheme {
        OfflineQueueScreen(
            pendingSessions = listOf(
                QueueItem("Session #004", "Medium", "91"),
                QueueItem("Session #003", "High", "88"),
                QueueItem("Session #003", "Waxy", "72", status = "halted")
            ),
            isWifiConnected = true,
            onBack = {}
        )
    }
}
