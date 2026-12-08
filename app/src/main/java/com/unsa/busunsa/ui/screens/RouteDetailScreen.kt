package com.unsa.busunsa.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unsa.busunsa.data.repo.Sentido
import com.unsa.busunsa.ui.AppViewModel
import com.unsa.busunsa.ui.components.*
import com.unsa.busunsa.ui.estado.SentidoUi
import com.unsa.busunsa.ui.rutas.ParaderoGeo
import com.unsa.busunsa.ui.rutas.lineaPunteada

@Composable
fun RouteDetailScreen(routeId: Int, vm: AppViewModel, onBack: () -> Unit, onShowMap: () -> Unit) {
    val estado by vm.estadoBuses.collectAsStateWithLifecycle()
    var sentido by rememberSaveable { mutableStateOf(vm.sentidoActual(estado.buses)) }
    val route = vm.ruta(routeId, sentido) ?: return
    val color = Color(route.colorArgb)
    val isFavorite = vm.favoriteRouteId == routeId
    val favorito = vm.favoritos.paradero(sentido)

    Column(Modifier.fillMaxSize()) {
        ScreenTopBar("Ruta $routeId · ${route.nombre}", SentidoUi.etiqueta(sentido), onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BusBadge(routeId, color, size = 28.dp)
                Spacer(Modifier.width(8.dp))
                RouteLine(color, lineaPunteada(routeId))
            }
            SelectorSentido(sentido) { sentido = it }
            AppCard(Modifier.fillMaxWidth()) {
                Text("Horarios", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (route.salidas.isEmpty()) "Sin salidas programadas"
                    else "Salidas: ${route.salidas.joinToString(", ")}",
                    fontSize = 13.sp
                )
            }
            AppCard(Modifier.fillMaxWidth()) {
                Text("Recorrido y paraderos", fontWeight = FontWeight.Bold)
                Text(
                    "Toca la estrella para elegir tu paradero de ${if (sentido == Sentido.HACIA_UNSA) "subida" else "bajada"}.",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                route.paraderos.forEach { stop ->
                    ParaderoRow(stop, color, esFavorito = isFavorite && stop.nombre == favorito) {
                        vm.elegirParaderoFavorito(routeId, sentido, stop.nombre)
                    }
                }
            }
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (isFavorite) {
                OutlineButton("Ruta favorita guardada", onClick = {}, icon = Icons.Filled.Star)
            } else {
                PrimaryButton("Guardar como ruta favorita", onClick = { vm.favoriteRouteId = routeId }, icon = Icons.Filled.Star)
            }
            OutlineButton("Ver en el mapa", onShowMap, icon = Icons.Filled.Map)
        }
    }
}

/** Dos botones "Hacia la UNSA" / "Desde la UNSA": cada sentido tiene otros paraderos. */
@Composable
private fun SelectorSentido(actual: Sentido, onChange: (Sentido) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        Sentido.entries.forEachIndexed { i, s ->
            SegmentedButton(
                selected = s == actual,
                onClick = { onChange(s) },
                shape = SegmentedButtonDefaults.itemShape(i, Sentido.entries.size),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(SentidoUi.etiqueta(s)) }
        }
    }
}

@Composable
private fun ParaderoRow(stop: ParaderoGeo, color: Color, esFavorito: Boolean, onFavorito: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(24.dp).clip(CircleShape).border(2.dp, color, CircleShape),
            contentAlignment = Alignment.Center
        ) { Text("${stop.orden}", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.width(12.dp))
        Text(
            stop.nombre, fontSize = 14.sp, modifier = Modifier.weight(1f),
            fontWeight = if (esFavorito) FontWeight.Bold else FontWeight.Normal
        )
        if (stop.campus) {
            Icon(Icons.Filled.School, "Campus", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconToggleButton(checked = esFavorito, onCheckedChange = { if (it) onFavorito() }) {
            Icon(
                if (esFavorito) Icons.Filled.Star else Icons.Filled.StarBorder,
                if (esFavorito) "${stop.nombre}, paradero favorito" else "Elegir ${stop.nombre} como paradero favorito",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}
