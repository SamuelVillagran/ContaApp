package com.contaapp

import android.content.Context
import com.contaapp.core.data.export.ExportadorFinanzasExcel
import com.contaapp.core.data.local.ContaAppDatabase
import com.contaapp.core.data.local.PreferenciasSesionLocal
import com.contaapp.core.data.storage.AlmacenamientoExportacion
import com.contaapp.core.data.storage.AlmacenamientoExportacionAndroid
import com.contaapp.core.domain.repository.CatalogoRepository
import com.contaapp.core.domain.repository.ExportadorExcel
import com.contaapp.core.domain.repository.PresupuestoRepository
import com.contaapp.core.domain.repository.SesionLocalRepository
import com.contaapp.core.domain.repository.TransaccionRepository
import com.contaapp.feature.budgets.data.PresupuestoRepositoryRoom
import com.contaapp.feature.transactions.data.CatalogoRepositoryRoom
import com.contaapp.feature.transactions.data.TransaccionRepositoryRoom

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: ContaAppDatabase by lazy {
        ContaAppDatabase.obtenerInstancia(appContext)
    }

    val catalogoRepository: CatalogoRepository by lazy {
        CatalogoRepositoryRoom(
            perfilDao = database.perfilDao(),
            categoriaDao = database.categoriaDao(),
            metodoPagoDao = database.metodoPagoDao(),
        )
    }

    val transaccionRepository: TransaccionRepository by lazy {
        TransaccionRepositoryRoom(
            transaccionDao = database.transaccionDao(),
        )
    }

    val presupuestoRepository: PresupuestoRepository by lazy {
        PresupuestoRepositoryRoom(
            presupuestoDao = database.presupuestoDao(),
        )
    }

    val sesionLocalRepository: SesionLocalRepository by lazy {
        PreferenciasSesionLocal(appContext)
    }

    val almacenamientoExportacion: AlmacenamientoExportacion by lazy {
        AlmacenamientoExportacionAndroid(appContext)
    }

    val exportadorExcel: ExportadorExcel by lazy {
        ExportadorFinanzasExcel(
            transaccionRepository = transaccionRepository,
            catalogoRepository = catalogoRepository,
            almacenamientoExportacion = almacenamientoExportacion,
        )
    }
}
