package com.contaapp.core.data.local.mapper

import com.contaapp.core.data.local.entity.BorradorVozEntity
import com.contaapp.core.data.local.entity.CategoriaEntity
import com.contaapp.core.data.local.entity.EstadoSincronizacion
import com.contaapp.core.data.local.entity.MetaAhorroEntity
import com.contaapp.core.data.local.entity.MetodoPagoEntity
import com.contaapp.core.data.local.entity.PerfilEntity
import com.contaapp.core.data.local.entity.PresupuestoEntity
import com.contaapp.core.data.local.entity.TransaccionEntity
import com.contaapp.core.domain.model.BorradorVoz
import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.MetaAhorro
import com.contaapp.core.domain.model.MetodoPago
import com.contaapp.core.domain.model.Perfil
import com.contaapp.core.domain.model.Presupuesto
import com.contaapp.core.domain.model.Transaccion
import java.time.LocalDate

fun PerfilEntity.aDominio(): Perfil = Perfil(
    id = id,
    nombre = nombre,
    tipo = tipo,
    moneda = moneda,
)

fun Perfil.aEntidad(
    actualizadoEn: Long = System.currentTimeMillis(),
    eliminadoEn: Long? = null,
    estadoSync: EstadoSincronizacion = EstadoSincronizacion.PENDIENTE_SUBIDA,
): PerfilEntity = PerfilEntity(
    id = id,
    nombre = nombre,
    tipo = tipo,
    moneda = moneda,
    actualizadoEn = actualizadoEn,
    eliminadoEn = eliminadoEn,
    estadoSync = estadoSync,
)

fun CategoriaEntity.aDominio(): Categoria = Categoria(
    id = id,
    nombre = nombre,
    tipoPermitido = tipoPermitido,
    colorHex = colorHex,
)

fun Categoria.aEntidad(
    actualizadoEn: Long = System.currentTimeMillis(),
    eliminadoEn: Long? = null,
    estadoSync: EstadoSincronizacion = EstadoSincronizacion.PENDIENTE_SUBIDA,
): CategoriaEntity = CategoriaEntity(
    id = id,
    nombre = nombre,
    tipoPermitido = tipoPermitido,
    colorHex = colorHex,
    actualizadoEn = actualizadoEn,
    eliminadoEn = eliminadoEn,
    estadoSync = estadoSync,
)

fun MetodoPagoEntity.aDominio(): MetodoPago = MetodoPago(
    id = id,
    nombre = nombre,
)

fun MetodoPago.aEntidad(
    actualizadoEn: Long = System.currentTimeMillis(),
    eliminadoEn: Long? = null,
    estadoSync: EstadoSincronizacion = EstadoSincronizacion.PENDIENTE_SUBIDA,
): MetodoPagoEntity = MetodoPagoEntity(
    id = id,
    nombre = nombre,
    actualizadoEn = actualizadoEn,
    eliminadoEn = eliminadoEn,
    estadoSync = estadoSync,
)

fun TransaccionEntity.aDominio(): Transaccion = Transaccion(
    id = id,
    descripcion = descripcion,
    montoCentavos = montoCentavos,
    tipo = tipo,
    fecha = fecha,
    moneda = moneda,
    categoriaId = categoriaId,
    perfilId = perfilId,
    metodoPagoId = metodoPagoId,
    rutaComprobante = rutaComprobante,
)

fun Transaccion.aEntidad(
    actualizadoEn: Long = System.currentTimeMillis(),
    eliminadoEn: Long? = null,
    estadoSync: EstadoSincronizacion = EstadoSincronizacion.PENDIENTE_SUBIDA,
): TransaccionEntity = TransaccionEntity(
    id = id,
    descripcion = descripcion,
    montoCentavos = montoCentavos,
    tipo = tipo,
    fecha = fecha,
    moneda = moneda,
    categoriaId = categoriaId,
    perfilId = perfilId,
    metodoPagoId = metodoPagoId,
    actualizadoEn = actualizadoEn,
    eliminadoEn = eliminadoEn,
    estadoSync = estadoSync,
    rutaComprobante = rutaComprobante,
)

fun PresupuestoEntity.aDominio(): Presupuesto = Presupuesto(
    id = id,
    mes = mes,
    anio = anio,
    limiteCentavos = limiteCentavos,
    categoriaId = categoriaId,
    perfilId = perfilId,
)

fun Presupuesto.aEntidad(
    actualizadoEn: Long = System.currentTimeMillis(),
    eliminadoEn: Long? = null,
    estadoSync: EstadoSincronizacion = EstadoSincronizacion.PENDIENTE_SUBIDA,
): PresupuestoEntity = PresupuestoEntity(
    id = id,
    mes = mes,
    anio = anio,
    limiteCentavos = limiteCentavos,
    categoriaId = categoriaId,
    perfilId = perfilId,
    actualizadoEn = actualizadoEn,
    eliminadoEn = eliminadoEn,
    estadoSync = estadoSync,
)

fun BorradorVozEntity.aDominio(): BorradorVoz = BorradorVoz(
    id = id,
    transcripcionOriginal = transcripcionOriginal,
    montoSugeridoCentavos = montoSugeridoCentavos,
    confianzaIA = confianzaIA,
    requiereConfirmacion = requiereConfirmacion,
    tipoSugerido = tipoSugerido,
    categoriaSugeridaId = categoriaSugeridaId,
)

fun BorradorVoz.aEntidad(
    creadoEn: Long = System.currentTimeMillis(),
    eliminadoEn: Long? = null,
): BorradorVozEntity = BorradorVozEntity(
    id = id,
    transcripcionOriginal = transcripcionOriginal,
    montoSugeridoCentavos = montoSugeridoCentavos,
    confianzaIA = confianzaIA,
    requiereConfirmacion = requiereConfirmacion,
    tipoSugerido = tipoSugerido,
    categoriaSugeridaId = categoriaSugeridaId,
    creadoEn = creadoEn,
    eliminadoEn = eliminadoEn,
)

fun MetaAhorroEntity.aDominio(): MetaAhorro = MetaAhorro(
    id = id,
    nombre = nombre,
    montoObjetivoCentavos = montoObjetivoCentavos,
    montoAhorradoCentavos = montoAhorradoCentavos,
    perfilId = perfilId,
    fechaLimite = fechaLimiteEpochDay?.let(LocalDate::ofEpochDay),
    colorHex = colorHex,
)

fun MetaAhorro.aEntidad(
    actualizadoEn: Long = System.currentTimeMillis(),
    eliminadoEn: Long? = null,
    estadoSync: EstadoSincronizacion = EstadoSincronizacion.PENDIENTE_SUBIDA,
): MetaAhorroEntity = MetaAhorroEntity(
    id = id,
    nombre = nombre,
    montoObjetivoCentavos = montoObjetivoCentavos,
    montoAhorradoCentavos = montoAhorradoCentavos,
    perfilId = perfilId,
    fechaLimiteEpochDay = fechaLimite?.toEpochDay(),
    colorHex = colorHex,
    actualizadoEn = actualizadoEn,
    eliminadoEn = eliminadoEn,
    estadoSync = estadoSync,
)
