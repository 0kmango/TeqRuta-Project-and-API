package com.teqmed.teqruta

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.teqmed.teqruta.ui.theme.TeqRutaTheme
import com.teqmed.teqruta.viewmodel.ViajeViewModel

class MainActivity : ComponentActivity() {

    private val viajeViewModel: ViajeViewModel by viewModels()

    private val permisoRedLocalLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Si se deniega, la app sigue funcionando; el error de red lo explica. */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        solicitarPermisoRedLocalSiCorresponde()
        enableEdgeToEdge()
        setContent {
            TeqRutaTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    // Padding is applied internally by the screen if needed,
                    // or wrapped around the screen
                    androidx.compose.foundation.layout.Box(modifier = Modifier.padding(innerPadding)) {
                        com.teqmed.teqruta.ui.screens.AppNavigation(viewModel = viajeViewModel)
                    }
                }
            }
        }
    }

    /**
     * Desde Android 17 (API 37) el acceso a la red local (10.0.2.2 en el emulador
     * o localhost por adb reverse en un teléfono) requiere ACCESS_LOCAL_NETWORK.
     */
    private fun solicitarPermisoRedLocalSiCorresponde() {
        if (Build.VERSION.SDK_INT < 37) return
        if (checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED) {
            return
        }
        permisoRedLocalLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
    }
}
