package com.leonardo.medidorluz.data

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Lectura(
    val id: Long,
    val kwh: Int,
    val time: Long,
    val photo: String?,
    val source: String,
) {
    fun fecha(): String = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "MX")).format(Date(time))
}

/** Historial guardado en SharedPreferences (JSON). Más reciente primero. */
class HistoryRepo(context: Context) {
    private val prefs = context.getSharedPreferences("historial", Context.MODE_PRIVATE)
    val items = mutableStateListOf<Lectura>()

    init {
        load()
    }

    fun add(kwh: Int, photo: String?, source: String) {
        val now = System.currentTimeMillis()
        items.add(0, Lectura(now, kwh, now, photo, source))
        save()
    }

    fun delete(l: Lectura) {
        items.remove(l)
        l.photo?.let { File(it).delete() }
        save()
    }

    private fun load() {
        val raw = prefs.getString("items", null) ?: return
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                items.add(
                    Lectura(
                        id = o.getLong("id"),
                        kwh = o.getInt("kwh"),
                        time = o.getLong("time"),
                        photo = if (o.has("photo") && !o.isNull("photo")) o.getString("photo") else null,
                        source = o.optString("source", "Manual"),
                    )
                )
            }
        } catch (e: Exception) {
        }
    }

    private fun save() {
        val arr = JSONArray()
        items.forEach { l ->
            arr.put(
                JSONObject()
                    .put("id", l.id)
                    .put("kwh", l.kwh)
                    .put("time", l.time)
                    .put("photo", l.photo ?: JSONObject.NULL)
                    .put("source", l.source)
            )
        }
        prefs.edit().putString("items", arr.toString()).apply()
    }
}
