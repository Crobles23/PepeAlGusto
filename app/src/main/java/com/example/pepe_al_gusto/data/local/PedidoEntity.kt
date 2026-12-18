package com.example.pepe_al_gusto.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

// Tabla que guarda la cabecera del pedido y los datos de atención.
@Entity(tableName = "pedidos")
data class PedidoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cliente: String,
    val tipoAtencion: String,
    val mesa: String,
    val estado: String,
    val observaciones: String,
    val fechaCreacion: Long,
    val fechaEntrega: Long? = null
)

// Relaciona cada línea con su pedido y producto, sin duplicar el producto en un pedido.
@Entity(
    tableName = "detalle_pedido",
    indices = [
        Index(value = ["pedidoId"]),
        Index(value = ["productoId"]),
        Index(value = ["pedidoId", "productoId"], unique = true)
    ],
    foreignKeys = [
        ForeignKey(
            entity = PedidoEntity::class,
            parentColumns = ["id"], childColumns = ["pedidoId"],
            // Al borrar el pedido, también se borran sus líneas.
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProductoEntity::class,
            parentColumns = ["id"], childColumns = ["productoId"],
            // Impide borrar un producto que todavía figura en pedidos.
            onDelete = ForeignKey.RESTRICT
        )
    ]
)
data class DetallePedidoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pedidoId: Long,
    val productoId: Long,
    // El detalle conserva los datos del producto al momento de tomar el pedido.
    val codigoProducto: String,
    val nombreProducto: String,
    val cantidad: Int,
    val precioUnitarioCentimos: Long
)

// Permite consultar una cabecera junto con todas sus líneas en Room.
data class PedidoConDetalles(
    @Embedded val pedido: PedidoEntity,
    @Relation(parentColumn = "id", entityColumn = "pedidoId")
    val detalles: List<DetallePedidoEntity>
)
