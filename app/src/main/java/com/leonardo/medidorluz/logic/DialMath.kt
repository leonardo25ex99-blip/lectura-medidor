package com.leonardo.medidorluz.logic

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Lógica de lectura de un medidor de carátulas (5 relojes). */
object DialMath {
    const val DIALS = 5
    const val MAX = 100000
    val multipliers = intArrayOf(10000, 1000, 100, 10, 1)
    val labels = listOf("10,000", "1,000", "100", "10", "1")

    fun multipliersFor(n: Int): IntArray = IntArray(n) { pow10(n - 1 - it) }
    fun labelsFor(n: Int): List<String> = List(n) { String.format(java.util.Locale.US, "%,d", pow10(n - 1 - it)) }
    fun maxFor(n: Int): Int = pow10(n)
    private fun pow10(e: Int): Int { var r = 1; repeat(e) { r *= 10 }; return r }

    /** true = horario. Alternan y la carátula de las unidades (derecha) gira en horario. */
    fun defaultDirections(invert: Boolean = false, n: Int = DIALS): List<Boolean> =
        List(n) { ((n - 1 - it) % 2 == 0) != invert }

    fun digitsOf(reading: Int, n: Int = DIALS): List<Int> {
        val m = multipliersFor(n)
        return List(n) { (reading / m[it]) % 10 }
    }

    fun fromDigits(d: List<Int>): Int {
        var r = 0
        for (x in d) r = r * 10 + x
        return r
    }

    fun changeDigit(reading: Int, index: Int, delta: Int, n: Int = DIALS): Int {
        val d = digitsOf(reading, n).toMutableList()
        d[index] = (d[index] + delta).mod(10)
        return fromDigits(d)
    }

    /** Posición continua (0..10) de cada manecilla, como en un medidor real. */
    fun valuesFor(reading: Int, n: Int = DIALS): List<Float> {
        val m = multipliersFor(n)
        return List(n) { ((reading.toDouble() / m[it]) % 10.0).toFloat() }
    }

    /** Ángulo en grados, medido desde las 12 en sentido horario de pantalla. */
    fun valueToAngle(value: Float, clockwise: Boolean): Float =
        if (clockwise) value * 36f else -value * 36f

    fun angleToValue(angle: Float, clockwise: Boolean): Float {
        val a = ((angle % 360f) + 360f) % 360f
        return if (clockwise) a / 36f else ((360f - a) % 360f) / 36f
    }

    /**
     * Aplica las reglas de lectura: si la manecilla está entre dos números se toma el menor;
     * si está casi sobre un número, se decide con la carátula de la derecha.
     */
    fun valuesToDigits(values: List<Float>): List<Int> {
        val n = values.size
        val digits = IntArray(n)
        for (i in n - 1 downTo 0) {
            val v = values[i]
            if (i == n - 1) {
                digits[i] = floor(v).toInt().mod(10)
                continue
            }
            val nearest = v.roundToInt()
            val right = digits[i + 1]
            digits[i] = if (abs(v - nearest) < 0.25f) {
                when {
                    right >= 7 -> (nearest - 1).mod(10)
                    right <= 2 -> nearest.mod(10)
                    else -> floor(v).toInt().mod(10)
                }
            } else {
                floor(v).toInt().mod(10)
            }
        }
        return digits.toList()
    }

    fun digitsFromAngles(angles: List<Float>, dirs: List<Boolean>): List<Int> =
        valuesToDigits(angles.mapIndexed { i, a -> angleToValue(a, dirs[i]) })

    /** Distancia media entre centros consecutivos. */
    fun estimateSpacing(centers: List<Offset>): Float {
        if (centers.size < 2) return 0f
        var s = 0f
        for (i in 1 until centers.size) {
            s += hypot(centers[i].x - centers[i - 1].x, centers[i].y - centers[i - 1].y)
        }
        return s / (centers.size - 1)
    }

    fun consumption(prev: Int, current: Int): Int {
        val d = current - prev
        return if (d < 0) d + MAX else d
    }

    fun format(reading: Int): String = "%05d".format(reading)
}
