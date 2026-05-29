package com.amylens.mobile.m1.qr_and_device_setup

import android.Manifest
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val BgScreen    = Color(0xFF121212)
private val BgCard      = Color(0xFF1E1E1E)
private val AccentGreen = Color(0xFF4CAF50)
private val AccentAmber = Color(0xFFFFC107)
private val TextPrimary = Color(0xFFEEEEEE)
private val TextMuted   = Color(0xFF888888)
private val BtnColor    = Color(0xFF2C2C2C)

// ── States ─────────────────────────────────────────────────────────────────

sealed class DeviceSetupState {
    /** Initial setup screen with camera preview. */
    object Setup : DeviceSetupState()

    /**
     * Config scanned (or already saved). Now calling:
     *   1. POST /api/devices/register
     *   2. POST /api/devices/auth
     */
    object Authorizing : DeviceSetupState()

    /** Backend returned APPROVED (200). */
    object Authorized : DeviceSetupState()

    /** Backend returned PENDING (202). Device registered but not yet approved by team lead. */
    object Pending : DeviceSetupState()

    /** Backend returned DENIED (403), or network error. */
    data class Unauthorized(val reason: String) : DeviceSetupState()
}

// ── Composable ─────────────────────────────────────────────────────────────

@Composable
fun DeviceSetupScreen(
    onAuthorized: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDebug = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    // Check if both URL and Key are saved
    val initialState: DeviceSetupState = if (ServerConfigRepository.isConfigured(context)) {
        DeviceSetupState.Authorizing
    } else {
        DeviceSetupState.Setup
    }

    var state by remember { mutableStateOf<DeviceSetupState>(initialState) }

    // Camera permission state
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    // Request permission if in Setup state and not granted
    LaunchedEffect(state) {
        if (state is DeviceSetupState.Setup && !hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Kick off auth immediately if already configured
    LaunchedEffect(Unit) {
        if (state is DeviceSetupState.Authorizing) {
            val hostUrl = ServerConfigRepository.getHostUrl(context) ?: run {
                state = DeviceSetupState.Setup
                return@LaunchedEffect
            }
            runAuthFlow(context, hostUrl, onAuthorized) { newState -> state = newState }
        }
    }

    /**
     * Private helper to trigger the auth flow after saving config
     */
    fun proceedToAuth(hostUrl: String) {
        state = DeviceSetupState.Authorizing
        scope.launch {
            runAuthFlow(context, hostUrl, onAuthorized) { newState -> state = newState }
        }
    }

    /**
     * Parses the QR string. Supports:
     * 1. URL|API_KEY
     * 2. Raw URL (automatically extracts host and adds https)
     */
    fun onConfigScanned(rawString: String) {
        val parts = rawString.split("|")
        
        if (parts.size == 2) {
            // Case 1: URL|API_KEY
            val hostUrl = parts[0].trim()
            val apiKey = parts[1].trim()
            
            if (ServerConfigRepository.isValidHostUrl(hostUrl)) {
                ServerConfigRepository.saveConfig(context, hostUrl, apiKey)
                proceedToAuth(ServerConfigRepository.sanitizeUrl(hostUrl))
                return
            }
        } else {
            // Case 2: Single URL string (like amylens-backend.onrender.com/api/devices/register)
            val input = rawString.trim()
            if (ServerConfigRepository.isValidHostUrl(input)) {
                val hostUrl = ServerConfigRepository.sanitizeUrl(input)
                // Save with empty key if not provided in QR
                ServerConfigRepository.saveConfig(context, hostUrl, "") 
                proceedToAuth(hostUrl)
                return
            }
        }
        
        state = DeviceSetupState.Unauthorized("Invalid QR format or URL")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgScreen)
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Standard AmyLens Header with Safe Padding
            Spacer(Modifier.height(32.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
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

            // Main Content Area
            Box(modifier = Modifier.weight(1f)) {
                when (val s = state) {
                    is DeviceSetupState.Setup -> SetupDeviceView(
                        hasPermission = hasCameraPermission,
                        isDebug = isDebug,
                        onConfigScanned = ::onConfigScanned,
                        onSkip = onAuthorized
                    )
                    is DeviceSetupState.Authorizing  -> AuthorizingView()
                    is DeviceSetupState.Authorized   -> AuthorizedView(onProceed = onAuthorized)
                    is DeviceSetupState.Pending      -> PendingView(
                        onRetry = {
                            val hostUrl = ServerConfigRepository.getHostUrl(context) ?: return@PendingView
                            state = DeviceSetupState.Authorizing
                            scope.launch {
                                runAuthFlow(context, hostUrl, onAuthorized) { newState -> state = newState }
                            }
                        }
                    )
                    is DeviceSetupState.Unauthorized -> UnauthorizedView(
                        reason  = s.reason,
                        isDebug = isDebug,
                        onRetry = { state = DeviceSetupState.Setup },
                        onSkip = onAuthorized
                    )
                }
            }
        }
    }
}

// ── Shared auth flow ────────────────────────────────────────────────────────

private suspend fun runAuthFlow(
    context: android.content.Context,
    hostUrl: String,
    onAuthorized: () -> Unit,
    setState: (DeviceSetupState) -> Unit
) {
    val ssaid = ServerConfigRepository.getSsaid(context)
    val apiKey = ServerConfigRepository.getApiKey(context)

    // Step 1 — register
    val registerResult = withContext(Dispatchers.IO) {
        DeviceApiClient.register(context, hostUrl, ssaid, apiKey)
    }
    if (registerResult is DeviceApiClient.RegisterResult.Error) {
        setState(DeviceSetupState.Unauthorized("Could not reach server: ${registerResult.message}"))
        return
    }

    // Step 2 — check auth status
    val authResult = withContext(Dispatchers.IO) {
        DeviceApiClient.checkAuth(hostUrl, ssaid, apiKey)
    }
    when (authResult) {
        is DeviceApiClient.AuthResult.Approved     -> {
            setState(DeviceSetupState.Authorized)
            onAuthorized()
        }
        is DeviceApiClient.AuthResult.Pending      -> setState(DeviceSetupState.Pending)
        is DeviceApiClient.AuthResult.Denied       -> setState(
            DeviceSetupState.Unauthorized("This device has been denied. Contact your team lead.")
        )
        is DeviceApiClient.AuthResult.NetworkError -> setState(
            DeviceSetupState.Unauthorized(authResult.message)
        )
    }
}

// ── Sub-views ───────────────────────────────────────────────────────────────

@Composable
private fun SetupDeviceView(
    hasPermission: Boolean,
    isDebug: Boolean = false,
    onConfigScanned: (String) -> Unit,
    onSkip: () -> Unit = {}
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = BgCard,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Set up Device",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Scan the QR code from the Lead dashboard.",
                color = TextMuted,
                fontSize = 13.sp,
                modifier = Modifier.align(Alignment.Start)
            )

            Spacer(Modifier.height(32.dp))

            // Integrated Camera Preview in a smaller window
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .background(Color.Black, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (hasPermission) {
                    CameraPreviewView(
                        modifier = Modifier.fillMaxSize(),
                        onQrCodeScanned = onConfigScanned
                    )
                } else {
                    Text("Camera permission required", color = TextMuted, fontSize = 13.sp)
                }
            }

            Spacer(Modifier.height(32.dp))

            Text(
                "Point camera at QR code to continue",
                color = TextMuted,
                fontSize = 13.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            if (isDebug) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onSkip,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF333333))
                ) {
                    Text("Skip (Dev Only)", color = Color.Gray)
                }
            }
        }
    }
}

@Composable
private fun AuthorizingView() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(color = AccentGreen, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(20.dp))
        Text("Registering device…", color = TextPrimary, fontSize = 16.sp)
        Spacer(Modifier.height(4.dp))
        Text("This only happens once.", color = TextMuted, fontSize = 13.sp)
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
        Text("Device Configured", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
        Spacer(Modifier.height(4.dp))
        Text("Camera enabled. Ready to start.", color = TextMuted, fontSize = 13.sp)
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onProceed,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BtnColor)
        ) {
            Text("Continue", color = TextPrimary)
        }
    }
}

@Composable
private fun PendingView(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("⏳", fontSize = 48.sp)
        Spacer(Modifier.height(16.dp))
        Text("Awaiting approval", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Your device is registered but not yet approved.\nAsk your team lead to approve it, then tap Retry.",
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
private fun UnauthorizedView(
    reason: String,
    isDebug: Boolean = false,
    onRetry: () -> Unit,
    onSkip: () -> Unit = {}
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("✕", color = Color(0xFFCF6679), fontSize = 48.sp)
        Spacer(Modifier.height(16.dp))
        Text("Setup Failed", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
        Spacer(Modifier.height(4.dp))
        Text(reason, color = TextMuted, fontSize = 13.sp)
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BtnColor)
        ) {
            Text("Retry", color = TextPrimary)
        }
        
        if (isDebug) {
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onSkip) {
                Text("Skip authentication (Dev Only)", color = Color.Gray, fontSize = 12.sp)
            }
        }
    }
}