package com.unsa.busunsa.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unsa.busunsa.ui.AppViewModel
import com.unsa.busunsa.ui.components.*
import com.unsa.busunsa.ui.rutas.RutaGeo
import com.unsa.busunsa.ui.rutas.lineaPunteada
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

@Composable
fun RoutesScreen(vm: AppViewModel, onRouteClick: (Int) -> Unit, onShowMap: () -> Unit) {
    val estado by vm.estadoBuses.collectAsStateWithLifecycle()
    val porRuta = vm.rutas.groupBy { it.rutaId }
    Column(Modifier.fillMaxSize()) {
        ScreenTopBar("Rutas", "${porRuta.size} rutas universitarias")
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InfoBanner("Servicio de lunes a viernes", "Salidas a las 6:00 (hacia la UNSA) y desde las 13:00 (regreso)", Icons.Filled.Schedule)
            porRuta.forEach { (rutaId, sentidos) ->
                val enServicio = estado.buses.count { it.rutaId == rutaId }
                RouteCard(sentidos, enServicio, onRouteClick, onShowMap)
            }
        }
    }
}

@Composable
private fun RouteCard(sentidos: List<RutaGeo>, enServicio: Int, onClick: (Int) -> Unit, onShowMap: () -> Unit) {
    val route = sentidos.first()
    val color = Color(route.colorArgb)
    val salidas = sentidos.flatMap { it.salidas }.distinct().sorted()
    AppCard(contentPadding = 0.dp) {
        Row(
            Modifier.clickable { onClick(route.rutaId) }.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BusBadge(route.rutaId, color)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("RUTA ${route.rutaId}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(route.nombre, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                RouteLine(color, lineaPunteada(route.rutaId))
                Spacer(Modifier.height(4.dp))
                Text("Salidas: ${salidas.joinToString(", ")}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Pill(
                    if (enServicio > 0) "En ruta" else "Sin buses ahora",
                    if (enServicio > 0) Icons.Filled.DirectionsBus else Icons.Filled.Schedule,
                    MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.onSurface
                )
            }
            Icon(Icons.Filled.ChevronRight, null)
        }
        HorizontalDivider()
        TextButton(
            onClick = onShowMap,
            // El texto visible se repite en cada tarjeta; TalkBack dice cuál ruta abre.
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .semantics { contentDescription = "Ver Ruta ${route.rutaId} ${route.nombre} en el mapa" }
        ) {
            Icon(Icons.Filled.Map, null, Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Ver en el mapa", fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Línea sólida (ruta 1) o punteada (ruta 2), útil para no depender solo del color. */
@Composable
fun RouteLine(color: Color, dashed: Boolean) {
    Canvas(Modifier.fillMaxWidth().height(4.dp).padding(top = 2.dp)) {
        drawLine(
            color, Offset(0f, 2f), Offset(size.width, 2f), strokeWidth = 5f,
            pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(8f, 8f)) else null
        )
    }
}
