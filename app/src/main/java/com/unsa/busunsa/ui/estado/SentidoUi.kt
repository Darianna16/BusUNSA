package com.unsa.busunsa.ui.estado

import com.unsa.busunsa.data.repo.Sentido as SentidoRepo
import com.unsa.busunsa.domain.Sentido as SentidoDominio

/**
 * Mapeo EXPLÍCITO entre los dos enums "Sentido" del proyecto (no se fusionan):
 *
 *  - data.repo.Sentido (HACIA_UNSA / DESDE_UNSA): hacia dónde va el bus, tal como llega de Firebase.
 *  - domain.Sentido (IDA / VUELTA): en qué dirección se camina la lista doblemente enlazada [Ruta].
 *
 * Según docs/CONTRATO_JSON.md §3, cada sentido tiene SU PROPIO archivo GeoJSON y su propia lista de
 * paraderos, y "el bus siempre avanza con `siguiente`, de orden = 1 al último". Por eso, dentro de
 * la Ruta de cada archivo, los dos sentidos del repositorio se recorren en IDA.
 * (VUELTA solo tendría sentido si el regreso usara la misma lista al revés, y el contrato dice que no.)
 */
object SentidoUi {

    fun aDominio(sentido: SentidoRepo): SentidoDominio = when (sentido) {
        SentidoRepo.HACIA_UNSA -> SentidoDominio.IDA
        SentidoRepo.DESDE_UNSA -> SentidoDominio.IDA
    }

    /** Parte final del nombre del archivo GeoJSON: cono_norte_<sufijo>.geojson */
    fun sufijoArchivo(sentido: SentidoRepo): String = when (sentido) {
        SentidoRepo.HACIA_UNSA -> "hacia_unsa"
        SentidoRepo.DESDE_UNSA -> "desde_unsa"
    }

    /** Texto para la pantalla. */
    fun etiqueta(sentido: SentidoRepo): String = when (sentido) {
        SentidoRepo.HACIA_UNSA -> "Hacia la UNSA"
        SentidoRepo.DESDE_UNSA -> "Desde la UNSA"
    }

    /** Qué hace el estudiante en su paradero según el sentido. */
    fun accionEnParadero(sentido: SentidoRepo): String = when (sentido) {
        SentidoRepo.HACIA_UNSA -> "Subes"
        SentidoRepo.DESDE_UNSA -> "Bajas"
    }

    /** Sentido "probable" cuando no hay buses en servicio: mañana = hacia la UNSA. */
    fun porHora(hora: Int): SentidoRepo = if (hora < 12) SentidoRepo.HACIA_UNSA else SentidoRepo.DESDE_UNSA
}
