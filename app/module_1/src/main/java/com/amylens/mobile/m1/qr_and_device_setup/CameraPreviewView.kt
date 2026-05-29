package com.amylens.mobile.m1.qr_and_device_setup

import android.graphics.Bitmap
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner

@Composable
fun CameraPreviewView(
    modifier: Modifier = Modifier,
    onQrCodeScanned: ((String) -> Unit)? = null,
    captureRequested: MutableState<Boolean>? = null,
    // Size in pixels of the centre ROI box shown in CameraCaptureScreen.
    // When non-zero, the captured bitmap is cropped to this square before pixels
    // are passed to onFrameCaptured — so GrainSegmentor never sees background.
    // Pass 0 to disable cropping (e.g. in QR scan mode).
    roiSizePx: Int = 0,
    onFrameCaptured: ((pixels: IntArray, width: Int, height: Int) -> Unit)? = null
) {
    val context        = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView    = remember { PreviewView(context) }
    val imageCaptureRef = remember { mutableListOf<ImageCapture>() }

    AndroidView(
        factory = {
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()

                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                val useCases = mutableListOf<androidx.camera.core.UseCase>(preview)

                // Only add QR analyzer if a callback is provided and we aren't primarily capturing
                if (onQrCodeScanned != null && captureRequested == null) {
                    val imageAnalyzer = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also {
                            it.setAnalyzer(
                                ContextCompat.getMainExecutor(context),
                                QRCodeAnalyzer(onQrCodeScanned)
                            )
                        }
                    useCases.add(imageAnalyzer)
                }

                if (captureRequested != null && onFrameCaptured != null) {
                    val imageCapture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()
                    imageCaptureRef.clear()
                    imageCaptureRef.add(imageCapture)
                    useCases.add(imageCapture)
                }

                try {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        *useCases.toTypedArray()
                    )
                    android.util.Log.d("CameraPreviewView", "Camera bound successfully with ${useCases.size} use cases")
                } catch (e: Exception) {
                    android.util.Log.e("CameraPreviewView", "Use case binding failed", e)
                }
            }, ContextCompat.getMainExecutor(context))

            previewView
        },
        modifier = modifier
    )

    if (captureRequested != null && onFrameCaptured != null) {
        LaunchedEffect(captureRequested.value) {
            if (!captureRequested.value) return@LaunchedEffect
            val imageCapture = imageCaptureRef.firstOrNull() ?: return@LaunchedEffect

            imageCapture.takePicture(
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                        try {
                            val original = image.toBitmap()
                            image.close()

                            if (original.width == 0 || original.height == 0) {
                                captureRequested.value = false
                                return
                            }

                            // ── Downsample to max 640px on the longest side ───────
                            val maxDim = 640
                            val scale = minOf(
                                maxDim.toFloat() / original.width,
                                maxDim.toFloat() / original.height,
                                1f
                            )
                            val scaled = if (scale < 1f) {
                                Bitmap.createScaledBitmap(
                                    original,
                                    (original.width  * scale).toInt(),
                                    (original.height * scale).toInt(),
                                    true
                                ).also { original.recycle() }
                            } else {
                                original
                            }

                            // ── Crop to the centre ROI box ────────────────────────
                            // The overlay drawn in CameraCaptureScreen is roiSizePx
                            // wide on the *screen*. The camera bitmap is scaled down
                            // from the full sensor resolution, so we need to map the
                            // ROI from screen coordinates into bitmap coordinates.
                            //
                            // The PreviewView fills the screen (fillMaxSize). The
                            // bitmap's shorter dimension maps to the PreviewView's
                            // shorter screen dimension via the same scale factor used
                            // to downscale above (plus sensor→screen scaling handled
                            // by CameraX). A simpler and device-agnostic approach:
                            // use the ratio of roiSizePx to the actual screen
                            // display metrics.
                            //
                            // We take the conservative route: treat roiSizePx as a
                            // fraction of the screen's *shorter* dimension, then
                            // apply that fraction to the bitmap's shorter dimension.
                            val bitmap = if (roiSizePx > 0) {
                                val dm = context.resources.displayMetrics
                                val screenShort = minOf(dm.widthPixels, dm.heightPixels)

                                // Fraction of the short screen edge that the ROI covers
                                val roiFraction = roiSizePx.toFloat() / screenShort

                                // Apply that fraction to the bitmap's short edge
                                val bmpShort = minOf(scaled.width, scaled.height)
                                val cropPx   = (bmpShort * roiFraction).toInt()
                                    .coerceAtMost(minOf(scaled.width, scaled.height))
                                    .coerceAtLeast(1)

                                val cx = scaled.width  / 2
                                val cy = scaled.height / 2
                                val x1 = (cx - cropPx / 2).coerceAtLeast(0)
                                val y1 = (cy - cropPx / 2).coerceAtLeast(0)
                                // Make sure the crop doesn't exceed bitmap bounds
                                val actualW = cropPx.coerceAtMost(scaled.width  - x1)
                                val actualH = cropPx.coerceAtMost(scaled.height - y1)

                                Bitmap.createBitmap(scaled, x1, y1, actualW, actualH)
                                    .also { scaled.recycle() }
                            } else {
                                scaled
                            }

                            val width  = bitmap.width
                            val height = bitmap.height
                            val pixels = IntArray(width * height)
                            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
                            bitmap.recycle()

                            onFrameCaptured(pixels, width, height)
                        } catch (e: Exception) {
                            android.util.Log.e(
                                "CameraPreviewView",
                                "Capture failed: ${e::class.simpleName}: ${e.message}",
                                e
                            )
                        } finally {
                            captureRequested.value = false
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        captureRequested.value = false
                    }
                }
            )
        }
    }
}