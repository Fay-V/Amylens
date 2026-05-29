# Fix 500 Internal Server Error (Database Mismatch)

This plan addresses the `500 Internal Server Error` received from the backend during session submission. Although the request format satisfies the validator (using `deviceSsaid`), the backend database is likely rejecting the data due to column length constraints or date parsing issues.

## Proposed Changes

### 1. Robust Timestamp Formatting
- **Goal**: Align the timestamp format with the successful samples provided (no milliseconds).
- **Changes**: Update the `utcFormatter` in [SubmissionManager.kt](file:///C:/Users/jonma/OneDrive/Documents/GitHub/Amylens/app/module_2/src/main/java/com/amylens/mobile/m2/submission_and_sync/SubmissionManager.kt) to use `yyyy-MM-dd'T'HH:mm:ss'Z'`.

### 2. Image Hash Compatibility
- **Goal**: Ensure the `imageHash` fits within standard database column limits (e.g., 40 or 64 chars). While SHA-256 is 64 chars, some legacy systems prefer 32 (MD5) or 40 (SHA-1). I will shorten it to 40 characters to be safe.
- **Changes**: Update `generateImageHash` in [SubmissionManager.kt](file:///C:/Users/jonma/OneDrive/Documents/GitHub/Amylens/app/module_2/src/main/java/com/amylens/mobile/m2/submission_and_sync/SubmissionManager.kt) to return only the first 40 characters of the SHA-256 hex string.

### 3. Dual-Field Compatibility (Optional/Safety)
- **Goal**: Satisfy both the validator and potential database mapping mismatches.
- **Changes**: Update `SessionRequest` in [ApiClient.kt](file:///C:/Users/jonma/OneDrive/Documents/GitHub/Amylens/app/module_2/src/main/java/com/amylens/mobile/m2/submission_and_sync/ApiClient.kt) to include BOTH `deviceSsaid` and `deviceSsid`. This ensures that if the validator wants one but the database wants the other, the request always contains both.

---

## Technical Details

### Updated DTO (ApiClient.kt)
```kotlin
data class SessionRequest(
    val deviceSsaid: String,
    val deviceSsid: String, // Mirror field for database compatibility
    val userName: String,
    // ...
)
```

### Updated Formatter (SubmissionManager.kt)
```kotlin
// Remove .SSS
private val utcFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'")
    .withZone(ZoneId.of("UTC"))
```

---

## Verification Plan

### Manual Verification
1. **Log Inspection**: Perform a test submission and verify in Logcat that:
    - The JSON payload contains both `deviceSsaid` and `deviceSsid`.
    - Timestamps look like `2026-05-29T08:15:26Z` (no dots/milliseconds).
    - `imageHash` is exactly 40 characters long.
2. **Success Check**: Verify that the server returns a 201 Created or 200 OK.
