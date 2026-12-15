package com.leonardo.cobrosescolares

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.webkit.WebViewAssetLoader
import org.json.JSONObject
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var web: WebView
    private var archivoCallback: ValueCallback<Array<Uri>>? = null
    private var paginaLista = false
    private var archivoPendiente: String? = null

    private val elegirArchivo =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            archivoCallback?.onReceiveValue(if (uri != null) arrayOf(uri) else null)
            archivoCallback = null
        }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val loader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        web = WebView(this)
        setContentView(web)

        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = false
            setSupportMultipleWindows(false)
        }
        web.addJavascriptInterface(Puente(), "Android")

        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView, request: WebResourceRequest
            ): WebResourceResponse? = loader.shouldInterceptRequest(request.url)

            override fun onPageFinished(view: WebView, url: String) {
                paginaLista = true
                entregarPendiente()
            }

            override fun shouldOverrideUrlLoading(
                view: WebView, request: WebResourceRequest
            ): Boolean {
                val url = request.url
                if (url.host == "appassets.androidplatform.net") return false
                abrirExterno(url)
                return true
            }
        }

        web.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView,
                filePathCallback: ValueCallback<Array<Uri>>,
                fileChooserParams: FileChooserParams
            ): Boolean {
                archivoCallback?.onReceiveValue(null)
                archivoCallback = filePathCallback
                return try {
                    elegirArchivo.launch("*/*")
                    true
                } catch (e: Exception) {
                    archivoCallback = null
                    false
                }
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                web.evaluateJavascript("window.atras ? window.atras() : false") { r ->
                    if (r != "true") finish()
                }
            }
        })

        if (savedInstanceState != null) web.restoreState(savedInstanceState)
        else web.loadUrl("https://appassets.androidplatform.net/assets/index.html")
        procesarIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        procesarIntent(intent)
    }

    /** Lee el archivo que llega desde WhatsApp / Archivos y se lo pasa a la app. */
    private fun procesarIntent(i: Intent?) {
        if (i == null) return
        val uri: Uri? = when (i.action) {
            Intent.ACTION_VIEW -> i.data
            Intent.ACTION_SEND -> {
                @Suppress("DEPRECATION")
                (i.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri)
            }
            else -> null
        }
        val texto: String? = try {
            when {
                uri != null -> contentResolver.openInputStream(uri)?.use {
                    it.readBytes().toString(Charsets.UTF_8)
                }
                i.action == Intent.ACTION_SEND -> i.getStringExtra(Intent.EXTRA_TEXT)
                else -> null
            }
        } catch (e: Exception) {
            Toast.makeText(this, "No se pudo leer el archivo", Toast.LENGTH_SHORT).show()
            null
        }
        if (texto.isNullOrBlank()) return
        i.action = Intent.ACTION_MAIN
        archivoPendiente = texto
        entregarPendiente()
    }

    private fun entregarPendiente() {
        val t = archivoPendiente ?: return
        if (!paginaLista) return
        archivoPendiente = null
        web.evaluateJavascript("window.recibirArchivo && window.recibirArchivo(${JSONObject.quote(t)})", null)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }

    private fun abrirExterno(url: Uri) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, url))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "No hay app para abrir este enlace", Toast.LENGTH_SHORT).show()
        }
    }

    private fun avisar(texto: String) {
        web.evaluateJavascript("window.avisar && window.avisar(${JSONObject.quote(texto)})", null)
    }

    inner class Puente {
        @JavascriptInterface
        fun copiar(texto: String) {
            runOnUiThread {
                val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Cobros escolares", texto))
            }
        }

        /** Guarda el archivo en Descargas y abre el menú para compartirlo. */
        @JavascriptInterface
        fun guardarArchivo(base64: String, nombre: String, mime: String) {
            val bytes = try {
                Base64.decode(base64, Base64.DEFAULT)
            } catch (e: Exception) {
                runOnUiThread { avisar("Archivo inválido") }
                return
            }
            val limpio = nombre.replace(Regex("[\\\\/:*?\"<>|]"), "").ifBlank { "archivo" }

            var guardado = false
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val valores = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, limpio)
                        put(MediaStore.Downloads.MIME_TYPE, mime)
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    }
                    val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, valores)
                    if (uri != null) {
                        contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                        guardado = true
                    }
                } else {
                    val dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                    if (dir != null) {
                        File(dir, limpio).writeBytes(bytes)
                        guardado = true
                    }
                }
            } catch (_: Exception) { }

            // Copia temporal para compartir (WhatsApp, Drive, correo…)
            try {
                val carpeta = File(cacheDir, "compartir").apply { mkdirs() }
                val f = File(carpeta, limpio).apply { writeBytes(bytes) }
                val uri = FileProvider.getUriForFile(
                    this@MainActivity, "$packageName.archivos", f
                )
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = mime
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                runOnUiThread {
                    avisar(if (guardado) "Guardado en Descargas: $limpio" else "Listo para compartir")
                    startActivity(Intent.createChooser(share, "Compartir $limpio"))
                }
            } catch (e: Exception) {
                runOnUiThread {
                    avisar(if (guardado) "Guardado en Descargas: $limpio" else "No se pudo guardar el archivo")
                }
            }
        }
    }
}
