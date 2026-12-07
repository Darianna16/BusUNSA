package com.unsa.busunsa.ui

import com.unsa.busunsa.ui.estado.SentidoUi
import org.junit.Assert.assertEquals
import org.junit.Test
import com.unsa.busunsa.data.repo.Sentido as SentidoRepo
import com.unsa.busunsa.domain.Sentido as SentidoDominio

/** Mapeo explícito entre los dos enums Sentido (repositorio ↔ dominio). */
class SentidoUiTest {

    @Test fun hacia_unsa_se_recorre_en_ida() {
        assertEquals(SentidoDominio.IDA, SentidoUi.aDominio(SentidoRepo.HACIA_UNSA))
    }

    @Test fun desde_unsa_tambien_en_ida_porque_tiene_su_propio_archivo() {
        // Contrato §3: cada sentido es un GeoJSON distinto y el bus siempre avanza con `siguiente`.
        assertEquals(SentidoDominio.IDA, SentidoUi.aDominio(SentidoRepo.DESDE_UNSA))
    }

    @Test fun todos_los_valores_del_repositorio_tienen_mapeo() {
        SentidoRepo.entries.forEach { SentidoUi.aDominio(it) } // falla al compilar/ejecutar si falta uno
        assertEquals(2, SentidoRepo.entries.size)
    }

    @Test fun nombre_de_archivo_y_etiquetas() {
        assertEquals("hacia_unsa", SentidoUi.sufijoArchivo(SentidoRepo.HACIA_UNSA))
        assertEquals("desde_unsa", SentidoUi.sufijoArchivo(SentidoRepo.DESDE_UNSA))
        assertEquals("Hacia la UNSA", SentidoUi.etiqueta(SentidoRepo.HACIA_UNSA))
        assertEquals("Bajas", SentidoUi.accionEnParadero(SentidoRepo.DESDE_UNSA))
    }

    @Test fun sentido_probable_por_hora() {
        assertEquals(SentidoRepo.HACIA_UNSA, SentidoUi.porHora(7))
        assertEquals(SentidoRepo.DESDE_UNSA, SentidoUi.porHora(14))
    }
}
