package com.unsa.busunsa.domain

import com.unsa.busunsa.data.Occupancy
import org.junit.Assert.*
import org.junit.Test

class DominioTest {
    private val M_POR_GRADO = 111_194.9266

    private fun lon(metros: Double) = metros / M_POR_GRADO
    private fun pos(metros: Double, segundos: Int, precision: Float = 5f) =
        Posicion(0.0, lon(metros), segundos * 1000L, precision)

    private fun rutaDePrueba(): Ruta {
        val r = Ruta(1, "Prueba")
        r.agregar(Paradero(1, "A", 0.0, lon(0.0)))
        r.agregar(Paradero(2, "B", 0.0, lon(1000.0)))
        r.agregar(Paradero(3, "C", 0.0, lon(2000.0)))
        return r
    }

    @Test fun haversine_un_grado_de_latitud() {
        assertEquals(111_195.0, Geo.distanciaM(0.0, 0.0, 1.0, 0.0), 50.0)
    }

    @Test fun ruta_ida_vuelta_y_busqueda() {
        val r = rutaDePrueba()
        assertEquals(3, r.tamanio)
        assertEquals(listOf("A", "B", "C"), r.recorrerIda().map { it.nombre })
        assertEquals(listOf("C", "B", "A"), r.recorrerVuelta().map { it.nombre })
        assertNull(r.buscar("Z"))
        assertEquals(2000.0, r.distanciaEntre(r.cabeza!!, r.cola!!, Sentido.IDA)!!, 1.0)
    }

    @Test fun filtro_50_metros() {
        assertTrue(FiltroUbicacion.esValida(Posicion(0.0, 0.0, 0L, 50f)))
        assertFalse(FiltroUbicacion.esValida(Posicion(0.0, 0.0, 0L, 51f)))
    }

    @Test fun lectura_imprecisa_se_descarta() {
        val bus = Bus("Bus 08", rutaDePrueba())
        assertFalse(bus.recibirPosicion(pos(0.0, 0, precision = 80f)))
    }

    @Test fun eta_a_velocidad_constante() {
        val ruta = rutaDePrueba()
        val bus = Bus("Bus 08", ruta)
        bus.iniciarRecorrido()
        for (s in 0..60 step 10) bus.recibirPosicion(pos(s * 10.0, s))
        val eta = bus.calcularETA(ruta.buscar("C")!!)
        assertEquals(3, eta.minutos)
        assertEquals(2, eta.paraderosFaltantes)
        assertEquals(1400.0, eta.distanciaRestanteM, 1.0)
    }

    @Test fun eta_sin_lecturas_es_null() {
        val ruta = rutaDePrueba()
        assertNull(Bus("Bus 08", ruta).calcularETA(ruta.buscar("C")!!).minutos)
    }

    @Test fun eta_cero_si_ya_esta_en_el_paradero() {
        val ruta = rutaDePrueba()
        val bus = Bus("Bus 08", ruta)
        bus.recibirPosicion(pos(2000.0, 0))
        assertEquals(0, bus.calcularETA(ruta.buscar("C")!!).minutos)
    }

    @Test fun detecta_que_el_bus_ya_paso_el_paradero() {
        val ruta = rutaDePrueba()
        val bus = Bus("Bus 08", ruta)
        bus.recibirPosicion(pos(0.0, 0))
        bus.recibirPosicion(pos(1000.0, 100))
        bus.recibirPosicion(pos(1200.0, 120))
        assertTrue(bus.calcularETA(ruta.buscar("A")!!).yaPaso)
    }

    @Test fun aforo_por_ingresos() {
        assertEquals(76, Aforo.porcentaje(38, 50))
        assertEquals(Occupancy.ALMOST, Aforo.nivel(76))
        assertEquals(Occupancy.SEATS, Aforo.nivel(20))
        assertEquals(Occupancy.FULL, Aforo.nivel(96))
        assertEquals(0, Aforo.porcentaje(10, 0))
        assertEquals(100, Aforo.porcentaje(60, 50))
    }
    @Test fun aforo_con_capacidad_45_en_los_limites() {
        assertEquals(48, Aforo.porcentaje(22, 45)); assertEquals(Occupancy.SEATS, Aforo.nivel(48))
        assertEquals(51, Aforo.porcentaje(23, 45)); assertEquals(Occupancy.ALMOST, Aforo.nivel(51))
        assertEquals(88, Aforo.porcentaje(40, 45)); assertEquals(Occupancy.ALMOST, Aforo.nivel(88))
        assertEquals(91, Aforo.porcentaje(41, 45)); assertEquals(Occupancy.FULL, Aforo.nivel(91))
    }

    @Test fun bus_calcula_su_aforo_con_los_ingresos() {
        val bus = Bus("Bus 08", rutaDePrueba(), capacidad = 45)
        repeat(23) { bus.registrarIngreso() }
        assertEquals(51, bus.porcentajeAforo())
        assertEquals(Occupancy.ALMOST, bus.nivelAforo())
    }
}