package com.tecsup.atelier

import android.app.Application
import com.tecsup.atelier.ui.modelo.DireccionesManager
import com.tecsup.atelier.ui.modelo.FavoritosManager
import com.tecsup.atelier.ui.modelo.MetodosPagoManager
import com.tecsup.atelier.ui.modelo.PedidosManager
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class AtelierApp : Application() {
    override fun onCreate() {
        super.onCreate()
        PedidosManager.inicializar(this)
        FavoritosManager.inicializar(this)
        DireccionesManager.inicializar(this)
        MetodosPagoManager.inicializar(this)
    }
}
