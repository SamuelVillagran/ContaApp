package com.contaapp.core.data.local

import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.MetodoPago
import com.contaapp.core.domain.model.Perfil
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.domain.model.TipoPerfil
import java.util.UUID

object DatosInicialesDb {

    val PERFIL_PERSONAL_ID: UUID = UUID.fromString("00000000-0000-4000-8000-000000000001")
    val PERFIL_EMPRESA_ID: UUID = UUID.fromString("00000000-0000-4000-8000-000000000002")

    val METODO_EFECTIVO_ID: UUID = UUID.fromString("00000000-0000-4000-8000-000000000101")
    val METODO_TARJETA_ID: UUID = UUID.fromString("00000000-0000-4000-8000-000000000102")
    val METODO_TRANSFERENCIA_ID: UUID = UUID.fromString("00000000-0000-4000-8000-000000000103")

    val CATEGORIA_EGRESO_CASA_ID: UUID = UUID.fromString("00000000-0000-4000-8000-000000000201")
    val CATEGORIA_EGRESO_PERSONAL_ID: UUID = UUID.fromString("00000000-0000-4000-8000-000000000202")
    val CATEGORIA_EGRESO_EMPRESA_ID: UUID = UUID.fromString("00000000-0000-4000-8000-000000000203")
    val CATEGORIA_EGRESO_AHORRO_ID: UUID = UUID.fromString("00000000-0000-4000-8000-000000000204")

    val CATEGORIA_INGRESO_SUELDO_ID: UUID = UUID.fromString("00000000-0000-4000-8000-000000000301")
    val CATEGORIA_INGRESO_AHORRO_ID: UUID = UUID.fromString("00000000-0000-4000-8000-000000000302")
    val CATEGORIA_INGRESO_EMPRESA_ID: UUID = UUID.fromString("00000000-0000-4000-8000-000000000303")
    val CATEGORIA_INGRESO_OTROS_ID: UUID = UUID.fromString("00000000-0000-4000-8000-000000000304")

    val CATEGORIA_TRANSFERENCIA_CUENTAS_ID: UUID = UUID.fromString("00000000-0000-4000-8000-000000000401")
    val CATEGORIA_TRANSFERENCIA_AHORRO_ID: UUID = UUID.fromString("00000000-0000-4000-8000-000000000402")

    val perfiles: List<Perfil> = listOf(
        Perfil(
            id = PERFIL_PERSONAL_ID,
            nombre = "Personal",
            tipo = TipoPerfil.PERSONAL,
            moneda = "COP",
        ),
        Perfil(
            id = PERFIL_EMPRESA_ID,
            nombre = "Empresa",
            tipo = TipoPerfil.EMPRESA,
            moneda = "COP",
        ),
    )

    val metodosPago: List<MetodoPago> = listOf(
        MetodoPago(id = METODO_EFECTIVO_ID, nombre = "Efectivo"),
        MetodoPago(id = METODO_TARJETA_ID, nombre = "Tarjeta"),
        MetodoPago(id = METODO_TRANSFERENCIA_ID, nombre = "Transferencia"),
    )

    val categorias: List<Categoria> = listOf(
        Categoria(
            id = CATEGORIA_EGRESO_CASA_ID,
            nombre = "Casa",
            tipoPermitido = TipoMovimiento.EGRESO,
            colorHex = "#38BDF8",
        ),
        Categoria(
            id = CATEGORIA_EGRESO_PERSONAL_ID,
            nombre = "Personal",
            tipoPermitido = TipoMovimiento.EGRESO,
            colorHex = "#E87A5D",
        ),
        Categoria(
            id = CATEGORIA_EGRESO_EMPRESA_ID,
            nombre = "Empresa",
            tipoPermitido = TipoMovimiento.EGRESO,
            colorHex = "#F2B84B",
        ),
        Categoria(
            id = CATEGORIA_EGRESO_AHORRO_ID,
            nombre = "Ahorro",
            tipoPermitido = TipoMovimiento.EGRESO,
            colorHex = "#34D399",
        ),
        Categoria(
            id = CATEGORIA_INGRESO_SUELDO_ID,
            nombre = "Sueldo",
            tipoPermitido = TipoMovimiento.INGRESO,
            colorHex = "#4ADE80",
        ),
        Categoria(
            id = CATEGORIA_INGRESO_AHORRO_ID,
            nombre = "Ahorro",
            tipoPermitido = TipoMovimiento.INGRESO,
            colorHex = "#34D399",
        ),
        Categoria(
            id = CATEGORIA_INGRESO_EMPRESA_ID,
            nombre = "Empresa",
            tipoPermitido = TipoMovimiento.INGRESO,
            colorHex = "#F2B84B",
        ),
        Categoria(
            id = CATEGORIA_INGRESO_OTROS_ID,
            nombre = "Otros ingresos",
            tipoPermitido = TipoMovimiento.INGRESO,
            colorHex = "#38BDF8",
        ),
        Categoria(
            id = CATEGORIA_TRANSFERENCIA_CUENTAS_ID,
            nombre = "Entre cuentas",
            tipoPermitido = TipoMovimiento.TRANSFERENCIA,
            colorHex = "#38BDF8",
        ),
        Categoria(
            id = CATEGORIA_TRANSFERENCIA_AHORRO_ID,
            nombre = "A ahorro",
            tipoPermitido = TipoMovimiento.TRANSFERENCIA,
            colorHex = "#34D399",
        ),
    )
}
