# BusUNSA · Android (Jetpack Compose)

Versión Android del mockup de Figma "BusUNSA · Mockup de pantallas".
Incluye las pantallas 01–14 (el panel/perfil del conductor NO está incluido).

## Cómo abrirlo
1. Android Studio (Koala o más reciente) → **File > Open** → selecciona la carpeta `BusUNSA`.
2. Espera el *Gradle Sync* (descarga Gradle 8.7 y dependencias; requiere internet).
3. Si pide JDK: usa el JDK 17 que trae Android Studio (Settings > Build > Gradle > Gradle JDK).
4. Ejecuta en un emulador o celular (minSdk 26 / Android 8.0).

Login de prueba: cualquier correo que termine en `@unsa.edu.pe` (ej. `2023123@unsa.edu.pe`).

## Pantallas → archivos
| Figma | Archivo |
|---|---|
| 01 Splash | `ui/screens/SplashScreen.kt` |
| 02-03 Inicio de sesión (+error) | `ui/screens/LoginScreen.kt` |
| 04 Mapa en vivo / 05 Vista en lista | `ui/screens/MapScreen.kt` |
| 06 Detalle del bus | `ui/screens/BusDetailScreen.kt` |
| 07 Rutas | `ui/screens/RoutesScreen.kt` |
| 08 Detalle de ruta | `ui/screens/RouteDetailScreen.kt` |
| 09 Avisos | `ui/screens/AlertsScreen.kt` |
| 10 Detalle del aviso | `ui/screens/AlertDetailScreen.kt` |
| 11-12 Perfil + cerrar sesión | `ui/screens/ProfileScreen.kt` |
| 13 Accesibilidad | `ui/screens/AccessibilityScreen.kt` |
| 14 Ayuda | `ui/screens/HelpScreen.kt` |

## Otras piezas
- `ui/navigation/AppNav.kt`: rutas y barra inferior (Mapa, Rutas, Avisos, Perfil).
- `ui/AppViewModel.kt`: une todo. Expone `estadoBuses` (un `StateFlow`) con los buses ya calculados
  (ETA, aforo, "Sin señal", "Ya pasó", paraderos por recorrer) y se refresca cada 5 segundos.
- `ui/estado/`: cálculo del estado de cada bus usando el dominio (`Bus`, `Ruta`, `Aforo`, `FiltroUbicacion`)
  sin modificarlo, y el mapeo explícito entre los dos `Sentido` (`SentidoUi.kt`).
- `ui/rutas/`: lectura de los GeoJSON de `assets/rutas/` y proyección sobre el trazado.
- `ui/mapa/MapaOsm.kt`: mapa de OpenStreetMap (osmdroid).
- `ui/ajustes/AjustesGuardados.kt`: ajustes persistentes con DataStore.
- `ui/avisos/`: cuándo avisar (`DecisorAvisos`), vibración por patrones y voz (TextToSpeech).
- `ui/components/Components.kt`: tarjetas, chips de aforo, botones, banners, logo.
- `ui/theme/`: colores y tema claro / oscuro / alto contraste.
- `data/MockData.kt`: solo los avisos de ejemplo (los buses vienen del repositorio).

## Datos y rutas
- Formato de datos compartido (simulador ↔ Firebase ↔ app): [docs/CONTRATO_JSON.md](docs/CONTRATO_JSON.md)
- Rutas (GeoJSON, una por ruta y sentido): `rutas/` para el simulador en Python, y una copia en `app/src/main/assets/rutas/` para la app.
- Acceso a datos: `data/repo/BusRepository.kt`. La app usa **Firebase** por defecto y `MockBusRepository`
  como plan B (sin internet o para la demo).
- Para ver buses reales, correr el simulador: ver [simulador/README.md](simulador/README.md).
- **Modo demostración:** Ayuda → Avanzado → "Modo demostración" usa los datos simulados sin Firebase.
  También se puede dejar activado por defecto con `USAR_DATOS_SIMULADOS = true` en `app/build.gradle.kts`.

## Mapa: OpenStreetMap con osmdroid
- Librería `org.osmdroid:osmdroid-android` (gratuita, **no necesita API key** ni cuenta de Google).
- Los mosaicos (tiles) se descargan de OpenStreetMap y se guardan en la caché de la app. Por las reglas de
  uso de OSM se envía el nombre del paquete como *User-Agent* (`MainActivity.configurarOsmdroid()`) y se
  muestra el crédito "© OpenStreetMap contributors" en el mapa.
- Se dibujan: la línea de cada ruta (la 2 punteada), los paraderos, tu paradero favorito (★) y los buses,
  que se mueven cada 5 s. En modo oscuro se invierten los colores del mapa.
- El mapa es una sola vista para TalkBack: la **vista Lista** es la alternativa accesible con la misma información.

## Ajustes guardados (DataStore)
Ruta y paraderos favoritos, abrir en mi paradero, tamaño de texto, alto contraste, modo oscuro, vibración,
voz y modo demostración se guardan con **Jetpack DataStore (Preferences)** en `ui/ajustes/AjustesGuardados.kt`.
Persisten al cerrar la app. Cada ajuste se declara en `AppViewModel` con `by ajustes.guardado(...)`.

## Accesibilidad
Checklist completo con los 8 criterios WCAG, la tabla de contraste y cómo se verificó cada uno:
[docs/CHECKLIST_WCAG.md](docs/CHECKLIST_WCAG.md).

Resumen: tamaño de texto hasta 200 % (multiplica el del sistema), alto contraste, modo oscuro, objetivos
táctiles de 48 dp, aforo con ícono + texto, anuncios de TalkBack (`liveRegion`) cuando cambia el ETA o el aforo,
vibración con un patrón distinto por evento y aviso por voz. Funciona en vertical y horizontal.

## Pruebas
```bash
./gradlew test            # pruebas unitarias (dominio + capa ui), sin emulador
./gradlew assembleDebug   # genera el APK
```
- `domain/DominioTest`: lista doble, filtro de 50 m, ETA, aforo (Persona A).
- `ui/SentidoUiTest`: mapeo `HACIA_UNSA/DESDE_UNSA` → `IDA`.
- `ui/EstadoBusTest`: "Sin señal" (> 60 s o lecturas imprecisas), "Ya pasó", ETA y paraderos por recorrer.
- `ui/DecisorAvisosTest`: cuándo vibrar/hablar y que TalkBack no repita un anuncio sin cambios.
- `ui/OccupancyChipTest`: el chip de aforo muestra el texto y tiene `contentDescription` (Compose + Robolectric).
- `ui/LectorGeoJsonTest`: los 4 GeoJSON se leen bien (Robolectric).

Las pruebas que usan Android (Compose, assets) corren con **Robolectric** en la PC; por eso solo se ejecutan en
la variante *debug*. Las pruebas manuales de accesibilidad (TalkBack, Accessibility Scanner, texto al 200 %)
están descritas en el checklist.

## Pendiente / siguientes pasos
- Notificaciones push cuando la app está cerrada.
- Mover los textos a `strings.xml` si se quiere soporte de varios idiomas.
