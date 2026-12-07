package com.unsa.busunsa.ui.estado

import com.unsa.busunsa.data.Occupancy
import com.unsa.busunsa.data.repo.BusPosicion
import com.unsa.busunsa.data.repo.Sentido
import com.unsa.busunsa.domain.Aforo
import com.unsa.busunsa.domain.Bus
import com.unsa.busunsa.domain.Posicion
import com.unsa.busunsa.ui.rutas.RutaGeo

/** Contrato §2: si ahora − timestamp > 60 000 ms, se muestra "Sin señal del bus". */
const val LECTURA_OBSOLETA_MS = 60_000L

/** Qué se le dice al estudiante sobre la llegada del bus a su paradero. */
enum class EstadoLlegada {
    EN_CAMINO,          // "Llega en N min"
    LLEGANDO,           // el bus está en el paradero (≤ 40 m)
    YA_PASO,            // el bus ya pasó el paradero en este sentido
    SIN_SENAL,          // no hay lectura válida en el último minuto
    FUERA_DE_RECORRIDO  // el paradero favorito no está en este recorrido
}

/** Paradero que el bus todavía tiene que recorrer antes de llegar al del estudiante (RF05). */
data class ParaderoPorRecorrer(val nombre: String, val esSiguiente: Boolean, val esTuyo: Boolean)

/** Paradero favorito de cada sentido (los nombres cambian entre la ida y el regreso). */
data class Favoritos(
    val rutaId: Int = 1,
    val paraderoHacia: String = "Av. Venezuela",
    val paraderoDesde: String = "Av. Ejército"
) {
    fun paradero(sentido: Sentido): String = when (sentido) {
        Sentido.HACIA_UNSA -> paraderoHacia
        Sentido.DESDE_UNSA -> paraderoDesde
    }
}

/** Todo lo que la UI necesita de un bus, ya calculado. */
data class BusEstadoUi(
    val busId: String,
    val codigo: String,
    val rutaId: Int,
    val rutaNombre: String,
    val sentido: Sentido,
    val colorArgb: Long,
    /** Última posición VÁLIDA (accuracy ≤ 50 m). null si todavía no hay ninguna. */
    val lat: Double?,
    val lng: Double?,
    val estado: EstadoLlegada,
    val minutos: Int?,
    val paraderosFaltantes: Int,
    val aforoPct: Int,
    val aforo: Occupancy,
    val paraderoFavorito: String,
    val siguienteParadero: String?,
    val porRecorrer: List<ParaderoPorRecorrer>,
    val ultimaLecturaMs: Long?
) {
    /** Texto corto de llegada, ej. "Llega en 5 min". */
    val textoLlegada: String
        get() = when (estado) {
            EstadoLlegada.EN_CAMINO -> "Llega en $minutos min"
            EstadoLlegada.LLEGANDO -> "Llegando a tu paradero"
            EstadoLlegada.YA_PASO -> "Ya pasó"
            EstadoLlegada.SIN_SENAL -> "Sin señal del bus"
            EstadoLlegada.FUERA_DE_RECORRIDO -> "No pasa por tu paradero"
        }

    /** Frase completa para TalkBack, ej. "Bus ruta 1, llega en 5 minutos, casi lleno". */
    val descripcionAccesible: String
        get() {
            val llegada = when (estado) {
                EstadoLlegada.EN_CAMINO -> if (minutos == 1) "llega en 1 minuto" else "llega en $minutos minutos"
                else -> textoLlegada.lowercase()
            }
            return "Bus ruta $rutaId, $llegada, ${aforo.label.lowercase()}"
        }

    /** ¿Este estado amerita interrumpir a TalkBack (Assertive)? */
    val esUrgente: Boolean
        get() = aforo == Occupancy.FULL || estado == EstadoLlegada.LLEGANDO ||
            (estado == EstadoLlegada.EN_CAMINO && (minutos ?: Int.MAX_VALUE) <= 1)
}

/** "bus08" -> "Bus 08" */
fun codigoBus(busId: String): String = "Bus " + busId.removePrefix("bus")

/**
 * Calcula el estado de UN bus usando el dominio (Bus, Ruta, Aforo) sin modificarlo.
 *
 * @param validas lecturas que pasaron el filtro de 50 m (RF07), de la más antigua a la más nueva.
 * @param progresoBusM metros recorridos sobre el trazado (ver [com.unsa.busunsa.ui.rutas.Trazado]).
 */
fun calcularEstadoBus(
    ruta: RutaGeo,
    lectura: BusPosicion,
    validas: List<Posicion>,
    progresoBusM: Double?,
    paraderoFavorito: String,
    ahora: Long
): BusEstadoUi {
    val aforoPct = Aforo.porcentaje(lectura.ingresos, lectura.capacidad)
    val ultima = validas.lastOrNull()
    val base = BusEstadoUi(
        busId = lectura.busId, codigo = codigoBus(lectura.busId), rutaId = ruta.rutaId,
        rutaNombre = ruta.nombre, sentido = lectura.sentido, colorArgb = ruta.colorArgb,
        lat = ultima?.lat, lng = ultima?.lon,
        estado = EstadoLlegada.SIN_SENAL, minutos = null, paraderosFaltantes = 0,
        aforoPct = aforoPct, aforo = Aforo.nivel(aforoPct),
        paraderoFavorito = paraderoFavorito, siguienteParadero = null, porRecorrer = emptyList(),
        ultimaLecturaMs = ultima?.timestampMs
    )
    // Sin ninguna lectura precisa, o la última tiene más de 1 minuto: "Sin señal del bus".
    if (ultima == null || ahora - ultima.timestampMs > LECTURA_OBSOLETA_MS) return base

    // Bus del dominio. Como el dominio solo marca un paradero como "pasado" si el bus estuvo a ≤ 40 m,
    // primero le "contamos" los paraderos que ya quedaron atrás según el trazado (lecturas sintéticas
    // muy antiguas que que se borran de la ventana de velocidad con reiniciarVentanaVelocidad()) y luego le damos las lecturas reales.
    val sentidoDominio = SentidoUi.aDominio(lectura.sentido)
    val bus = Bus(base.codigo, ruta.ruta, lectura.capacidad)
    bus.iniciarRecorrido(sentidoDominio)
    if (progresoBusM != null) {
        val antiguo = validas.first().timestampMs - 10 * 60_000L
        ruta.paraderos.indices
            .takeWhile { ruta.progresoParaderos[it] < progresoBusM }
            .forEach { i ->
                val p = ruta.paraderos[i]
                bus.recibirPosicion(Posicion(p.lat, p.lng, antiguo + i, 0f))
            }
        bus.reiniciarVentanaVelocidad()
    }
    validas.forEach { bus.recibirPosicion(it) }

    val siguiente = bus.siguienteParadero()
    val destino = ruta.ruta.buscar(paraderoFavorito)
        ?: return base.copy(estado = EstadoLlegada.FUERA_DE_RECORRIDO, siguienteParadero = siguiente?.nombre)

    val eta = bus.calcularETA(destino)
    val estado = when {
        eta.yaPaso -> EstadoLlegada.YA_PASO
        eta.minutos == null -> EstadoLlegada.SIN_SENAL
        eta.minutos == 0 -> EstadoLlegada.LLEGANDO
        else -> EstadoLlegada.EN_CAMINO
    }

    // Paraderos que faltan: desde el siguiente hasta el del estudiante, con Ruta.avanzar().
    val porRecorrer = mutableListOf<ParaderoPorRecorrer>()
    if (estado == EstadoLlegada.EN_CAMINO || estado == EstadoLlegada.LLEGANDO) {
        if (siguiente != null && ruta.ruta.paraderosEntre(siguiente, destino, sentidoDominio) != null) {
            var actual = siguiente
            while (actual != null) {
                porRecorrer += ParaderoPorRecorrer(actual.nombre, actual === siguiente, actual === destino)
                if (actual === destino) break
                actual = ruta.ruta.avanzar(actual, sentidoDominio)
            }
        } else {
            porRecorrer += ParaderoPorRecorrer(destino.nombre, esSiguiente = true, esTuyo = true)
        }
    }

    return base.copy(
        estado = estado,
        minutos = eta.minutos,
        paraderosFaltantes = eta.paraderosFaltantes,
        siguienteParadero = siguiente?.nombre,
        porRecorrer = porRecorrer
    )
}
