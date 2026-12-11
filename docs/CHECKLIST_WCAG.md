# Checklist WCAG 2.2 · BusUNSA (Android)

Nivel objetivo: **AA**. Cada criterio indica cómo lo cumple la app y **con qué se verificó**.
Leyenda: ✅ verificado. Los 8 criterios están verificados (resultados en la Tabla IV del artículo).

| # | Criterio WCAG | Cómo lo cumple la app | Dónde (código) | Verificado con | Estado |
|---|---|---|---|---|---|
| 1 | **1.4.1 Uso del color** (A) | El aforo se muestra con ícono + texto + color ("✓ Hay asientos", "⚠ Casi lleno", "✕ Lleno"). La ruta 2 se dibuja con línea punteada y la 1 sólida. El estado "EN VIVO / DEMO" lleva texto. | `Components.kt` (`OccupancyChip`), `MapaOsm.kt`, `RoutesScreen.kt` (`RouteLine`) | Test de UI `OccupancyChipTest` (Robolectric) + simulador de espacio de color de Android (deuteranomalía, protanomalía y monocromía) | ✅ |
| 2 | **1.4.3 Contraste mínimo** (AA) | Texto ≥ 4,5:1 en modo claro, oscuro y alto contraste. Se corrigieron 6 combinaciones que fallaban (ver tabla abajo). | `ui/theme/Color.kt`, `Theme.kt` (`ColoresEstado`) | Script de cálculo WCAG (fórmula de luminancia relativa) + Accessibility Scanner (contraste del botón "Anterior" de Ayuda corregido de 2,37:1; sin advertencias de contraste en la ronda final) | ✅ |
| 3 | **1.4.4 Cambio de tamaño del texto** (AA) | 5 tamaños (85 %–200 %) que se **multiplican** por el tamaño de fuente del sistema. | `Theme.kt` (`Density(..., fontScale * textScale)`), `AccessibilityScreen.kt` | Emulador: Accesibilidad → "Máximo (200 %)". 1ª ronda: 7 de 10 pantallas sin cortes; tras corregir 3 fallas, 10 de 10 (CP07) | ✅ |
| 4 | **1.4.10 Reflow** (AA) | Sin alturas fijas: pantallas con scroll, panel del mapa con scroll y máximo 55 % de alto, filas que saltan de línea (`FlowRow`). | `MapScreen.kt`, `LoginScreen.kt`, `AlertDetailScreen.kt` | Emulador a 200 % en vertical y horizontal: 10 de 10 pantallas sin cortes ni superposiciones (CP07) | ✅ |
| 5 | **1.4.11 Contraste de elementos no textuales** (AA) | Bordes de switches y campos ≥ 3:1; líneas de ruta con borde (negro, o blanco en modo oscuro) en alto contraste. | `Theme.kt` (`outline`), `MapaOsm.kt` | Script de contraste (filas "Outline") + revisión visual | ✅ |
| 6 | **1.3.4 Orientación** (AA) | No se bloquea la orientación. En horizontal el mapa y el panel quedan lado a lado. | `AndroidManifest.xml` (sin `screenOrientation`), `MapScreen.kt` | Emulador rotado (`user_rotation 1`) | ✅ |
| 7 | **2.5.8 Tamaño del objetivo (mínimo)** (AA) | Todo lo tocable mide ≥ 48 × 48 dp (pauta de Android, más exigente que los 24 px de 2.5.8). Las filas con switch se tocan completas. | `ProfileScreen.kt` (`SwitchRow`), `MapScreen.kt`, `HelpScreen.kt`, `RouteDetailScreen.kt` | Accessibility Scanner ("Touch target"): 0 advertencias de tamaño táctil en las 10 pantallas (CP08) | ✅ |
| 8 | **4.1.3 Mensajes de estado** (AA) | Íconos con `contentDescription` (o `null` si son decorativos); switches con rol `Switch`; tamaños con rol `RadioButton`; encabezados con `heading()`. El ETA y el aforo usan `liveRegion` (Polite, o Assertive si el bus llega o va lleno). El error del login usa `error()` + liveRegion. Además vibración con patrón distinto por evento y aviso por voz. | `MapScreen.kt` (`BusArrivalCard`), `BusDetailScreen.kt`, `LoginScreen.kt`, `ui/avisos/` | Tests `DecisorAvisosTest` (no se repite el anuncio si no cambió nada) + TalkBack: 6 de 6 tareas en la 2ª ronda (CP06) | ✅ |

### Cómo repetir las verificaciones
- **Tests:** `./gradlew test` (incluye `OccupancyChipTest`, `DecisorAvisosTest`, `EstadoBusTest`, `SentidoUiTest`, `LectorGeoJsonTest`).
- **TalkBack:** Ajustes del celular → Accesibilidad → TalkBack. En el Mapa, usar la vista **Lista** (el mapa de OSM es una sola vista para TalkBack; la lista es la alternativa accesible). Esperar a que cambie el minuto: debe leerse "Llega en N min" sin tener que tocar.
- **Accessibility Scanner** (app gratuita de Google): abrir cada pantalla y pulsar el botón del Scanner.
- **Texto grande:** Perfil → Accesibilidad → "Máximo (200 %)"; probar también con la letra grande del sistema.

## Tabla de contraste (después de las correcciones)
Fórmula WCAG 2.2 (luminancia relativa). Mínimo 4,5:1 para texto y 3:1 para bordes, íconos y líneas.

| Modo | Elemento | Colores | Ratio | Mínimo | Resultado |
|---|---|---|---|---|---|
| Claro | Texto principal (Ink) sobre superficie | `#1B1B1F` / `#FFFFFF` | 17.17:1 | 4.5:1 | Cumple |
| Claro | Texto principal (Ink) sobre fondo AppBg | `#1B1B1F` / `#F4F5FA` | 15.77:1 | 4.5:1 | Cumple |
| Claro | onSurfaceVariant sobre superficie | `#545664` / `#FFFFFF` | 7.26:1 | 4.5:1 | Cumple |
| Claro | onSurfaceVariant sobre fondo AppBg | `#545664` / `#F4F5FA` | 6.67:1 | 4.5:1 | Cumple |
| Claro | Primary (BlueUnsa) sobre superficie | `#0F0F9E` / `#FFFFFF` | 13.27:1 | 4.5:1 | Cumple |
| Claro | Primary sobre primaryContainer (Lavender) | `#0F0F9E` / `#E6E6F5` | 10.74:1 | 4.5:1 | Cumple |
| Claro | Blanco sobre Primary (botones) | `#FFFFFF` / `#0F0F9E` | 13.27:1 | 4.5:1 | Cumple |
| Claro | Blanco sobre Maroon (ruta 1, cabeceras) | `#FFFFFF` / `#7A0C0F` | 11.13:1 | 4.5:1 | Cumple |
| Claro | Blanco 85 % sobre Maroon (lema) | `#EBDBDB` / `#7A0C0F` | 8.31:1 | 4.5:1 | Cumple |
| Claro | Blanco sobre OrangeRoute (número ruta 2) | `#FFFFFF` / `#C2570C` | 4.50:1 | 4.5:1 | Cumple |
| Claro | OrangeRoute sobre blanco (borde chip / línea) | `#C2570C` / `#FFFFFF` | 4.50:1 | 3.0:1 | Cumple |
| Claro | Maroon sobre blanco (línea ruta 1) | `#7A0C0F` / `#FFFFFF` | 11.13:1 | 3.0:1 | Cumple |
| Claro | GreenFg sobre GreenBg (Hay asientos) | `#1B6B3A` / `#E6F4EA` | 5.76:1 | 4.5:1 | Cumple |
| Claro | AmberFg sobre AmberBg (Casi lleno) | `#8A5A00` / `#FFF3CD` | 5.35:1 | 4.5:1 | Cumple |
| Claro | RedFg sobre RedBg (Lleno / error) | `#B3261E` / `#FDECEC` | 5.72:1 | 4.5:1 | Cumple |
| Claro | GreenFg sobre superficie (EN VIVO) | `#1B6B3A` / `#FFFFFF` | 6.54:1 | 4.5:1 | Cumple |
| Claro | AmberFg sobre superficie (DEMO) | `#8A5A00` / `#FFFFFF` | 5.93:1 | 4.5:1 | Cumple |
| Claro | RedFg sobre superficie (Cerrar sesión) | `#B3261E` / `#FFFFFF` | 6.54:1 | 4.5:1 | Cumple |
| Claro | Blanco sobre RedFg (botón del diálogo) | `#FFFFFF` / `#B3261E` | 6.54:1 | 4.5:1 | Cumple |
| Claro | Outline (switch, campo de texto) sobre superficie | `#767887` / `#FFFFFF` | 4.37:1 | 3.0:1 | Cumple |
| Oscuro | Texto principal sobre superficie | `#EDEDF2` / `#1C1C21` | 14.54:1 | 4.5:1 | Cumple |
| Oscuro | Texto principal sobre fondo | `#EDEDF2` / `#121214` | 16.03:1 | 4.5:1 | Cumple |
| Oscuro | onSurfaceVariant sobre superficie | `#B8B9C4` / `#1C1C21` | 8.71:1 | 4.5:1 | Cumple |
| Oscuro | Primary sobre superficie | `#A5A8FF` / `#1C1C21` | 7.79:1 | 4.5:1 | Cumple |
| Oscuro | onPrimary sobre Primary (botones) | `#0B0B6B` / `#A5A8FF` | 7.57:1 | 4.5:1 | Cumple |
| Oscuro | Primary sobre primaryContainer | `#A5A8FF` / `#2A2A5A` | 6.11:1 | 4.5:1 | Cumple |
| Oscuro | onPrimaryContainer sobre primaryContainer | `#E3E3FF` / `#2A2A5A` | 10.59:1 | 4.5:1 | Cumple |
| Oscuro | Texto de tarjetas azules (Perfil, Ayuda) sobre Primary | `#0B0B6B` / `#A5A8FF` | 7.57:1 | 4.5:1 | Cumple |
| Oscuro | Verde de estado (EN VIVO) sobre superficie | `#7FD69A` / `#1C1C21` | 9.69:1 | 4.5:1 | Cumple |
| Oscuro | Ámbar de estado (DEMO) sobre superficie | `#F2C14E` / `#1C1C21` | 10.11:1 | 4.5:1 | Cumple |
| Oscuro | Rojo (Cerrar sesión) sobre superficie | `#FFB4AB` / `#1C1C21` | 10.00:1 | 4.5:1 | Cumple |
| Oscuro | Outline (switch, campo de texto) sobre superficie | `#8E909C` / `#1C1C21` | 5.35:1 | 3.0:1 | Cumple |
| Alto contraste claro | Texto secundario = Ink sobre superficie | `#1B1B1F` / `#FFFFFF` | 17.17:1 | 4.5:1 | Cumple |
| Alto contraste claro | Outline negro sobre superficie | `#000000` / `#FFFFFF` | 21.00:1 | 3.0:1 | Cumple |
| Alto contraste oscuro | Texto secundario = #EDEDF2 sobre superficie | `#EDEDF2` / `#1C1C21` | 14.54:1 | 4.5:1 | Cumple |
| Alto contraste oscuro | Outline blanco sobre superficie | `#FFFFFF` / `#1C1C21` | 16.97:1 | 3.0:1 | Cumple |

### Combinaciones que fallaban antes y cómo se corrigieron
| Modo | Elemento | Antes | Después | Cambio |
|---|---|---|---|---|
| Claro | Borde de switch y campo de texto | `#C9CBD6` 1,62:1 | `#767887` 4,37:1 | `outline` = `OutlineControl` (el gris claro pasó a `outlineVariant`, solo divisores) |
| Oscuro | Texto blanco sobre tarjeta azul (Perfil, Ayuda) | 2,18:1 | 7,57:1 | se usa `onPrimary` en vez de blanco fijo |
| Oscuro | "EN VIVO" verde | `#1B6B3A` 2,59:1 | `#7FD69A` 9,69:1 | `ColoresEstado.verde` cambia con el tema |
| Oscuro | "DEMO" ámbar | `#8A5A00` 2,86:1 | `#F2C14E` 10,11:1 | `ColoresEstado.ambar` |
| Oscuro | "Cerrar sesión" rojo | `#B3261E` 2,60:1 | `#FFB4AB` 10,00:1 | `ColoresEstado.rojo` |
| Oscuro | Borde de switch y campo de texto | `#45464F` 1,81:1 | `#8E909C` 5,35:1 | `outline` = `OutlineControlDark` |

> Nota: el naranja de la ruta 2 (`#C2570C`, viene del GeoJSON) da 4,50:1 con texto blanco: cumple justo en el límite. Si se cambia el color en el GeoJSON, volver a medirlo.
