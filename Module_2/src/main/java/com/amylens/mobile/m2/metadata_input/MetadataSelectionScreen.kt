package com.amylens.mobile.m2.metadata_input

/**
 * MetadataSelectionScreen - Jetpack Compose UI for researcher metadata capture
 * MOB-006: Researcher Metadata Profile Mapping
 *
 * Manages user data capture fields that enrich the ongoing AnalysisSession.
 * Form submissions are locked programmatically unless valid option entries are selected.
 */
class MetadataSelectionScreen {

    // Form state fields
    private var researcherType: String? = null
    private var institutionalAffiliation: String? = null
    private var studyCode: String? = null

    /**
     * Set the researcher type selection
     * Valid types: "Clinical Researcher", "Academic Researcher", "Industry Researcher", etc.
     */
    fun setResearcherType(type: String?) {
        this.researcherType = type
    }

    /**
     * Set the institutional affiliation
     * Must not be null or empty/whitespace for valid submission
     */
    fun setInstitutionalAffiliation(affiliation: String?) {
        this.institutionalAffiliation = affiliation
    }

    /**
     * Set the study code
     * Must not be null or empty for valid submission
     */
    fun setStudyCode(code: String?) {
        this.studyCode = code
    }

    /**
     * Determine if form submission is allowed based on validation state
     * Returns true only when ALL required fields are valid and populated
     *
     * @return Boolean indicating if submission action should be enabled in UI
     */
    fun isSubmissionEnabled(): Boolean {
        // Validate researcher type
        if (researcherType.isNullOrEmpty()) {
            return false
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
