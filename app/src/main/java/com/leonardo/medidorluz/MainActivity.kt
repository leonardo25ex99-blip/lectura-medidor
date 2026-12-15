package com.leonardo.medidorluz

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leonardo.medidorluz.data.HistoryRepo
import com.leonardo.medidorluz.ui.CameraScreen
import com.leonardo.medidorluz.ui.GuideScreen
import com.leonardo.medidorluz.ui.HistoryScreen
import com.leonardo.medidorluz.ui.HomeScreen
import com.leonardo.medidorluz.ui.MedidorTheme
import com.leonardo.medidorluz.ui.Azul
import com.leonardo.medidorluz.ui.AzulOscuro
import com.leonardo.medidorluz.ui.VerdeClaro
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import com.leonardo.medidorluz.ui.PracticeScreen
import com.leonardo.medidorluz.ui.ActivacionScreen
import com.leonardo.medidorluz.licencia.Licencia

enum class Dest(val label: String, val icon: ImageVector) {
    Inicio("Inicio", Icons.Filled.Home),
    Practica("Práctica", Icons.Filled.Checklist),
    Camara("Cámara IA", Icons.Filled.PhotoCamera),
    Historial("Historial", Icons.Filled.History),
    Guia("Guía", Icons.AutoMirrored.Filled.MenuBook),
}

class MainActivity : ComponentActivity() {
    private lateinit var licencia: Licencia
    private val estado = mutableStateOf<Licencia.Estado>(Licencia.Estado.Inactiva(null))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = HistoryRepo(applicationContext)
        licencia = Licencia(applicationContext)
        estado.value = licencia.estado()
        setContent {
            MedidorTheme {
                when (val e = estado.value) {
                    is Licencia.Estado.Activa -> App(repo)
                    is Licencia.Estado.Inactiva -> ActivacionScreen(licencia, e.mensaje) {
                        estado.value = licencia.estado()
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::licencia.isInitialized) {
            val nuevo = licencia.estado()
            if (nuevo::class != estado.value::class) estado.value = nuevo
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(repo: HistoryRepo) {
    var dest by rememberSaveable { mutableStateOf(Dest.Inicio) }
    var practiceTab by rememberSaveable { mutableIntStateOf(1) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AppHeader(dest) },
        bottomBar = {
            NavigationBar(containerColor = Color.White, tonalElevation = 6.dp) {
                Dest.entries.forEach { d ->
                    NavigationBarItem(
                        selected = dest == d,
                        onClick = { dest = d },
                        icon = { Icon(d.icon, null) },
                        label = {
                            Text(
                                d.label, fontSize = 11.sp, maxLines = 1,
                                fontWeight = if (dest == d) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AzulOscuro,
                            selectedTextColor = AzulOscuro,
                            indicatorColor = Color(0xFFCDEBDB),
                            unselectedIconColor = Color(0xFF7A8A82),
                            unselectedTextColor = Color(0xFF7A8A82)
                        )
                    )
                }
            }
        }
    ) { pad ->
        Box(
            Modifier
                .padding(pad)
                .fillMaxSize()
        ) {
            when (dest) {
                Dest.Inicio -> HomeScreen(
                    repo = repo,
                    onLearn = { practiceTab = 0; dest = Dest.Practica },
                    onSimulator = { practiceTab = 1; dest = Dest.Practica },
                    onCamera = { dest = Dest.Camara },
                    onHistory = { dest = Dest.Historial }
                )
                Dest.Practica -> PracticeScreen(
                    repo = repo,
                    tab = practiceTab,
                    onTab = { practiceTab = it },
                    onOpenCamera = { dest = Dest.Camara }
                )
                Dest.Camara -> CameraScreen(repo)
                Dest.Historial -> HistoryScreen(repo)
                Dest.Guia -> GuideScreen()
            }
        }
    }
}

@Composable
fun AppHeader(dest: Dest) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(Brush.linearGradient(listOf(AzulOscuro, Azul, VerdeClaro)))
    ) {
        // Círculos decorativos
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 50.dp, y = (-60).dp)
                .size(170.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
        )
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-70).dp, y = 40.dp)
                .size(90.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f))
        )
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Bolt, null, tint = Color(0xFFFFC928), modifier = Modifier.size(32.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        "CFE Golfo Norte",
                        color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "LEONARDO JAVIER GARZA CADENA",
                        color = Color.White.copy(alpha = 0.78f), fontSize = 10.sp,
                        fontWeight = FontWeight.Medium, letterSpacing = 1.4.sp
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.16f))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    when (dest) {
                        Dest.Inicio -> "Lectura de medidores de luz"
                        Dest.Practica -> "Practica y aprende a leer"
                        Dest.Camara -> "Escáner automático con cámara"
                        Dest.Historial -> "Tus lecturas guardadas"
                        Dest.Guia -> "Guía rápida"
                    },
                    color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
