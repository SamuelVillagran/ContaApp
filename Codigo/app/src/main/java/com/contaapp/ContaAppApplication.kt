package com.contaapp

import android.app.Application

class ContaAppApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.almacenamientoExportacion.prepararCarpetaExportaciones()
    }
}
