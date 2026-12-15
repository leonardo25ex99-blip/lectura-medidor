package com.leonardo.medidorluz

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import com.leonardo.medidorluz.ui.PracticeScreen

enum class Dest(val label: String, val icon: ImageVector) {
    Inicio("Inicio", Icons.Filled.Home),
    Practica("Práctica", Icons.Filled.Checklist),
    Camara("Cámara IA", Icons.Filled.PhotoCamera),
    Historial("Historial", Icons.Filled.History),
    Guia("Guía", Icons.AutoMirrored.Filled.MenuBook),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = HistoryRepo(applicationContext)
        setContent {
            MedidorTheme { App(repo) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(repo: HistoryRepo) {
    var dest by rememberSaveable { mutableStateOf(Dest.Inicio) }
    var practiceTab by rememberSaveable { mutableIntStateOf(1) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lightbulb, null, tint = Color(0xFFF2B705))
                        Spacer(Modifier.width(8.dp))
                        Text("LECTURA DE MEDIDORES DE LUZ", fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                Dest.entries.forEach { d ->
                    NavigationBarItem(
                        selected = dest == d,
                        onClick = { dest = d },
                        icon = { Icon(d.icon, null) },
                        label = { Text(d.label, fontSize = 11.sp, maxLines = 1) }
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
