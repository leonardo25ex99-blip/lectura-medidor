package com.leonardo.lecturamedidor

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Fmt {
    private val numero = DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.US))
    private val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    fun num(d: Double): String = numero.format(d)
    fun fecha(t: Long): String = fecha.format(Date(t))
    fun plano(d: Double): String = d.toBigDecimal().stripTrailingZeros().toPlainString()
}

/** Calcula el consumo de cada lectura contra la anterior del mismo medidor. */
fun conConsumo(lista: List<Lectura>): List<Pair<Lectura, Double?>> {
    val ultimo = HashMap<String, Double>()
    val consumo = HashMap<Long, Double?>()
    for (l in lista.sortedWith(compareBy<Lectura>({ it.fecha }, { it.id }))) {
        consumo[l.id] = ultimo[l.medidor]?.let { l.valor - it }
        ultimo[l.medidor] = l.valor
    }
    return lista.map { it to consumo[it.id] }
}

object Imagenes {
    /** Carga una foto reducida y girada según su EXIF. */
    fun cargar(path: String, max: Int): Bitmap? {
        val f = File(path)
        if (!f.exists()) return null
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, o)
        if (o.outWidth <= 0 || o.outHeight <= 0) return null
        var s = 1
        while (o.outWidth / (s * 2) >= max && o.outHeight / (s * 2) >= max) s *= 2
        val bmp = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = s })
            ?: return null
        val grados = try {
            when (ExifInterface(path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
            )) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } catch (e: Exception) {
            0f
        }
        if (grados == 0f) return bmp
        val m = Matrix().apply { postRotate(grados) }
        return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
    }
}

object Ocr {
    private val patron = Regex("\\d(?:[\\d ,.]*\\d)?")

    /** Extrae posibles lecturas (números de 3+ dígitos) del texto reconocido, las más largas primero. */
    fun candidatos(texto: String): List<String> {
        val out = LinkedHashSet<String>()
        // Corrige confusiones típicas del OCR en líneas que son casi puros números
        val limpio = texto.lines().joinToString("\n") { linea ->
            val digitos = linea.count { it.isDigit() }
            if (digitos >= 3 && digitos >= linea.count { it.isLetter() } * 2) {
                linea.replace('O', '0').replace('o', '0').replace('D', '0')
                    .replace('I', '1').replace('l', '1').replace('|', '1')
                    .replace('S', '5').replace('B', '8')
            } else linea
        }
        for (m in patron.findAll(limpio)) {
            var s = m.value.replace(" ", "")
            val seps = s.count { it == '.' || it == ',' }
            s = when (seps) {
                0 -> s
                1 -> s.replace(',', '.')
                else -> s.replace(".", "").replace(",", "")
            }
            if (s.count { it.isDigit() } >= 3) out.add(s)
        }
        return out.sortedByDescending { c -> c.count { it.isDigit() } }.take(6)
    }
}
