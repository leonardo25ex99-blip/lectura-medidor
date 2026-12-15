package com.leonardo.lecturamedidor

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.webkit.WebViewAssetLoader
import java.io.File

/**
 * Pantalla de práctica: simulador de carátulas, práctica, escáner de foto,
 * guía e historial. La interfaz vive en assets/practica/index.html.
 */
class PracticaActivity : AppCompatActivity() {

    private lateinit var web: WebView
    private var callback: ValueCallback<Array<Uri>>? = null
    private var fotoUri: Uri? = null

    private val tomarFoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        entregar(if (ok) fotoUri else null)
    }

    private val elegir = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val uri = r.data?.data ?: if (r.resultCode == RESULT_OK) fotoUri else null
        entregar(uri)
    }

    private fun entregar(uri: Uri?) {
        callback?.onReceiveValue(uri?.let { arrayOf(it) })
        callback = null
    }

    private fun nuevaFotoUri(): Uri {
        val dir = File(cacheDir, "practica").apply { mkdirs() }
        val f = File(dir, "medidor_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(this, "$packageName.fileprovider", f)
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()

        val loader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        web = WebView(this)
        setContentView(web)
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
        }
        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                loader.shouldInterceptRequest(request.url)
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                view: WebView,
                cb: ValueCallback<Array<Uri>>,
                params: FileChooserParams
            ): Boolean {
                callback?.onReceiveValue(null)
                callback = cb
                val uri = nuevaFotoUri()
                fotoUri = uri
                try {
                    if (params.isCaptureEnabled) {
                        tomarFoto.launch(uri)
                    } else {
                        val galeria = Intent(Intent.ACTION_GET_CONTENT).apply {
                            type = "image/*"
                            addCategory(Intent.CATEGORY_OPENABLE)
                        }
                        val camara = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                            putExtra(MediaStore.EXTRA_OUTPUT, uri)
                            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                        }
                        val chooser = Intent.createChooser(galeria, "Elegir foto del medidor")
                            .putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(camara))
                        elegir.launch(chooser)
                    }
                } catch (e: Exception) {
                    entregar(null)
                }
                return true
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (web.canGoBack()) web.goBack() else finish()
            }
        })

        if (savedInstanceState != null) web.restoreState(savedInstanceState)
        else web.loadUrl("https://appassets.androidplatform.net/assets/practica/index.html")
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }
}
