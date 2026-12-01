package com.example.kble.vision

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.objdetect.ArucoDetector
import org.opencv.objdetect.DetectorParameters
import org.opencv.objdetect.Objdetect
import kotlin.math.hypot

data class DetectionAruco(
    val arucoId: Int,
    val largeurPx: Double
)

class ArucoAnalyzer(
    private val onDetections: (List<DetectionAruco>) -> Unit
) : ImageAnalysis.Analyzer {

    private val dictionnaire = Objdetect.getPredefinedDictionary(Objdetect.DICT_4X4_50)
    private val detector = ArucoDetector(dictionnaire, DetectorParameters())
    private var dernierTraitementMs = 0L

    override fun analyze(image: ImageProxy) {
        val now = System.currentTimeMillis()
        if (now - dernierTraitementMs < 100) { // ~10 FPS
            image.close()
            return
        }
        dernierTraitementMs = now

        try {
            val yPlane = image.planes[0]
            val buffer = yPlane.buffer
            val bytes = ByteArray(buffer.remaining())
            buffer.get(bytes)

            val matGris = Mat(image.height, image.width, CvType.CV_8UC1)
            matGris.put(0, 0, bytes)

            val coins = ArrayList<Mat>()
            val ids = Mat()
            detector.detectMarkers(matGris, coins, ids)

            val resultats = mutableListOf<DetectionAruco>()
            if (!ids.empty()) {
                for (i in 0 until ids.rows()) {
                    val id = ids.get(i, 0)[0].toInt()
                    val c = coins[i]
                    val c0 = c.get(0, 0); val c1 = c.get(0, 1)
                    val c2 = c.get(0, 2); val c3 = c.get(0, 3)

                    val largeurPx = (
                            hypot(c1[0] - c0[0], c1[1] - c0[1]) +
                                    hypot(c2[0] - c3[0], c2[1] - c3[1]) +
                                    hypot(c3[0] - c0[0], c3[1] - c0[1]) +
                                    hypot(c2[0] - c1[0], c2[1] - c1[1])
                            ) / 4.0

                    if (largeurPx > 10.0) {
                        resultats.add(DetectionAruco(id, largeurPx))
                    }
                }
            }

            onDetections(resultats)

            matGris.release()
            ids.release()
            coins.forEach { it.release() }
        } finally {
            image.close()
        }
    }
}