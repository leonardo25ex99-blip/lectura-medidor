package com.leonardo.lecturamedidor

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var db: Db
    private lateinit var lecturasAdapter: LecturasAdapter
    private lateinit var vacio: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        title = "Lecturas de medidor"
        db = Db(this)
        vacio = findViewById(R.id.vacio)

        lecturasAdapter = LecturasAdapter { l ->
            startActivity(Intent(this, EditarActivity::class.java).putExtra(EditarActivity.EXTRA_ID, l.id))
        }
        val lista = findViewById<RecyclerView>(R.id.lista)
        lista.layoutManager = LinearLayoutManager(this)
        lista.adapter = lecturasAdapter

        findViewById<View>(R.id.fab).setOnClickListener {
            startActivity(Intent(this, EditarActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        cargar()
    }

    private fun cargar() {
        val todas = db.todas()
        lecturasAdapter.submit(conConsumo(todas))
        vacio.visibility = if (todas.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.practicar) {
            startActivity(Intent(this, PracticaActivity::class.java))
            return true
        }
        if (item.itemId == R.id.exportar) {
            exportar()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun csv(s: String): String = "\"" + s.replace("\"", "\"\"") + "\""

    private fun exportar() {
        val filas = conConsumo(db.todas())
        if (filas.isEmpty()) {
            Toast.makeText(this, "No hay lecturas para exportar", Toast.LENGTH_SHORT).show()
            return
        }
        val sb = StringBuilder("﻿Medidor,Lectura,Consumo,Fecha,Notas,Foto\n")
        for ((l, c) in filas) {
            sb.append(csv(l.medidor)).append(',')
                .append(Fmt.plano(l.valor)).append(',')
                .append(c?.let { Fmt.plano(it) } ?: "").append(',')
                .append(csv(Fmt.fecha(l.fecha))).append(',')
                .append(csv(l.notas)).append(',')
                .append(csv(l.foto?.let { File(it).name } ?: ""))
                .append('\n')
        }
        val archivo = File(cacheDir, "lecturas_medidor.csv")
        archivo.writeText(sb.toString())
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", archivo)
        val enviar = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Lecturas de medidor")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(enviar, "Enviar lecturas"))
    }
}
