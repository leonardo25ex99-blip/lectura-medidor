package com.leonardo.medidorluz.licencia

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import com.leonardo.medidorluz.BuildConfig

/** Guarda y revisa la activación de esta copia de la app. */
class Licencia(context: Context) {

    private val prefs = context.getSharedPreferences("licencia", Context.MODE_PRIVATE)

    @SuppressLint("HardwareIds")
    val codigoEquipo: String = CodigoActivacion.codigoEquipo(
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: "sin-id"
    )

    private val clave: String by lazy {
        val datos = BuildConfig.CLAVE_X
        if (datos.isEmpty()) "" else {
            val b = datos.chunked(2).map { it.toInt(16) }
            String(ByteArray(b.size) { i -> (b[i] xor MASCARA[i % MASCARA.size]).toByte() })
        }
    }

    val tieneClave: Boolean get() = clave.isNotEmpty()

    /** Para comparar con el generador (Ajustes del generador). */
    val huella: String get() = if (tieneClave) CodigoActivacion.huella(clave) else "----"

    /** Día de hoy, protegido contra atrasar el reloj del teléfono. */
    private fun hoySeguro(): Int? {
        val hoy = CodigoActivacion.hoy()
        val maximo = prefs.getInt("max_dia", hoy)
        if (hoy < maximo - 1) return null
        if (hoy > maximo) prefs.edit().putInt("max_dia", hoy).apply()
        return hoy
    }

    sealed class Estado {
        data class Activa(val info: CodigoActivacion.Resultado.Valido) : Estado()
        data class Inactiva(val mensaje: String?) : Estado()
    }

    fun estado(): Estado {
        val guardado = prefs.getString("codigo", null) ?: return Estado.Inactiva(null)
        val hoy = hoySeguro()
            ?: return Estado.Inactiva("La fecha del teléfono está atrasada. Corrígela para seguir usando la app.")
        return when (val r = CodigoActivacion.verificar(clave, codigoEquipo, guardado, hoy)) {
            is CodigoActivacion.Resultado.Valido -> Estado.Activa(r)
            is CodigoActivacion.Resultado.Error -> Estado.Inactiva(
                if (r.motivo.contains("venció")) "Tu licencia venció. Pide un código nuevo." else r.motivo
            )
        }
    }

    /** Devuelve null si se activó, o el mensaje de error. */
    fun activar(codigo: String): String? {
        val hoy = hoySeguro() ?: return "La fecha del teléfono está atrasada. Corrígela e intenta de nuevo."
        return when (val r = CodigoActivacion.verificar(clave, codigoEquipo, codigo, hoy)) {
            is CodigoActivacion.Resultado.Valido -> {
                prefs.edit()
                    .putString("codigo", CodigoActivacion.limpiar(codigo))
                    .putLong("activada_ms", System.currentTimeMillis())
                    .apply()
                null
            }
            is CodigoActivacion.Resultado.Error -> r.motivo
        }
    }

    companion object {
        // Debe coincidir con la máscara de app/build.gradle.kts
        private val MASCARA = intArrayOf(0x5A, 0xC3, 0x17, 0x9E, 0x64, 0x2B, 0xF1, 0x08)
    }
}
