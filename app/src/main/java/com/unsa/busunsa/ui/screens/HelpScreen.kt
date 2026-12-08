package com.unsa.busunsa.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unsa.busunsa.ui.AppViewModel
import com.unsa.busunsa.ui.components.*

private val steps = listOf(
    "Mira dónde está tu bus" to "El mapa y la lista muestran su posición y tiempo de llegada.",
    "Elige tu paradero favorito" to "Guarda tu ruta y paradero desde Rutas o desde tu Perfil.",
    "Activa los avisos" to "Recibe alertas con vibración o voz cuando tu bus esté cerca.",
    "Personaliza la accesibilidad" to "Ajusta texto, contraste y vibración en Perfil."
)

private val faqs = listOf(
    "¿Cómo cambio mi paradero?" to "Ve a Rutas, abre tu ruta y toca la estrella junto al paradero.",
    "¿El tiempo de llegada es exacto?" to "Es una estimación que se actualiza cada 5 segundos según la ubicación del bus y su velocidad promedio.",
    "¿Qué significan los estados de aforo?" to "Hay asientos, Casi lleno y Lleno: indican cuánta gente va en el bus informada por el conductor.",
    "¿Cómo activo los avisos por voz?" to "En Perfil > Accesibilidad activa \"Aviso por voz\".",
    "¿Qué hago si perdí un objeto?" to "Escribe a transporte@unsa.edu.pe indicando ruta, hora y descripción del objeto."
)

@Composable
fun HelpScreen(vm: AppViewModel, onBack: () -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var open by rememberSaveable { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize()) {
        ScreenTopBar("Ayuda", "Aprende a usar BusUNSA", onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppCard {
                Text("PASO ${step + 1} DE ${steps.size}", fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.CenterHorizontally), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier.align(Alignment.CenterHorizontally).size(100.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.Map, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary) }
                Spacer(Modifier.height(12.dp))
                Text(steps[step].first, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Text(steps[step].second, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    steps.indices.forEach { i ->
                        Box(Modifier.size(if (i == step) 18.dp else 7.dp, 7.dp).clip(CircleShape)
                            .background(if (i == step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    // En la primera página no hay "Anterior": se oculta en vez de mostrarlo desactivado
                    // (el gris desactivado no llegaba a 4.5:1). El Spacer mantiene "Siguiente" a la derecha.
                    if (step > 0) {
                        TextButton(onClick = { step-- }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Anterior") }
                    } else Spacer(Modifier.width(1.dp))
                    Button(
                        onClick = { if (step < steps.lastIndex) step++ else onBack() },
                        shape = RoundedCornerShape(10.dp), modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(if (step < steps.lastIndex) "Siguiente" else "Listo") }
                }
            }

            SectionLabel("PREGUNTAS FRECUENTES")
            AppCard(contentPadding = 0.dp) {
                faqs.forEachIndexed { i, (q, a) ->
                    // Pregunta desplegable: TalkBack dice si está "expandida" o "contraída".
                    Column(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .clickable(onClickLabel = if (open == i) "contraer" else "expandir") { open = if (open == i) -1 else i }
                            .semantics { stateDescription = if (open == i) "Expandida" else "Contraída" }
                            .padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(q, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Icon(if (open == i) Icons.Filled.Remove else Icons.Filled.Add, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                        if (open == i) {
                            Spacer(Modifier.height(6.dp))
                            Text(a, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (i < faqs.lastIndex) HorizontalDivider()
                }
            }

            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primary).padding(16.dp)
            ) {
                val sobrePrimario = MaterialTheme.colorScheme.onPrimary
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Email, null, tint = sobrePrimario, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Contacto", color = sobrePrimario, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
                }
                Spacer(Modifier.height(4.dp))
                Text("transporte@unsa.edu.pe", color = sobrePrimario, fontSize = 13.sp)
                Text("Central: (054) 391911", color = sobrePrimario, fontSize = 13.sp)
            }

            SectionLabel("AVANZADO")
            SwitchRow(
                "Modo demostración",
                "Usa buses simulados sin internet (plan B si Firebase no responde)",
                vm.usarDatosSimulados
            ) { vm.usarDatosSimulados = it }
        }
    }
}
