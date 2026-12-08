package com.unsa.busunsa.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unsa.busunsa.data.Occupancy
import com.unsa.busunsa.ui.AppViewModel
import com.unsa.busunsa.ui.components.*
import com.unsa.busunsa.ui.estado.BusEstadoUi
import com.unsa.busunsa.ui.estado.EstadoLlegada
import com.unsa.busunsa.ui.estado.SentidoUi
import com.unsa.busunsa.ui.theme.ColoresEstado

@Composable
fun BusDetailScreen(busId: String, vm: AppViewModel, onBack: () -> Unit, onBackToMap: () -> Unit) {
    val estado by vm.estadoBuses.collectAsStateWithLifecycle()
    val bus = estado.buses.firstOrNull { it.busId == busId }
    Column(Modifier.fillMaxSize()) {
        if (bus == null) {
            ScreenTopBar("Detalle del bus", onBack = onBack)
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InfoBanner(
                    if (estado.cargando) "Buscando el bus…" else "Este bus ya no está en servicio.",
                    null, Icons.Filled.Info
                )
                PrimaryButton("Volver al mapa", onBackToMap, icon = Icons.Filled.Map)
            }
        } else {
            ScreenTopBar(
                "Ruta ${bus.rutaId} · ${bus.rutaNombre}",
                "${bus.codigo} · ${SentidoUi.etiqueta(bus.sentido)}", onBack
            )
            DetalleBus(bus, onBackToMap, Modifier.weight(1f))
        }
    }
}

@Composable
private fun DetalleBus(bus: BusEstadoUi, onBackToMap: () -> Unit, modifier: Modifier) {
    val modo = if (bus.esUrgente) LiveRegionMode.Assertive else LiveRegionMode.Polite
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Tarjeta azul de llegada
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.primary).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BusBadge(bus.rutaId, Color(bus.colorArgb), size = 52.dp)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    "${bus.paraderoFavorito.uppercase()}", fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Text(
                    bus.textoLlegada, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.semantics { liveRegion = modo }
                )
            }
        }
        // Aforo
        AppCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("AFORO INFORMADO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    OccupancyChip(bus.aforo, Modifier.semantics { liveRegion = modo })
                }
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { bus.aforoPct / 100f },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                color = when (bus.aforo) {
                    Occupancy.SEATS -> ColoresEstado.verde
                    Occupancy.ALMOST -> ColoresEstado.ambar
                    Occupancy.FULL -> ColoresEstado.rojo
                }
            )
            Spacer(Modifier.height(6.dp))
            Text("Ocupación aproximada: ${bus.aforoPct} %", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // Recorrido
        AppCard {
            Text("Tu recorrido", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            val dondeEsta = when (bus.estado) {
                EstadoLlegada.SIN_SENAL -> "Sin señal del bus" to "Mostramos su última posición conocida"
                else -> "Próximo paradero: ${bus.siguienteParadero ?: "fin del recorrido"}" to
                    if (bus.estado == EstadoLlegada.EN_CAMINO) "A ${bus.paraderosFaltantes} paraderos de ti" else bus.textoLlegada
            }
            RecorridoRow(Icons.Filled.DirectionsBus, dondeEsta.first, dondeEsta.second, false)
            HorizontalDivider(Modifier.padding(vertical = 10.dp))
            RecorridoRow(
                Icons.Filled.Star, "${SentidoUi.accionEnParadero(bus.sentido)} en ${bus.paraderoFavorito}",
                bus.textoLlegada, true
            )
        }
        // WCAG 1.4.10 / 1.3.4: el botón va al FINAL del contenido con scroll, no fijo abajo. En horizontal
        // o con letra al 200 % un botón fijo + la barra inferior dejaban casi sin espacio para la información.
        PrimaryButton("Volver al mapa", onBackToMap, icon = Icons.Filled.Map)
    }
}

@Composable
private fun RecorridoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String, highlight: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(20.dp), tint = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            Text(sub, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
