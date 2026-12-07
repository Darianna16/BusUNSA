package com.unsa.busunsa.ui.ajustes

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/** Un solo archivo "ajustes.preferences_pb" en el almacenamiento privado de la app. */
private val Context.dataStoreAjustes: DataStore<Preferences> by preferencesDataStore(name = "ajustes")

/** Nombres de las claves guardadas (RF06). Si cambias uno, los usuarios pierden ese ajuste. */
object Claves {
    val RUTA_FAVORITA = intPreferencesKey("ruta_favorita")
    val PARADERO_HACIA = stringPreferencesKey("paradero_hacia_unsa")
    val PARADERO_DESDE = stringPreferencesKey("paradero_desde_unsa")
    val TAMANIO_TEXTO = floatPreferencesKey("tamanio_texto")
    val ALTO_CONTRASTE = booleanPreferencesKey("alto_contraste")
    val MODO_OSCURO = booleanPreferencesKey("modo_oscuro")
    val VIBRACION = booleanPreferencesKey("vibracion")
    val VOZ = booleanPreferencesKey("voz")
    val ABRIR_EN_PARADERO = booleanPreferencesKey("abrir_en_paradero")
    val DATOS_SIMULADOS = booleanPreferencesKey("datos_simulados")
}

/**
 * Ajustes que se guardan solos con DataStore.
 *
 * Uso en el ViewModel:  var darkMode by ajustes.guardado(Claves.MODO_OSCURO, false)
 * Leer/escribir la propiedad funciona como un mutableStateOf (Compose se redibuja),
 * y además cada cambio se escribe en disco. Al abrir la app, [cargar] trae los valores guardados.
 */
class AjustesGuardados(context: Context, private val scope: CoroutineScope) {
    private val store = context.applicationContext.dataStoreAjustes
    private val propiedades = mutableListOf<Guardado<*>>()

    fun <T> guardado(clave: Preferences.Key<T>, inicial: T): ReadWriteProperty<Any?, T> =
        Guardado(clave, inicial).also { propiedades += it }

    /** Lee el archivo una vez y aplica los valores guardados (sin volver a escribirlos). */
    fun cargar(alTerminar: () -> Unit = {}) {
        scope.launch {
            val prefs = store.data.first()
            propiedades.forEach { it.aplicar(prefs) }
            alTerminar()
        }
    }

    private inner class Guardado<T>(private val clave: Preferences.Key<T>, inicial: T) : ReadWriteProperty<Any?, T> {
        var valor by mutableStateOf(inicial)

        fun aplicar(prefs: Preferences) { prefs[clave]?.let { valor = it } }

        override fun getValue(thisRef: Any?, property: KProperty<*>): T = valor

        override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
            if (value == valor) return
            valor = value
            scope.launch { store.edit { it[clave] = value } }
        }
    }
}
