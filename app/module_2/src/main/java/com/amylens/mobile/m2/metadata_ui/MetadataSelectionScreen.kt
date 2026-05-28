package com.amylens.mobile.m2.metadata_ui

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amylens.mobile.m1.qr_and_device_setup.ServerConfigRepository
import com.amylens.mobile.m2.submission_and_sync.ApiClientFactory
import kotlinx.coroutines.launch

import com.amylens.mobile.m2.offline_queue.QueueStatusBanner
import androidx.compose.ui.tooling.preview.Preview

/**
 * MetadataSelectionScreen - Jetpack Compose UI for researcher metadata capture
 * Matches the visual specification for card-based dark UI with field validation.
 */
@Preview
@Composable
fun MetadataSelectionScreenPreview() {
    MaterialTheme {
        MetadataSelectionContent(
            researchers = listOf("John Doe", "Maria Clara"),
            varieties = listOf("NSIC RC 222", "IR64"),
            trialStages = listOf("Vegetative", "OYT", "PYT", "MET", "NCT"),
            seasons = listOf("Wet season 2025", "Dry", "Wet"),
            isLoading = false,
            isOfflineMode = false,
            pendingUploads = 0,
            onViewQueue = {},
            onRunClassifier = {}
        )
    }
}

@Composable
fun MetadataSelectionScreen(
    onRunClassifier: (metadata: MetadataSelectionInput) -> Unit,
    onViewQueue: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    // UI state
    var researchers by remember { mutableStateOf<List<String>>(listOf("John Doe")) }
    var varieties by remember { mutableStateOf<List<String>>(listOf("NSIC RC 222")) }
    var isLoading by remember { mutableStateOf(true) }
    var isOfflineMode by remember { mutableStateOf(false) }
    var pendingUploads by remember { mutableStateOf(0) }
    
    // Fixed options per spec
    val trialStages = listOf("Vegetative", "OYT", "PYT", "MET", "NCT")
    val seasons = listOf("Wet season 2025", "Dry", "Wet")
    
    // Load data
    LaunchedEffect(Unit) {
        scope.launch {
            try {
                val baseUrl = ServerConfigRepository.getHostUrl(context) ?: "http://10.0.2.2:8080"
                val ssaid = ServerConfigRepository.getSsaid(context)
                val apiService = ApiClientFactory.createApiService(context, baseUrl)
                
                val usersResponse = apiService.getDeviceUsers(ssaid)
                val varietiesResponse = apiService.getVarieties()
                
                // Prepend requested defaults if they aren't in the API response
                researchers = (listOf("John Doe") + usersResponse.users).distinct()
                varieties = (listOf("NSIC RC 222") + varietiesResponse.varieties).distinct()
                
                cacheOptions(context, researchers, varieties)
                isLoading = false
            } catch (e: Exception) {
                loadCachedOptions(context) { (cachedRes, cachedVar) ->
                    researchers = (listOf("John Doe") + cachedRes).distinct()
                    varieties = (listOf("NSIC RC 222") + cachedVar).distinct()
                }
                isOfflineMode = true
                isLoading = false
            }
            
            // Default to 0 pending uploads as requested
            pendingUploads = 0
        }
    }
    
    MetadataSelectionContent(
        researchers = researchers,
        varieties = varieties,
        trialStages = trialStages,
        seasons = seasons,
        isLoading = isLoading,
        isOfflineMode = isOfflineMode,
        pendingUploads = pendingUploads,
        onViewQueue = onViewQueue,
        onRunClassifier = onRunClassifier
    )
}

@Composable
fun MetadataSelectionContent(
    researchers: List<String>,
    varieties: List<String>,
    trialStages: List<String>,
    seasons: List<String>,
    isLoading: Boolean,
    isOfflineMode: Boolean,
    pendingUploads: Int,
    onViewQueue: () -> Unit,
    onRunClassifier: (metadata: MetadataSelectionInput) -> Unit
) {
    // Form state
    var selectedResearcher by remember { mutableStateOf<String?>(null) }
    var selectedVariety by remember { mutableStateOf<String?>(null) }
    var selectedTrialStage by remember { mutableStateOf<String?>(null) }
    var selectedSeason by remember { mutableStateOf<String?>(null) }

    // Validation state
    var showErrors by remember { mutableStateOf(false) }

    val isFormValid = selectedResearcher != null && selectedVariety != null &&
            selectedTrialStage != null && selectedSeason != null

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
            // Top App Bar Area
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

            // Main Card Container - fills available space with weight
            Surface(
                modifier = Modifier.fillMaxWidth().weight(1f),
                color = Color(0xFF1E1E1E), // Dark card background
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(20.dp)
                ) {
                    // Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "New Session",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        
                        if (isOfflineMode) {
                            Surface(
                                color = Color(0xFF423B00),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    "Offline — using cached data",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFFEB3B),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(24.dp))

                    if (isLoading) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = Color.White)
                        }
                    } else {
                        // Scrollable field area
                        Column(
                            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                        ) {
                            QueueStatusBanner(
                                pendingCount = pendingUploads,
                                onClick = onViewQueue
                            )

                            MetadataInputField(
                                label = "Researcher Name",
                                placeholder = "Select name...",
                                selectedValue = selectedResearcher,
                                options = researchers,
                                onSelected = { 
                                    selectedResearcher = it
                                },
                                errorMessage = if (showErrors && selectedResearcher == null) "Required — select a researcher" else null
                            )

                            Spacer(Modifier.height(16.dp))

                            MetadataInputField(
                                label = "Rice Variety",
                                placeholder = "Select variety...",
                                selectedValue = selectedVariety,
                                options = varieties,
                                onSelected = { 
                                    selectedVariety = it
                                },
                                errorMessage = if (showErrors && selectedVariety == null) "Required — select a variety" else null
                            )

                            Spacer(Modifier.height(16.dp))

                            MetadataInputField(
                                label = "Trial Stage",
                                placeholder = "Select stage...",
                                selectedValue = selectedTrialStage,
                                options = trialStages,
                                onSelected = { 
                                    selectedTrialStage = it
                                },
                                errorMessage = if (showErrors && selectedTrialStage == null) "Required — select a trial stage" else null
                            )

                            Spacer(Modifier.height(16.dp))

                            MetadataInputField(
                                label = "Season",
                                placeholder = "Select season...",
                                selectedValue = selectedSeason,
                                options = seasons,
                                onSelected = { 
                                    selectedSeason = it
                                },
                                errorMessage = if (showErrors && selectedSeason == null) "Required — select a season" else null
                            )
                            
                            Spacer(Modifier.height(32.dp))
                        }

                        // FIXED Button at the bottom of the card
                        Button(
                            onClick = {
                                if (isFormValid) {
                                    onRunClassifier(
                                        MetadataSelectionInput(
                                            researcherName = selectedResearcher!!,
                                            variety = selectedVariety!!,
                                            trialStage = selectedTrialStage!!,
                                            season = selectedSeason!!
                                        )
                                    )
                                } else {
                                    showErrors = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isFormValid) Color(0xFF444444) else Color(0xFF2A2A2A),
                                contentColor = if (isFormValid) Color.White else Color.Gray,
                                disabledContainerColor = Color(0xFF2A2A2A),
                                disabledContentColor = Color.Gray
                            ),
                            // Button is always enabled to allow user to trigger validation
                            enabled = true 
                        ) {
                            Text(
                                "Run Classifier",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MetadataInputField(
    label: String,
    placeholder: String,
    selectedValue: String?,
    options: List<String>,
    onSelected: (String) -> Unit,
    errorMessage: String? = null
) {
    var expanded by remember { mutableStateOf(false) }
    val isError = errorMessage != null

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = Color.Gray,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Box {
            Surface(
                onClick = { expanded = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                color = Color.Black,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    1.dp,
                    if (isError) Color(0xFFCF6679) else Color(0xFF333333)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = selectedValue ?: placeholder,
                        color = if (selectedValue != null) Color.White else Color.Gray,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        Icons.Default.ArrowDropDown,
                        contentDescription = null,
                        tint = Color.Gray
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .background(Color(0xFF2A2A2A))
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option, color = Color.White) },
                        onClick = {
                            onSelected(option)
                            expanded = false
                        }
                    )
                }
            }
        }

        if (isError) {
            Text(
                text = errorMessage!!,
                color = Color(0xFFCF6679),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp)
            )
        }
    }
}

data class MetadataSelectionInput(
    val researcherName: String,
    val variety: String,
    val trialStage: String,
    val season: String
)

private fun cacheOptions(context: Context, res: List<String>, vars: List<String>) {
    val prefs = context.getSharedPreferences("amylens_cache", Context.MODE_PRIVATE)
    prefs.edit().apply {
        putString("res", res.joinToString("|"))
        putString("vars", vars.joinToString("|"))
        apply()
    }
}

private fun loadCachedOptions(context: Context, callback: (Pair<List<String>, List<String>>) -> Unit) {
    val prefs = context.getSharedPreferences("amylens_cache", Context.MODE_PRIVATE)
    val res = prefs.getString("res", "")?.split("|")?.filter { it.isNotEmpty() } ?: emptyList()
    val vars = prefs.getString("vars", "")?.split("|")?.filter { it.isNotEmpty() } ?: emptyList()
    callback(Pair(res, vars))
}
