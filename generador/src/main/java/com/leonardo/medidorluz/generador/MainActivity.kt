package com.leonardo.medidorluz.generador

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leonardo.medidorluz.licencia.CodigoActivacion
import com.leonardo.medidorluz.licencia.CodigoActivacion.Plan
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

val Verde = Color(0xFF0B7A4B)
val VerdeOscuro = Color(0xFF06402A)
val VerdeClaro = Color(0xFF14A06A)
val Ambar = Color(0xFFFFC928)
val Rojo = Color(0xFFD32F2F)
val Gris = Color(0xFF6B7A73)

private val colores = lightColorScheme(
    primary = Verde, onPrimary = Color.White, primaryContainer = Color(0xFFD7EFE3),
    onPrimaryContainer = VerdeOscuro, background = Color(0xFFF2F5F3), surface = Color.White
)

data class Emitido(val nombre: String, val equipo: String, val plan: String, val fechaMs: Long, val codigo: String)

class Almacen(ctx: Context) {
    private val p = ctx.getSharedPreferences("generador", Context.MODE_PRIVATE)
    var clave: String
        get() = p.getString("clave", "") ?: ""
        set(v) { p.edit().putString("clave", v).apply() }

    fun historial(): List<Emitido> {
        val arr = try { JSONArray(p.getString("historial", "[]")) } catch (e: Exception) { JSONArray() }
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Emitido(o.optString("n"), o.optString("e"), o.optString("p"), o.optLong("f"), o.optString("c"))
        }
    }

    fun guardar(lista: List<Emitido>) {
        val arr = JSONArray()
        lista.take(200).forEach {
            arr.put(JSONObject().put("n", it.nombre).put("e", it.equipo).put("p", it.plan).put("f", it.fechaMs).put("c", it.codigo))
        }
        p.edit().putString("historial", arr.toString()).apply()
    }
}

private val REGEX_EQUIPO = Regex("[2-9A-HJ-NP-Z]{4}-?[2-9A-HJ-NP-Z]{4}")

fun equipoDeTexto(t: String?): String? =
    t?.let { REGEX_EQUIPO.findAll(it.uppercase()).lastOrNull()?.value }?.let {
        CodigoActivacion.agrupar(CodigoActivacion.limpiar(it))
    }

class MainActivity : ComponentActivity() {
    private val entrante = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        entrante.value = equipoDeTexto(intent?.getStringExtra(Intent.EXTRA_TEXT))
        val almacen = Almacen(applicationContext)
        setContent {
            MaterialTheme(colorScheme = colores) {
                var clave by remember { mutableStateOf(almacen.clave) }
                if (clave.isEmpty()) {
                    ConfigurarClave(actual = null) { almacen.clave = it; clave = it }
                } else {
                    Generador(almacen, clave, entrante.value, onClaveCambiada = { almacen.clave = it; clave = it })
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        equipoDeTexto(intent.getStringExtra(Intent.EXTRA_TEXT))?.let { entrante.value = it }
    }
}

@Composable
fun Encabezado(subtitulo: String, accion: (@Composable () -> Unit)? = null) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(Brush.linearGradient(listOf(VerdeOscuro, Verde, VerdeClaro)))
            .padding(start = 20.dp, end = 8.dp, top = 24.dp, bottom = 20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Key, null, tint = Ambar, modifier = Modifier.size(28.dp)) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Generador CFE", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text(subtitulo, color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
            }
            accion?.invoke()
        }
    }
}

@Composable
fun ConfigurarClave(actual: String?, onGuardar: (String) -> Unit) {
    var a by remember { mutableStateOf("") }
    var b by remember { mutableStateOf("") }
    var vieja by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
        Encabezado(if (actual == null) "Configura tu clave maestra" else "Cambiar clave maestra")
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "Escribe exactamente la misma clave que pusiste en GitHub como secreto ACTIVACION_SECRETO. " +
                    "Con ella se firman los códigos; no la compartas.",
                fontSize = 15.sp
            )
            if (actual != null) CampoClave("Clave actual", vieja) { vieja = it; error = null }
            CampoClave("Clave maestra", a) { a = it; error = null }
            CampoClave("Repite la clave", b) { b = it; error = null }
            if (a.isNotEmpty()) Text("Huella: ${CodigoActivacion.huella(a.trim())}", color = Gris, fontSize = 13.sp)
            error?.let { Text(it, color = Rojo) }
            Button(
                onClick = {
                    error = when {
                        actual != null && vieja.trim() != actual -> "La clave actual no coincide."
                        a.trim().length < 8 -> "Usa al menos 8 caracteres."
                        a != b -> "Las claves no coinciden."
                        else -> null
                    }
                    if (error == null) onGuardar(a.trim())
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text("Guardar clave", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
            Text(
                "La huella debe ser igual a la que aparece abajo en la pantalla de activación de la app (\"Clave: ...\").",
                color = Gris, fontSize = 13.sp
            )
        }
    }
}

@Composable
fun CampoClave(etiqueta: String, valor: String, onCambio: (String) -> Unit) {
    OutlinedTextField(
        value = valor, onValueChange = onCambio, label = { Text(etiqueta) }, singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth()
    )
}

private fun fecha(ms: Long, conHora: Boolean = true): String =
    SimpleDateFormat(if (conHora) "d MMM yyyy, HH:mm" else "d MMM yyyy", Locale("es", "MX")).format(Date(ms))

private fun fechaDia(dia: Int): String = SimpleDateFormat("d MMM yyyy", Locale("es", "MX"))
    .apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(CodigoActivacion.diaAFechaMs(dia)))

fun vigencia(plan: Plan, dia: Int = CodigoActivacion.hoy()): String =
    if (plan == Plan.PERMANENTE) "Permanente" else "${plan.nombre}, vence el ${fechaDia(dia + plan.dias)}"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Generador(almacen: Almacen, clave: String, entrante: String?, onClaveCambiada: (String) -> Unit) {
    val ctx = LocalContext.current
    val clip = LocalClipboardManager.current
    var equipo by remember(entrante) { mutableStateOf(entrante ?: "") }
    var nombre by remember { mutableStateOf("") }
    var plan by remember { mutableStateOf(Plan.PERMANENTE) }
    var resultado by remember { mutableStateOf<Emitido?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var copiado by remember { mutableStateOf(false) }
    var ajustes by remember { mutableStateOf(false) }
    var cambiarClave by remember { mutableStateOf(false) }
    val historial = remember { mutableStateListOf<Emitido>().apply { addAll(almacen.historial()) } }

    if (cambiarClave) {
        ConfigurarClave(actual = clave) { onClaveCambiada(it); cambiarClave = false }
        return
    }

    if (ajustes) {
        AlertDialog(
            onDismissRequest = { ajustes = false },
            title = { Text("Ajustes") },
            text = {
                Column {
                    Text("Huella de tu clave: ${CodigoActivacion.huella(clave)}", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("Debe coincidir con la que muestra la app en la pantalla de activación.", fontSize = 14.sp)
                }
            },
            confirmButton = { TextButton(onClick = { ajustes = false; cambiarClave = true }) { Text("Cambiar clave") } },
            dismissButton = { TextButton(onClick = { ajustes = false }) { Text("Cerrar") } }
        )
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
        Encabezado("Códigos de activación · CFE Golfo Norte") {
            IconButton(onClick = { ajustes = true }) { Icon(Icons.Filled.Settings, "Ajustes", tint = Color.White) }
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = equipo,
                        onValueChange = { equipo = it.uppercase().take(12); error = null; resultado = null },
                        label = { Text("Código de equipo del cliente") },
                        placeholder = { Text("XXXX-XXXX") },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 20.sp, fontWeight = FontWeight.Bold),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nombre, onValueChange = { nombre = it },
                        label = { Text("Nombre del cliente (opcional)") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Vigencia", fontWeight = FontWeight.Bold, color = VerdeOscuro)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Plan.entries.forEach { p ->
                            FilterChip(
                                selected = plan == p,
                                onClick = { plan = p; resultado = null },
                                label = { Text(p.nombre) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Verde, selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                    error?.let { Text(it, color = Rojo) }
                    Button(
                        onClick = {
                            val eq = CodigoActivacion.limpiar(equipo)
                            if (eq.length != 8) {
                                error = "El código de equipo debe tener 8 caracteres (ej. 7KQ3-M9TB)."
                            } else {
                                val c = CodigoActivacion.generar(clave, eq, plan)
                                val e = Emitido(nombre.trim(), CodigoActivacion.agrupar(eq), plan.nombre, System.currentTimeMillis(), c)
                                resultado = e; copiado = false
                                historial.add(0, e); almacen.guardar(historial)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) { Text("Generar código", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
                }
            }

            resultado?.let { r ->
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFD7EFE3)), shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(18.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Código de activación", color = VerdeOscuro, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(r.codigo, fontFamily = FontFamily.Monospace, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = VerdeOscuro)
                        Spacer(Modifier.height(4.dp))
                        Text("Equipo ${r.equipo} · ${vigencia(plan)}", fontSize = 13.sp, color = Gris)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = { clip.setText(AnnotatedString(r.codigo)); copiado = true }) {
                                Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp)); Text(if (copiado) "Copiado" else "Copiar")
                            }
                            Button(
                                onClick = {
                                    val saludo = if (r.nombre.isNotEmpty()) "Hola ${r.nombre}, tu" else "Tu"
                                    enviar(ctx, "$saludo código de activación para CFE Golfo Norte es:\n\n${r.codigo}\n\nVigencia: ${vigencia(plan)}. Solo funciona en tu teléfono.")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366))
                            ) {
                                Icon(Icons.Filled.Send, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp)); Text("WhatsApp")
                            }
                        }
                    }
                }
            }

            if (historial.isNotEmpty()) {
                Text("Códigos generados", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = VerdeOscuro)
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
                    Column {
                        historial.forEachIndexed { i, h ->
                            if (i > 0) HorizontalDivider(color = Color(0xFFE4EAE6))
                            Column(
                                Modifier.fillMaxWidth()
                                    .clickable { clip.setText(AnnotatedString(h.codigo)) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Text(h.nombre.ifEmpty { "Sin nombre" }, fontWeight = FontWeight.Bold)
                                Text(h.codigo, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = Verde)
                                Text("Equipo ${h.equipo} · ${h.plan} · ${fecha(h.fechaMs)}", fontSize = 12.sp, color = Gris)
                            }
                        }
                    }
                }
                Text("Toca un código para copiarlo.", fontSize = 12.sp, color = Gris)
            }
        }
    }
}

fun enviar(ctx: Context, texto: String) {
    val base = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texto)
    try {
        ctx.startActivity(Intent(base).setPackage("com.whatsapp"))
    } catch (e: Exception) {
        ctx.startActivity(Intent.createChooser(base, "Enviar código"))
    }
}
