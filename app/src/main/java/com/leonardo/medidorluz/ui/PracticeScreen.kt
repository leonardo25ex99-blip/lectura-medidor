package com.leonardo.medidorluz.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leonardo.medidorluz.data.HistoryRepo
import com.leonardo.medidorluz.logic.DialMath
import kotlin.random.Random

@Composable
fun PracticeScreen(repo: HistoryRepo, tab: Int, onTab: (Int) -> Unit, onOpenCamera: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .padding(start = 16.dp, end = 16.dp, top = 14.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFFE1E8E4))
                .padding(4.dp)
        ) {
            listOf("Aprender", "Simulador", "Escanear").forEachIndexed { i, t ->
                val sel = tab == i
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (sel) Color.White else Color.Transparent)
                        .clickable { onTab(i) }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        t, maxLines = 1, fontSize = 14.sp,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                        color = if (sel) AzulOscuro else Color(0xFF5B6B63)
                    )
                }
            }
        }
        when (tab) {
            0 -> LearnTab()
            1 -> SimulatorTab(repo, onOpenCamera)
            else -> ScanTab(onOpenCamera)
        }
    }
}

@Composable
fun SectionCard(content: @Composable () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(Modifier.padding(16.dp)) { content() }
    }
}

@Composable
private fun ChoiceRow(options: List<Pair<Int, String>>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
    ) {
        for ((v, label) in options) {
            if (v == selected) Button(onClick = { onSelect(v) }) { Text(label) }
            else OutlinedButton(onClick = { onSelect(v) }) { Text(label) }
        }
    }
}

@Composable
fun SimulatorTab(repo: HistoryRepo, onOpenCamera: () -> Unit) {
    val ctx = LocalContext.current
    var reading by rememberSaveable { mutableIntStateOf(42715) }
    var dials by rememberSaveable { mutableIntStateOf(5) }
    var mode by rememberSaveable { mutableIntStateOf(0) } // 0 libre, 1 reto
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionCard {
            ChoiceRow(listOf(0 to "Libre", 1 to "Reto"), mode) { mode = it }
            Spacer(Modifier.height(8.dp))
            ChoiceRow(listOf(4 to "4 carátulas", 5 to "5 carátulas"), dials) {
                dials = it
                reading %= DialMath.maxFor(it)
            }
        }
        if (mode == 1) {
            RetoCard(dials)
        } else {
            SectionCard {
                DialsPanel(DialMath.valuesFor(reading, dials), DialMath.defaultDirections(n = dials))
                Spacer(Modifier.height(14.dp))
                DigitEditor(DialMath.digitsOf(reading, dials)) { i, delta ->
                    reading = DialMath.changeDigit(reading, i, delta, dials)
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Check, null, tint = Verde)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Las manecillas se ajustan automáticamente a la lectura ingresada",
                        fontSize = 13.sp, color = Color(0xFF55606E), textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        repo.add(reading, null, "Simulador")
                        Toast.makeText(ctx, "Lectura guardada en el historial", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Guardar esta lectura en el historial") }
            }
        }
        ScannerCard(onOpenCamera)
    }
}

/** Reto: muestra un medidor al azar, tú pones la lectura y cada carátula se pinta verde o roja. */
@Composable
fun RetoCard(dials: Int) {
    var target by rememberSaveable(dials) { mutableIntStateOf(Random.nextInt(DialMath.maxFor(dials))) }
    var answer by rememberSaveable(dials) { mutableIntStateOf(0) }
    var checked by rememberSaveable(dials) { mutableStateOf(false) }
    var aciertos by rememberSaveable { mutableIntStateOf(0) }
    var intentos by rememberSaveable { mutableIntStateOf(0) }
    val tDig = DialMath.digitsOf(target, dials)
    val aDig = DialMath.digitsOf(answer, dials)
    val status: List<Boolean?>? = if (checked) List(dials) { tDig[it] == aDig[it] } else null
    val allOk = answer == target

    SectionCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Reto: ¿qué lectura marca?", fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
            Text("$aciertos / $intentos", color = Azul, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        DialsPanel(DialMath.valuesFor(target, dials), DialMath.defaultDirections(n = dials), status = status)
        Spacer(Modifier.height(12.dp))
        Text("Tu lectura:", fontSize = 13.sp, color = Color(0xFF55606E))
        Spacer(Modifier.height(4.dp))
        DigitEditor(aDig, status) { i, d ->
            answer = DialMath.changeDigit(answer, i, d, dials)
            checked = false
        }
        Spacer(Modifier.height(12.dp))
        if (!checked) {
            Button(onClick = {
                checked = true
                intentos++
                if (answer == target) aciertos++
            }, modifier = Modifier.fillMaxWidth()) { Text("Comprobar") }
        } else {
            val malas = status?.count { it == false } ?: 0
            Text(
                if (allOk) "¡Correcto! Todas las carátulas están bien: ${target.toString().padStart(dials, '0')} kWh"
                else "Tienes $malas carátula${if (malas == 1) "" else "s"} mal (en rojo). Corrígelas y vuelve a comprobar.",
                color = if (allOk) Verde else MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!allOk) {
                    OutlinedButton(onClick = { answer = target }) { Text("Ver respuesta") }
                }
                Button(onClick = {
                    target = Random.nextInt(DialMath.maxFor(dials))
                    answer = 0
                    checked = false
                }) { Text("Siguiente reto") }
            }
        }
    }
}

@Composable
fun ScannerCard(onOpenCamera: () -> Unit) {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.DocumentScanner, null, tint = Azul)
            Spacer(Modifier.width(8.dp))
            Text("ESCÁNER CON CÁMARA (IA)", fontWeight = FontWeight.Bold, fontSize = 17.sp)
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                OutlinedButton(onClick = onOpenCamera, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.PhotoCamera, null)
                    Spacer(Modifier.width(8.dp))
                    Text("TOMAR FOTO DEL MEDIDOR", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Captura un medidor real para trazar y detectar la posición de las manecillas",
                    fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                MiniMeterScan(Modifier.size(96.dp))
                Text("Detección de manecillas", fontSize = 11.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
fun ScanTab(onOpenCamera: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScannerCard(onOpenCamera)
        SectionCard {
            Text("Cómo funciona", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                "1. Toma la foto de frente, con buena luz y sin reflejos.\n" +
                    "2. La app encuentra sola las 5 carátulas (si no puede, te pide tocar el centro de cada una).\n" +
                    "3. La app traza cada carátula, detecta hacia dónde apunta cada manecilla y aplica las reglas de lectura.\n" +
                    "4. Revisa el resultado, corrige un dígito si hace falta y guárdalo con la foto como evidencia.",
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun LearnTab() {

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionCard {
            Text("Cómo leer un medidor de carátulas", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Spacer(Modifier.height(8.dp))
            val pasos = listOf(
                "Lee las carátulas de izquierda a derecha. La primera vale decenas de miles y la última unidades.",
                "Fíjate en el sentido de giro: las carátulas se alternan entre horario y antihorario, por eso los números van en distinto orden.",
                "Si la manecilla está entre dos números, anota el menor. Entre el 9 y el 0, anota 9.",
                "Si la manecilla parece estar justo sobre un número, mira la carátula de la derecha: si todavía no pasa del 0 (marca 9, 8…), anota el número anterior; si ya pasó del 0, anota ese número.",
                "Consumo = lectura actual − lectura anterior (la de tu recibo)."
            )
            pasos.forEachIndexed { i, p ->
                Row(Modifier.padding(vertical = 4.dp)) {
                    Text("${i + 1}.", fontWeight = FontWeight.Bold, color = Azul, modifier = Modifier.width(22.dp))
                    Text(p, fontSize = 14.sp)
                }
            }
        }
        SectionCard {
            Text("Ejemplo", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Spacer(Modifier.height(8.dp))
            DialsPanel(DialMath.valuesFor(30958), DialMath.defaultDirections())
            Spacer(Modifier.height(8.dp))
            Text(
                "La segunda carátula parece estar en el 1, pero la de su derecha marca 9 (todavía no pasa del 0), así que se anota 0. Lectura: 30958 kWh.",
                fontSize = 14.sp
            )
        }
        RetoCard(5)
    }
}
