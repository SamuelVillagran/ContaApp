package com.contaapp.core.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.contaapp.core.data.local.entity.EstadoSincronizacion
import com.contaapp.core.data.local.entity.MetaAhorroEntity
import java.util.UUID
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ContaAppDatabaseMigrationTest {

    private lateinit var context: Context
    private val dbName = "contaapp_migration_test.db"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(dbName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    @Test
    fun migrarDeVersion1A3PreservaTransaccionesYAgregaComprobanteYMetas() = runTest {
        val perfilId = UUID.fromString("00000000-0000-4000-8000-000000000001")
        val categoriaId = UUID.fromString("00000000-0000-4000-8000-000000000201")
        val metodoPagoId = UUID.fromString("00000000-0000-4000-8000-000000000101")
        val transaccionId = UUID.fromString("00000000-0000-4000-8000-000000000901")

        val helperV1 = object : SQLiteOpenHelper(context, dbName, null, 1) {
            override fun onCreate(db: SQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `perfiles` (`id` TEXT NOT NULL, `nombre` TEXT NOT NULL, `tipo` TEXT NOT NULL, `moneda` TEXT NOT NULL, `actualizado_en` INTEGER NOT NULL, `eliminado_en` INTEGER, `estado_sync` TEXT NOT NULL, PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `categorias` (`id` TEXT NOT NULL, `nombre` TEXT NOT NULL, `tipo_permitido` TEXT NOT NULL, `color_hex` TEXT NOT NULL, `actualizado_en` INTEGER NOT NULL, `eliminado_en` INTEGER, `estado_sync` TEXT NOT NULL, PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `metodos_pago` (`id` TEXT NOT NULL, `nombre` TEXT NOT NULL, `actualizado_en` INTEGER NOT NULL, `eliminado_en` INTEGER, `estado_sync` TEXT NOT NULL, PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `transacciones` (`id` TEXT NOT NULL, `descripcion` TEXT NOT NULL, `monto_centavos` INTEGER NOT NULL, `tipo` TEXT NOT NULL, `fecha` INTEGER NOT NULL, `moneda` TEXT NOT NULL, `categoria_id` TEXT NOT NULL, `perfil_id` TEXT NOT NULL, `metodo_pago_id` TEXT NOT NULL, `actualizado_en` INTEGER NOT NULL, `eliminado_en` INTEGER, `estado_sync` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`categoria_id`) REFERENCES `categorias`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`perfil_id`) REFERENCES `perfiles`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`metodo_pago_id`) REFERENCES `metodos_pago`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transacciones_categoria_id` ON `transacciones` (`categoria_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transacciones_perfil_id` ON `transacciones` (`perfil_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transacciones_metodo_pago_id` ON `transacciones` (`metodo_pago_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transacciones_fecha` ON `transacciones` (`fecha`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `presupuestos` (`id` TEXT NOT NULL, `mes` INTEGER NOT NULL, `anio` INTEGER NOT NULL, `limite_centavos` INTEGER NOT NULL, `categoria_id` TEXT NOT NULL, `perfil_id` TEXT NOT NULL, `actualizado_en` INTEGER NOT NULL, `eliminado_en` INTEGER, `estado_sync` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`categoria_id`) REFERENCES `categorias`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`perfil_id`) REFERENCES `perfiles`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_presupuestos_categoria_id` ON `presupuestos` (`categoria_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_presupuestos_perfil_id` ON `presupuestos` (`perfil_id`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `borradores_voz` (`id` TEXT NOT NULL, `transcripcion_original` TEXT NOT NULL, `monto_sugerido_centavos` INTEGER, `confianza_ia` REAL NOT NULL, `requiere_confirmacion` INTEGER NOT NULL, `tipo_sugerido` TEXT, `categoria_sugerida_id` TEXT, `creado_en` INTEGER NOT NULL, `eliminado_en` INTEGER, PRIMARY KEY(`id`))",
                )
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }

        helperV1.writableDatabase.use { sqlDb ->
            sqlDb.execSQL(
                "INSERT INTO perfiles (id, nombre, tipo, moneda, actualizado_en, eliminado_en, estado_sync) VALUES (?, 'Personal', 'PERSONAL', 'COP', 1000, NULL, 'SINCRONIZADO')",
                arrayOf(perfilId.toString()),
            )
            sqlDb.execSQL(
                "INSERT INTO categorias (id, nombre, tipo_permitido, color_hex, actualizado_en, eliminado_en, estado_sync) VALUES (?, 'Casa', 'EGRESO', '#38BDF8', 1000, NULL, 'SINCRONIZADO')",
                arrayOf(categoriaId.toString()),
            )
            sqlDb.execSQL(
                "INSERT INTO metodos_pago (id, nombre, actualizado_en, eliminado_en, estado_sync) VALUES (?, 'Efectivo', 1000, NULL, 'SINCRONIZADO')",
                arrayOf(metodoPagoId.toString()),
            )
            sqlDb.execSQL(
                "INSERT INTO transacciones (id, descripcion, monto_centavos, tipo, fecha, moneda, categoria_id, perfil_id, metodo_pago_id, actualizado_en, eliminado_en, estado_sync) VALUES (?, 'Mercado inicial', 5000000, 'EGRESO', 1735689600000, 'COP', ?, ?, ?, 1000, NULL, 'PENDIENTE_SUBIDA')",
                arrayOf(
                    transaccionId.toString(),
                    categoriaId.toString(),
                    perfilId.toString(),
                    metodoPagoId.toString(),
                ),
            )
        }
        helperV1.close()

        val roomDb = Room.databaseBuilder(context, ContaAppDatabase::class.java, dbName)
            .addMigrations(
                ContaAppDatabase.MIGRACION_1_A_2,
                ContaAppDatabase.MIGRACION_2_A_3,
            )
            .allowMainThreadQueries()
            .build()

        try {
            val migrada = roomDb.transaccionDao().obtenerPorId(transaccionId)
            assertNotNull(migrada)
            assertEquals("Mercado inicial", migrada?.descripcion)
            assertEquals(5_000_000L, migrada?.montoCentavos)
            assertNull(migrada?.rutaComprobante)

            val conComprobante = migrada!!.copy(rutaComprobante = "/files/comprobantes/test.jpg")
            roomDb.transaccionDao().guardar(conComprobante)
            assertEquals(
                "/files/comprobantes/test.jpg",
                roomDb.transaccionDao().obtenerPorId(transaccionId)?.rutaComprobante,
            )

            val meta = MetaAhorroEntity(
                id = UUID.randomUUID(),
                nombre = "Fondo emergencia",
                montoObjetivoCentavos = 100_000_000L,
                montoAhorradoCentavos = 25_000_000L,
                perfilId = perfilId,
                fechaLimiteEpochDay = null,
                colorHex = "#34D399",
                actualizadoEn = 2_000L,
                eliminadoEn = null,
                estadoSync = EstadoSincronizacion.PENDIENTE_SUBIDA,
            )
            roomDb.metaAhorroDao().guardar(meta)
            val metas = roomDb.metaAhorroDao().obtenerTodosParaSync()
            assertEquals(1, metas.size)
            assertEquals("Fondo emergencia", metas.single().nombre)
        } finally {
            roomDb.close()
        }
    }
}
