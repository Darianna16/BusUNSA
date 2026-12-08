package com.unsa.busunsa.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.unsa.busunsa.data.Occupancy
import com.unsa.busunsa.ui.components.OccupancyChip
import com.unsa.busunsa.ui.theme.BusUNSATheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** TalkBack lee "Aforo: …" una sola vez (el texto del Pill no se suma). Corre con Robolectric. */
@RunWith(AndroidJUnit4::class)
class OccupancyChipTest {
    @get:Rule val compose = createComposeRule()

    @Test fun cada_nivel_muestra_texto_y_descripcion() {
        var nivelActual by mutableStateOf(Occupancy.SEATS)
        compose.setContent {
            BusUNSATheme(darkTheme = false, highContrast = false, textScale = 1f) { OccupancyChip(nivelActual) }
        }
        Occupancy.entries.forEach { nivel ->
            nivelActual = nivel
            compose.waitForIdle()
            compose.onNodeWithContentDescription("Aforo: ${nivel.label.lowercase()}").assertIsDisplayed()
            // El texto visible del Pill no aparece como texto aparte para TalkBack ("…, Hay asientos").
            compose.onAllNodesWithText(nivel.label).assertCountEquals(0)
        }
    }

    @Test fun conserva_el_liveRegion_que_recibe_por_modifier() {
        compose.setContent {
            BusUNSATheme(darkTheme = false, highContrast = false, textScale = 1f) {
                OccupancyChip(Occupancy.FULL, Modifier.semantics { liveRegion = LiveRegionMode.Assertive })
            }
        }
        val nodo = compose.onNodeWithContentDescription("Aforo: lleno").fetchSemanticsNode()
        assertEquals(LiveRegionMode.Assertive, nodo.config[SemanticsProperties.LiveRegion])
    }
}
