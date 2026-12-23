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
import com.contaapp.core.data.local.dao.MetodoPagoDao
import com.contaapp.core.data.local.dao.PerfilDao
import com.contaapp.core.data.local.dao.PresupuestoDao
import com.contaapp.core.data.local.dao.TransaccionDao
import com.contaapp.core.data.local.entity.BorradorVozEntity
import com.contaapp.core.data.local.entity.CategoriaEntity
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
    ],
    version = 2,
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

    companion object {
        private const val NOMBRE_BASE_DATOS = "contaapp.db"

        val MIGRACION_1_A_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transacciones ADD COLUMN ruta_comprobante TEXT")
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
                    .addMigrations(MIGRACION_1_A_2)
                    .build()
                    .also { creada ->
                        instancia = creada
                    }
            }
        }
    }
}
