package com.unsa.busunsa.ui

import com.unsa.busunsa.data.repo.BusPosicion
import com.unsa.busunsa.data.repo.Sentido
import com.unsa.busunsa.ui.estado.EstadoLlegada
import com.unsa.busunsa.ui.estado.Favoritos
import com.unsa.busunsa.ui.estado.LECTURA_OBSOLETA_MS
import com.unsa.busunsa.ui.estado.SeguimientoBuses
import com.unsa.busunsa.ui.rutas.ParaderoGeo
import com.unsa.busunsa.ui.rutas.RutaGeo
import com.unsa.busunsa.ui.rutas.Trazado
import org.junit.Assert.*
import org.junit.Test

/**
 * "Sin señal" (lectura > 60 s o solo lecturas imprecisas) y "Ya pasó", usando el dominio real.
 * Ruta de prueba recta sobre el ecuador: A (0 m) → B (1000 m) → C (2000 m).
 */
class EstadoBusTest {
    private val mPorGrado = 111_195.0
    private fun lng(m: Double) = m / mPorGrado
    private val t0 = 1_700_000_000_000L

    private val ruta = RutaGeo(
        rutaId = 1, sentido = Sentido.HACIA_UNSA, nombre = "Prueba", colorArgb = 0xFF7A0C11,
        salidas = listOf("06:00"),
        trazado = Trazado(listOf(0.0 to lng(0.0), 0.0 to lng(2000.0))),
        paraderos = listOf(
            ParaderoGeo(1, "A", 0.0, lng(0.0), false),
            ParaderoGeo(2, "B", 0.0, lng(1000.0), false),
            ParaderoGeo(3, "C", 0.0, lng(2000.0), true)
        )
    )

    private fun lectura(metros: Double, segundos: Int, accuracy: Double = 5.0) = BusPosicion(
        busId = "bus08", rutaId = 1, lat = 0.0, lng = lng(metros), accuracy = accuracy, velocidad = 36.0,
        sentido = Sentido.HACIA_UNSA, ingresos = 10, capacidad = 40, enServicio = true,
        timestamp = t0 + segundos * 1000L
    )

    /** El bus avanza a 10 m/s desde [desdeM] durante 60 s (lecturas cada 5 s). */
    private fun seguir(desdeM: Double, accuracy: Double = 5.0): SeguimientoBuses {
        val s = SeguimientoBuses()
        for (seg in 0..60 step 5) s.registrar(listOf(lectura(desdeM + seg * 10.0, seg, accuracy)), listOf(ruta))
        return s
    }

    private fun estado(s: SeguimientoBuses, favorito: String, ahora: Long) =
        s.estados(listOf(ruta), Favoritos(1, favorito, favorito), ahora).single()

    @Test fun en_camino_con_eta_y_paraderos_por_recorrer() {
        val bus = estado(seguir(0.0), "C", t0 + 60_000)
        assertEquals(EstadoLlegada.EN_CAMINO, bus.estado)
        assertNotNull(bus.minutos)
        assertEquals(listOf("B", "C"), bus.porRecorrer.map { it.nombre })
        assertTrue(bus.porRecorrer.first().esSiguiente)
        assertTrue(bus.porRecorrer.last().esTuyo)
    }

    @Test fun ya_paso_si_el_bus_dejo_atras_el_paradero() {
        // El bus va de 1100 m a 1700 m: el paradero B (1000 m) quedó atrás.
        val bus = estado(seguir(1100.0), "B", t0 + 60_000)
        assertEquals(EstadoLlegada.YA_PASO, bus.estado)
        assertEquals("Ya pasó", bus.textoLlegada)
        assertTrue(bus.porRecorrer.isEmpty())
    }

    @Test fun sin_senal_si_la_ultima_lectura_tiene_mas_de_60_segundos() {
        val s = seguir(0.0)
        val ultima = t0 + 60_000
        assertNotEquals(EstadoLlegada.SIN_SENAL, estado(s, "C", ultima + LECTURA_OBSOLETA_MS).estado) // justo 60 s: aún vale
        val bus = estado(s, "C", ultima + LECTURA_OBSOLETA_MS + 1)
        assertEquals(EstadoLlegada.SIN_SENAL, bus.estado)
        assertEquals("Sin señal del bus", bus.textoLlegada)
        assertNull(bus.minutos)
    }

    @Test fun sin_senal_si_todas_las_lecturas_superan_50_metros_de_precision() {
        val bus = estado(seguir(0.0, accuracy = 80.0), "C", t0 + 60_000)
        assertEquals(EstadoLlegada.SIN_SENAL, bus.estado)
        assertNull(bus.lat) // tampoco se dibuja en el mapa una posición imprecisa
    }

    @Test fun fuera_de_recorrido_si_el_paradero_no_esta_en_la_ruta() {
        assertEquals(EstadoLlegada.FUERA_DE_RECORRIDO, estado(seguir(0.0), "Z", t0 + 60_000).estado)
    }

    @Test fun descripcion_para_talkback_en_singular_y_plural() {
        val bus = estado(seguir(0.0), "C", t0 + 60_000)
        assertEquals("Bus ruta 1, llega en 1 minuto, hay asientos", bus.copy(minutos = 1).descripcionAccesible)
        assertEquals("Bus ruta 1, llega en 5 minutos, hay asientos", bus.copy(minutos = 5).descripcionAccesible)
    }
}
