package com.leonardo.medidorluz.ui

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.leonardo.medidorluz.data.HistoryRepo
import com.leonardo.medidorluz.data.ImageUtils
import com.leonardo.medidorluz.logic.DialMath
import com.leonardo.medidorluz.logic.AutoDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CameraScreen(repo: HistoryRepo) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var small by remember { mutableStateOf<IntArray?>(null) }
    var smallW by remember { mutableStateOf(0) }
    var smallH by remember { mutableStateOf(0) }
    var scale by remember { mutableFloatStateOf(1f) } // pequeña / original
    val centers = remember { mutableStateListOf<Offset>() } // coordenadas de la foto original
    var ring by remember { mutableFloatStateOf(0f) } // radio del anillo de números (original)
    var invert by remember { mutableStateOf(false) }
    var dialCount by remember { mutableIntStateOf(5) }
    var angles by remember { mutableStateOf<List<Float>?>(null) }
    val digits = remember { mutableStateListOf<Int>() }
    var loading by remember { mutableStateOf(false) }
    var auto by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var pendingUri by remember { mutableStateOf<Uri?>(null) }

    fun clearPoints() {
        centers.clear()
        angles = null
        digits.clear()
        ring = 0f
        auto = false
    }

    fun updateDigits() {
        val a = angles ?: return
        digits.clear()
        digits.addAll(DialMath.digitsFromAngles(a, DialMath.defaultDirections(invert, dialCount)))
    }

    /** Modo manual: con 5 centros tocados, estima el anillo y lee cada manecilla. */
    fun runManual() {
        val px = small ?: return
        if (centers.size < dialCount) return
        ring = DialMath.estimateSpacing(centers) * 0.36f
        angles = centers.map {
            AutoDetector.needleAngle(px, smallW, smallH, it.x * scale, it.y * scale, ring * scale)
        }
        updateDigits()
    }

    fun applyDetection(det: AutoDetector.Result?) {
        clearPoints()
        if (det != null) {
            dialCount = det.n
            for (i in 0 until det.n) centers.add(Offset(det.cx[i] / scale, det.cy[i] / scale))
            ring = det.ring / scale
            angles = det.angle.toList()
            auto = true
            updateDigits()
            status = "Lectura automática lista ($dialCount carátulas). Revisa que las líneas amarillas sigan las manecillas."
        } else {
            status = "No encontré las $dialCount carátulas automáticamente. Toca el centro de cada una, de izquierda a derecha."
        }
    }

    fun forceDials(n: Int) {
        dialCount = n
        val px = small ?: return
        loading = true
        scope.launch {
            val det = withContext(Dispatchers.Default) {
                try { AutoDetector.detect(px, smallW, smallH, n) } catch (e: Exception) { null }
            }
            applyDetection(det)
            if (det == null) dialCount = n
            loading = false
        }
    }

    fun load(uri: Uri) {
        loading = true
        status = ""
        scope.launch {
            val b = withContext(Dispatchers.IO) { ImageUtils.load(ctx, uri) }
            if (b != null) {
                val res = withContext(Dispatchers.Default) {
                    val sc = minOf(1f, 1000f / maxOf(b.width, b.height))
                    val sw = (b.width * sc).toInt().coerceAtLeast(1)
                    val sh = (b.height * sc).toInt().coerceAtLeast(1)
                    val sb = Bitmap.createScaledBitmap(b, sw, sh, true)
                    val px = IntArray(sw * sh).also { sb.getPixels(it, 0, sw, 0, 0, sw, sh) }
                    val det = try { AutoDetector.detectAny(px, sw, sh) } catch (e: Exception) { null }
                    Triple(Triple(px, sw, sh), sc, det)
                }
                bitmap = b
                small = res.first.first
                smallW = res.first.second
                smallH = res.first.third
                scale = res.second
                clearPoints()
                val det = res.third
                applyDetection(res.third)
            } else {
                Toast.makeText(ctx, "No se pudo abrir la imagen", Toast.LENGTH_SHORT).show()
            }
            loading = false
        }
    }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val u = pendingUri
        if (success && u != null) load(u)
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { u ->
        if (u != null) load(u)
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionCard {
            Text("Escáner con cámara (IA)", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                "Toma la foto de frente, con buena luz y que se vean completas las 5 carátulas. La app las encuentra y lee las manecillas sola.",
                fontSize = 13.sp, color = Color(0xFF55606E)
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = {
                    try {
                        val f = ImageUtils.newCacheFile(ctx)
                        val u = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
                        pendingUri = u
                        takePicture.launch(u)
                    } catch (e: Exception) {
                        Toast.makeText(ctx, "No se pudo abrir la cámara", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Icon(Icons.Filled.PhotoCamera, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Tomar foto")
                }
                OutlinedButton(onClick = { pickImage.launch("image/*") }) {
                    Icon(Icons.Filled.PhotoLibrary, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Galería")
                }
            }
        }

        if (loading) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { CircularProgressIndicator() }
        }

        val bmp = bitmap
        if (bmp != null) {
            val img = remember(bmp) { bmp.asImageBitmap() }
            SectionCard {
                Text(
                    when {
                        centers.size < dialCount && status.isNotEmpty() && centers.isEmpty() -> status
                        centers.size < dialCount -> "Toca el centro de la carátula ${centers.size + 1} de $dialCount (de izquierda a derecha)"
                        auto -> status
                        else -> "Revisa las manecillas detectadas (líneas amarillas)"
                    },
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                ) {
                    for (n in listOf(4, 5)) {
                        if (dialCount == n) Button(onClick = { forceDials(n) }) { Text("$n carátulas") }
                        else OutlinedButton(onClick = { forceDials(n) }) { Text("$n carátulas") }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(bmp.width.toFloat() / bmp.height.toFloat())
                        .pointerInput(bmp) {
                            detectTapGestures { pos ->
                                if (centers.size < dialCount) {
                                    val s = size.width.toFloat() / bmp.width
                                    centers.add(Offset(pos.x / s, pos.y / s))
                                    if (centers.size == dialCount) runManual()
                                }
                            }
                        }
                ) {
                    val s = size.width / bmp.width
                    drawImage(img, dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                    val r = (if (ring > 0f) ring / 0.72f else DialMath.estimateSpacing(centers) * 0.45f) * s
                    val verde = Color(0xFF00E676)
                    val paint = android.graphics.Paint().apply {
                        isAntiAlias = true
                        textSize = 14.dp.toPx()
                        color = android.graphics.Color.WHITE
                        isFakeBoldText = true
                        setShadowLayer(4f, 0f, 0f, android.graphics.Color.BLACK)
                    }
                    centers.forEachIndexed { i, c ->
                        val p = Offset(c.x * s, c.y * s)
                        if (r > 0f) drawCircle(verde, r, p, style = Stroke(2.5.dp.toPx()))
                        drawCircle(verde, 5.dp.toPx(), p)
                        drawIntoCanvas {
                            it.nativeCanvas.drawText("${i + 1}", p.x + 7.dp.toPx(), p.y - 7.dp.toPx(), paint)
                        }
                        val a = angles?.getOrNull(i)
                        if (a != null && r > 0f) {
                            val rad = Math.toRadians(a.toDouble())
                            val tip = Offset(p.x + (sin(rad) * r * 0.85).toFloat(), p.y - (cos(rad) * r * 0.85).toFloat())
                            drawLine(Color.Yellow, p, tip, 4.dp.toPx(), StrokeCap.Round)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (auto || centers.size == dialCount) {
                        OutlinedButton(onClick = {
                            clearPoints()
                            status = "Toca el centro de cada carátula, de izquierda a derecha."
                        }) { Text("Marcar a mano") }
                    } else {
                        OutlinedButton(onClick = {
                            if (centers.isNotEmpty()) centers.removeAt(centers.lastIndex)
                            angles = null
                            digits.clear()
                        }) { Text("Deshacer punto") }
                    }
                }
                if (centers.size == dialCount) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = invert, onCheckedChange = {
                            invert = it
                            updateDigits()
                        })
                        Spacer(Modifier.width(8.dp))
                        Text("Mi primera carátula gira en sentido antihorario", fontSize = 13.sp)
                    }
                }
            }

            if (digits.size == dialCount) {
                SectionCard {
                    Text(if (auto) "Lectura automática" else "Lectura detectada", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(8.dp))
                    DigitEditor(digits.toList()) { i, d -> digits[i] = (digits[i] + d).mod(10) }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Si la IA se equivocó en algún dígito, corrígelo con + / −.",
                        fontSize = 12.sp, color = Color(0xFF55606E)
                    )
                    Spacer(Modifier.height(10.dp))
                    val reading = DialMath.fromDigits(digits.toList())
                    DialsPanel(DialMath.valuesFor(reading, dialCount), DialMath.defaultDirections(invert, dialCount))
                    Spacer(Modifier.height(10.dp))
                    val last = repo.items.firstOrNull()
                    if (last != null) {
                        Text(
                            "Consumo desde la última lectura (${DialMath.format(last.kwh)}): " +
                                "${DialMath.consumption(last.kwh, reading)} kWh",
                            fontSize = 14.sp, color = Azul, fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                val path = withContext(Dispatchers.IO) { ImageUtils.savePhoto(ctx, bmp) }
                                repo.add(reading, path, "Cámara IA")
                                Toast.makeText(ctx, "Lectura guardada con foto", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Guardar en historial con foto") }
                }
            }
        }
    }
}
