package com.unsa.busunsa.ui

import com.unsa.busunsa.data.Occupancy
import com.unsa.busunsa.data.repo.Sentido
import com.unsa.busunsa.ui.avisos.Aviso
import com.unsa.busunsa.ui.avisos.DecisorAvisos
import com.unsa.busunsa.ui.avisos.ResumenAviso
import com.unsa.busunsa.ui.estado.BusEstadoUi
import com.unsa.busunsa.ui.estado.EstadoLlegada
import org.junit.Assert.*
import org.junit.Test

/** Cuándo vibrar / hablar / anunciar con TalkBack. */
class DecisorAvisosTest {

    private fun r(min: Int?, aforo: Occupancy = Occupancy.SEATS, estado: EstadoLlegada = EstadoLlegada.EN_CAMINO, bus: String = "bus08") =
        ResumenAviso(bus, estado, min, aforo)

    private fun bus(min: Int, aforo: Occupancy = Occupancy.SEATS, ultimaLecturaMs: Long = 0L) = BusEstadoUi(
        busId = "bus08", codigo = "Bus 08", rutaId = 1, rutaNombre = "Cono Norte", sentido = Sentido.HACIA_UNSA,
        colorArgb = 0xFF7A0C11, lat = 0.0, lng = 0.0, estado = EstadoLlegada.EN_CAMINO, minutos = min,
        paraderosFaltantes = 2, aforoPct = 30, aforo = aforo, paraderoFavorito = "Av. Venezuela",
        siguienteParadero = "B", porRecorrer = emptyList(), ultimaLecturaMs = ultimaLecturaMs
    )

    @Test fun avisa_al_cruzar_los_2_minutos() {
        assertEquals(listOf(Aviso.BUS_CERCA), DecisorAvisos.decidir(r(3), r(2)))
    }

    @Test fun no_repite_el_aviso_si_sigue_cerca() {
        assertTrue(DecisorAvisos.decidir(r(2), r(1)).isEmpty())
        assertTrue(DecisorAvisos.decidir(r(1), r(0, estado = EstadoLlegada.LLEGANDO)).isEmpty())
    }

    @Test fun no_avisa_si_nada_cambio() {
        assertTrue(DecisorAvisos.decidir(r(5), r(5)).isEmpty())
        assertTrue(DecisorAvisos.decidir(r(5, Occupancy.ALMOST), r(5, Occupancy.ALMOST)).isEmpty())
    }

    @Test fun no_anuncia_con_talkback_si_no_cambio_el_minuto_ni_el_aforo() {
        // Llega una lectura nueva (otro timestamp) pero con el mismo minuto y aforo: el texto del
        // liveRegion es idéntico, así que TalkBack no lo vuelve a leer.
        assertEquals(
            DecisorAvisos.textoAnuncio(bus(5, ultimaLecturaMs = 1_000)),
            DecisorAvisos.textoAnuncio(bus(5, ultimaLecturaMs = 6_000))
        )
        assertNotEquals(DecisorAvisos.textoAnuncio(bus(5)), DecisorAvisos.textoAnuncio(bus(4)))
        assertNotEquals(DecisorAvisos.textoAnuncio(bus(5)), DecisorAvisos.textoAnuncio(bus(5, Occupancy.FULL)))
    }

    @Test fun vibra_distinto_segun_el_aforo() {
        assertEquals(listOf(Aviso.CASI_LLENO), DecisorAvisos.decidir(r(6), r(6, Occupancy.ALMOST)))
        assertEquals(listOf(Aviso.LLENO), DecisorAvisos.decidir(r(6, Occupancy.ALMOST), r(6, Occupancy.FULL)))
        assertTrue(DecisorAvisos.decidir(r(6, Occupancy.FULL), r(6, Occupancy.SEATS)).isEmpty())
    }

    @Test fun cerca_y_lleno_a_la_vez() {
        assertEquals(listOf(Aviso.BUS_CERCA, Aviso.LLENO), DecisorAvisos.decidir(r(3, Occupancy.ALMOST), r(2, Occupancy.FULL)))
    }

    @Test fun primer_bus_o_bus_distinto() {
        assertTrue(DecisorAvisos.decidir(null, r(8, Occupancy.FULL)).isEmpty()) // no hay "cambio" de aforo
        assertEquals(listOf(Aviso.BUS_CERCA), DecisorAvisos.decidir(null, r(1)))
        assertEquals(listOf(Aviso.BUS_CERCA), DecisorAvisos.decidir(r(1, bus = "bus03"), r(2, bus = "bus08")))
        assertTrue(DecisorAvisos.decidir(r(2), null).isEmpty())
    }

    @Test fun sin_senal_o_ya_paso_no_es_cerca() {
        assertTrue(DecisorAvisos.decidir(r(5), r(null, estado = EstadoLlegada.SIN_SENAL)).isEmpty())
        assertTrue(DecisorAvisos.decidir(r(5), r(null, estado = EstadoLlegada.YA_PASO)).isEmpty())
    }

    @Test fun frases_de_voz() {
        assertEquals("El bus de la ruta 1 llega a Av. Venezuela en 2 minutos.", DecisorAvisos.fraseVoz(Aviso.BUS_CERCA, bus(2)))
        assertEquals("El bus de la ruta 1 llega a Av. Venezuela en 1 minuto.", DecisorAvisos.fraseVoz(Aviso.BUS_CERCA, bus(1)))
        assertNull(DecisorAvisos.fraseVoz(Aviso.CASI_LLENO, bus(4)))
    }
}
