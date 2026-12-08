package com.unsa.busunsa.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.unit.dp
import com.unsa.busunsa.ui.avisos.DecisorAvisos
import com.unsa.busunsa.ui.estado.BusEstadoUi

/**
 * Elemento SOLO para TalkBack (WCAG 4.1.3): un liveRegion cuyo texto es la frase corta
 * [DecisorAvisos.textoAnuncio] ("Llega en N min. Aforo: …"). Está fuera de la tarjeta agrupada,
 * así que al cambiar el minuto o el aforo se anuncia solo esa frase y no la tarjeta completa.
 * - Mide 1 dp (no 0): Compose deja fuera del árbol de accesibilidad los nodos sin área, y entonces no
 *   habría anuncio. Debe dibujarse DESPUÉS (encima) de la tarjeta para que no quede tapado.
 * - invisibleToUser(): el nodo sigue en el árbol (y envía el cambio), pero se marca como no visible
 *   (isVisibleToUser = false): TalkBack no lo enfoca al deslizar y Accessibility Scanner no lo cuenta
 *   como texto duplicado. (hideFromAccessibility() recién existe en Compose 1.8; usamos 1.7.)
 * Lo usan el panel del Mapa, la vista Lista y el detalle del bus.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AnuncioEta(bus: BusEstadoUi, modifier: Modifier = Modifier) {
    // "Lleno" o "llega en 1 min" interrumpen (Assertive); lo demás espera su turno (Polite).
    val modo = if (bus.esUrgente) LiveRegionMode.Assertive else LiveRegionMode.Polite
    val texto = DecisorAvisos.textoAnuncio(bus)
    Box(modifier.size(1.dp).clearAndSetSemantics {
        contentDescription = texto
        liveRegion = modo
        invisibleToUser()
    })
}
