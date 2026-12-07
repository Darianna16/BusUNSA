package com.unsa.busunsa.data.repo

import android.content.Context
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.json.JSONObject
import kotlin.math.*
import kotlin.random.Random

/**
 * Plan B sin internet: mueve un bus por cada ruta leyendo el mismo GeoJSON
 * que usa el simulador en Python (los archivos .geojson de assets/rutas/).
 * Respeta el contrato: misma forma de datos que FirebaseBusRepository.
 */
class MockBusRepository(
    private val context: Context,
    private val intervaloMs: Long = 5_000,
    /** HACIA_UNSA = salida de la mañana; DESDE_UNSA = regreso (otro recorrido). */
    private val sentido: Sentido = Sentido.HACIA_UNSA
) : BusRepository {

    private class BusSimulado(
        val busId: String, val rutaId: Int, val linea: List<Pair<Double, Double>>,
        var km: Double, var ingresos: Int, val capacidad: Int = 45
    )

    override fun observarBuses(): Flow<List<BusPosicion>> = flow {
        // Cada sentido tiene su propio GeoJSON (el regreso no es la ida al revés).
        val sufijo = if (sentido == Sentido.HACIA_UNSA) "hacia_unsa" else "desde_unsa"
        fun recorrido(ruta: String) = leerRecorrido("rutas/${ruta}_$sufijo.geojson")
        val buses = listOf(
            BusSimulado("bus08", 1, recorrido("cono_norte"), km = 0.0, ingresos = 20),
            BusSimulado("bus12", 2, recorrido("cono_sur"), km = 0.0, ingresos = 8)
        )
        while (true) {
            val ahora = System.currentTimeMillis()
            emit(buses.map { b ->
                val velocidad = (18.0 + Random.nextDouble(-6.0, 6.0)).coerceAtLeast(0.0)  // km/h
                b.km = (b.km + velocidad * intervaloMs / 3_600_000.0) % longitudKm(b.linea)
                if (Random.nextDouble() < 0.15) b.ingresos = (b.ingresos + 1).coerceAtMost(b.capacidad)
                val (lat, lng) = puntoEnKm(b.linea, b.km)
                BusPosicion(
                    busId = b.busId, rutaId = b.rutaId, lat = lat, lng = lng,
                    // 1 de cada 10 lecturas con error alto, para probar el filtro de 50 m (RF07)
                    accuracy = if (Random.nextDouble() < 0.1) 80.0 else Random.nextDouble(5.0, 20.0),
                    velocidad = velocidad, sentido = sentido,
                    ingresos = b.ingresos, capacidad = b.capacidad,
                    enServicio = true, timestamp = ahora
                )
            })
            delay(intervaloMs)
        }
    }

    /** Devuelve los puntos del LineString como (lat, lng). GeoJSON viene como [lng, lat]. */
    private fun leerRecorrido(asset: String): List<Pair<Double, Double>> {
        val json = JSONObject(context.assets.open(asset).bufferedReader().use { it.readText() })
        val features = json.getJSONArray("features")
        for (i in 0 until features.length()) {
            val f = features.getJSONObject(i)
            if (f.getJSONObject("properties").optString("tipo") == "recorrido") {
                val coords = f.getJSONObject("geometry").getJSONArray("coordinates")
                return List(coords.length()) { j ->
                    val p = coords.getJSONArray(j)
                    p.getDouble(1) to p.getDouble(0)
                }
            }
        }
        error("$asset no tiene un LineString con tipo = recorrido")
    }

    private fun longitudKm(linea: List<Pair<Double, Double>>) =
        linea.zipWithNext { a, b -> haversineKm(a, b) }.sum()

    private fun puntoEnKm(linea: List<Pair<Double, Double>>, km: Double): Pair<Double, Double> {
        var restante = km
        for ((a, b) in linea.zipWithNext()) {
            val tramo = haversineKm(a, b)
            if (restante <= tramo) {
                val t = if (tramo == 0.0) 0.0 else restante / tramo
                return (a.first + (b.first - a.first) * t) to (a.second + (b.second - a.second) * t)
            }
            restante -= tramo
        }
        return linea.last()
    }

    private fun haversineKm(a: Pair<Double, Double>, b: Pair<Double, Double>): Double {
        val r = 6371.0
        val dLat = Math.toRadians(b.first - a.first)
        val dLng = Math.toRadians(b.second - a.second)
        val h = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(a.first)) * cos(Math.toRadians(b.first)) * sin(dLng / 2).pow(2)
        return 2 * r * asin(sqrt(h))
    }
}
