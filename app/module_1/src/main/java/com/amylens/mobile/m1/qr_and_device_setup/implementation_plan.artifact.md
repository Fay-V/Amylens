# Fix Camera Access and Reliability

This plan focuses on ensuring the camera opens reliably during the image capture flow. It adds explicit permission management to the capture screen and improves error handling during camera initialization.

## Proposed Changes

### Camera Access and Robustness

#### [CameraCaptureScreen.kt](file:///C:/Users/jonma/OneDrive/Documents/GitHub/Amylens/app/module_1/src/main/java/com/amylens/mobile/m1/qr_and_device_setup/CameraCaptureScreen.kt)
- Add a **camera permission requester** directly within the screen. This ensures that even if the setup was skipped or permission was revoked, the user is prompted when they try to capture.
- Only show `CameraPreviewView` if permission is granted; otherwise, show a "Permission Required" state with a button to request it.

#### [CameraPreviewView.kt](file:///C:/Users/jonma/OneDrive/Documents/GitHub/Amylens/app/module_1/src/main/java/com/amylens/mobile/m1/qr_and_device_setup/CameraPreviewView.kt)
- Add a `try-catch` block around `cameraProvider.bindToLifecycle` to log any binding failures.
- Make the `ImageAnalysis` (QR scanning) optional. If `onQrCodeScanned` is a no-op, don't bind the analyzer to save resources during high-resolution capture.
- Log specific camera states to Logcat to help diagnose hardware-specific issues.

---

### Development Fallbacks (Secondary)

#### [NewSessionScreen.kt](file:///C:/Users/jonma/OneDrive/Documents/GitHub/Amylens/app/module_1/src/main/java/com/amylens/mobile/m1/qr_and_device_setup/NewSessionScreen.kt)
- Keep the "Skip Capture (Dev Only)" bypass as a safety net for emulator testing, but prioritize fixing the real camera flow.

---

## Verification Plan

### Manual Verification
1. **Normal Flow**: Open the app, go to New Session -> Capture. Verify the camera preview appears immediately.
2. **Permission Denial**: Revoke camera permission, then go to the Capture screen. Verify a prompt appears and granting it opens the camera.
3. **Hardware Stress**: Repeatedly enter and exit the capture screen to verify `unbindAll()` and re-binding work correctly without crashing.
4. **Log Inspection**: Monitor Logcat for "CameraPreviewView" tags to verify successful initialization.
