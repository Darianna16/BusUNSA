package com.unsa.busunsa.ui.mapa

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.unsa.busunsa.ui.estado.BusEstadoUi
import com.unsa.busunsa.ui.estado.EstadoLlegada
import com.unsa.busunsa.ui.rutas.ParaderoGeo
import com.unsa.busunsa.ui.rutas.RutaGeo
import com.unsa.busunsa.ui.rutas.lineaPunteada
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.TilesOverlay

/**
 * Botones de la pantalla (Acercar, Alejar, Mi ubicación) -> MapView.
 * Se crea con remember { ControlMapa() } en la pantalla y se pasa a [MapaOsm].
 */
@Stable
class ControlMapa {
    internal var mapView: MapView? = null

    fun acercar() { mapView?.controller?.zoomIn() }
    fun alejar() { mapView?.controller?.zoomOut() }
    fun centrarEn(lat: Double, lng: Double) {
        mapView?.controller?.animateTo(GeoPoint(lat, lng), 16.0, 600L)
    }
}

/**
 * Mapa de OpenStreetMap (osmdroid) dentro de Compose.
 *
 * @param rutas rutas a dibujar (Polyline con el color del GeoJSON). La primera es la favorita.
 * @param paraderoFavorito se dibuja con un marcador distinto (estrella).
 * @param altoContraste línea de la ruta más gruesa y con borde oscuro.
 */
@Composable
fun MapaOsm(
    rutas: List<RutaGeo>,
    buses: List<BusEstadoUi>,
    paraderoFavorito: ParaderoGeo?,
    altoContraste: Boolean,
    modoOscuro: Boolean,
    control: ControlMapa,
    onBusClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val capas = remember { CapasMapa(context) }
    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            // Usamos nuestros propios botones de zoom (más grandes y con etiqueta para TalkBack).
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            isTilesScaledToDpi = true
            minZoomLevel = 11.0
            maxZoomLevel = 19.0
            val inicio = paraderoFavorito?.let { GeoPoint(it.lat, it.lng) }
                ?: rutas.firstOrNull()?.trazado?.puntos?.firstOrNull()?.let { GeoPoint(it.first, it.second) }
                ?: GeoPoint(-16.4040, -71.5340) // UNSA, Arequipa
            controller.setZoom(15.0)
            controller.setCenter(inicio)
        }
    }

    // Ciclo de vida: osmdroid necesita onResume / onPause, y onDetach al salir de la pantalla.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, mapView) {
        control.mapView = mapView
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (control.mapView === mapView) control.mapView = null
            mapView.onDetach()
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { mv ->
            mv.overlayManager.tilesOverlay.setColorFilter(if (modoOscuro) TilesOverlay.INVERT_COLORS else null)
            capas.dibujarRutas(mv, rutas, paraderoFavorito, altoContraste, modoOscuro)
            capas.actualizarBuses(mv, buses, onBusClick)
            // TalkBack ve el MapView como UNA sola vista: le damos un resumen hablado.
            mv.contentDescription = resumenAccesible(buses, paraderoFavorito)
            mv.invalidate()
        }
    )
}

/** Texto que lee TalkBack al enfocar el mapa. */
fun resumenAccesible(buses: List<BusEstadoUi>, paraderoFavorito: ParaderoGeo?): String = buildString {
    append("Mapa de OpenStreetMap. ")
    if (paraderoFavorito != null) append("Tu paradero: ${paraderoFavorito.nombre}. ")
    if (buses.isEmpty()) append("No hay buses en servicio. ")
    buses.forEach { append(it.descripcionAccesible).append(". ") }
    append("Para más detalle usa la vista Lista.")
}

/** Guarda las capas (overlays) para no recrearlas en cada lectura: el bus solo cambia de posición. */
private class CapasMapa(private val context: Context) {
    private val densidad = context.resources.displayMetrics.density
    private var claveRutas: Any? = null
    private val capasRutas = mutableListOf<Overlay>()
    private val marcadoresBus = mutableMapOf<String, Marker>()
    private var copyright: CopyrightOverlay? = null

    fun dibujarRutas(mv: MapView, rutas: List<RutaGeo>, favorito: ParaderoGeo?, altoContraste: Boolean, modoOscuro: Boolean) {
        val clave = listOf(rutas.map { it.rutaId to it.sentido }, favorito, altoContraste, modoOscuro)
        if (clave == claveRutas) return
        claveRutas = clave
        mv.overlays.removeAll(capasRutas)
        capasRutas.clear()

        // Se dibujan de atrás hacia adelante: la favorita (la primera) queda encima.
        rutas.asReversed().forEachIndexed { i, ruta ->
            val esFavorita = i == rutas.lastIndex
            val puntos = ruta.trazado.puntos.map { GeoPoint(it.first, it.second) }
            val ancho = (if (esFavorita) 6f else 4f) * (if (altoContraste) 1.8f else 1f) * densidad
            if (altoContraste) {
                // Borde debajo de la línea (negro, o blanco sobre el mapa oscuro) para que resalte.
                val borde = if (modoOscuro) 0xFFFFFFFF.toInt() else 0xFF000000.toInt()
                capasRutas += linea(mv, puntos, borde, ancho + 4 * densidad, null)
            }
            val guiones = if (lineaPunteada(ruta.rutaId)) DashPathEffect(floatArrayOf(4 * ancho, 2 * ancho), 0f) else null
            capasRutas += linea(mv, puntos, ruta.colorArgb.toInt(), ancho, guiones).apply {
                title = "Ruta ${ruta.rutaId} ${ruta.nombre}"
            }
            if (esFavorita) {
                ruta.paraderos.filter { it != favorito }.forEach { p ->
                    capasRutas += Marker(mv).apply {
                        position = GeoPoint(p.lat, p.lng)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = circulo(if (altoContraste) 18f else 14f, 0xFFFFFFFF.toInt(), ruta.colorArgb.toInt(), null)
                        title = "Paradero ${p.orden}: ${p.nombre}"
                        snippet = "Ruta ${ruta.rutaId} · ${ruta.nombre}"
                    }
                }
            }
        }
        if (favorito != null) {
            capasRutas += Marker(mv).apply {
                position = GeoPoint(favorito.lat, favorito.lng)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = circulo(32f, 0xFF0F0F9E.toInt(), 0xFFFFFFFF.toInt(), "★")
                title = "Tu paradero: ${favorito.nombre}"
            }
        }
        // Rutas debajo de los buses: se insertan al inicio de la lista de capas.
        mv.overlays.addAll(0, capasRutas)
        if (copyright == null) {
            copyright = CopyrightOverlay(context).also { mv.overlays.add(it) } // "© OpenStreetMap contributors"
        }
        // El crédito debe leerse también sobre el mapa oscuro.
        copyright?.setTextColor(if (modoOscuro) 0xFFFFFFFF.toInt() else 0xFF000000.toInt())
    }

    fun actualizarBuses(mv: MapView, buses: List<BusEstadoUi>, onBusClick: (String) -> Unit) {
        val vigentes = buses.filter { it.lat != null && it.lng != null }
        // Quitar los buses que ya no están en servicio.
        (marcadoresBus.keys - vigentes.map { it.busId }.toSet()).forEach { id ->
            mv.overlays.remove(marcadoresBus.remove(id))
        }
        vigentes.forEach { bus ->
            val marcador = marcadoresBus.getOrPut(bus.busId) {
                Marker(mv).apply {
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    setOnMarkerClickListener { _, _ -> onBusClick(bus.busId); true }
                    mv.overlays.add(this)
                }
            }
            marcador.position = GeoPoint(bus.lat!!, bus.lng!!)  // se mueve con cada lectura nueva
            val sinSenal = bus.estado == EstadoLlegada.SIN_SENAL
            marcador.icon = circulo(
                36f, if (sinSenal) 0xFF6B6B78.toInt() else bus.colorArgb.toInt(), 0xFFFFFFFF.toInt(), "${bus.rutaId}"
            )
            marcador.title = bus.descripcionAccesible
            marcador.snippet = "${bus.codigo} · ${bus.aforoPct} % de aforo"
        }
    }

    private fun linea(mv: MapView, puntos: List<GeoPoint>, color: Int, ancho: Float, guiones: DashPathEffect?) =
        Polyline(mv).apply {
            setPoints(puntos)
            infoWindow = null
            outlinePaint.color = color
            outlinePaint.strokeWidth = ancho
            outlinePaint.strokeCap = Paint.Cap.ROUND
            outlinePaint.strokeJoin = Paint.Join.ROUND
            outlinePaint.pathEffect = guiones
        }

    /** Círculo con borde y (opcional) un texto al centro, para marcadores. */
    private fun circulo(diametroDp: Float, relleno: Int, borde: Int, texto: String?): Drawable {
        val px = (diametroDp * densidad).toInt()
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val r = px / 2f
        val grosor = maxOf(2f, px * 0.12f)
        val pincel = Paint(Paint.ANTI_ALIAS_FLAG)
        pincel.color = borde; c.drawCircle(r, r, r, pincel)
        pincel.color = relleno; c.drawCircle(r, r, r - grosor, pincel)
        if (texto != null) {
            pincel.color = borde
            pincel.textAlign = Paint.Align.CENTER
            pincel.typeface = Typeface.DEFAULT_BOLD
            pincel.textSize = px * 0.5f
            c.drawText(texto, r, r - (pincel.descent() + pincel.ascent()) / 2, pincel)
        }
        return BitmapDrawable(context.resources, bmp)
    }
}
