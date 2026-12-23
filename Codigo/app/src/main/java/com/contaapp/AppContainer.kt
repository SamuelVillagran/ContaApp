package com.contaapp

import android.content.Context
import com.contaapp.core.data.export.ExportadorFinanzasExcel
import com.contaapp.core.data.export.ImportadorFinanzasExcel
import com.contaapp.core.data.local.ContaAppDatabase
import com.contaapp.core.data.local.PreferenciasSesionLocal
import com.contaapp.core.data.storage.AlmacenamientoComprobantes
import com.contaapp.core.data.storage.AlmacenamientoComprobantesAndroid
import com.contaapp.core.data.storage.AlmacenamientoExportacion
import com.contaapp.core.data.storage.AlmacenamientoExportacionAndroid
import com.contaapp.core.domain.repository.BorradorVozRepository
import com.contaapp.core.domain.repository.CatalogoRepository
import com.contaapp.core.domain.repository.ExportadorExcel
import com.contaapp.core.domain.repository.ImportadorExcel
import com.contaapp.core.domain.repository.MetaAhorroRepository
import com.contaapp.core.domain.repository.PresupuestoRepository
import com.contaapp.core.domain.repository.SesionLocalRepository
import com.contaapp.core.domain.repository.TransaccionRepository
import com.contaapp.feature.budgets.data.MetaAhorroRepositoryRoom
import com.contaapp.feature.budgets.data.PresupuestoRepositoryRoom
import com.contaapp.feature.sync.data.AutorizadorGoogleDrive
import com.contaapp.feature.sync.data.ClienteNubeDriveHttp
import com.contaapp.feature.sync.data.FuenteDatosLocalSyncRoom
import com.contaapp.feature.sync.domain.ClienteNubeDrive
import com.contaapp.feature.sync.domain.FuenteDatosLocalSync
import com.contaapp.feature.sync.domain.SincronizadorCuentaGoogle
import com.contaapp.feature.transactions.data.CatalogoRepositoryRoom
import com.contaapp.feature.transactions.data.TransaccionRepositoryRoom
import com.contaapp.feature.voice.data.BorradorVozRepositoryRoom
import com.contaapp.feature.voice.data.ReconocedorOcrMlKit
import com.contaapp.feature.voice.domain.ParserReciboOcr
import com.contaapp.feature.voice.domain.ParserTextoVoz
import com.contaapp.feature.voice.domain.ReconocedorOcr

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

    val metaAhorroRepository: MetaAhorroRepository by lazy {
        MetaAhorroRepositoryRoom(
            metaAhorroDao = database.metaAhorroDao(),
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

    val importadorExcel: ImportadorExcel by lazy {
        ImportadorFinanzasExcel(
            transaccionRepository = transaccionRepository,
            catalogoRepository = catalogoRepository,
            almacenamientoExportacion = almacenamientoExportacion,
        )
    }

    val almacenamientoComprobantes: AlmacenamientoComprobantes by lazy {
        AlmacenamientoComprobantesAndroid(appContext)
    }

    val reconocedorOcr: ReconocedorOcr by lazy {
        ReconocedorOcrMlKit(appContext)
    }

    val borradorVozRepository: BorradorVozRepository by lazy {
        BorradorVozRepositoryRoom(database.borradorVozDao())
    }

    val parserTextoVoz: ParserTextoVoz by lazy {
        ParserTextoVoz()
    }

    val parserReciboOcr: ParserReciboOcr by lazy {
        ParserReciboOcr()
    }

    val fuenteDatosLocalSync: FuenteDatosLocalSync by lazy {
        FuenteDatosLocalSyncRoom(database)
    }

    val clienteNubeDrive: ClienteNubeDrive by lazy {
        ClienteNubeDriveHttp()
    }

    val sincronizadorCuentaGoogle: SincronizadorCuentaGoogle by lazy {
        SincronizadorCuentaGoogle(
            fuenteLocal = fuenteDatosLocalSync,
            clienteNube = clienteNubeDrive,
            sesionLocalRepository = sesionLocalRepository,
        )
    }

    val autorizadorGoogleDrive: AutorizadorGoogleDrive by lazy {
        AutorizadorGoogleDrive(appContext)
    }
}
