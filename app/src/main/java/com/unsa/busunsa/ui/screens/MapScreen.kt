package com.unsa.busunsa.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.unsa.busunsa.ui.estado.ParaderoPorRecorrer
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unsa.busunsa.ui.AppViewModel
import com.unsa.busunsa.ui.EstadoBusesUi
import com.unsa.busunsa.ui.components.*
import com.unsa.busunsa.ui.estado.BusEstadoUi
import com.unsa.busunsa.ui.estado.EstadoLlegada
import com.unsa.busunsa.ui.estado.SentidoUi
import com.unsa.busunsa.ui.mapa.ControlMapa
import com.unsa.busunsa.ui.mapa.MapaOsm
import com.unsa.busunsa.ui.theme.*

@Composable
fun MapScreen(vm: AppViewModel, onBusClick: (busId: String) -> Unit) {
    var listMode by rememberSaveable { mutableStateOf(false) }
    val estado by vm.estadoBuses.collectAsStateWithLifecycle()
    if (listMode) ListView(vm, estado, onBusClick) { listMode = false }
    else MapView(vm, estado, onBusClick) { listMode = true }
}

/** Selector Mapa / Lista. Cada opción mide al menos 48 dp de alto (WCAG 2.5.8). */
@Composable
private fun MapListToggle(listSelected: Boolean, onMap: () -> Unit, onList: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.clip(shape).background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape).padding(3.dp)
            .selectableGroup()
    ) {
        ToggleItem("Mapa", "Ver mapa", Icons.Filled.Map, !listSelected, onMap)
        ToggleItem("Lista", "Ver lista", Icons.AutoMirrored.Filled.List, listSelected, onList)
    }
}

@Composable
/** [descripcion] es lo que lee TalkBack ("Ver mapa"), distinto de la pestaña "Mapa" de la barra inferior. */
private fun ToggleItem(text: String, descripcion: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(9.dp)
    Row(
        Modifier.widthIn(min = 100.dp).heightIn(min = 48.dp).clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .then(if (selected) Modifier.border(1.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick) // TalkBack: "Seleccionado"
            .semantics { contentDescription = descripcion }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(6.dp))
        // El texto visible no se lee aparte: la descripción "Ver mapa"/"Ver lista" ya lo incluye.
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clearAndSetSemantics {})
    }
}

/**
 * Vista con mapa. En vertical: mapa arriba y panel abajo. En horizontal: lado a lado (WCAG 1.3.4).
 * El panel nunca tapa el mapa ni los botones, y tiene scroll propio si el texto es muy grande.
 */
@Composable
private fun MapView(vm: AppViewModel, estado: EstadoBusesUi, onBusClick: (String) -> Unit, onList: () -> Unit) {
    val control = remember { ControlMapa() }
    val sentido = vm.sentidoActual(estado.buses)
    val rutaFavorita = vm.ruta(vm.favoriteRouteId, sentido)
    val paradero = rutaFavorita?.paradero(vm.favoritos.paradero(sentido))
    // La ruta favorita primero (se dibuja encima); luego las demás del mismo sentido.
    val rutas = listOfNotNull(rutaFavorita) + vm.rutas.filter { it.sentido == sentido && it !== rutaFavorita }
    val horizontal = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val mapa: @Composable (Modifier) -> Unit = { modifier ->
        Box(modifier) {
            MapaOsm(
                rutas = rutas, buses = estado.buses, paraderoFavorito = paradero,
                altoContraste = vm.highContrast, modoOscuro = vm.darkMode,
                control = control, onBusClick = onBusClick, modifier = Modifier.fillMaxSize()
            )
            Column(Modifier.align(Alignment.TopStart).padding(12.dp)) {
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 3.dp) {
                    Box(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        BrandLogo(size = 14f, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Spacer(Modifier.height(8.dp))
                MapListToggle(false, {}, onList)
            }
            // Controles del mapa abajo a la derecha, en una sola columna (no se enciman).
            Column(
                Modifier.align(Alignment.BottomEnd).padding(12.dp),
                horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MapRoundButton(Icons.Filled.Add, "Acercar") { control.acercar() }
                MapRoundButton(Icons.Filled.Remove, "Alejar") { control.alejar() }
                if (paradero != null) {
                    Surface(
                        onClick = { control.centrarEn(paradero.lat, paradero.lng) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 3.dp
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.MyLocation, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(6.dp))
                            Text("Mi ubicación", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    if (horizontal) {
        Row(Modifier.fillMaxSize()) {
            mapa(Modifier.weight(1f).fillMaxHeight())
            PanelInferior(vm, estado, onBusClick, Modifier.fillMaxWidth(0.45f).fillMaxHeight())
        }
    } else {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val altoMaximoPanel = maxHeight * 0.55f
            Column(Modifier.fillMaxSize()) {
                mapa(Modifier.weight(1f).fillMaxWidth())
                PanelInferior(vm, estado, onBusClick, Modifier.fillMaxWidth().heightIn(max = altoMaximoPanel))
            }
        }
    }
}

@Composable
private fun MapRoundButton(icon: ImageVector, desc: String, onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 3.dp) {
        IconButton(onClick = onClick) { Icon(icon, desc) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PanelInferior(vm: AppViewModel, estado: EstadoBusesUi, onBusClick: (String) -> Unit, modifier: Modifier) {
    val sentido = vm.sentidoActual(estado.buses)
    val paradero = vm.favoritos.paradero(sentido)
    val proximo = busProximo(estado.buses, vm.favoriteRouteId)
    val otros = estado.buses.filter { it !== proximo }
    Surface(modifier, color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(AmberBg),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.Star, null, tint = AmberFg, modifier = Modifier.size(18.dp)) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                    Text(
                        "PARADERO FAVORITO · ${SentidoUi.etiqueta(sentido).uppercase()}",
                        fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(paradero, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(8.dp))
                EstadoFuente(vm.liveUpdates, estado.datosSimulados)
            }
            Spacer(Modifier.height(10.dp))
            when {
                // WCAG 3.3.1 / 4.1.3: el error se describe en texto y TalkBack lo anuncia.
                estado.error != null -> InfoBanner(
                    estado.error, null, Icons.Filled.Warning, RedBg, RedFg,
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
                estado.cargando -> Text("Buscando buses…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                proximo == null -> InfoBanner(
                    "No hay buses de la Ruta ${vm.favoriteRouteId} en servicio ahora.",
                    "Revisa los horarios en la pestaña Rutas.", Icons.Filled.Schedule
                )
                else -> BusArrivalCard(proximo, onBusClick, anunciar = true)
            }
            if (otros.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "También pasa:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    otros.forEach { bus -> ChipOtroBus(bus, onBusClick) }
                }
            }
            Spacer(Modifier.height(8.dp))
            SwitchRow("Actualizaciones activas", "Ubicación cada 5 segundos", vm.liveUpdates) { vm.liveUpdates = it }
        }
    }
}

/** Chip de "También pasa": 48 dp de alto y una descripción completa para TalkBack. */
@Composable
private fun ChipOtroBus(bus: BusEstadoUi, onBusClick: (String) -> Unit) {
    val color = Color(bus.colorArgb)
    Surface(
        onClick = { onBusClick(bus.busId) },
        modifier = Modifier.heightIn(min = 48.dp).semantics {
            contentDescription = "${bus.descripcionAccesible}. Ver detalle"
            role = Role.Button
        },
        shape = RoundedCornerShape(50),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, color),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            BusBadge(bus.rutaId, color, size = 28.dp)
            Spacer(Modifier.width(8.dp))
            Text(bus.textoLlegada, fontSize = 12.sp)
        }
    }
}

/** "EN VIVO" (Firebase), "DEMO" (plan B) o "EN PAUSA". Punto de color + TEXTO (no solo color). */
@Composable
private fun EstadoFuente(enVivo: Boolean, simulados: Boolean) {
    val (texto, color) = when {
        !enVivo -> "EN PAUSA" to MaterialTheme.colorScheme.onSurfaceVariant
        simulados -> "DEMO" to ColoresEstado.ambar
        else -> "EN VIVO" to ColoresEstado.verde
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(texto, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun ListView(vm: AppViewModel, estado: EstadoBusesUi, onBusClick: (String) -> Unit, onMap: () -> Unit) {
    val sentido = vm.sentidoActual(estado.buses)
    val paradero = vm.favoritos.paradero(sentido)
    Column(Modifier.fillMaxSize()) {
        ScreenTopBar("Buses cerca de ti", "$paradero · ${SentidoUi.etiqueta(sentido)}")
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MapListToggle(true, onMap, {})
            InfoBanner(
                "Vista accesible sin mapa", "Información ordenada para facilitar la lectura.",
                Icons.Filled.Check
            )
            estado.error?.let {
                InfoBanner(it, null, Icons.Filled.Warning, RedBg, RedFg, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            SectionLabel("Próximas llegadas")
            if (!estado.cargando && estado.buses.isEmpty() && estado.error == null) {
                Text("No hay buses en servicio en este momento.")
            }
            ListaLlegadas(estado.buses, busProximo(estado.buses, vm.favoriteRouteId)?.busId, onBusClick)
        }
    }
}

/** El bus que espera el estudiante: el primero de su ruta favorita. Lo usan el panel del Mapa y la Lista. */
internal fun busProximo(buses: List<BusEstadoUi>, rutaFavoritaId: Int): BusEstadoUi? =
    buses.firstOrNull { it.rutaId == rutaFavoritaId }

/**
 * Tarjetas de la vista Lista. Solo la del bus que espera el estudiante ([proximoId]) anuncia los cambios
 * de ETA y aforo con TalkBack; las demás no, para no saturar al usuario (WCAG 4.1.3).
 */
@Composable
internal fun ListaLlegadas(buses: List<BusEstadoUi>, proximoId: String?, onBusClick: (String) -> Unit) {
    buses.forEach { BusArrivalCard(it, onBusClick, conParaderos = true, anunciar = it.busId == proximoId) }
}

/**
 * Tarjeta de un bus. En la vista Lista ([conParaderos] = true) muestra además los paraderos que faltan
 * hasta el del estudiante, marcando el siguiente y el suyo (RF05).
 * mergeDescendants = true: TalkBack la lee como un solo bloque, de arriba hacia abajo.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BusArrivalCard(
    bus: BusEstadoUi,
    onBusClick: (String) -> Unit,
    conParaderos: Boolean = false,
    /** true solo en el bus que espera el estudiante: TalkBack anuncia los cambios de ETA y aforo. */
    anunciar: Boolean = false
) {
    Box(Modifier.fillMaxWidth()) {
        AppCard(Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            // Parte superior: clickable y agrupada, con UNA descripción completa (distinta del anuncio).
            // clearAndSetSemantics borra la acción del clickable, por eso se vuelve a declarar aquí.
            Row(
                Modifier.fillMaxWidth()
                    .clickable { onBusClick(bus.busId) }
                    .clearAndSetSemantics {
                        contentDescription = descripcionTarjeta(bus)
                        role = Role.Button
                        onClick(label = "ver detalle") { onBusClick(bus.busId); true }
                    }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BusBadge(bus.rutaId, Color(bus.colorArgb))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "${bus.codigo.uppercase()} · RUTA ${bus.rutaId} · ${SentidoUi.etiqueta(bus.sentido).uppercase()}",
                        fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(bus.textoLlegada, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OccupancyChip(bus.aforo)
                        if (bus.estado == EstadoLlegada.EN_CAMINO) {
                            Text(
                                textoParaderos(bus.paraderosFaltantes), fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }
                    }
                }
                Icon(Icons.Filled.ChevronRight, null)
            }
            // Parte inferior: fuera de la agrupación, TalkBack la recorre elemento por elemento (RF05).
            if (conParaderos) {
                Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
                    ParaderosPorRecorrer(bus)
                }
            }
        }
        // Después de la tarjeta (queda encima): el anuncio vive fuera del bloque agrupado.
        if (anunciar) AnuncioEta(bus, Modifier.align(Alignment.TopStart))
    }
}

private fun textoParaderos(n: Int) = if (n == 1) "a 1 paradero" else "a $n paraderos"

/** Lo que TalkBack lee de la parte superior de la tarjeta: "Bus 08, ruta 1, hacia la UNSA, llega en 5 minutos, aforo: hay asientos, a 2 paraderos." */
internal fun descripcionTarjeta(bus: BusEstadoUi): String {
    val llegada = if (bus.estado == EstadoLlegada.EN_CAMINO && bus.minutos != null)
        (if (bus.minutos == 1) "llega en 1 minuto" else "llega en ${bus.minutos} minutos")
    else bus.textoLlegada.lowercase()
    val partes = mutableListOf(
        bus.codigo, "ruta ${bus.rutaId}", SentidoUi.etiqueta(bus.sentido).replaceFirstChar { it.lowercase() },
        llegada, descripcionAforo(bus.aforo).replaceFirstChar { it.lowercase() }
    )
    if (bus.estado == EstadoLlegada.EN_CAMINO) partes += textoParaderos(bus.paraderosFaltantes)
    return partes.joinToString(", ") + "."
}

internal fun descripcionParadero(p: ParaderoPorRecorrer): String = when {
    p.esTuyo && p.esSiguiente -> "Siguiente y tu paradero: ${p.nombre}"
    p.esTuyo -> "Tu paradero: ${p.nombre}"
    p.esSiguiente -> "Siguiente paradero: ${p.nombre}"
    else -> p.nombre
}

/** Lista vertical: siguiente paradero → … → tu paradero. */
@Composable
private fun ParaderosPorRecorrer(bus: BusEstadoUi) {
    when {
        bus.porRecorrer.isNotEmpty() -> {
            Text(
                "Paraderos hasta el tuyo (${bus.porRecorrer.size}):",
                fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(Modifier.height(4.dp))
            val color = Color(bus.colorArgb)
            bus.porRecorrer.forEachIndexed { i, p ->
                // Cada paradero es un elemento: "Siguiente paradero: Av. Aviación", "Tu paradero: Av. Venezuela".
                // mergeDescendants deja el texto visible expuesto; la descripción da el orden de lectura natural.
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min)
                        .semantics(mergeDescendants = true) { contentDescription = descripcionParadero(p) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Línea vertical + punto, como un mini recorrido (decorativo).
                    Box(Modifier.width(24.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        // El primero solo dibuja la mitad de abajo; el último, la mitad de arriba.
                        val alto = if (bus.porRecorrer.size == 1) 0f else if (i == 0 || i == bus.porRecorrer.lastIndex) 0.5f else 1f
                        Box(
                            Modifier.align(if (i == 0) Alignment.BottomCenter else Alignment.TopCenter)
                                .width(3.dp).fillMaxHeight(alto).background(color)
                        )
                        if (p.esTuyo) Icon(Icons.Filled.Star, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                        else Box(Modifier.size(12.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface).border(3.dp, color, CircleShape))
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.padding(vertical = 6.dp)) {
                        // La etiqueta va en texto, no solo con color o ícono (WCAG 1.4.1).
                        val etiqueta = when {
                            p.esTuyo && p.esSiguiente -> "Siguiente y tu paradero"
                            p.esTuyo -> "Tu paradero"
                            p.esSiguiente -> "Siguiente paradero"
                            else -> null
                        }
                        if (etiqueta != null) {
                            Text(etiqueta.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(p.nombre, fontSize = 14.sp, fontWeight = if (p.esTuyo) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }
        bus.estado == EstadoLlegada.YA_PASO ->
            Text("Este bus ya pasó por ${bus.paraderoFavorito}.", fontSize = 13.sp)
        bus.estado == EstadoLlegada.FUERA_DE_RECORRIDO ->
            Text("${bus.paraderoFavorito} no está en este recorrido.", fontSize = 13.sp)
        bus.estado == EstadoLlegada.SIN_SENAL ->
            Text("No sabemos por dónde va: no hay lecturas precisas en el último minuto.", fontSize = 13.sp)
    }
}
