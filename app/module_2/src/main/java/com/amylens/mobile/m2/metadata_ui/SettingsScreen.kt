package com.amylens.mobile.m2.metadata_ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amylens.mobile.m1.qr_and_device_setup.ServerConfigRepository

/**
 * SettingsScreen - Displays technical device and configuration metadata
 * Matches visual specification Tx 2.6
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val ssaid = ServerConfigRepository.getSsaid(context)
    val serverUrl = ServerConfigRepository.getHostUrl(context) ?: "Not configured"
    
    // Package info
    val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
    val appVersion = packageInfo.versionName ?: "Unknown"
    val buildNumber = packageInfo.longVersionCode.toString()
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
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

            // Settings Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF1E1E1E),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.DarkGray.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Settings",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "9:45", // Fixed time as per mockup
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.Gray
                        )
                    }

                    Spacer(Modifier.height(24.dp))
                    HorizontalDivider(color = Color.DarkGray.copy(alpha = 0.5f))
                    Spacer(Modifier.height(24.dp))

                    // DEVICE Section
                    SettingsSectionHeader("DEVICE")
                    SettingsRow(label = "Device ID (SSAID)", value = ssaid)

                    Spacer(Modifier.height(24.dp))
                    HorizontalDivider(color = Color.DarkGray.copy(alpha = 0.5f))
                    Spacer(Modifier.height(24.dp))

                    // NETWORK Section
                    SettingsSectionHeader("NETWORK")
                    SettingsRow(label = "Server URL", value = serverUrl)
                    SettingsRow(label = "Subnet", value = "192.168.1.0/24") // Representative value

                    Spacer(Modifier.height(24.dp))
                    HorizontalDivider(color = Color.DarkGray.copy(alpha = 0.5f))
                    Spacer(Modifier.height(24.dp))

                    // APP Section
                    SettingsSectionHeader("APP")
                    SettingsRow(label = "Version", value = "$appVersion (build $buildNumber)")
                    SettingsRow(label = "Android", value = "Android ${Build.VERSION.RELEASE}")
                    
                    Spacer(Modifier.height(32.dp))
                    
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
        }
    }
}

@Composable
fun SettingsSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = Color.Gray,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 12.dp)
    )
}

@Composable
fun SettingsRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.Gray,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}

@Preview
@Composable
fun SettingsScreenPreview() {
    MaterialTheme {
        // Mocking content for preview as local contexts won't have real data
        Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
            Column(modifier = Modifier.padding(16.dp)) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF1E1E1E),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text("Settings", color = Color.White, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(24.dp))
                        SettingsSectionHeader("DEVICE")
                        SettingsRow("Device ID (SSAID)", "a3f2b9c1d4e8f0a2")
                        SettingsSectionHeader("NETWORK")
                        SettingsRow("Server URL", "192.168.1.10:8080")
                        SettingsRow("Subnet", "192.168.1.0/24")
                        SettingsSectionHeader("APP")
                        SettingsRow("Version", "1.0.0 (build 12)")
                        SettingsRow("Android", "Android 13")
                    }
                }
            }
        }
    }
}
