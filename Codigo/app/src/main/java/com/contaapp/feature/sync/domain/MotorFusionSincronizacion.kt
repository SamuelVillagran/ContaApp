package com.contaapp.feature.sync.domain

data class ResultadoFusion(
    val snapshotFinal: SnapshotSincronizacion,
    val registrosSubidos: Int,
    val registrosDescargados: Int,
)

class MotorFusionSincronizacion {

    fun fusionar(
        local: SnapshotSincronizacion,
        remoto: SnapshotSincronizacion?,
        ahoraMs: Long,
    ): ResultadoFusion {
        val baseRemota = remoto ?: SnapshotSincronizacion()
        var subidos = 0
        var descargados = 0

        val perfilesFusion = fusionarColeccion(
            local = local.perfiles,
            remoto = baseRemota.perfiles,
            obtenerId = { it.id },
            obtenerActualizadoEn = { it.actualizadoEn },
            estaEliminado = { it.eliminadoEn != null },
        )
        subidos += perfilesFusion.subidos
        descargados += perfilesFusion.descargados

        val categoriasFusion = fusionarColeccion(
            local = local.categorias,
            remoto = baseRemota.categorias,
            obtenerId = { it.id },
            obtenerActualizadoEn = { it.actualizadoEn },
            estaEliminado = { it.eliminadoEn != null },
        )
        subidos += categoriasFusion.subidos
        descargados += categoriasFusion.descargados

        val metodosFusion = fusionarColeccion(
            local = local.metodosPago,
            remoto = baseRemota.metodosPago,
            obtenerId = { it.id },
            obtenerActualizadoEn = { it.actualizadoEn },
            estaEliminado = { it.eliminadoEn != null },
        )
        subidos += metodosFusion.subidos
        descargados += metodosFusion.descargados

        val presupuestosFusion = fusionarColeccion(
            local = local.presupuestos,
            remoto = baseRemota.presupuestos,
            obtenerId = { it.id },
            obtenerActualizadoEn = { it.actualizadoEn },
            estaEliminado = { it.eliminadoEn != null },
        )
        subidos += presupuestosFusion.subidos
        descargados += presupuestosFusion.descargados

        val transaccionesFusion = fusionarColeccion(
            local = local.transacciones,
            remoto = baseRemota.transacciones,
            obtenerId = { it.id },
            obtenerActualizadoEn = { it.actualizadoEn },
            estaEliminado = { it.eliminadoEn != null },
        )
        subidos += transaccionesFusion.subidos
        descargados += transaccionesFusion.descargados

        val metasFusion = fusionarColeccion(
            local = local.metasAhorro,
            remoto = baseRemota.metasAhorro,
            obtenerId = { it.id },
            obtenerActualizadoEn = { it.actualizadoEn },
            estaEliminado = { it.eliminadoEn != null },
        )
        subidos += metasFusion.subidos
        descargados += metasFusion.descargados

        val idsPerfiles = perfilesFusion.items.map { it.id }.toSet()
        val idsCategorias = categoriasFusion.items.map { it.id }.toSet()
        val idsMetodos = metodosFusion.items.map { it.id }.toSet()

        val presupuestosValidos = presupuestosFusion.items.filter {
            it.categoriaId in idsCategorias && it.perfilId in idsPerfiles
        }
        val transaccionesValidas = transaccionesFusion.items.filter {
            it.categoriaId in idsCategorias &&
                it.perfilId in idsPerfiles &&
                it.metodoPagoId in idsMetodos
        }
        val metasValidas = metasFusion.items.filter {
            it.perfilId in idsPerfiles
        }

        val snapshotFinal = SnapshotSincronizacion(
            version = SnapshotSincronizacion.VERSION_ACTUAL,
            generadoEnMs = ahoraMs,
            perfiles = perfilesFusion.items.sortedBy { it.id },
            categorias = categoriasFusion.items.sortedBy { it.id },
            metodosPago = metodosFusion.items.sortedBy { it.id },
            presupuestos = presupuestosValidos.sortedBy { it.id },
            transacciones = transaccionesValidas.sortedBy { it.id },
            metasAhorro = metasValidas.sortedBy { it.id },
        )

        return ResultadoFusion(
            snapshotFinal = snapshotFinal,
            registrosSubidos = subidos,
            registrosDescargados = descargados,
        )
    }

    private data class FusionColeccion<T>(
        val items: List<T>,
        val subidos: Int,
        val descargados: Int,
    )

    private fun <T> fusionarColeccion(
        local: List<T>,
        remoto: List<T>,
        obtenerId: (T) -> String,
        obtenerActualizadoEn: (T) -> Long,
        estaEliminado: (T) -> Boolean,
    ): FusionColeccion<T> {
        val mapaLocal = local.associateBy(obtenerId)
        val mapaRemoto = remoto.associateBy(obtenerId)
        val todosLosIds = (mapaLocal.keys + mapaRemoto.keys).sorted()

        val resultado = mutableListOf<T>()
        var subidos = 0
        var descargados = 0

        for (id in todosLosIds) {
            val itemLocal = mapaLocal[id]
            val itemRemoto = mapaRemoto[id]

            when {
                itemLocal != null && itemRemoto == null -> {
                    resultado.add(itemLocal)
                    subidos++
                }

                itemLocal == null && itemRemoto != null -> {
                    resultado.add(itemRemoto)
                    descargados++
                }

                itemLocal != null && itemRemoto != null -> {
                    if (itemLocal == itemRemoto) {
                        resultado.add(itemLocal)
                    } else {
                        val tsLocal = obtenerActualizadoEn(itemLocal)
                        val tsRemoto = obtenerActualizadoEn(itemRemoto)
                        when {
                            tsRemoto > tsLocal -> {
                                resultado.add(itemRemoto)
                                descargados++
                            }

                            tsLocal > tsRemoto -> {
                                resultado.add(itemLocal)
                                subidos++
                            }

                            else -> {
                                val localEliminado = estaEliminado(itemLocal)
                                val remotoEliminado = estaEliminado(itemRemoto)
                                when {
                                    remotoEliminado && !localEliminado -> {
                                        resultado.add(itemRemoto)
                                        descargados++
                                    }

                                    localEliminado && !remotoEliminado -> {
                                        resultado.add(itemLocal)
                                        subidos++
                                    }

                                    else -> {
                                        resultado.add(itemLocal)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        return FusionColeccion(
            items = resultado,
            subidos = subidos,
            descargados = descargados,
        )
    }
}
