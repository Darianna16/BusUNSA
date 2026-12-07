package com.unsa.busunsa.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

@Composable
fun BusUNSATheme(
    darkTheme: Boolean,
    highContrast: Boolean,
    textScale: Float,
    content: @Composable () -> Unit
) {
    val scheme = if (darkTheme) {
        val texto = Color(0xFFEDEDF2)
        darkColorScheme(
            primary = Color(0xFFA5A8FF), onPrimary = Color(0xFF0B0B6B),
            background = if (highContrast) Color.Black else Color(0xFF121214),
            surface = Color(0xFF1C1C21),
            onBackground = texto, onSurface = texto,
            // Alto contraste: el texto secundario pasa a ser igual de fuerte que el principal.
            onSurfaceVariant = if (highContrast) texto else Color(0xFFB8B9C4),
            outline = if (highContrast) Color.White else OutlineControlDark,
            outlineVariant = if (highContrast) Color.White else Color(0xFF45464F),
            primaryContainer = Color(0xFF2A2A5A), onPrimaryContainer = Color(0xFFE3E3FF),
            error = RedFgDark
        )
    } else {
        lightColorScheme(
            primary = BlueUnsa, onPrimary = Color.White,
            background = AppBg, surface = Color.White,
            onBackground = Ink, onSurface = Ink,
            onSurfaceVariant = if (highContrast) Ink else InkVariant,
            outline = if (highContrast) Color.Black else OutlineControl,
            outlineVariant = if (highContrast) Color.Black else Outline,
            primaryContainer = Lavender, onPrimaryContainer = BlueUnsa,
            error = RedFg
        )
    }
    // RNF02: el tamaño elegido en la app se MULTIPLICA por el del sistema (Ajustes > Pantalla > Tamaño
    // de fuente). Así, quien ya tiene la letra grande en el celular no la pierde al abrir la app.
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * textScale)) {
        MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
    }
}

/** true si el tema actual es oscuro (se deduce de la superficie). */
@Composable
@ReadOnlyComposable
fun esTemaOscuro(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f

/** Colores de estado para TEXTO o ÍCONOS sobre la superficie, con contraste ≥ 4,5:1 en ambos modos. */
object ColoresEstado {
    val verde: Color @Composable @ReadOnlyComposable get() = if (esTemaOscuro()) GreenFgDark else GreenFg
    val ambar: Color @Composable @ReadOnlyComposable get() = if (esTemaOscuro()) AmberFgDark else AmberFg
    val rojo: Color @Composable @ReadOnlyComposable get() = if (esTemaOscuro()) RedFgDark else RedFg
}
