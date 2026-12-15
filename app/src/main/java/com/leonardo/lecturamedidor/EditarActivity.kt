package com.leonardo.lecturamedidor

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.Menu
import android.view.MenuItem
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import java.util.Calendar

class EditarActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ID = "id"
    }

    private lateinit var db: Db
    private lateinit var etMedidor: MaterialAutoCompleteTextView
    private lateinit var etLectura: TextInputEditText
    private lateinit var etNotas: TextInputEditText
    private lateinit var tvAnterior: TextView
    private lateinit var btnFecha: MaterialButton
    private lateinit var btnLeer: MaterialButton
    private lateinit var ivFoto: ImageView

    private var id = 0L
    private var fecha = System.currentTimeMillis()
    private var fotoOriginal: String? = null
    private var fotoPath: String? = null
    private var pendingPath: String? = null
    private var terminado = false
    private var colorNormal = 0

    private val tomarFoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val p = pendingPath
        pendingPath = null
        if (p == null) return@registerForActivityResult
        val f = File(p)
        if (ok && f.exists() && f.length() > 0) {
            fotoPath?.let { anterior -> if (anterior != fotoOriginal) File(anterior).delete() }
            fotoPath = p
            mostrarFoto()
            leerFoto(automatico = true)
        } else {
            f.delete()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_editar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        db = Db(this)

        etMedidor = findViewById(R.id.etMedidor)
        etLectura = findViewById(R.id.etLectura)
        etNotas = findViewById(R.id.etNotas)
        tvAnterior = findViewById(R.id.tvAnterior)
        btnFecha = findViewById(R.id.btnFecha)
        btnLeer = findViewById(R.id.btnLeer)
        ivFoto = findViewById(R.id.ivFoto)
        colorNormal = tvAnterior.currentTextColor

        id = intent.getLongExtra(EXTRA_ID, 0L)
        title = if (id == 0L) "Nueva lectura" else "Editar lectura"
        etMedidor.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, db.medidores()))

        if (savedInstanceState != null) {
            fecha = savedInstanceState.getLong("fecha", fecha)
            fotoOriginal = savedInstanceState.getString("fotoOriginal")
            fotoPath = savedInstanceState.getString("fotoPath")
            pendingPath = savedInstanceState.getString("pendingPath")
        } else if (id != 0L) {
            val l = db.obtener(id)
            if (l == null) {
                finish()
                return
            }
            etMedidor.setText(l.medidor, false)
            etLectura.setText(Fmt.plano(l.valor))
            etNotas.setText(l.notas)
            fecha = l.fecha
            fotoOriginal = l.foto
            fotoPath = l.foto
        } else {
            db.ultimoMedidor()?.let { etMedidor.setText(it, false) }
        }

        btnFecha.setOnClickListener { elegirFecha() }
        findViewById<MaterialButton>(R.id.btnFoto).setOnClickListener { abrirCamara() }
        btnLeer.setOnClickListener { leerFoto(automatico = false) }
        ivFoto.setOnClickListener { verFoto() }
        findViewById<MaterialButton>(R.id.btnGuardar).setOnClickListener { guardar() }
        etMedidor.doAfterTextChanged { actualizarAnterior() }
        etLectura.doAfterTextChanged { actualizarAnterior() }

        actualizarFecha()
        mostrarFoto()
        actualizarAnterior()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong("fecha", fecha)
        outState.putString("fotoOriginal", fotoOriginal)
        outState.putString("fotoPath", fotoPath)
        outState.putString("pendingPath", pendingPath)
    }

    override fun onDestroy() {
        // Si salió sin guardar, borra la foto nueva que no se usó
        if (isFinishing && !terminado) {
            fotoPath?.let { if (it != fotoOriginal) File(it).delete() }
        }
        super.onDestroy()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        if (id != 0L) menuInflater.inflate(R.menu.menu_editar, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> {
                finish()
                return true
            }
            R.id.borrar -> {
                MaterialAlertDialogBuilder(this)
                    .setTitle("¿Eliminar esta lectura?")
                    .setMessage("También se borrará su foto.")
                    .setPositiveButton("Eliminar") { _, _ -> borrar() }
                    .setNegativeButton("Cancelar", null)
                    .show()
                return true
            }
        }
        return super.onOptionsItemSelected(item)
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()

    private fun leerValor(): Double? {
        val t = etLectura.text?.toString()?.replace(" ", "")?.trim() ?: return null
        if (t.isEmpty()) return null
        val n = if (t.contains('.')) t.replace(",", "") else t.replace(',', '.')
        return n.toDoubleOrNull()
    }

    private fun actualizarAnterior() {
        val med = etMedidor.text?.toString()?.trim().orEmpty()
        if (med.isEmpty()) {
            tvAnterior.text = ""
            return
        }
        val ant = db.anterior(med, fecha, id)
        if (ant == null) {
            tvAnterior.text = "Primera lectura registrada de este medidor"
            tvAnterior.setTextColor(colorNormal)
            return
        }
        var t = "Anterior: ${Fmt.num(ant.valor)}  (${Fmt.fecha(ant.fecha)})"
        var alerta = false
        val actual = leerValor()
        if (actual != null) {
            val c = actual - ant.valor
            t += "\nConsumo: ${Fmt.num(c)}"
            if (c < 0) {
                t += "  ⚠ es menor que la anterior, revisa"
                alerta = true
            }
        }
        tvAnterior.text = t
        if (alerta) tvAnterior.setTextColor(ContextCompat.getColor(this, R.color.advertencia))
        else tvAnterior.setTextColor(colorNormal)
    }

    private fun actualizarFecha() {
        btnFecha.text = "Fecha: ${Fmt.fecha(fecha)}"
    }

    private fun elegirFecha() {
        val cal = Calendar.getInstance().apply { timeInMillis = fecha }
        DatePickerDialog(this, { _, y, m, d ->
            cal.set(y, m, d)
            TimePickerDialog(this, { _, h, min ->
                cal.set(Calendar.HOUR_OF_DAY, h)
                cal.set(Calendar.MINUTE, min)
                fecha = cal.timeInMillis
                actualizarFecha()
                actualizarAnterior()
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show()
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun abrirCamara() {
        val dir = getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: filesDir
        dir.mkdirs()
        val f = File(dir, "medidor_${System.currentTimeMillis()}.jpg")
        pendingPath = f.absolutePath
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", f)
        try {
            tomarFoto.launch(uri)
        } catch (e: ActivityNotFoundException) {
            pendingPath = null
            toast("No se encontró una app de cámara")
        }
    }

    private fun mostrarFoto() {
        val p = fotoPath
        val bmp = p?.let { Imagenes.cargar(it, 1280) }
        if (bmp != null) {
            ivFoto.scaleType = ImageView.ScaleType.CENTER_CROP
            ivFoto.setImageBitmap(bmp)
        } else {
            ivFoto.scaleType = ImageView.ScaleType.CENTER
            ivFoto.setImageResource(R.drawable.ic_sin_foto)
        }
    }

    private fun verFoto() {
        val p = fotoPath
        if (p == null || !File(p).exists()) {
            abrirCamara()
            return
        }
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", File(p))
        val ver = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "image/jpeg")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            startActivity(ver)
        } catch (e: ActivityNotFoundException) {
            toast("No hay app para ver fotos")
        }
    }

    /** Lee los números de la foto con OCR (sin internet) y propone la lectura. */
    private fun leerFoto(automatico: Boolean) {
        val p = fotoPath
        if (p == null || !File(p).exists()) {
            toast("Primero toma la foto del medidor")
            return
        }
        val imagen = try {
            InputImage.fromFilePath(this, Uri.fromFile(File(p)))
        } catch (e: Exception) {
            toast("No se pudo abrir la foto")
            return
        }
        val lector = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        btnLeer.isEnabled = false
        btnLeer.text = "Leyendo…"
        lector.process(imagen)
            .addOnSuccessListener { res ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                val cands = Ocr.candidatos(res.text)
                val vacio = etLectura.text.isNullOrBlank()
                when {
                    cands.isEmpty() ->
                        toast("No se encontraron números en la foto. Escribe la lectura a mano.")
                    cands.size == 1 && (vacio || !automatico) -> {
                        ponerLectura(cands[0])
                        toast("Lectura detectada: ${cands[0]}. Verifica que coincida con el medidor.")
                    }
                    else -> elegirCandidato(cands)
                }
            }
            .addOnFailureListener { e ->
                if (!isFinishing) toast("No se pudo leer la foto: ${e.message}")
            }
            .addOnCompleteListener {
                lector.close()
                btnLeer.isEnabled = true
                btnLeer.text = "Leer de la foto"
            }
    }

    private fun ponerLectura(valor: String) {
        etLectura.setText(valor)
        etLectura.setSelection(etLectura.text?.length ?: 0)
    }

    private fun elegirCandidato(cands: List<String>) {
        MaterialAlertDialogBuilder(this)
            .setTitle("¿Cuál es la lectura?")
            .setItems(cands.toTypedArray()) { _, i -> ponerLectura(cands[i]) }
            .setNegativeButton("Escribir a mano", null)
            .show()
    }

    private fun guardar() {
        val med = etMedidor.text?.toString()?.trim().orEmpty()
        val valor = leerValor()
        if (med.isEmpty()) {
            etMedidor.error = "Escribe el número o nombre del medidor"
            etMedidor.requestFocus()
            return
        }
        if (valor == null) {
            etLectura.error = "Escribe una lectura válida"
            etLectura.requestFocus()
            return
        }
        db.guardar(
            Lectura(
                id = id,
                medidor = med,
                valor = valor,
                fecha = fecha,
                foto = fotoPath,
                notas = etNotas.text?.toString()?.trim().orEmpty()
            )
        )
        val orig = fotoOriginal
        if (orig != null && orig != fotoPath) File(orig).delete()
        terminado = true
        toast("Lectura guardada")
        finish()
    }

    private fun borrar() {
        db.borrar(id)
        fotoOriginal?.let { File(it).delete() }
        fotoPath?.let { File(it).delete() }
        terminado = true
        finish()
    }
}
