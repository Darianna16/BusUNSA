package com.unsa.busunsa.domain

import com.unsa.busunsa.data.Occupancy
import kotlin.math.ceil

class Bus(
    val codigo: String,
    val ruta: Ruta,
    val capacidad: Int = 50
) {
    companion object {
        const val RADIO_PARADERO_M = 40.0
        /** Ventana de la velocidad promedio: lecturas válidas de los últimos 3 minutos. */
        const val VENTANA_MS = 180_000L
        /** Tope de lecturas guardadas (3 min a una lectura cada 5 s, con margen). */
        const val VENTANA_LECTURAS = 40
        const val VELOCIDAD_MINIMA_MPS = 1.0
        const val VELOCIDAD_RESPALDO_MPS = 5.0
    }

    var sentido: Sentido = Sentido.IDA
        private set
    var ingresos: Int = 0
        private set
    var ultimoParadero: Paradero? = null
        private set
    var ultimaPosicion: Posicion? = null
        private set

    private val ventana = ArrayDeque<Posicion>()

    fun iniciarRecorrido(sentido: Sentido = Sentido.IDA) {
        this.sentido = sentido
        ingresos = 0
        ultimoParadero = null
        ultimaPosicion = null
        ventana.clear()
    }

    fun registrarIngreso() { ingresos++ }                       // RNF05: solo un contador
    fun porcentajeAforo(): Int = Aforo.porcentaje(ingresos, capacidad)
    fun nivelAforo(): Occupancy = Aforo.nivel(porcentajeAforo())

    /** Devuelve false si la lectura se descartó por el filtro de 50 m */
    fun recibirPosicion(p: Posicion): Boolean {
        if (!FiltroUbicacion.esValida(p)) return false
        ultimaPosicion = p
        ventana.addLast(p)
        while (ventana.size > 1 && p.timestampMs - ventana.first().timestampMs > VENTANA_MS) {
            ventana.removeFirst()
        }
        while (ventana.size > VENTANA_LECTURAS) {
            ventana.removeFirst()
        }
        val sig = siguienteParadero()
        if (sig != null && sig.distanciaHasta(p) <= RADIO_PARADERO_M) ultimoParadero = sig
        return true
    }

    fun reiniciarVentanaVelocidad() { ventana.clear() }
    fun siguienteParadero(): Paradero? {
        val ultimo = ultimoParadero
        return if (ultimo == null) ruta.primero(sentido) else ruta.avanzar(ultimo, sentido)
    }

    fun velocidadPromedioMps(): Double? {
        if (ventana.size < 2) return null
        var metros = 0.0
        for (i in 1 until ventana.size) {
            val a = ventana[i - 1]
            val b = ventana[i]
            metros += Geo.distanciaM(a.lat, a.lon, b.lat, b.lon)
        }
        val segundos = (ventana.last().timestampMs - ventana.first().timestampMs) / 1000.0
        return if (segundos > 0) metros / segundos else null
    }

    /** distancia restante entre velocidad promedio de los últimos 3 minutos */
    fun calcularETA(destino: Paradero): EtaResultado {
        val pos = ultimaPosicion ?: return EtaResultado(null, 0, 0.0)
        if (destino.distanciaHasta(pos) <= RADIO_PARADERO_M) return EtaResultado(0, 0, 0.0)

        val sig = siguienteParadero() ?: return EtaResultado(null, 0, 0.0, yaPaso = true)
        val tramos = ruta.distanciaEntre(sig, destino, sentido)
            ?: return EtaResultado(null, 0, 0.0, yaPaso = true)

        val restante = sig.distanciaHasta(pos) + tramos
        val faltan = (ruta.paraderosEntre(sig, destino, sentido) ?: 0) + 1

        var v = velocidadPromedioMps() ?: VELOCIDAD_RESPALDO_MPS
        if (v < VELOCIDAD_MINIMA_MPS) v = VELOCIDAD_RESPALDO_MPS

        val minutos = ceil(restante / v / 60.0).toInt()
        return EtaResultado(minutos, faltan, restante)
    }
}