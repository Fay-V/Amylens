package com.amylens.mobile.m2.metadata_input

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.content.Context
import com.amylens.mobile.m1.qr_and_device_setup.ServerConfigRepository
import com.amylens.mobile.m2.data_submission.ApiClientFactory
import kotlinx.coroutines.launch

/**
 * MetadataSelectionScreen - Jetpack Compose UI for researcher metadata capture
 * MOB-006: Researcher Metadata Profile Mapping
 *
 * Manages user data capture fields that enrich the ongoing AnalysisSession.
 * Form submissions are locked programmatically unless valid option entries are selected.
 */
@Composable
fun MetadataSelectionScreen(
    onRunClassifier: (metadata: MetadataSelectionInput) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    // Form state
    var selectedResearcher by remember { mutableStateOf<String?>(null) }
    var selectedVariety by remember { mutableStateOf<String?>(null) }
    var selectedTrialStage by remember { mutableStateOf<String?>(null) }
    var selectedSeason by remember { mutableStateOf<String?>(null) }
    
    // Data loading state
    var researchers by remember { mutableStateOf<List<String>>(emptyList()) }
    var varieties by remember { mutableStateOf<List<String>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isOfflineMode by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    // Fixed options
    val trialStages = listOf("Vegetative", "Reproductive", "Mature")
    val seasons = listOf("Dry Season 2025", "Wet Season 2025")
    
    // Load data on mount
    LaunchedEffect(Unit) {
        scope.launch {
            try {
                val baseUrl = ServerConfigRepository.getHostUrl(context) ?: "http://10.0.2.2:8080"
                val ssaid = ServerConfigRepository.getSsaid(context)
                
                val apiService = ApiClientFactory.createApiService(baseUrl)
                
                val usersResponse = apiService.getDeviceUsers(ssaid)
                val varietiesResponse = apiService.getVarieties()
                
                researchers = usersResponse.users
                varieties = varietiesResponse.varieties
                
                // Cache the results
                cacheOptions(context, usersResponse.users, varietiesResponse.varieties)
                
                isLoading = false
                isOfflineMode = false
                errorMessage = null
            } catch (e: Exception) {
                // Fallback to cached data
                loadCachedOptions(context) { (cachedResearchers, cachedVarieties) ->
                    researchers = cachedResearchers
                    varieties = cachedVarieties
                }
                isLoading = false
                isOfflineMode = true
                errorMessage = "Using cached data"
            }
        }
    }
    
    // Validate form
    val isFormValid = selectedResearcher != null &&
            selectedVariety != null &&
            selectedTrialStage != null &&
            selectedSeason != null
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.Top
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "New Session",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White
            )
            
            if (isOfflineMode) {
                Surface(
                    color = Color(0xFFFFEB3B),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Text(
                        "Offline - using cached data",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Black,
                        modifier = Modifier.padding(6.dp, 3.dp)
                    )
                }
            }
        }
        
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color.White)
            }
        } else {
            // Researcher Name field
            MetadataInputField(
                label = "Researcher Name",
                selectedValue = selectedResearcher,
                options = researchers,
                onSelected = { selectedResearcher = it },
                hasError = selectedResearcher == null,
                errorMessage = if (selectedResearcher == null) "Required — select a researcher" else null,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            // Rice Variety field
            MetadataInputField(
                label = "Rice Variety",
                selectedValue = selectedVariety,
                options = varieties,
                onSelected = { selectedVariety = it },
                hasError = selectedVariety == null,
                errorMessage = if (selectedVariety == null) "Required — select a variety" else null,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            // Trial Stage field
            MetadataInputField(
                label = "Trial Stage",
                selectedValue = selectedTrialStage,
                options = trialStages,
                onSelected = { selectedTrialStage = it },
                hasError = selectedTrialStage == null,
                errorMessage = if (selectedTrialStage == null) "Required — select a trial stage" else null,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            // Season field
            MetadataInputField(
                label = "Season",
                selectedValue = selectedSeason,
                options = seasons,
                onSelected = { selectedSeason = it },
                hasError = selectedSeason == null,
                errorMessage = if (selectedSeason == null) "Required — select a season" else null,
                modifier = Modifier.padding(bottom = 32.dp)
            )
            
            // Run Classifier button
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
                    }
                },
                enabled = isFormValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isFormValid) MaterialTheme.colorScheme.primary else Color.Gray,
                    disabledContainerColor = Color.Gray
                )
            ) {
                Text("Run Classifier", color = Color.White)
            }
        }
    }
}

@Composable
fun MetadataInputField(
    label: String,
    selectedValue: String?,
    options: List<String>,
    onSelected: (String) -> Unit,
    hasError: Boolean = false,
    errorMessage: String? = null,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    
    Column(modifier = modifier.fillMaxWidth()) {
        // Label
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.LightGray,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        // Dropdown
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Color.White
                ),
                border = androidx.compose.material3.BorderStroke(
                    1.dp,
                    if (hasError) MaterialTheme.colorScheme.error else Color.Gray
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedValue ?: "Select ${label.lowercase()}...",
                        color = if (selectedValue != null) Color.White else Color.Gray,
                        style = MaterialTheme.typography.bodyMedium,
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
                    .fillMaxWidth(0.9f)
                    .background(Color(0xFF222222))
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                option,
                                color = Color.White
                            )
                        },
                        onClick = {
                            onSelected(option)
                            expanded = false
                        },
                        modifier = Modifier.background(Color(0xFF222222))
                    )
                }
            }
        }
        
        // Error message
        if (hasError && errorMessage != null) {
            Text(
                errorMessage,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 6.dp)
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

private fun cacheOptions(
    context: Context,
    researchers: List<String>,
    varieties: List<String>
) {
    val prefs = context.getSharedPreferences("amylens_metadata_cache", Context.MODE_PRIVATE)
    prefs.edit().apply {
        putString("researchers", researchers.joinToString("|"))
        putString("varieties", varieties.joinToString("|"))
        putLong("cache_time", System.currentTimeMillis())
        apply()
    }
}

private fun loadCachedOptions(
    context: Context,
    callback: (Pair<List<String>, List<String>>) -> Unit
) {
    val prefs = context.getSharedPreferences("amylens_metadata_cache", Context.MODE_PRIVATE)
    val researchers = prefs.getString("researchers", "")?.split("|")?.filter { it.isNotEmpty() } ?: emptyList()
    val varieties = prefs.getString("varieties", "")?.split("|")?.filter { it.isNotEmpty() } ?: emptyList()
    callback(Pair(researchers, varieties))
}

        }

        // Validate institutional affiliation (not empty/null and not whitespace-only)
        if (institutionalAffiliation.isNullOrBlank()) {
            return false
        }

        // Validate study code
        if (studyCode.isNullOrEmpty()) {
            return false
        }

        // All validations passed
        return true
    }

    /**
     * Get current form state for debugging or UI binding
     */
    fun getFormState(): FormState {
        return FormState(
            researcherType = researcherType,
            institutionalAffiliation = institutionalAffiliation,
            studyCode = studyCode,
            isValid = isSubmissionEnabled()
        )
    }

    /**
     * Reset form to initial state
     */
    fun resetForm() {
        researcherType = null
        institutionalAffiliation = null
        studyCode = null
    }

    /**
     * Data class representing form state
     */
    data class FormState(
        val researcherType: String?,
        val institutionalAffiliation: String?,
        val studyCode: String?,
        val isValid: Boolean
    )
}
