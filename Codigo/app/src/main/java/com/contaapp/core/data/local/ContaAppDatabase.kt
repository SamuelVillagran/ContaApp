package com.contaapp.core.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.contaapp.core.data.local.dao.BorradorVozDao
import com.contaapp.core.data.local.dao.CategoriaDao
import com.contaapp.core.data.local.dao.MetaAhorroDao
import com.contaapp.core.data.local.dao.MetodoPagoDao
import com.contaapp.core.data.local.dao.PerfilDao
import com.contaapp.core.data.local.dao.PresupuestoDao
import com.contaapp.core.data.local.dao.TransaccionDao
import com.contaapp.core.data.local.entity.BorradorVozEntity
import com.contaapp.core.data.local.entity.CategoriaEntity
import com.contaapp.core.data.local.entity.MetaAhorroEntity
import com.contaapp.core.data.local.entity.MetodoPagoEntity
import com.contaapp.core.data.local.entity.PerfilEntity
import com.contaapp.core.data.local.entity.PresupuestoEntity
import com.contaapp.core.data.local.entity.TransaccionEntity

@Database(
    entities = [
        PerfilEntity::class,
        CategoriaEntity::class,
        MetodoPagoEntity::class,
        TransaccionEntity::class,
        PresupuestoEntity::class,
        BorradorVozEntity::class,
        MetaAhorroEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
@TypeConverters(ConvertoresRoom::class)
abstract class ContaAppDatabase : RoomDatabase() {

    abstract fun perfilDao(): PerfilDao
    abstract fun categoriaDao(): CategoriaDao
    abstract fun metodoPagoDao(): MetodoPagoDao
    abstract fun transaccionDao(): TransaccionDao
    abstract fun presupuestoDao(): PresupuestoDao
    abstract fun borradorVozDao(): BorradorVozDao
    abstract fun metaAhorroDao(): MetaAhorroDao

    companion object {
        private const val NOMBRE_BASE_DATOS = "contaapp.db"

        val MIGRACION_1_A_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transacciones ADD COLUMN ruta_comprobante TEXT")
            }
        }

        val MIGRACION_2_A_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `metas_ahorro` (
                        `id` TEXT NOT NULL,
                        `nombre` TEXT NOT NULL,
                        `monto_objetivo_centavos` INTEGER NOT NULL,
                        `monto_ahorrado_centavos` INTEGER NOT NULL,
                        `perfil_id` TEXT NOT NULL,
                        `fecha_limite_epoch_day` INTEGER,
                        `color_hex` TEXT NOT NULL,
                        `actualizado_en` INTEGER NOT NULL,
                        `eliminado_en` INTEGER,
                        `estado_sync` TEXT NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`perfil_id`) REFERENCES `perfiles`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_metas_ahorro_perfil_id` ON `metas_ahorro` (`perfil_id`)",
                )
            }
        }

        @Volatile
        private var instancia: ContaAppDatabase? = null

        fun obtenerInstancia(context: Context): ContaAppDatabase {
            return instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    ContaAppDatabase::class.java,
                    NOMBRE_BASE_DATOS,
                )
                    .addMigrations(MIGRACION_1_A_2, MIGRACION_2_A_3)
                    .build()
                    .also { creada ->
                        instancia = creada
                    }
            }
        }
    }
}
