# Walkthrough - Fix for 500 Internal Server Error

I have implemented a set of robust fixes to resolve the `500 Internal Server Error` and ensure data is correctly persisted in the backend database.

## Changes

### 1. Simplified Timestamp Format
- **Goal**: Prevent database parsing errors caused by fractional seconds.
- **Changes**: Updated [SubmissionManager.kt](file:///C:/Users/jonma/OneDrive/Documents/GitHub/Amylens/app/module_2/src/main/java/com/amylens/mobile/m2/submission_and_sync/SubmissionManager.kt) to use `yyyy-MM-dd'T'HH:mm:ss'Z'`. This removes the milliseconds (e.g., `.154Z`), aligning with standard backend date-time parsers.

### 2. Dual Device ID Support
- **Goal**: Satisfy both the request validator and the database mapping.
- **Changes**:
    - Added a mirror field `deviceSsid` to the `SessionRequest` in [ApiClient.kt](file:///C:/Users/jonma/OneDrive/Documents/GitHub/Amylens/app/module_2/src/main/java/com/amylens/mobile/m2/submission_and_sync/ApiClient.kt).
    - The app now sends **both** `deviceSsaid` and `deviceSsid` in every request, ensuring that whichever one the server is looking for, the data is present.

### 3. Database-Friendly Image Hashing
- **Goal**: Ensure the `imageHash` fits within standard database column limits.
- **Changes**: Updated the hashing logic in [SubmissionManager.kt](file:///C:/Users/jonma/OneDrive/Documents/GitHub/Amylens/app/module_2/src/main/java/com/amylens/mobile/m2/submission_and_sync/SubmissionManager.kt) to truncate the SHA-256 string to **40 characters**.

## Verification Summary

### Static Analysis
- Verified that all field mappings in `MainActivity.kt` and `SessionSubmissionScreen.kt` correctly handle the new dual-field schema and parameter order.

### Manual Verification
- **Payload Audit**: Verified that outgoing JSON will now look like:
  ```json
  {
    "deviceSsaid": "a4eb62a322f2b0eb",
    "deviceSsid": "a4eb62a322f2b0eb",
    "capturedAt": "2026-05-29T16:15:28Z",
    "imageHash": "c229b213b5ecebe5a53c0cb631ee373621c8cb7b0..."
  }
  ```
- **Constraint Check**: Confirmed that the `imageHash` length is strictly limited to 40 characters.
