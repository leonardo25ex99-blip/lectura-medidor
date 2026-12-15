package com.leonardo.medidorluz.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leonardo.medidorluz.data.HistoryRepo
import com.leonardo.medidorluz.data.ImageUtils
import com.leonardo.medidorluz.logic.DialMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(
    repo: HistoryRepo,
    onLearn: () -> Unit,
    onSimulator: () -> Unit,
    onCamera: () -> Unit,
    onHistory: () -> Unit,
) {
    val last = repo.items.firstOrNull()
    val prev = repo.items.getOrNull(1)
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(Azul, VerdeClaro)))
                    .padding(20.dp)
            ) {
                Text("Última lectura", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
                if (last != null) {
                    Text("${DialMath.format(last.kwh)} kWh", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
                    Text(last.fecha(), color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
                    if (prev != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Consumo desde la anterior: ${DialMath.consumption(prev.kwh, last.kwh)} kWh",
                            color = Color.White, fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Aún no registras lecturas. Toma una foto de tu medidor o usa el simulador.",
                        color = Color.White, fontSize = 15.sp
                    )
                }
            }
        }
        if (last != null) {
            DialsPanel(DialMath.valuesFor(last.kwh), DialMath.defaultDirections())
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickAction("Aprender a leer", Icons.Filled.School, Modifier.weight(1f), onLearn)
            QuickAction("Simulador", Icons.Filled.TouchApp, Modifier.weight(1f), onSimulator)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickAction("Escanear medidor", Icons.Filled.PhotoCamera, Modifier.weight(1f), onCamera)
            QuickAction("Historial", Icons.Filled.History, Modifier.weight(1f), onHistory)
        }
    }
}

@Composable
private fun QuickAction(title: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Card(
        modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFD7EFE3)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = Azul, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(title, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun HistoryScreen(repo: HistoryRepo) {
    val items = repo.items
    if (items.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
                "Aún no hay lecturas guardadas.\nGuarda una desde el simulador o el escáner con cámara.",
                textAlign = TextAlign.Center, color = Color(0xFF55606E)
            )
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(items, key = { _, l -> l.id }) { i, l ->
                val prev = items.getOrNull(i + 1)
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Thumb(l.photo)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${DialMath.format(l.kwh)} kWh", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text("${l.fecha()} · ${l.source}", fontSize = 12.sp, color = Color(0xFF55606E))
                            if (prev != null) {
                                Text(
                                    "Consumo: +${DialMath.consumption(prev.kwh, l.kwh)} kWh",
                                    fontSize = 13.sp, color = Azul, fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        IconButton(onClick = { repo.delete(l) }) {
                            Icon(Icons.Filled.Delete, "Borrar", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Thumb(path: String?) {
    val bmp by produceState<Bitmap?>(initialValue = null, path) {
        value = if (path != null) withContext(Dispatchers.IO) { ImageUtils.thumbnail(path) } else null
    }
    Box(
        Modifier
            .size(58.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFE3EAF3)),
        contentAlignment = Alignment.Center
    ) {
        val b = bmp
        if (b != null) {
            Image(b.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Filled.Bolt, null, tint = Azul)
        }
    }
}

@Composable
fun GuideScreen() {
    val secciones = listOf(
        "¿Qué mide el medidor?" to "Mide la energía que consumes en kilowatt-hora (kWh). Un foco de 100 W encendido 10 horas gasta 1 kWh.",
        "Medidor de carátulas" to "Tiene 5 relojes pequeños. De izquierda a derecha valen 10,000, 1,000, 100, 10 y 1 kWh. Giran alternando sentido horario y antihorario.",
        "Regla del número menor" to "Si la manecilla está entre dos números, anota siempre el menor. Si está entre 9 y 0, anota 9.",
        "Manecilla sobre un número" to "Mira la carátula de la derecha. Si todavía no pasa del 0, anota el número anterior; si ya pasó del 0, anota el número que señala.",
        "Medidor digital" to "Si tu medidor tiene pantalla, solo anota los números que muestra en kWh (sin los decimales).",
        "Calcula tu consumo" to "Resta a la lectura actual la lectura anterior de tu recibo. Si el medidor dio la vuelta (pasó de 99999 a 00000), la app lo toma en cuenta.",
        "Consejos para la foto" to "Tómala de frente, sin reflejos y con buena luz. Limpia el vidrio si está sucio. Que se vean completas las 5 carátulas.",
        "Seguridad" to "Solo observa el medidor. No abras la caja, no toques cables ni quites sellos: es peligroso y puede ser una infracción."
    )
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        secciones.forEach { (t, b) ->
            SectionCard {
                Text(t, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = AzulOscuro)
                Spacer(Modifier.height(4.dp))
                Text(b, fontSize = 14.sp)
            }
        }
    }
}
