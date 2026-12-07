package com.unsa.busunsa.ui.theme

import androidx.compose.ui.graphics.Color

// Ratios de contraste verificados: ver docs/CHECKLIST_WCAG.md (WCAG 1.4.3 y 1.4.11).
val Maroon = Color(0xFF7A0C0F)
/** 4,50:1 con texto blanco (justo en el límite AA). El color real de la ruta 2 viene del GeoJSON. */
val OrangeRoute = Color(0xFFC2570C)
val BlueUnsa = Color(0xFF0F0F9E)
val Lavender = Color(0xFFE6E6F5)
val AppBg = Color(0xFFF4F5FA)
val Ink = Color(0xFF1B1B1F)
/** Bordes decorativos (tarjetas). No necesitan 3:1 porque la tarjeta se reconoce por su contenido. */
val Outline = Color(0xFFC9CBD6)
/** Bordes de controles (switch, campo de texto): 4,5:1 sobre blanco (mínimo 3:1, WCAG 1.4.11). */
val OutlineControl = Color(0xFF767887)
/** Texto secundario en modo claro: 7,0:1 sobre blanco. */
val InkVariant = Color(0xFF545664)

val GreenBg = Color(0xFFE6F4EA)
val GreenFg = Color(0xFF1B6B3A)
val AmberBg = Color(0xFFFFF3CD)
val AmberFg = Color(0xFF8A5A00)
val RedBg = Color(0xFFFDECEC)
val RedFg = Color(0xFFB3261E)

// Versiones para MODO OSCURO de los colores de estado (sobre la superficie #1C1C21).
// Los de arriba dan menos de 3:1 sobre fondo oscuro.
val GreenFgDark = Color(0xFF7FD69A)
val AmberFgDark = Color(0xFFF2C14E)
val RedFgDark = Color(0xFFFFB4AB)
val OutlineControlDark = Color(0xFF8E909C)
