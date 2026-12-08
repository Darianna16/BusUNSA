package com.unsa.busunsa.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.unsa.busunsa.ui.components.AppBottomBar
import com.unsa.busunsa.ui.theme.BusUNSATheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** WCAG 4.1.2: TalkBack lee el conteo de avisos sin leer en la propia pestaña Avisos. Corre con Robolectric. */
@RunWith(AndroidJUnit4::class)
class BottomBarAvisosTest {
    @get:Rule val compose = createComposeRule()

    private fun estado(texto: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, texto)
    private val sinEstado = SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription)

    @Test fun la_pestana_avisos_incluye_el_conteo_sin_leer() {
        var sinLeer by mutableIntStateOf(2)
        compose.setContent {
            BusUNSATheme(darkTheme = false, highContrast = false, textScale = 1f) {
                AppBottomBar(selected = 0, alertBadge = sinLeer) {}
            }
        }
        // Nodo fusionado de la pestaña (lo que enfoca TalkBack): "Avisos" + "2 sin leer".
        compose.onNodeWithText("Avisos").assert(hasText("Avisos") and estado("2 sin leer"))

        sinLeer = 1
        compose.waitForIdle()
        compose.onNodeWithText("Avisos").assert(estado("1 sin leer"))

        sinLeer = 0
        compose.waitForIdle()
        compose.onNodeWithText("Avisos").assert(sinEstado)
        // Las otras pestañas nunca llevan conteo.
        compose.onNodeWithText("Mapa").assert(sinEstado)
    }
}
