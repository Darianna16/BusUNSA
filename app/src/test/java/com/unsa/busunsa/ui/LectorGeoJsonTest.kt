package com.unsa.busunsa.ui

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.unsa.busunsa.data.repo.Sentido
import com.unsa.busunsa.ui.rutas.LectorGeoJson
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** Los 4 GeoJSON de assets/rutas cumplen lo que la app necesita (contrato §3). Corre con Robolectric. */
@RunWith(AndroidJUnit4::class)
class LectorGeoJsonTest {
    private val rutas = LectorGeoJson.cargarTodas(ApplicationProvider.getApplicationContext())

    @Test fun carga_dos_rutas_en_los_dos_sentidos() {
        assertEquals(4, rutas.size)
        assertEquals(setOf(1, 2), rutas.map { it.rutaId }.toSet())
        Sentido.entries.forEach { s -> assertEquals(2, rutas.count { it.sentido == s }) }
    }

    @Test fun paraderos_ordenados_y_dentro_de_arequipa() {
        rutas.forEach { r ->
            assertTrue(r.paraderos.size >= 2)
            assertEquals((1..r.paraderos.size).toList(), r.paraderos.map { it.orden })
            assertEquals(r.paraderos.size, r.ruta.tamanio)
            r.paraderos.forEach { p ->
                // [lng, lat] del GeoJSON quedó convertido a (lat, lng): Arequipa ≈ (-16.4, -71.5)
                assertTrue(p.lat in -16.6..-16.2 && p.lng in -71.7..-71.3)
            }
        }
    }

    @Test fun el_progreso_de_los_paraderos_no_retrocede() {
        rutas.forEach { r -> assertEquals(r.progresoParaderos, r.progresoParaderos.sorted()) }
    }
}
