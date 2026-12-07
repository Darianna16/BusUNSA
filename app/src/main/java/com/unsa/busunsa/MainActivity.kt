package com.unsa.busunsa

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unsa.busunsa.ui.AppViewModel
import com.unsa.busunsa.ui.navigation.BusUnsaApp
import com.unsa.busunsa.ui.theme.BusUNSATheme
import org.osmdroid.config.Configuration
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configurarOsmdroid()
        setContent {
            val vm: AppViewModel = viewModel(factory = AppViewModel.Factory)
            BusUNSATheme(
                darkTheme = vm.darkMode,
                highContrast = vm.highContrast,
                textScale = vm.textScale
            ) {
                BusUnsaApp(vm)
            }
        }
    }

    /**
     * osmdroid: el servidor de mosaicos de OpenStreetMap exige un "user agent" que identifique la app.
     * Los mosaicos se guardan en la caché privada de la app (no se necesita permiso de almacenamiento).
     */
    private fun configurarOsmdroid() {
        Configuration.getInstance().apply {
            load(applicationContext, getSharedPreferences("osmdroid", MODE_PRIVATE))
            userAgentValue = packageName
            osmdroidBasePath = File(cacheDir, "osmdroid")
            osmdroidTileCache = File(osmdroidBasePath, "tiles")
        }
    }
}
