package com.amylens.mobile.m1.data_handoff

import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.imgproc.Imgproc

/**
 * Converts an ARGB pixel array to CIELAB colour space and counts distinct grain regions.
 *
 * Algorithm:
 *  1. Build an OpenCV BGR [Mat] from the ARGB pixel array.
 *  2. Convert BGR → CIELAB via [Imgproc.cvtColor].
 *  3. Threshold the L (lightness) channel to isolate foreground grain pixels.
 *  4. Count connected components on the thresholded mask → grain count.
 *  5. Flatten the CIELAB [Mat] into a [FloatArray] for downstream handoff.
 */
object GrainSegmentor {

    // Lightness threshold: pixels with L > this value are considered grain foreground.
    // OpenCV scales L to [0, 255] in CV_8UC3 LAB images.
    private const val L_THRESHOLD = 30

    /**
     * @param pixels ARGB pixel array from the validated camera frame.
     * @param width  Frame width.
     * @param height Frame height.
     * @return [SegmentationResult] with real grain count and CIELAB data.
     */
    fun segment(pixels: IntArray, width: Int, height: Int): SegmentationResult {
        val bgrMat  = buildBgrMat(pixels, width, height)
        val labMat  = Mat()

        val conversionSuccess: Boolean
        val colorMappingSuccess: Boolean
        val grainCount: Int
        val labPixelArray: FloatArray

        try {
            Imgproc.cvtColor(bgrMat, labMat, Imgproc.COLOR_BGR2Lab)
            conversionSuccess = !labMat.empty()

            // ── Grain counting via connected components ────────────────────
            val channels = ArrayList<Mat>()
            Core.split(labMat, channels)
            val lChannel   = channels[0]           // L* channel, 0–255 in CV_8UC3
            val threshMask = Mat()

            Imgproc.threshold(
                lChannel, threshMask,
                L_THRESHOLD.toDouble(), 255.0,
                Imgproc.THRESH_BINARY
            )

            val labels = Mat()
            grainCount = Imgproc.connectedComponents(threshMask, labels) - 1 // subtract background label

            // ── Flatten LAB to FloatArray ──────────────────────────────────
            val labFloat = Mat()
            labMat.convertTo(labFloat, CvType.CV_32F)
            labPixelArray = FloatArray(width * height * 3)
            labFloat.get(0, 0, labPixelArray)

            // Verify every pixel mapped (no NaN/Inf introduced by conversion)
            colorMappingSuccess = labPixelArray.none { it.isNaN() || it.isInfinite() }

            // Release intermediates
            channels.forEach { it.release() }
            threshMask.release()
            labels.release()
            labFloat.release()

        } finally {
            bgrMat.release()
            labMat.release()
        }

        return SegmentationResult(
            grainCount          = grainCount.coerceAtLeast(0),
            labPixelArray       = labPixelArray,
            conversionSuccess   = conversionSuccess,
            colorMappingSuccess = colorMappingSuccess
        )
    }

    /**
     * Converts an ARGB [IntArray] into an OpenCV 3-channel BGR [Mat].
     */
    private fun buildBgrMat(pixels: IntArray, width: Int, height: Int): Mat {
        val mat = Mat(height, width, CvType.CV_8UC3)
        val row = ByteArray(width * 3)

        for (y in 0 until height) {
            for (x in 0 until width) {
                val argb  = pixels[y * width + x]
                val r     = ((argb shr 16) and 0xFF).toByte()
                val g     = ((argb shr 8)  and 0xFF).toByte()
                val b     = (argb           and 0xFF).toByte()
                val base  = x * 3
                row[base]     = b  // OpenCV is BGR
                row[base + 1] = g
                row[base + 2] = r
            }
            mat.put(y, 0, row)
        }

        return mat
    }
}
