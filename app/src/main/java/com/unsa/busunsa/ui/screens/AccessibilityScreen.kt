package com.unsa.busunsa.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unsa.busunsa.ui.AppViewModel
import com.unsa.busunsa.ui.avisos.Aviso
import com.unsa.busunsa.ui.avisos.Vibrador
import com.unsa.busunsa.ui.components.*

/** Tamaños de texto (RNF02). Se multiplican por el tamaño de fuente del sistema. Máximo 200 %. */
val tamaniosTexto = listOf(
    "Pequeño" to 0.85f,
    "Normal" to 1f,
    "Grande" to 1.3f,
    "Muy grande" to 1.6f,
    "Máximo" to 2f
)

@Composable
fun AccessibilityScreen(vm: AppViewModel, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        ScreenTopBar("Accesibilidad", "Personaliza la app para ti", onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.TextFields, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Tamaño del texto", fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
                }
                Spacer(Modifier.height(10.dp))
                // Una opción por fila: a 200 % de texto no se corta ninguna.
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    tamaniosTexto.forEach { (label, scale) ->
                        val selected = vm.textScale == scale
                        val shape = RoundedCornerShape(10.dp)
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(shape)
                                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
                                .border(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, shape
                                )
                                .selectable(selected = selected, role = Role.RadioButton) { vm.textScale = scale }
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("$label (${(scale * 100).toInt()} %)", fontSize = 14.sp, modifier = Modifier.weight(1f))
                            RadioButton(selected = selected, onClick = null) // el toque lo maneja la fila
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer).padding(12.dp)
                ) {
                    Text("VISTA PREVIA", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("Tu bus llega en 7 min", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("Ruta 1 · Casi lleno", fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            SwitchRow("Alto contraste", "Bordes, textos y línea del mapa más marcados", vm.highContrast) { vm.highContrast = it }
            SwitchRow("Modo oscuro", "Reduce el brillo de la pantalla", vm.darkMode) { vm.darkMode = it }
            SwitchRow(
                "Vibración por evento",
                "Bus cerca: ${Vibrador.descripcion(Aviso.BUS_CERCA)} · Casi lleno: ${Vibrador.descripcion(Aviso.CASI_LLENO)} · " +
                    "Lleno: ${Vibrador.descripcion(Aviso.LLENO)}",
                vm.vibration
            ) { vm.vibration = it }
            SwitchRow("Aviso por voz", "Lee en voz alta cuando tu bus está a 2 minutos o va lleno", vm.voice) { vm.voice = it }
            InfoBanner("Todos los cambios se guardan automáticamente.", null, Icons.Filled.Check)
        }
    }
}
