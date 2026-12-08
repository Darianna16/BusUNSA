package com.unsa.busunsa.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.unsa.busunsa.data.Occupancy
import com.unsa.busunsa.data.repo.Sentido
import com.unsa.busunsa.ui.avisos.DecisorAvisos
import com.unsa.busunsa.ui.estado.BusEstadoUi
import com.unsa.busunsa.ui.estado.EstadoLlegada
import com.unsa.busunsa.ui.estado.ParaderoPorRecorrer
import com.unsa.busunsa.ui.screens.ListaLlegadas
import com.unsa.busunsa.ui.screens.busProximo
import com.unsa.busunsa.ui.screens.descripcionTarjeta
import com.unsa.busunsa.ui.theme.BusUNSATheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** RF09 / WCAG 4.1.3: en la vista Lista, TalkBack anuncia el ETA del bus que espera el estudiante. Corre con Robolectric. */
@OptIn(ExperimentalComposeUiApi::class)
@RunWith(AndroidJUnit4::class)
class AnuncioEtaListaTest {
    @get:Rule val compose = createComposeRule()

    private fun bus(
        id: String, ruta: Int, min: Int, aforo: Occupancy = Occupancy.SEATS,
        porRecorrer: List<ParaderoPorRecorrer> = emptyList()
    ) = BusEstadoUi(
        busId = id, codigo = "Bus $id", rutaId = ruta, rutaNombre = "Ruta $ruta", sentido = Sentido.HACIA_UNSA,
        colorArgb = 0xFF7A0C11, lat = 0.0, lng = 0.0, estado = EstadoLlegada.EN_CAMINO, minutos = min,
        paraderosFaltantes = 2, aforoPct = 30, aforo = aforo, paraderoFavorito = "Av. Venezuela",
        siguienteParadero = "B", porRecorrer = porRecorrer, ultimaLecturaMs = 0L
    )

    private val tieneLiveRegion = SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)

    @Test fun solo_el_bus_esperado_tiene_liveRegion_con_la_frase_corta() {
        var buses by mutableStateOf(listOf(bus("bus03", ruta = 2, min = 4), bus("bus08", ruta = 1, min = 6)))
        compose.setContent {
            BusUNSATheme(darkTheme = false, highContrast = false, textScale = 1f) {
                ListaLlegadas(buses, busProximo(buses, rutaFavoritaId = 1)?.busId) {}
            }
        }

        fun comprobar(esperado: BusEstadoUi) {
            compose.waitForIdle()
            // Un único liveRegion en toda la lista (no se anuncian los demás buses ni se repite dentro de la tarjeta).
            compose.onAllNodes(tieneLiveRegion, useUnmergedTree = true).assertCountEquals(1)
            val nodo = compose.onNode(
                tieneLiveRegion and hasContentDescription(DecisorAvisos.textoAnuncio(esperado)),
                useUnmergedTree = true
            ).fetchSemanticsNode()
            val modo = if (esperado.esUrgente) LiveRegionMode.Assertive else LiveRegionMode.Polite
            assertEquals(modo, nodo.config[SemanticsProperties.LiveRegion])
            // No se enfoca al deslizar con TalkBack.
            assert(SemanticsProperties.InvisibleToUser in nodo.config)
        }

        comprobar(buses[1])
        // Cambia el minuto y el aforo: el texto del liveRegion se actualiza.
        buses = listOf(buses[0], bus("bus08", ruta = 1, min = 5, aforo = Occupancy.FULL))
        comprobar(buses[1])
    }

    @Test fun sin_bus_esperado_no_hay_liveRegion() {
        val buses = listOf(bus("bus03", ruta = 2, min = 4))
        compose.setContent {
            BusUNSATheme(darkTheme = false, highContrast = false, textScale = 1f) {
                ListaLlegadas(buses, busProximo(buses, rutaFavoritaId = 1)?.busId) {}
            }
        }
        compose.onAllNodes(tieneLiveRegion, useUnmergedTree = true).assertCountEquals(0)
    }

    /** RF05: la lista de paraderos queda expuesta a TalkBack, fuera de la parte agrupada y clickable. */
    @Test fun la_tarjeta_separa_resumen_clickable_y_paraderos_legibles() {
        val paraderos = listOf(
            ParaderoPorRecorrer("Av. Aviación", esSiguiente = true, esTuyo = false),
            ParaderoPorRecorrer("Av. Goyeneche", esSiguiente = false, esTuyo = false),
            ParaderoPorRecorrer("Av. Venezuela", esSiguiente = false, esTuyo = true)
        )
        val esperado = bus("bus08", ruta = 1, min = 6, porRecorrer = paraderos)
        compose.setContent {
            BusUNSATheme(darkTheme = false, highContrast = false, textScale = 1f) {
                ListaLlegadas(listOf(esperado), esperado.busId) {}
            }
        }
        // Parte superior: un solo bloque clickable con la descripción completa.
        assertEquals(
            "Bus bus08, ruta 1, hacia la UNSA, llega en 6 minutos, aforo: hay asientos, a 2 paraderos.",
            descripcionTarjeta(esperado)
        )
        compose.onNodeWithContentDescription(descripcionTarjeta(esperado)).assert(
            SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick) and
                SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
        )
        // Parte inferior: título como heading y cada paradero como un elemento legible.
        compose.onNode(hasText("Paraderos hasta el tuyo (3):") and isHeading()).assertIsDisplayed()
        listOf("Siguiente paradero: Av. Aviación", "Av. Goyeneche", "Tu paradero: Av. Venezuela").forEach {
            compose.onNodeWithContentDescription(it).assertIsDisplayed()
        }
        // El aforo se lee una sola vez entre los elementos enfocables (el anuncio invisible no cuenta).
        compose.onAllNodes(
            hasContentDescription("aforo: hay asientos", substring = true, ignoreCase = true) and
                SemanticsMatcher.keyNotDefined(SemanticsProperties.InvisibleToUser)
        ).assertCountEquals(1)
        compose.onAllNodesWithText(Occupancy.SEATS.label).assertCountEquals(0)
        // El anuncio automático sigue ahí.
        compose.onNode(tieneLiveRegion and hasContentDescription(DecisorAvisos.textoAnuncio(esperado)), useUnmergedTree = true)
            .assertExists()
    }
}
