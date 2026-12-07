package com.unsa.busunsa.ui.estado

import com.unsa.busunsa.data.repo.BusPosicion
import com.unsa.busunsa.data.repo.Sentido
import com.unsa.busunsa.domain.Bus
import com.unsa.busunsa.domain.FiltroUbicacion
import com.unsa.busunsa.domain.Posicion
import com.unsa.busunsa.ui.rutas.RutaGeo

/**
 * Guarda, por cada bus, sus últimas lecturas VÁLIDAS y cuánto avanzó en la ruta.
 * El repositorio solo da la última lectura; para el ETA el dominio necesita varias (velocidad promedio).
 */
class SeguimientoBuses {

    private class Historial(val rutaId: Int, val sentido: Sentido) {
        val validas = ArrayDeque<Posicion>()
        var ultimaLectura: BusPosicion? = null
        var progresoM: Double? = null
    }

    private val historial = linkedMapOf<String, Historial>()

    /** Registra una tanda de lecturas del repositorio. Los buses que ya no aparecen se olvidan. */
    fun registrar(lecturas: List<BusPosicion>, rutas: List<RutaGeo>) {
        historial.keys.retainAll(lecturas.map { it.busId }.toSet())
        for (l in lecturas) {
            var h = historial[l.busId]
            // Si cambia de ruta o de sentido es otro recorrido: se empieza de cero.
            if (h == null || h.rutaId != l.rutaId || h.sentido != l.sentido) {
                h = Historial(l.rutaId, l.sentido).also { historial[l.busId] = it }
            }
            h.ultimaLectura = l
            val p = Posicion(l.lat, l.lng, l.timestamp, l.accuracy.toFloat())
            val esNueva = p.timestampMs > (h.validas.lastOrNull()?.timestampMs ?: Long.MIN_VALUE)
            // RF07: se descartan las lecturas con accuracy > 50 m (función del dominio).
            if (!esNueva || !FiltroUbicacion.esValida(p)) continue
            h.validas.addLast(p)
            while (h.validas.size > 1 && p.timestampMs - h.validas.first().timestampMs > Bus.VENTANA_MS) {
                h.validas.removeFirst()
            }
            val ruta = rutas.firstOrNull { it.rutaId == l.rutaId && it.sentido == l.sentido } ?: continue
            h.progresoM = avanzar(ruta, h.progresoM, p)
        }
    }

    /** Estado de cada bus que tiene una ruta conocida. */
    fun estados(rutas: List<RutaGeo>, favoritos: Favoritos, ahora: Long): List<BusEstadoUi> =
        historial.values.mapNotNull { h ->
            val lectura = h.ultimaLectura ?: return@mapNotNull null
            val ruta = rutas.firstOrNull { it.rutaId == h.rutaId && it.sentido == h.sentido }
                ?: return@mapNotNull null
            calcularEstadoBus(ruta, lectura, h.validas.toList(), h.progresoM, favoritos.paradero(h.sentido), ahora)
        }

    companion object {
        /** Ubica la posición sobre el trazado sin retroceder (salvo que el bus reinicie el recorrido). */
        fun avanzar(ruta: RutaGeo, anterior: Double?, p: Posicion): Double? {
            val global = ruta.trazado.proyectar(p.lat, p.lon) ?: return anterior
            if (anterior == null) return global.progresoM
            val local = ruta.trazado.proyectar(p.lat, p.lon, (anterior - 300.0).coerceAtLeast(0.0))
            // Si cerca del avance anterior no hay ruta (p. ej. el bus volvió al inicio), se usa la global.
            return if (local == null || local.distanciaM > 150.0) global.progresoM else local.progresoM
        }
    }
}
