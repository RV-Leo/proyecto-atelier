package com.tecsup.atelier

import android.app.Application
import com.tecsup.atelier.ui.modelo.PedidosManager
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class AtelierApp : Application() {
    override fun onCreate() {
        super.onCreate()
        PedidosManager.inicializar(this)
    }
}
