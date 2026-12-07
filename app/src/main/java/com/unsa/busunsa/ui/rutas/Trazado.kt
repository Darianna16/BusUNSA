package com.unsa.busunsa.ui.rutas

import com.unsa.busunsa.domain.Geo
import kotlin.math.cos
import kotlin.math.hypot

/**
 * Trazado (LineString) de una ruta, con puntos (lat, lng).
 *
 * Sirve para saber "cuánto ha avanzado" un punto a lo largo de la ruta (en metros desde el inicio).
 * Lo usa la capa UI para ubicar al bus y a los paraderos sobre la línea: algunos paraderos
 * están hasta ~60 m fuera del trazado, así que no basta con medir distancias en línea recta.
 */
class Trazado(val puntos: List<Pair<Double, Double>>) {

    /** acumulado[i] = metros desde el inicio hasta el punto i. */
    private val acumulado: DoubleArray = DoubleArray(puntos.size).also { acc ->
        for (i in 1 until puntos.size) {
            val (la1, lo1) = puntos[i - 1]
            val (la2, lo2) = puntos[i]
            acc[i] = acc[i - 1] + Geo.distanciaM(la1, lo1, la2, lo2)
        }
    }

    val largoM: Double get() = acumulado.lastOrNull() ?: 0.0

    /** Punto del trazado más cercano a (lat, lng): metros desde el inicio y distancia a la línea. */
    data class Proyeccion(val progresoM: Double, val distanciaM: Double)

    /**
     * Proyecta (lat, lng) sobre el trazado. Solo mira los tramos que terminan después de [desdeM],
     * para que un bus que ya avanzó no "salte hacia atrás" si la ruta pasa dos veces por la misma calle.
     */
    fun proyectar(lat: Double, lng: Double, desdeM: Double = 0.0): Proyeccion? {
        if (puntos.size < 2) return null
        // Aproximación plana local (válida a escala de ciudad): metros en x (este) e y (norte).
        val mLat = 111_195.0
        val mLng = 111_195.0 * cos(Math.toRadians(lat))
        var mejor: Proyeccion? = null
        for (i in 0 until puntos.size - 1) {
            if (acumulado[i + 1] < desdeM) continue
            val (aLat, aLng) = puntos[i]
            val (bLat, bLng) = puntos[i + 1]
            val ax = (aLng - lng) * mLng; val ay = (aLat - lat) * mLat
            val bx = (bLng - lng) * mLng; val by = (bLat - lat) * mLat
            val dx = bx - ax; val dy = by - ay
            val largo2 = dx * dx + dy * dy
            val t = if (largo2 == 0.0) 0.0 else (-(ax * dx + ay * dy) / largo2).coerceIn(0.0, 1.0)
            val distancia = hypot(ax + t * dx, ay + t * dy)
            if (mejor == null || distancia < mejor.distanciaM) {
                val progreso = acumulado[i] + t * (acumulado[i + 1] - acumulado[i])
                mejor = Proyeccion(progreso, distancia)
            }
        }
        return mejor
    }
}
