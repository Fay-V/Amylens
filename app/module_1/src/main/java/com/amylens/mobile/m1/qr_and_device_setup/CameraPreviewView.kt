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
    onQrCodeScanned: (String) -> Unit,
    captureRequested: MutableState<Boolean>? = null,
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

                val imageAnalyzer = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also {
                        it.setAnalyzer(
                            ContextCompat.getMainExecutor(context),
                            QRCodeAnalyzer(onQrCodeScanned)
                        )
                    }

                val useCases = mutableListOf(preview, imageAnalyzer)

                if (captureRequested != null && onFrameCaptured != null) {
                    val imageCapture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()
                    imageCaptureRef.clear()
                    imageCaptureRef.add(imageCapture)
                    useCases.add(imageCapture)
                }

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    *useCases.toTypedArray()
                )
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

                            val maxDim = 640
                            val scale = minOf(
                                maxDim.toFloat() / original.width,
                                maxDim.toFloat() / original.height,
                                1f
                            )
                            val bitmap = if (scale < 1f) {
                                Bitmap.createScaledBitmap(
                                    original,
                                    (original.width * scale).toInt(),
                                    (original.height * scale).toInt(),
                                    true
                                ).also { original.recycle() }
                            } else {
                                original
                            }

                            val width  = bitmap.width
                            val height = bitmap.height
                            val pixels = IntArray(width * height)
                            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
                            bitmap.recycle()

                            onFrameCaptured(pixels, width, height)
                        } catch (e: Exception) {
                            android.util.Log.e("CameraPreviewView", "Capture failed: ${e::class.simpleName}: ${e.message}", e)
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