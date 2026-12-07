package com.unsa.busunsa.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.unsa.busunsa.data.Occupancy
import com.unsa.busunsa.ui.components.OccupancyChip
import com.unsa.busunsa.ui.theme.BusUNSATheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** WCAG 1.4.1: el aforo se ve como TEXTO (no solo color) y TalkBack lee "Aforo: …". Corre con Robolectric. */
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
            compose.onNodeWithText(nivel.label, useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithContentDescription("Aforo: ${nivel.label.lowercase()}").assertIsDisplayed()
        }
    }
}
