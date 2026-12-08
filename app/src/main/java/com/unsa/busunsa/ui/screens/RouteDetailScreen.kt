package com.unsa.busunsa.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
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
            // WCAG 1.4.10 / 1.3.4: los botones van al final del contenido con scroll, no fijos abajo.
            // Fijos, en horizontal o con letra al 200 % dejaban casi sin espacio para los paraderos.
            if (isFavorite) {
                OutlineButton("Ruta favorita guardada", onClick = {}, icon = Icons.Filled.Star)
            } else {
                PrimaryButton("Guardar como ruta favorita", onClick = { vm.favoriteRouteId = routeId }, icon = Icons.Filled.Star)
            }
            OutlineButton("Ver en el mapa", onShowMap, icon = Icons.Filled.Map)
        }
    }
}

/**
 * Dos opciones "Hacia la UNSA" / "Desde la UNSA": cada sentido tiene otros paraderos.
 *
 * WCAG 1.4.4 / 1.4.10: con letra grande el SegmentedButton de Material pegaba el check al borde y partía
 * el texto. Aquí cada opción tiene padding horizontal propio, el check va separado del texto y, si las
 * dos no caben lado a lado con el tamaño de letra actual, se apilan en vertical. Alto mínimo 48 dp.
 */
@Composable
private fun SelectorSentido(actual: Sentido, onChange: (Sentido) -> Unit) {
    val medidor = rememberTextMeasurer()
    val estilo = LocalTextStyle.current.copy(fontWeight = FontWeight.Bold) // la opción elegida va en negrita
    val densidad = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Ancho que necesita la etiqueta más larga en UNA línea: texto + check + separación + padding.
        val anchoTexto = Sentido.entries.maxOf { medidor.measure(SentidoUi.etiqueta(it), estilo).size.width }
        val anchoOpcion = with(densidad) { anchoTexto.toDp() } + ICONO_SENTIDO + SEPARACION_ICONO + PADDING_OPCION * 2
        val apilar = anchoOpcion * 2 + ESPACIO_OPCIONES > maxWidth

        val opciones: @Composable (Modifier) -> Unit = { mod ->
            Sentido.entries.forEach { s ->
                OpcionSentido(SentidoUi.etiqueta(s), s == actual, mod) { onChange(s) }
            }
        }
        if (apilar) {
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(ESPACIO_OPCIONES)) {
                opciones(Modifier.fillMaxWidth())
            }
        } else {
            Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(ESPACIO_OPCIONES)) {
                opciones(Modifier.weight(1f))
            }
        }
    }
}

private val ICONO_SENTIDO = 18.dp
private val SEPARACION_ICONO = 8.dp
private val PADDING_OPCION = 16.dp
private val ESPACIO_OPCIONES = 8.dp

@Composable
private fun OpcionSentido(texto: String, seleccionada: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colores = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .selectable(selected = seleccionada, role = Role.RadioButton, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (seleccionada) colores.primaryContainer else colores.surface,
        contentColor = if (seleccionada) colores.onPrimaryContainer else colores.onSurface,
        border = BorderStroke(if (seleccionada) 2.dp else 1.dp, if (seleccionada) colores.primary else colores.outline)
    ) {
        Row(
            Modifier.heightIn(min = 48.dp).padding(horizontal = PADDING_OPCION, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (seleccionada) {
                Icon(Icons.Filled.Check, null, Modifier.size(ICONO_SENTIDO))
                Spacer(Modifier.width(SEPARACION_ICONO))
            }
            // Si aun así no entra, el texto salta de línea dentro del padding (nunca toca los bordes).
            Text(texto, fontWeight = if (seleccionada) FontWeight.Bold else FontWeight.Normal, textAlign = TextAlign.Center)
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
