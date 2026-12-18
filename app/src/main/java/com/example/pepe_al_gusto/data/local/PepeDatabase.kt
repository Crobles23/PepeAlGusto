package com.example.pepe_al_gusto.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

// Productos, pedidos y detalle se guardan en el mismo archivo local.
@Database(entities = [ProductoEntity::class, PedidoEntity::class, DetallePedidoEntity::class],
    version = 1, exportSchema = true)
abstract class PepeDatabase : RoomDatabase() {
    abstract fun productoDao(): ProductoDao
    abstract fun pedidoDao(): PedidoDao

    companion object {
        @Volatile private var instancia: PepeDatabase? = null

        // Conserva una instancia para que todas las vistas observen los mismos datos.
        fun obtener(context: Context): PepeDatabase = instancia ?: synchronized(this) {
            instancia ?: Room.databaseBuilder(context.applicationContext, PepeDatabase::class.java, "pepe_al_gusto.db")
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) = CartaInicial.cargar(db)
                })
                .build().also { instancia = it }
        }
    }
}
