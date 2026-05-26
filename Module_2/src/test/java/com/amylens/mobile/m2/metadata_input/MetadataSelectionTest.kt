package com.amylens.mobile.m2.metadata_input

import org.junit.Test
import org.junit.Before
import org.junit.Assert.*

/**
 * Test suite for MetadataSelectionScreen form validation state tracking
 * MOB-006: Researcher Metadata Profile Mapping
 *
 * Verifies that UI submission actions are completely disabled when form validation states are invalid.
 */
class MetadataSelectionTest {

    private lateinit var metadataSelection: MetadataSelectionScreen

    @Before
    fun setUp() {
        metadataSelection = MetadataSelectionScreen()
    }

    /**
     * TASK 1: Verify submission is disabled when no researcher type is selected
     */
    @Test
    fun testSubmissionDisabledWhenResearcherTypeNotSelected() {
        // Given: MetadataSelectionScreen with no researcher type selected
        metadataSelection.setResearcherType(null)

        // When: Check if submission is enabled
        val isSubmissionEnabled = metadataSelection.isSubmissionEnabled()

        // Then: Submission should be disabled
        assertFalse("Submission should be disabled when researcher type is not selected", isSubmissionEnabled)
    }

    /**
     * TASK 1: Verify submission is disabled when institutional affiliation is empty
     */
    @Test
    fun testSubmissionDisabledWhenInstitutionalAffiliationEmpty() {
        // Given: Valid researcher type but empty institutional affiliation
        metadataSelection.setResearcherType("Clinical Researcher")
        metadataSelection.setInstitutionalAffiliation("")

        // When: Check if submission is enabled
        val isSubmissionEnabled = metadataSelection.isSubmissionEnabled()

        // Then: Submission should be disabled
        assertFalse("Submission should be disabled when institutional affiliation is empty", isSubmissionEnabled)
    }

    /**
     * TASK 1: Verify submission is disabled when study code is invalid
     */
    @Test
    fun testSubmissionDisabledWhenStudyCodeInvalid() {
        // Given: Valid researcher type and affiliation but invalid study code format
        metadataSelection.setResearcherType("Academic Researcher")
        metadataSelection.setInstitutionalAffiliation("Harvard Medical School")
        metadataSelection.setStudyCode("")  // Empty study code

        // When: Check if submission is enabled
        val isSubmissionEnabled = metadataSelection.isSubmissionEnabled()

        // Then: Submission should be disabled
        assertFalse("Submission should be disabled when study code is invalid", isSubmissionEnabled)
    }

    /**
     * TASK 1: Verify submission is enabled when all required fields are valid
     */
    @Test
    fun testSubmissionEnabledWhenAllFieldsValid() {
        // Given: All required fields are populated with valid values
        metadataSelection.setResearcherType("Clinical Researcher")
        metadataSelection.setInstitutionalAffiliation("Johns Hopkins University")
        metadataSelection.setStudyCode("STUDY-2024-001")

        // When: Check if submission is enabled
        val isSubmissionEnabled = metadataSelection.isSubmissionEnabled()

        // Then: Submission should be enabled
        assertTrue("Submission should be enabled when all required fields are valid", isSubmissionEnabled)
    }

    /**
     * TASK 1: Verify validation state is properly tracked for dynamic field updates
     */
    @Test
    fun testValidationStateUpdatesOnFieldChange() {
        // Given: Initial state with all fields valid
        metadataSelection.setResearcherType("Academic Researcher")
        metadataSelection.setInstitutionalAffiliation("Stanford University")
        metadataSelection.setStudyCode("STUDY-2024-002")

        assertTrue("Submission should be initially enabled", metadataSelection.isSubmissionEnabled())

        // When: User clears the researcher type
        metadataSelection.setResearcherType(null)

        // Then: Submission should immediately become disabled
        assertFalse("Submission should be disabled after clearing researcher type", metadataSelection.isSubmissionEnabled())

        // When: User selects a new researcher type
        metadataSelection.setResearcherType("Industry Researcher")

        // Then: Submission should become enabled again
        assertTrue("Submission should be enabled after selecting valid researcher type", metadataSelection.isSubmissionEnabled())
    }

    /**
     * TASK 1: Verify validation prevents edge case - whitespace-only inputs
     */
    @Test
    fun testSubmissionDisabledForWhitespaceOnlyInputs() {
        // Given: Fields populated with only whitespace
        metadataSelection.setResearcherType("Clinical Researcher")
        metadataSelection.setInstitutionalAffiliation("   ")  // Whitespace only
        metadataSelection.setStudyCode("STUDY-2024-003")

        // When: Check if submission is enabled
        val isSubmissionEnabled = metadataSelection.isSubmissionEnabled()

        // Then: Submission should be disabled for whitespace-only inputs
        assertFalse("Submission should be disabled when institutional affiliation contains only whitespace", isSubmissionEnabled)
    }
}
