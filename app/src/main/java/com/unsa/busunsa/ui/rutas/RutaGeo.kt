package com.unsa.busunsa.ui.rutas

import android.content.Context
import com.unsa.busunsa.data.repo.Sentido
import com.unsa.busunsa.domain.Paradero
import com.unsa.busunsa.domain.Ruta
import com.unsa.busunsa.ui.estado.SentidoUi
import org.json.JSONObject

/** Paradero tal como viene en el GeoJSON (ya convertido a lat, lng). */
data class ParaderoGeo(
    val orden: Int,
    val nombre: String,
    val lat: Double,
    val lng: Double,
    val campus: Boolean
)

/**
 * Una ruta en UN sentido (un archivo GeoJSON). Ver docs/CONTRATO_JSON.md §3.
 * Además del trazado para dibujar, arma la lista doblemente enlazada del dominio ([Ruta]).
 */
class RutaGeo(
    val rutaId: Int,
    val sentido: Sentido,
    val nombre: String,
    /** Color del GeoJSON como ARGB (0xFFRRGGBB). */
    val colorArgb: Long,
    val salidas: List<String>,
    val trazado: Trazado,
    val paraderos: List<ParaderoGeo>
) {
    /** Lista doblemente enlazada del dominio (Persona A). Se crea una sola vez y la comparten todos los buses. */
    val ruta: Ruta = Ruta(rutaId, nombre).also { r ->
        paraderos.forEach { r.agregar(Paradero(it.orden, it.nombre, it.lat, it.lng)) }
    }

    /** Metros desde el inicio del trazado hasta cada paradero (mismo orden que [paraderos]). */
    val progresoParaderos: List<Double> = run {
        var desde = 0.0
        paraderos.map { p ->
            val prog = trazado.proyectar(p.lat, p.lng, (desde - 50.0).coerceAtLeast(0.0))?.progresoM ?: desde
            desde = maxOf(desde, prog)
            prog
        }
    }

    fun paradero(nombre: String?): ParaderoGeo? = paraderos.firstOrNull { it.nombre == nombre }
}

/** La ruta 2 se dibuja punteada para no depender solo del color (WCAG 1.4.1). */
fun lineaPunteada(rutaId: Int): Boolean = rutaId == 2

/** Lee los archivos de app/src/main/assets/rutas/. */
object LectorGeoJson {
    private val archivos = listOf("cono_norte", "cono_sur")

    fun cargarTodas(context: Context): List<RutaGeo> =
        archivos.flatMap { base ->
            Sentido.entries.map { sentido ->
                val asset = "rutas/${base}_${SentidoUi.sufijoArchivo(sentido)}.geojson"
                leer(context.assets.open(asset).bufferedReader().use { it.readText() })
            }
        }

    /** Convierte el texto de un GeoJSON en [RutaGeo]. OJO: GeoJSON guarda [longitud, latitud]. */
    fun leer(texto: String): RutaGeo {
        val features = JSONObject(texto).getJSONArray("features")
        var recorrido: JSONObject? = null
        val paraderos = mutableListOf<ParaderoGeo>()
        for (i in 0 until features.length()) {
            val f = features.getJSONObject(i)
            val props = f.getJSONObject("properties")
            val coords = f.getJSONObject("geometry").getJSONArray("coordinates")
            when (props.optString("tipo")) {
                "recorrido" -> recorrido = f
                "paradero" -> paraderos += ParaderoGeo(
                    orden = props.getInt("orden"),
                    nombre = props.getString("nombre"),
                    lat = coords.getDouble(1),   // [lng, lat] -> lat es el índice 1
                    lng = coords.getDouble(0),
                    campus = props.optBoolean("campus", false)
                )
            }
        }
        val rec = requireNotNull(recorrido) { "El GeoJSON no tiene un LineString con tipo = recorrido" }
        val props = rec.getJSONObject("properties")
        val linea = rec.getJSONObject("geometry").getJSONArray("coordinates")
        val puntos = List(linea.length()) { j ->
            val p = linea.getJSONArray(j)
            p.getDouble(1) to p.getDouble(0)              // (lat, lng)
        }
        val salidas = props.optJSONArray("salidas")
        return RutaGeo(
            rutaId = props.getInt("rutaId"),
            sentido = Sentido.desde(props.optString("sentido")),
            nombre = props.getString("nombre"),
            colorArgb = colorHex(props.optString("color", "#7A0C0F")),
            salidas = if (salidas == null) emptyList() else List(salidas.length()) { salidas.getString(it) },
            trazado = Trazado(puntos),
            paraderos = paraderos.sortedBy { it.orden }
        )
    }

    /** "#7A0C0F" -> 0xFF7A0C0F */
    fun colorHex(hex: String): Long = 0xFF000000L or hex.removePrefix("#").toLong(16)
}
