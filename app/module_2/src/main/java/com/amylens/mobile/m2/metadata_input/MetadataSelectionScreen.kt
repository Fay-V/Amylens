package com.amylens.mobile.m2.metadata_input

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    // Fixed options
    val trialStages = listOf("OYT", "PYT", "MET", "NCT")
    val seasons = listOf("Dry", "Wet")
    
    // Load data on mount
    LaunchedEffect(Unit) {
        loadMetadataOptions(context, scope) { result ->
            result.onSuccess { (researcherList, varietyList) ->
                researchers = researcherList
                varieties = varietyList
                isLoading = false
                errorMessage = null
            }
            result.onFailure { error ->
                errorMessage = error.message ?: "Failed to load options"
                // Fallback to cached data or empty lists
                isLoading = false
                loadCachedOptions(context) { (cachedResearchers, cachedVarieties) ->
                    researchers = cachedResearchers
                    varieties = cachedVarieties
                }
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
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Metadata Selection",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(bottom = 24.dp)
        )
        
        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.padding(32.dp))
        }
        
        if (errorMessage != null) {
            Text(
                errorMessage!!,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .padding(8.dp)
                    .fillMaxWidth()
            )
        }
        
        // Researcher dropdown
        DropdownField(
            label = "Researcher Name",
            selectedValue = selectedResearcher,
            options = researchers,
            onSelected = { selectedResearcher = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        )
        
        // Variety dropdown
        DropdownField(
            label = "Rice Variety",
            selectedValue = selectedVariety,
            options = varieties,
            onSelected = { selectedVariety = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        )
        
        // Trial Stage dropdown
        DropdownField(
            label = "Trial Stage",
            selectedValue = selectedTrialStage,
            options = trialStages,
            onSelected = { selectedTrialStage = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        )
        
        // Season dropdown
        DropdownField(
            label = "Season",
            selectedValue = selectedSeason,
            options = seasons,
            onSelected = { selectedSeason = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp)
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
            enabled = isFormValid && !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("Run Classifier")
        }
    }
}

@Composable
fun DropdownField(
    label: String,
    selectedValue: String?,
    options: List<String>,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    
    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        ) {
            Text(
                text = selectedValue ?: label,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            )
        }
        
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

data class MetadataSelectionInput(
    val researcherName: String,
    val variety: String,
    val trialStage: String,
    val season: String
)

private suspend fun loadMetadataOptions(
    context: Context,
    scope: androidx.compose.runtime.CoroutineScope,
    callback: (Result<Pair<List<String>, List<String>>>) -> Unit
) {
    scope.launch {
        try {
            val baseUrl = ServerConfigRepository.getHostUrl(context) ?: "http://10.0.2.2:8080"
            val ssaid = ServerConfigRepository.getSsaid(context)
            
            val apiService = ApiClientFactory.createApiService(baseUrl)
            
            val usersResponse = apiService.getDeviceUsers(ssaid)
            val varietiesResponse = apiService.getVarieties()
            
            // Cache the results
            cacheOptions(context, usersResponse.users, varietiesResponse.varieties)
            
            callback(Result.success(
                Pair(usersResponse.users, varietiesResponse.varieties)
            ))
        } catch (e: Exception) {
            callback(Result.failure(e))
        }
    }
}

private fun cacheOptions(
    context: Context,
    researchers: List<String>,
    varieties: List<String>
) {
    val prefs = context.getSharedPreferences("amylens_metadata_cache", Context.MODE_PRIVATE)
    prefs.edit().apply {
        putString("researchers", researchers.joinToString(","))
        putString("varieties", varieties.joinToString(","))
        apply()
    }
}

private fun loadCachedOptions(
    context: Context,
    callback: (Pair<List<String>, List<String>>) -> Unit
) {
    val prefs = context.getSharedPreferences("amylens_metadata_cache", Context.MODE_PRIVATE)
    val researchers = prefs.getString("researchers", "")?.split(",")?.filter { it.isNotEmpty() } ?: emptyList()
    val varieties = prefs.getString("varieties", "")?.split(",")?.filter { it.isNotEmpty() } ?: emptyList()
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
