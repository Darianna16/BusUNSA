package com.unsa.busunsa.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.unsa.busunsa.BuildConfig
import com.unsa.busunsa.data.repo.BusPosicion
import com.unsa.busunsa.data.repo.BusRepository
import com.unsa.busunsa.data.repo.FirebaseBusRepository
import com.unsa.busunsa.data.repo.MockBusRepository
import com.unsa.busunsa.data.repo.Sentido
import com.unsa.busunsa.ui.avisos.Aviso
import com.unsa.busunsa.ui.avisos.DecisorAvisos
import com.unsa.busunsa.ui.avisos.ResumenAviso
import com.unsa.busunsa.ui.avisos.Vibrador
import com.unsa.busunsa.ui.avisos.Voz
import com.unsa.busunsa.ui.ajustes.AjustesGuardados
import com.unsa.busunsa.ui.ajustes.Claves
import com.unsa.busunsa.ui.estado.BusEstadoUi
import com.unsa.busunsa.ui.estado.EstadoLlegada
import com.unsa.busunsa.ui.estado.Favoritos
import com.unsa.busunsa.ui.estado.SeguimientoBuses
import com.unsa.busunsa.ui.estado.SentidoUi
import com.unsa.busunsa.ui.rutas.LectorGeoJson
import com.unsa.busunsa.ui.rutas.RutaGeo
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

/** Lo que la pantalla del mapa / lista necesita saber de los buses. */
data class EstadoBusesUi(
    val cargando: Boolean = true,
    val error: String? = null,
    val buses: List<BusEstadoUi> = emptyList(),
    val datosSimulados: Boolean = false
)

/** Resultado de leer el repositorio (datos crudos, sin calcular). */
private sealed interface Lecturas {
    data object Cargando : Lecturas
    data class Ok(val buses: List<BusPosicion>) : Lecturas
    data class Error(val mensaje: String) : Lecturas
}

/**
 * Estado global de la app (sesión, ajustes, avisos leídos, favoritos) y estado de los buses.
 *
 * @param repositorio fuente normal: Firebase (datos del simulador en Python).
 * @param repositorioPlanB fuente sin internet: [MockBusRepository].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(
    app: Application,
    private val repositorio: BusRepository,
    private val repositorioPlanB: BusRepository
) : AndroidViewModel(app) {

    /** Ajustes guardados con DataStore (RF06): siguen igual al reabrir la app. */
    private val ajustes = AjustesGuardados(app, viewModelScope)

    // Sesión
    var userEmail by mutableStateOf("")
    val userName = "Ana María Torres"
    val userCareer = "Ingeniería de Sistemas"

    // Ruta / paraderos favoritos (uno por sentido: los nombres cambian entre ida y regreso)
    var favoriteRouteId by ajustes.guardado(Claves.RUTA_FAVORITA, Favoritos().rutaId)
    var favoriteStopHacia by ajustes.guardado(Claves.PARADERO_HACIA, Favoritos().paraderoHacia)
    var favoriteStopDesde by ajustes.guardado(Claves.PARADERO_DESDE, Favoritos().paraderoDesde)
    var openAtStop by ajustes.guardado(Claves.ABRIR_EN_PARADERO, true)

    // Mapa
    var liveUpdates by mutableStateOf(true)

    /** Plan B: true = MockBusRepository (sin internet). Por defecto viene de BuildConfig. */
    var usarDatosSimulados by ajustes.guardado(Claves.DATOS_SIMULADOS, BuildConfig.USAR_DATOS_SIMULADOS)

    // Accesibilidad
    var textScale by ajustes.guardado(Claves.TAMANIO_TEXTO, 1f)
    var highContrast by ajustes.guardado(Claves.ALTO_CONTRASTE, false)
    var darkMode by ajustes.guardado(Claves.MODO_OSCURO, false)
    var vibration by ajustes.guardado(Claves.VIBRACION, true)
    var voice by ajustes.guardado(Claves.VOZ, false)

    // Avisos
    val readAlerts = mutableStateListOf<Int>()

    init {
        ajustes.cargar()
    }

    // ---------- Avisos: vibración y voz (RF09) ----------

    private val vibrador = Vibrador(app)
    private var voz: Voz? = null
    private var ultimoResumen: ResumenAviso? = null

    /** Compara con la lectura anterior y solo avisa si algo importante CAMBIÓ (ver DecisorAvisos). */
    private fun procesarAvisos(estado: EstadoBusesUi) {
        if (estado.cargando || estado.error != null) return
        val bus = estado.buses.firstOrNull { it.rutaId == favoriteRouteId }
        val actual = bus?.let { ResumenAviso.de(it) }
        val avisos = DecisorAvisos.decidir(ultimoResumen, actual)
        ultimoResumen = actual
        if (bus == null || avisos.isEmpty()) return

        // Una sola vibración (la más importante) para que los patrones no se mezclen.
        if (vibration) {
            listOf(Aviso.LLENO, Aviso.BUS_CERCA, Aviso.CASI_LLENO).firstOrNull { it in avisos }
                ?.let { vibrador.vibrar(it) }
        }
        if (voice) {
            val frase = avisos.mapNotNull { DecisorAvisos.fraseVoz(it, bus) }.joinToString(" ")
            if (frase.isNotBlank()) (voz ?: Voz(getApplication()).also { voz = it }).decir(frase)
        }
    }

    override fun onCleared() {
        voz?.liberar() // libera el motor de TextToSpeech
        voz = null
        super.onCleared()
    }

    /** Las 4 rutas (2 rutas × 2 sentidos) leídas de los archivos .geojson de assets/rutas/. */
    val rutas: List<RutaGeo> by lazy { LectorGeoJson.cargarTodas(getApplication()) }

    fun ruta(rutaId: Int, sentido: Sentido): RutaGeo? =
        rutas.firstOrNull { it.rutaId == rutaId && it.sentido == sentido }

    val favoritos: Favoritos
        get() = Favoritos(favoriteRouteId, favoriteStopHacia, favoriteStopDesde)

    /** Estrella en el detalle de ruta: guarda la ruta y el paradero del sentido elegido. */
    fun elegirParaderoFavorito(rutaId: Int, sentido: Sentido, paradero: String) {
        favoriteRouteId = rutaId
        when (sentido) {
            Sentido.HACIA_UNSA -> favoriteStopHacia = paradero
            Sentido.DESDE_UNSA -> favoriteStopDesde = paradero
        }
    }

    // ---------- Buses en vivo ----------

    private val seguimiento = SeguimientoBuses()
    private var ultimaTanda: List<BusPosicion>? = null

    private fun lecturas(): Flow<Lecturas> =
        snapshotFlow { usarDatosSimulados to liveUpdates }.flatMapLatest { (simulados, enVivo) ->
            if (!enVivo) emptyFlow() // pausado: se queda con la última tanda
            else (if (simulados) repositorioPlanB else repositorio).observarBuses()
                .map<List<BusPosicion>, Lecturas> { Lecturas.Ok(it) }
                .onStart { emit(Lecturas.Cargando) }
                .catch {
                    emit(Lecturas.Error("No se pudo conectar con el servidor de buses. " +
                        "Revisa tu conexión o activa el modo demostración en Ayuda."))
                }
        }

    /** Un "tic" cada 5 s para que "Sin señal del bus" aparezca aunque no lleguen datos nuevos. */
    private fun reloj(): Flow<Long> = snapshotFlow { liveUpdates }.flatMapLatest { enVivo ->
        if (!enVivo) flowOf(System.currentTimeMillis())
        else flow { while (true) { emit(System.currentTimeMillis()); delay(5_000) } }
    }

    val estadoBuses: StateFlow<EstadoBusesUi> =
        combine(lecturas(), reloj(), snapshotFlow { favoritos }) { lect, ahora, fav ->
            val simulados = usarDatosSimulados
            when (lect) {
                Lecturas.Cargando -> EstadoBusesUi(cargando = true, datosSimulados = simulados)
                is Lecturas.Error -> EstadoBusesUi(cargando = false, error = lect.mensaje, datosSimulados = simulados)
                is Lecturas.Ok -> {
                    if (lect.buses !== ultimaTanda) {
                        seguimiento.registrar(lect.buses, rutas)
                        ultimaTanda = lect.buses
                    }
                    EstadoBusesUi(
                        cargando = false,
                        buses = ordenar(seguimiento.estados(rutas, fav, ahora), fav.rutaId),
                        datosSimulados = simulados
                    )
                }
            }
        }.onEach { procesarAvisos(it) }
            // Eagerly: los avisos siguen aunque estés en otra pestaña (mientras la app esté abierta).
            .stateIn(viewModelScope, SharingStarted.Eagerly, EstadoBusesUi())

    /** Primero la ruta favorita, luego los que llegan antes; "Sin señal" y "Ya pasó" al final. */
    private fun ordenar(buses: List<BusEstadoUi>, rutaFavorita: Int) = buses.sortedWith(
        compareBy<BusEstadoUi> { it.rutaId != rutaFavorita }
            .thenBy { if (it.estado == EstadoLlegada.LLEGANDO || it.estado == EstadoLlegada.EN_CAMINO) 0 else 1 }
            .thenBy { it.minutos ?: Int.MAX_VALUE }
    )

    /** Sentido que se muestra cuando no hay bus: el del bus de mi ruta en servicio, o según la hora. */
    fun sentidoActual(buses: List<BusEstadoUi>): Sentido =
        buses.firstOrNull { it.rutaId == favoriteRouteId }?.sentido
            ?: SentidoUi.porHora(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))

    fun isValidEmail(email: String) =
        email.trim().lowercase().let { it.endsWith("@unsa.edu.pe") && it.length > "@unsa.edu.pe".length }

    fun signOut() {
        userEmail = ""
        readAlerts.clear()
    }

    companion object {
        /** Crea el ViewModel con Firebase como fuente normal y el Mock como plan B. */
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as Application
                AppViewModel(app, FirebaseBusRepository(), MockBusRepository(app))
            }
        }
    }
}
