package com.unsa.busunsa.ui.avisos

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Lee avisos en voz alta con TextToSpeech, en español de Perú (o español genérico si no está).
 * El motor de voz tarda un momento en iniciar: si se pide hablar antes, la frase se guarda y se
 * dice al terminar de iniciar. Hay que llamar a [liberar] cuando ya no se use (onCleared).
 */
class Voz(context: Context) {
    private var listo = false
    private var pendiente: String? = null

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
            listo = elegirIdioma()
            pendiente?.let { decir(it) }
            pendiente = null
        }
    }

    private fun elegirIdioma(): Boolean {
        for (locale in listOf(Locale("es", "PE"), Locale("es"))) {
            val r = tts.isLanguageAvailable(locale)
            if (r >= TextToSpeech.LANG_AVAILABLE) {
                tts.language = locale
                return true
            }
        }
        return false // no hay voz en español instalada: mejor no hablar que hablar en otro idioma
    }

    fun decir(texto: String) {
        if (!listo) { pendiente = texto; return }
        tts.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "busunsa-aviso")
    }

    fun liberar() {
        tts.stop()
        tts.shutdown()
    }
}
