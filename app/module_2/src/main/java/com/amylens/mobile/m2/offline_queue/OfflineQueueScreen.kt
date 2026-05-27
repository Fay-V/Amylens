package com.amylens.mobile.m2.offline_queue

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.amylens.mobile.m2.submission_and_sync.SessionRequest

/**
 * OfflineQueueScreen - Display and manage pending session uploads
 * MOB-009: Offline Data Resilience & Queueing
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineQueueScreen(
    pendingSessions: List<SessionRequest>,
    onRetryAll: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Offline Queue", color = Color.White) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Black
                ),
                actions = {
                    IconButton(onClick = onRetryAll) {
                        Icon(Icons.Default.Refresh, contentDescription = "Retry All", tint = Color.White)
                    }
                }
            )
        },
        containerColor = Color.Black
    ) { padding ->
        if (pendingSessions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("No pending uploads", color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(pendingSessions) { session ->
                    SessionQueueItem(session)
                }
                
                item {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
            
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Button(
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    Text("Back to Dashboard")
                }
            }
        }
    }
}

@Composable
fun SessionQueueItem(session: SessionRequest) {
    Surface(
        color = Color(0xFF222222),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    session.variety,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Surface(
                    color = Color(0xFF333333),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        "PENDING",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.LightGray,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                "Captured: ${session.capturedAt}",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
            Text(
                "Researcher: ${session.userName}",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }
    }
}
