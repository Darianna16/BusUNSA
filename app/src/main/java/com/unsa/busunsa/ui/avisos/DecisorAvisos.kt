package com.unsa.busunsa.ui.avisos

import com.unsa.busunsa.data.Occupancy
import com.unsa.busunsa.ui.estado.BusEstadoUi
import com.unsa.busunsa.ui.estado.EstadoLlegada

/** Lo mínimo que hace falta recordar del bus para saber si algo cambió. */
data class ResumenAviso(
    val busId: String,
    val estado: EstadoLlegada,
    val minutos: Int?,
    val aforo: Occupancy
) {
    companion object {
        fun de(bus: BusEstadoUi) = ResumenAviso(bus.busId, bus.estado, bus.minutos, bus.aforo)
    }
}

/** Avisos que pueden disparar vibración (patrones distintos) o voz. */
enum class Aviso {
    BUS_CERCA,    // el bus pasó a estar a ≤ 2 min (o llegando)
    CASI_LLENO,   // el aforo cambió a "Casi lleno"
    LLENO         // el aforo cambió a "Lleno"
}

/**
 * Decide CUÁNDO avisar, comparando la lectura anterior con la actual del bus que espera el estudiante.
 * Es una función pura (sin Android) para poder probarla con tests unitarios.
 *
 * - Vibración y voz: solo al CRUZAR un umbral (bus a ≤ 2 min, aforo pasa a Casi lleno / Lleno).
 * - TalkBack: lo anuncia el liveRegion cuando cambia el texto; ese texto ([textoAnuncio]) depende solo
 *   del minuto del ETA, el estado y el aforo, así que una lectura nueva sin cambios no se anuncia.
 */
object DecisorAvisos {
    const val MINUTOS_CERCA = 2

    fun decidir(anterior: ResumenAviso?, actual: ResumenAviso?): List<Aviso> {
        if (actual == null) return emptyList()
        // Otro bus (o el primero que vemos): solo avisamos si YA está cerca, sin "cambios" de aforo.
        val mismoBus = anterior != null && anterior.busId == actual.busId
        val prev = if (mismoBus) anterior else null

        val avisos = mutableListOf<Aviso>()
        if (estaCerca(actual) && (prev == null || !estaCerca(prev))) avisos += Aviso.BUS_CERCA
        if (prev != null && prev.aforo != actual.aforo) {
            when (actual.aforo) {
                Occupancy.ALMOST -> avisos += Aviso.CASI_LLENO
                Occupancy.FULL -> avisos += Aviso.LLENO
                Occupancy.SEATS -> Unit // se liberaron asientos: se anuncia, pero sin vibrar
            }
        }
        return avisos
    }

    /** Lo que TalkBack anuncia (liveRegion). Igual para dos lecturas con el mismo minuto y aforo. */
    fun textoAnuncio(bus: BusEstadoUi): String = "${bus.textoLlegada}. Aforo: ${bus.aforo.label.lowercase()}."

    fun estaCerca(r: ResumenAviso): Boolean =
        r.estado == EstadoLlegada.LLEGANDO ||
            (r.estado == EstadoLlegada.EN_CAMINO && (r.minutos ?: Int.MAX_VALUE) <= MINUTOS_CERCA)

    /** Frase para la voz (TextToSpeech). null = ese aviso no se lee en voz alta. */
    fun fraseVoz(aviso: Aviso, bus: BusEstadoUi): String? = when (aviso) {
        Aviso.BUS_CERCA -> if (bus.estado == EstadoLlegada.LLEGANDO)
            "El bus de la ruta ${bus.rutaId} está llegando a ${bus.paraderoFavorito}."
        else "El bus de la ruta ${bus.rutaId} llega a ${bus.paraderoFavorito} en ${bus.minutos} " +
            (if (bus.minutos == 1) "minuto." else "minutos.")
        Aviso.LLENO -> "Atención: el bus de la ruta ${bus.rutaId} va lleno."
        Aviso.CASI_LLENO -> null
    }
}
