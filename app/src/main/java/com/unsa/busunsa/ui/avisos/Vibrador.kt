package com.unsa.busunsa.ui.avisos

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Vibración con un patrón DISTINTO por aviso, para reconocerlo sin mirar la pantalla.
 * Los números son milisegundos: [espera, vibra, pausa, vibra, ...].
 */
class Vibrador(context: Context) {

    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    fun vibrar(aviso: Aviso) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        v.vibrate(VibrationEffect.createWaveform(patron(aviso), -1)) // -1 = no repetir
    }

    companion object {
        /** Patrones (también se muestran en la pantalla de Ayuda / Avisos). */
        fun patron(aviso: Aviso): LongArray = when (aviso) {
            Aviso.BUS_CERCA -> longArrayOf(0, 150, 120, 150)                  // 2 pulsos cortos
            Aviso.CASI_LLENO -> longArrayOf(0, 600)                           // 1 pulso largo
            Aviso.LLENO -> longArrayOf(0, 400, 150, 400, 150, 400)            // 3 pulsos largos
        }

        fun descripcion(aviso: Aviso): String = when (aviso) {
            Aviso.BUS_CERCA -> "2 pulsos cortos"
            Aviso.CASI_LLENO -> "1 pulso largo"
            Aviso.LLENO -> "3 pulsos largos"
        }
    }
}
