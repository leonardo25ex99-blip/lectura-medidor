package com.leonardo.medidorluz.logic

import androidx.compose.ui.geometry.Offset
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Detector de manecillas por visión clásica: desde el centro de cada carátula
 * lanza rayos cada 2° y busca la dirección más oscura / más saturada (la manecilla).
 */
object NeedleDetector {

    fun detect(pixels: IntArray, w: Int, h: Int, centers: List<Offset>, radius: Float): List<Float> =
        centers.map { detectOne(pixels, w, h, it.x, it.y, radius) }

    private fun detectOne(px: IntArray, w: Int, h: Int, cx: Float, cy: Float, radius: Float): Float {
        val steps = 180
        val scores = FloatArray(steps)
        val rMin = radius * 0.14f
        val rMax = radius * 0.62f
        val samples = 32
        for (k in 0 until steps) {
            val a = Math.toRadians(k * 2.0)
            val dx = sin(a).toFloat()
            val dy = -cos(a).toFloat()
            var sum = 0f
            var cnt = 0
            for (j in 0 until samples) {
                val r = rMin + (rMax - rMin) * j / (samples - 1)
                val x = (cx + dx * r).toInt()
                val y = (cy + dy * r).toInt()
                if (x in 0 until w && y in 0 until h) {
                    sum += darkness(px[y * w + x])
                    cnt++
                }
            }
            scores[k] = if (cnt > 0) sum / cnt else 0f
        }
        var best = 0
        var bestV = -1f
        for (k in 0 until steps) {
            val v = scores[(k - 1 + steps) % steps] * 0.25f + scores[k] * 0.5f + scores[(k + 1) % steps] * 0.25f
            if (v > bestV) {
                bestV = v
                best = k
            }
        }
        // Refinamiento sub-paso con parábola
        val l = scores[(best - 1 + steps) % steps]
        val c = scores[best]
        val r = scores[(best + 1) % steps]
        val denom = l - 2 * c + r
        val shift = if (denom != 0f) (0.5f * (l - r) / denom).coerceIn(-0.5f, 0.5f) else 0f
        return ((best + shift) * 2f + 360f) % 360f
    }

    private fun darkness(p: Int): Float {
        val r = (p shr 16) and 0xff
        val g = (p shr 8) and 0xff
        val b = p and 0xff
        val lum = 0.299f * r + 0.587f * g + 0.114f * b
        val sat = (max(r, max(g, b)) - min(r, min(g, b))).toFloat()
        return (255f - lum) + 0.6f * sat
    }
}
