package com.amylens.mobile.m1.data_handoff

import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc

/**
 * Converts an ARGB pixel array to CIELAB colour space and counts distinct grain regions.
 *
 * Algorithm:
 *  1. Build an OpenCV BGR [Mat] from the ARGB pixel array.
 *  2. Convert BGR → CIELAB via [Imgproc.cvtColor].
 *  3. Invert-threshold the L channel to isolate dark iodine-stained grains
 *     against a bright white background.
 *  4. Apply morphological opening to remove sub-grain noise.
 *  5. Distance-transform + local-maxima seeding → watershed to separate
 *     touching/overlapping grains before counting.
 *  6. Count connected components filtered by minimum area → grain count.
 *  7. Flatten the CIELAB [Mat] into a [FloatArray] for downstream handoff.
 *
 * Note: iodine-stained rice grains are dark (low L) against white background
 * (high L), so THRESH_BINARY_INV is correct — foreground = dark pixels.
 */
object GrainSegmentor {

    // Pixels with L < this value are considered grain foreground (dark stained grains).
    // OpenCV scales L to [0, 255] in CV_8UC3 LAB images.
    // White paper sits at ~240+; iodine-stained grains typically fall below 180.
    private const val L_THRESHOLD = 180.0

    // Morphological kernel size for opening (noise removal before distance transform).
    // Increased from 3 to 5 to better close small holes inside grain blobs.
    private const val MORPH_KERNEL_SIZE = 5.0

    // Distance-transform foreground threshold (fraction of max distance value).
    // Pixels whose distance-to-background exceeds this fraction of the image maximum
    // are treated as definite foreground seed points for watershed.
    // 0.5 works well for roughly circular grains; lower if grains are very elongated.
    private const val DIST_FOREGROUND_RATIO = 0.5

    // Minimum connected component area in pixels to count as a grain.
    // At 640px max dimension, individual rice grains occupy roughly 30–200px.
    private const val MIN_GRAIN_AREA = 30

    fun segment(pixels: IntArray, width: Int, height: Int): SegmentationResult {
        val bgrMat = buildBgrMat(pixels, width, height)
        val labMat = Mat()

        val conversionSuccess: Boolean
        val colorMappingSuccess: Boolean
        val grainCount: Int
        val labPixelArray: FloatArray

        try {
            Imgproc.cvtColor(bgrMat, labMat, Imgproc.COLOR_BGR2Lab)
            conversionSuccess = !labMat.empty()

            // ── Threshold L channel (inverted — dark grains on bright background) ──
            val channels = ArrayList<Mat>()
            Core.split(labMat, channels)
            val lChannel   = channels[0]
            val threshMask = Mat()

            // THRESH_BINARY_INV: pixels with L < L_THRESHOLD → 255 (foreground grain)
            //                    pixels with L ≥ L_THRESHOLD → 0   (background paper)
            Imgproc.threshold(
                lChannel, threshMask,
                L_THRESHOLD, 255.0,
                Imgproc.THRESH_BINARY_INV
            )

            // ── Morphological opening to remove sub-grain noise blobs ─────────────
            val kernel = Imgproc.getStructuringElement(
                Imgproc.MORPH_ELLIPSE,
                Size(MORPH_KERNEL_SIZE, MORPH_KERNEL_SIZE)
            )
            val cleanMask = Mat()
            Imgproc.morphologyEx(threshMask, cleanMask, Imgproc.MORPH_OPEN, kernel)

            // ── Distance transform → sure-foreground seeds ────────────────────────
            // Each pixel's value = its distance to the nearest background pixel.
            // Local maxima (far from any edge) are the centres of individual grains.
            val distMat = Mat()
            Imgproc.distanceTransform(cleanMask, distMat, Imgproc.DIST_L2, 5)

            // Normalise so we can apply a ratio threshold
            val normDist = Mat()
            Core.normalize(distMat, normDist, 0.0, 1.0, Core.NORM_MINMAX)

            // Sure-foreground: pixels whose normalised distance exceeds the ratio
            val sureFg = Mat()
            Imgproc.threshold(
                normDist, sureFg,
                DIST_FOREGROUND_RATIO, 255.0,
                Imgproc.THRESH_BINARY
            )
            sureFg.convertTo(sureFg, CvType.CV_8U)

            // ── Watershed to separate touching grains ─────────────────────────────
            // We create a marker image:
            //   background = 1
            //   unknown (border between fg/bg) = 0
            //   each sure-foreground component labelled 2, 3, 4, …
            val sureBg = Mat()
            val dilateKernel = Imgproc.getStructuringElement(
                Imgproc.MORPH_ELLIPSE,
                Size(MORPH_KERNEL_SIZE, MORPH_KERNEL_SIZE)
            )
            Imgproc.dilate(cleanMask, sureBg, dilateKernel)

            // Label the sure-foreground connected components
            val fgLabels    = Mat()
            val fgStats     = Mat()
            val fgCentroids = Mat()
            val numFgLabels = Imgproc.connectedComponentsWithStats(
                sureFg, fgLabels, fgStats, fgCentroids
            )

            // Build the watershed marker mat (CV_32S) using bulk operations —
            // avoids per-pixel put() calls and the CV_32S/double type mismatch.
            //
            // Layout:
            //   0  = unknown (border zone between sure-fg and sure-bg)
            //   1  = sure background
            //   2+ = individual grain seeds (fg label k → marker k+1)

            // Step A: sure-background → 1 everywhere sureBg > 0
            val bgMask32S = Mat()
            sureBg.convertTo(bgMask32S, CvType.CV_32S)   // values 0 or 255
            val markers = Mat.zeros(cleanMask.size(), CvType.CV_32S)
            Core.divide(bgMask32S, org.opencv.core.Scalar(255.0), bgMask32S)
            bgMask32S.copyTo(markers)

            // Step B: sure-foreground labels → shift by +1 so they sit above bg=1
            // fgLabels is CV_32S with values 0 (background) .. numFgLabels-1
            val fgLabels32S = Mat()
            fgLabels.convertTo(fgLabels32S, CvType.CV_32S)
            val fgShifted = Mat()
            Core.add(fgLabels32S, org.opencv.core.Scalar(1.0), fgShifted)
            // Only copy pixels that were actually labelled (original label > 0)
            val fgMask = Mat()
            Core.compare(fgLabels32S, org.opencv.core.Scalar(0.0), fgMask, Core.CMP_GT)
            fgShifted.copyTo(markers, fgMask)

            bgMask32S.release()
            fgLabels32S.release()
            fgShifted.release()
            fgMask.release()

            // Watershed requires a 3-channel 8-bit image
            val bgrForWatershed = Mat()
            Imgproc.cvtColor(lChannel, bgrForWatershed, Imgproc.COLOR_GRAY2BGR)
            Imgproc.watershed(bgrForWatershed, markers)
            // After watershed, markers == -1 at boundaries; each separated grain has a
            // unique positive integer label > 1 (label 1 is background).

            // ── Count watershed regions filtered by minimum area ──────────────────
            // Read the entire markers mat in one JNI call (CV_32S → IntArray),
            // then histogram in Kotlin — much faster than per-pixel get() calls.
            val markerData = IntArray(width * height)
            markers.get(0, 0, markerData)
            val labelAreaMap = mutableMapOf<Int, Int>()
            for (lbl in markerData) {
                if (lbl > 1) { // skip background (1) and boundary (-1)
                    labelAreaMap[lbl] = (labelAreaMap[lbl] ?: 0) + 1
                }
            }
            grainCount = labelAreaMap.values.count { it >= MIN_GRAIN_AREA }

            // ── Flatten LAB to FloatArray ──────────────────────────────────────────
            val labFloat = Mat()
            labMat.convertTo(labFloat, CvType.CV_32F)
            labPixelArray = FloatArray(width * height * 3)
            labFloat.get(0, 0, labPixelArray)

            colorMappingSuccess = labPixelArray.none { it.isNaN() || it.isInfinite() }

            channels.forEach { it.release() }
            threshMask.release()
            cleanMask.release()
            distMat.release()
            normDist.release()
            sureFg.release()
            sureBg.release()
            fgLabels.release()
            fgStats.release()
            fgCentroids.release()
            markers.release()
            bgrForWatershed.release()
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

    private fun buildBgrMat(pixels: IntArray, width: Int, height: Int): Mat {
        val mat = Mat(height, width, CvType.CV_8UC3)
        val row = ByteArray(width * 3)

        for (y in 0 until height) {
            for (x in 0 until width) {
                val argb = pixels[y * width + x]
                val r    = ((argb shr 16) and 0xFF).toByte()
                val g    = ((argb shr 8)  and 0xFF).toByte()
                val b    = (argb           and 0xFF).toByte()
                val base = x * 3
                row[base]     = b
                row[base + 1] = g
                row[base + 2] = r
            }
            mat.put(y, 0, row)
        }

        return mat
    }
}