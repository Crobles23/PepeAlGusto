package com.example.pepe_al_gusto.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// Tabla de productos: el código es único y no distingue mayúsculas.
@Entity(tableName = "productos", indices = [Index(value = ["codigo"], unique = true)])
data class ProductoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val codigo: String,
    val nombre: String,
    val descripcion: String,
    val categoria: String,
    val precioCentimos: Long,
    val imagen: String,
    val disponible: Boolean,
    @ColumnInfo(defaultValue = "0") val retirado: Boolean = false,
    val precioRegularCentimos: Long? = null
)
