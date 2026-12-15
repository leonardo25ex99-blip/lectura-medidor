package com.leonardo.medidorluz.licencia

import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Códigos de activación de un solo uso, sin internet.
 *
 * - Cada teléfono tiene un "código de equipo" (8 caracteres) que sale de su ANDROID_ID.
 * - El generador firma (HMAC-SHA256 con la clave maestra) el código de equipo + plan + día de emisión.
 * - El código de activación (16 caracteres) solo sirve en ese teléfono, así que no se puede reutilizar
 *   en otro. La vigencia se cuenta desde el día en que se generó.
 *
 * Este archivo lo comparten la app (verifica) y el generador (crea).
 */
object CodigoActivacion {

    /** Sin 0/O ni 1/I para que no se confundan al dictarlos. */
    private const val ALFABETO = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"

    /** Día 0 = 1 de enero de 2026 (UTC). */
    private const val EPOCA_MS = 1767225600000L
    private const val DIA_MS = 86_400_000L

    enum class Plan(val id: Int, val dias: Int, val nombre: String) {
        PRUEBA(1, 7, "Prueba 7 días"),
        MES(2, 30, "1 mes"),
        TRIMESTRE(3, 90, "3 meses"),
        SEMESTRE(4, 180, "6 meses"),
        ANUAL(5, 365, "1 año"),
        PERMANENTE(9, 0, "Permanente");

        companion object {
            fun porId(id: Int) = entries.firstOrNull { it.id == id }
        }
    }

    sealed class Resultado {
        data class Valido(val plan: Plan, val diaEmision: Int, val venceDia: Int?) : Resultado()
        data class Error(val motivo: String) : Resultado()
    }

    fun hoy(ahoraMs: Long = System.currentTimeMillis()): Int = ((ahoraMs - EPOCA_MS) / DIA_MS).toInt()

    fun diaAFechaMs(dia: Int): Long = EPOCA_MS + dia.toLong() * DIA_MS

    /** Código de equipo a partir del ANDROID_ID: XXXX-XXXX */
    fun codigoEquipo(androidId: String): String {
        val h = MessageDigest.getInstance("SHA-256").digest("medluz-equipo:$androidId".toByteArray())
        return agrupar(base32(h.copyOf(5)))
    }

    /** Huella corta de la clave maestra, para comprobar que app y generador usan la misma. */
    fun huella(clave: String): String {
        val h = MessageDigest.getInstance("SHA-256").digest("medluz-huella:$clave".toByteArray())
        return base32(h.copyOf(3)).take(4)
    }

    fun limpiar(s: String): String =
        s.uppercase().filter { it in ALFABETO }

    fun agrupar(s: String): String = s.chunked(4).joinToString("-")

    fun generar(clave: String, codigoEquipo: String, plan: Plan, dia: Int = hoy()): String {
        val eq = limpiar(codigoEquipo)
        require(eq.length == 8) { "El código de equipo debe tener 8 caracteres" }
        require(clave.isNotEmpty()) { "Falta la clave maestra" }
        val d = dia.coerceIn(0, 65535)
        val firma = firmar(clave, eq, plan.id, d)
        val bytes = byteArrayOf(plan.id.toByte(), (d shr 8).toByte(), d.toByte()) + firma.copyOf(7)
        return agrupar(base32(bytes))
    }

    fun verificar(clave: String, codigoEquipo: String, codigo: String, hoy: Int = hoy()): Resultado {
        if (clave.isEmpty()) return Resultado.Error("Esta copia de la app no tiene clave configurada.")
        val c = limpiar(codigo)
        if (c.length != 16) return Resultado.Error("El código debe tener 16 caracteres.")
        val bytes = deBase32(c) ?: return Resultado.Error("El código tiene caracteres inválidos.")
        val plan = Plan.porId(bytes[0].toInt() and 0xFF) ?: return Resultado.Error("Código no válido.")
        val dia = ((bytes[1].toInt() and 0xFF) shl 8) or (bytes[2].toInt() and 0xFF)
        val esperada = firmar(clave, limpiar(codigoEquipo), plan.id, dia).copyOf(7)
        if (!MessageDigest.isEqual(esperada, bytes.copyOfRange(3, 10)))
            return Resultado.Error("Código no válido para este teléfono.")
        if (dia > hoy + 1) return Resultado.Error("Revisa la fecha de tu teléfono.")
        val vence = if (plan == Plan.PERMANENTE) null else dia + plan.dias
        if (vence != null && hoy > vence) return Resultado.Error("Este código ya venció.")
        return Resultado.Valido(plan, dia, vence)
    }

    private fun firmar(clave: String, equipo: String, plan: Int, dia: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(clave.toByteArray(), "HmacSHA256"))
        return mac.doFinal("MEDLUZ|$equipo|$plan|$dia".toByteArray())
    }

    private fun base32(b: ByteArray): String {
        val sb = StringBuilder()
        var buf = 0
        var bits = 0
        for (x in b) {
            buf = (buf shl 8) or (x.toInt() and 0xFF)
            bits += 8
            while (bits >= 5) {
                sb.append(ALFABETO[(buf shr (bits - 5)) and 31])
                bits -= 5
            }
        }
        if (bits > 0) sb.append(ALFABETO[(buf shl (5 - bits)) and 31])
        return sb.toString()
    }

    private fun deBase32(s: String): ByteArray? {
        val out = ArrayList<Byte>()
        var buf = 0
        var bits = 0
        for (ch in s) {
            val v = ALFABETO.indexOf(ch)
            if (v < 0) return null
            buf = (buf shl 5) or v
            bits += 5
            if (bits >= 8) {
                out.add((buf shr (bits - 8)).toByte())
                bits -= 8
            }
        }
        return out.toByteArray()
    }
}
