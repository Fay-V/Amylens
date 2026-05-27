package com.amylens.mobile.m1.qr_and_device_setup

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
    /** Initial — show "Scan QR Code" button. */
    object Idle : DeviceSetupState()

    /** Camera is open, waiting for a valid host-URL QR code. */
    object Scanning : DeviceSetupState()

    /**
     * QR scanned (or host URL already saved). Now calling:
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

    // If host URL is already saved (emulator dev shortcut or returning launch),
    // skip Idle and go straight to Authorizing.
    val initialState: DeviceSetupState = if (ServerConfigRepository.isConfigured(context)) {
        DeviceSetupState.Authorizing
    } else {
        DeviceSetupState.Idle
    }

    var state by remember { mutableStateOf<DeviceSetupState>(initialState) }

    // If we started in Authorizing (host URL already known), kick off auth immediately.
    LaunchedEffect(Unit) {
        if (state is DeviceSetupState.Authorizing) {
            val hostUrl = ServerConfigRepository.getHostUrl(context) ?: run {
                state = DeviceSetupState.Idle
                return@LaunchedEffect
            }
            runAuthFlow(context, hostUrl, onAuthorized) { newState -> state = newState }
        }
    }

    // When a host URL is scanned: save it, then register + auth in the background.
    fun onHostUrlScanned(hostUrl: String) {
        ServerConfigRepository.saveHostUrl(context, hostUrl)
        state = DeviceSetupState.Authorizing

        scope.launch {
            runAuthFlow(context, hostUrl, onAuthorized) { newState -> state = newState }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgScreen)
            .padding(16.dp)
    ) {
        when (val s = state) {
            is DeviceSetupState.Idle         -> IdleSetupView(
                onScanClick = { state = DeviceSetupState.Scanning }
            )
            is DeviceSetupState.Scanning     -> QRScannerScreen(
                onHostUrlScanned = ::onHostUrlScanned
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
                onRetry = { state = DeviceSetupState.Idle }
            )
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

    // Step 1 — register (idempotent, safe to call every time)
    val registerResult = withContext(Dispatchers.IO) {
        DeviceApiClient.register(context, hostUrl, ssaid)
    }
    if (registerResult is DeviceApiClient.RegisterResult.Error) {
        setState(DeviceSetupState.Unauthorized("Could not reach server: ${registerResult.message}"))
        return
    }

    // Step 2 — check auth status
    val authResult = withContext(Dispatchers.IO) {
        DeviceApiClient.checkAuth(hostUrl, ssaid)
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
private fun IdleSetupView(onScanClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text("Device Setup", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 22.sp)
            Spacer(Modifier.height(4.dp))
            Text("Scan the QR code from the Lead dashboard.", color = TextMuted, fontSize = 13.sp)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .background(BgCard, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("Point camera at QR code.", color = TextMuted, fontSize = 13.sp)
        }

        Button(
            onClick = onScanClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BtnColor)
        ) {
            Text("Scan QR Code", color = TextPrimary)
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
        Text("Device authorized", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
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
private fun UnauthorizedView(reason: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("✕", color = Color(0xFFCF6679), fontSize = 48.sp)
        Spacer(Modifier.height(16.dp))
        Text("Device not authorized", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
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
    }
}