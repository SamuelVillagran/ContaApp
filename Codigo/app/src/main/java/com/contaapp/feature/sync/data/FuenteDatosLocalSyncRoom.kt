package com.contaapp.feature.sync.data

import androidx.room.withTransaction
import com.contaapp.core.data.local.ContaAppDatabase
import com.contaapp.core.data.local.entity.CategoriaEntity
import com.contaapp.core.data.local.entity.EstadoSincronizacion
import com.contaapp.core.data.local.entity.MetaAhorroEntity
import com.contaapp.core.data.local.entity.MetodoPagoEntity
import com.contaapp.core.data.local.entity.PerfilEntity
import com.contaapp.core.data.local.entity.PresupuestoEntity
import com.contaapp.core.data.local.entity.TransaccionEntity
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.domain.model.TipoPerfil
import com.contaapp.feature.sync.domain.CategoriaSyncDto
import com.contaapp.feature.sync.domain.FuenteDatosLocalSync
import com.contaapp.feature.sync.domain.MetaAhorroSyncDto
import com.contaapp.feature.sync.domain.MetodoPagoSyncDto
import com.contaapp.feature.sync.domain.PerfilSyncDto
import com.contaapp.feature.sync.domain.PresupuestoSyncDto
import com.contaapp.feature.sync.domain.SnapshotSincronizacion
import com.contaapp.feature.sync.domain.TransaccionSyncDto
import java.time.Instant
import java.util.UUID

class FuenteDatosLocalSyncRoom(
    private val database: ContaAppDatabase,
) : FuenteDatosLocalSync {

    override suspend fun leerSnapshotLocal(): SnapshotSincronizacion {
        val perfiles = database.perfilDao().obtenerTodosParaSync().map { entity ->
            PerfilSyncDto(
                id = entity.id.toString(),
                nombre = entity.nombre,
                tipo = entity.tipo.name,
                moneda = entity.moneda,
                actualizadoEn = entity.actualizadoEn,
                eliminadoEn = entity.eliminadoEn,
            )
        }
        val categorias = database.categoriaDao().obtenerTodosParaSync().map { entity ->
            CategoriaSyncDto(
                id = entity.id.toString(),
                nombre = entity.nombre,
                tipoPermitido = entity.tipoPermitido.name,
                colorHex = entity.colorHex,
                actualizadoEn = entity.actualizadoEn,
                eliminadoEn = entity.eliminadoEn,
            )
        }
        val metodosPago = database.metodoPagoDao().obtenerTodosParaSync().map { entity ->
            MetodoPagoSyncDto(
                id = entity.id.toString(),
                nombre = entity.nombre,
                actualizadoEn = entity.actualizadoEn,
                eliminadoEn = entity.eliminadoEn,
            )
        }
        val presupuestos = database.presupuestoDao().obtenerTodosParaSync().map { entity ->
            PresupuestoSyncDto(
                id = entity.id.toString(),
                mes = entity.mes,
                anio = entity.anio,
                limiteCentavos = entity.limiteCentavos,
                categoriaId = entity.categoriaId.toString(),
                perfilId = entity.perfilId.toString(),
                actualizadoEn = entity.actualizadoEn,
                eliminadoEn = entity.eliminadoEn,
            )
        }
        val transacciones = database.transaccionDao().obtenerTodosParaSync().map { entity ->
            TransaccionSyncDto(
                id = entity.id.toString(),
                descripcion = entity.descripcion,
                montoCentavos = entity.montoCentavos,
                tipo = entity.tipo.name,
                fechaEpochMs = entity.fecha.toEpochMilli(),
                moneda = entity.moneda,
                categoriaId = entity.categoriaId.toString(),
                perfilId = entity.perfilId.toString(),
                metodoPagoId = entity.metodoPagoId.toString(),
                actualizadoEn = entity.actualizadoEn,
                eliminadoEn = entity.eliminadoEn,
            )
        }

        val metasAhorro = database.metaAhorroDao().obtenerTodosParaSync().map { entity ->
            MetaAhorroSyncDto(
                id = entity.id.toString(),
                nombre = entity.nombre,
                montoObjetivoCentavos = entity.montoObjetivoCentavos,
                montoAhorradoCentavos = entity.montoAhorradoCentavos,
                perfilId = entity.perfilId.toString(),
                fechaLimiteEpochDay = entity.fechaLimiteEpochDay,
                colorHex = entity.colorHex,
                actualizadoEn = entity.actualizadoEn,
                eliminadoEn = entity.eliminadoEn,
            )
        }

        return SnapshotSincronizacion(
            version = SnapshotSincronizacion.VERSION_ACTUAL,
            generadoEnMs = System.currentTimeMillis(),
            perfiles = perfiles,
            categorias = categorias,
            metodosPago = metodosPago,
            presupuestos = presupuestos,
            transacciones = transacciones,
            metasAhorro = metasAhorro,
        )
    }

    override suspend fun aplicarSnapshotSincronizado(snapshot: SnapshotSincronizacion) {
        database.withTransaction {
            // Preservar rutas locales de comprobantes adjuntos (no se sincronizan entre dispositivos).
            val rutasLocales = database.transaccionDao().obtenerTodosParaSync()
                .associate { it.id to it.rutaComprobante }

            val perfiles = snapshot.perfiles.mapNotNull { dto ->
                val id = parsearUuid(dto.id) ?: return@mapNotNull null
                val tipo = parsearEnum<TipoPerfil>(dto.tipo) ?: return@mapNotNull null
                PerfilEntity(
                    id = id,
                    nombre = dto.nombre,
                    tipo = tipo,
                    moneda = dto.moneda,
                    actualizadoEn = dto.actualizadoEn,
                    eliminadoEn = dto.eliminadoEn,
                    estadoSync = EstadoSincronizacion.SINCRONIZADO,
                )
            }

            val categorias = snapshot.categorias.mapNotNull { dto ->
                val id = parsearUuid(dto.id) ?: return@mapNotNull null
                val tipo = parsearEnum<TipoMovimiento>(dto.tipoPermitido) ?: return@mapNotNull null
                CategoriaEntity(
                    id = id,
                    nombre = dto.nombre,
                    tipoPermitido = tipo,
                    colorHex = dto.colorHex,
                    actualizadoEn = dto.actualizadoEn,
                    eliminadoEn = dto.eliminadoEn,
                    estadoSync = EstadoSincronizacion.SINCRONIZADO,
                )
            }

            val metodosPago = snapshot.metodosPago.mapNotNull { dto ->
                val id = parsearUuid(dto.id) ?: return@mapNotNull null
                MetodoPagoEntity(
                    id = id,
                    nombre = dto.nombre,
                    actualizadoEn = dto.actualizadoEn,
                    eliminadoEn = dto.eliminadoEn,
                    estadoSync = EstadoSincronizacion.SINCRONIZADO,
                )
            }

            val idsPerfiles = perfiles.map { it.id }.toSet()
            val idsCategorias = categorias.map { it.id }.toSet()
            val idsMetodos = metodosPago.map { it.id }.toSet()

            val presupuestos = snapshot.presupuestos.mapNotNull { dto ->
                val id = parsearUuid(dto.id) ?: return@mapNotNull null
                val categoriaId = parsearUuid(dto.categoriaId) ?: return@mapNotNull null
                val perfilId = parsearUuid(dto.perfilId) ?: return@mapNotNull null
                if (categoriaId !in idsCategorias || perfilId !in idsPerfiles) return@mapNotNull null
                PresupuestoEntity(
                    id = id,
                    mes = dto.mes,
                    anio = dto.anio,
                    limiteCentavos = dto.limiteCentavos,
                    categoriaId = categoriaId,
                    perfilId = perfilId,
                    actualizadoEn = dto.actualizadoEn,
                    eliminadoEn = dto.eliminadoEn,
                    estadoSync = EstadoSincronizacion.SINCRONIZADO,
                )
            }

            val transacciones = snapshot.transacciones.mapNotNull { dto ->
                val id = parsearUuid(dto.id) ?: return@mapNotNull null
                val tipo = parsearEnum<TipoMovimiento>(dto.tipo) ?: return@mapNotNull null
                val categoriaId = parsearUuid(dto.categoriaId) ?: return@mapNotNull null
                val perfilId = parsearUuid(dto.perfilId) ?: return@mapNotNull null
                val metodoPagoId = parsearUuid(dto.metodoPagoId) ?: return@mapNotNull null
                if (categoriaId !in idsCategorias || perfilId !in idsPerfiles || metodoPagoId !in idsMetodos) {
                    return@mapNotNull null
                }
                TransaccionEntity(
                    id = id,
                    descripcion = dto.descripcion,
                    montoCentavos = dto.montoCentavos,
                    tipo = tipo,
                    fecha = Instant.ofEpochMilli(dto.fechaEpochMs),
                    moneda = dto.moneda,
                    categoriaId = categoriaId,
                    perfilId = perfilId,
                    metodoPagoId = metodoPagoId,
                    actualizadoEn = dto.actualizadoEn,
                    eliminadoEn = dto.eliminadoEn,
                    estadoSync = EstadoSincronizacion.SINCRONIZADO,
                    rutaComprobante = rutasLocales[id],
                )
            }

            val metasAhorro = snapshot.metasAhorro.mapNotNull { dto ->
                val id = parsearUuid(dto.id) ?: return@mapNotNull null
                val perfilId = parsearUuid(dto.perfilId) ?: return@mapNotNull null
                if (perfilId !in idsPerfiles) return@mapNotNull null
                MetaAhorroEntity(
                    id = id,
                    nombre = dto.nombre,
                    montoObjetivoCentavos = dto.montoObjetivoCentavos,
                    montoAhorradoCentavos = dto.montoAhorradoCentavos,
                    perfilId = perfilId,
                    fechaLimiteEpochDay = dto.fechaLimiteEpochDay,
                    colorHex = dto.colorHex,
                    actualizadoEn = dto.actualizadoEn,
                    eliminadoEn = dto.eliminadoEn,
                    estadoSync = EstadoSincronizacion.SINCRONIZADO,
                )
            }

            // Insertar padres antes que hijos para respetar las claves foráneas.
            if (perfiles.isNotEmpty()) database.perfilDao().guardarTodos(perfiles)
            if (categorias.isNotEmpty()) database.categoriaDao().guardarTodos(categorias)
            if (metodosPago.isNotEmpty()) database.metodoPagoDao().guardarTodos(metodosPago)
            if (presupuestos.isNotEmpty()) database.presupuestoDao().guardarTodos(presupuestos)
            if (transacciones.isNotEmpty()) database.transaccionDao().guardarTodos(transacciones)
            if (metasAhorro.isNotEmpty()) database.metaAhorroDao().guardarTodos(metasAhorro)
        }
    }

    override suspend fun contarCambiosPendientes(): Int {
        return database.perfilDao().contarPendientesSync() +
            database.categoriaDao().contarPendientesSync() +
            database.metodoPagoDao().contarPendientesSync() +
            database.presupuestoDao().contarPendientesSync() +
            database.transaccionDao().contarPendientesSync() +
            database.metaAhorroDao().contarPendientesSync()
    }

    private fun parsearUuid(valor: String): UUID? =
        runCatching { UUID.fromString(valor) }.getOrNull()

    private inline fun <reified T : Enum<T>> parsearEnum(valor: String): T? =
        runCatching { enumValueOf<T>(valor) }.getOrNull()
}
