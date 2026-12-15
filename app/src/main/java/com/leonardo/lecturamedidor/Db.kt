package com.leonardo.lecturamedidor

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Lectura(
    val id: Long = 0,
    val medidor: String,
    val valor: Double,
    val fecha: Long,
    val foto: String?,
    val notas: String
)

class Db(context: Context) : SQLiteOpenHelper(context, "lecturas.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE lecturas (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "medidor TEXT NOT NULL, " +
                "valor REAL NOT NULL, " +
                "fecha INTEGER NOT NULL, " +
                "foto TEXT, " +
                "notas TEXT)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    fun todas(): List<Lectura> = consultar(null, null)

    fun obtener(id: Long): Lectura? =
        consultar("id = ?", arrayOf(id.toString())).firstOrNull()

    /** Lectura inmediatamente anterior del mismo medidor. */
    fun anterior(medidor: String, fecha: Long, excluirId: Long): Lectura? =
        consultar(
            "medidor = ? AND fecha < ? AND id != ?",
            arrayOf(medidor, fecha.toString(), excluirId.toString()),
            "fecha DESC, id DESC",
            "1"
        ).firstOrNull()

    fun ultimoMedidor(): String? = consultar(null, null, "fecha DESC, id DESC", "1").firstOrNull()?.medidor

    fun medidores(): List<String> {
        val out = mutableListOf<String>()
        readableDatabase.rawQuery("SELECT DISTINCT medidor FROM lecturas ORDER BY medidor", null).use { c ->
            while (c.moveToNext()) out.add(c.getString(0))
        }
        return out
    }

    fun guardar(l: Lectura): Long {
        val cv = ContentValues().apply {
            put("medidor", l.medidor)
            put("valor", l.valor)
            put("fecha", l.fecha)
            put("foto", l.foto)
            put("notas", l.notas)
        }
        return if (l.id == 0L) {
            writableDatabase.insert("lecturas", null, cv)
        } else {
            writableDatabase.update("lecturas", cv, "id = ?", arrayOf(l.id.toString()))
            l.id
        }
    }

    fun borrar(id: Long) {
        writableDatabase.delete("lecturas", "id = ?", arrayOf(id.toString()))
    }

    private fun consultar(
        where: String?,
        args: Array<String>?,
        orden: String = "fecha DESC, id DESC",
        limite: String? = null
    ): List<Lectura> {
        val out = mutableListOf<Lectura>()
        readableDatabase.query("lecturas", null, where, args, null, null, orden, limite).use { c ->
            val iId = c.getColumnIndexOrThrow("id")
            val iMed = c.getColumnIndexOrThrow("medidor")
            val iVal = c.getColumnIndexOrThrow("valor")
            val iFecha = c.getColumnIndexOrThrow("fecha")
            val iFoto = c.getColumnIndexOrThrow("foto")
            val iNotas = c.getColumnIndexOrThrow("notas")
            while (c.moveToNext()) {
                out.add(
                    Lectura(
                        id = c.getLong(iId),
                        medidor = c.getString(iMed),
                        valor = c.getDouble(iVal),
                        fecha = c.getLong(iFecha),
                        foto = if (c.isNull(iFoto)) null else c.getString(iFoto),
                        notas = if (c.isNull(iNotas)) "" else c.getString(iNotas)
                    )
                )
            }
        }
        return out
    }
}
