package com.example.pepe_al_gusto.data.local

import com.example.pepe_al_gusto.domain.model.*

// Transforma los productos guardados en modelos del dominio.
fun ProductoEntity.toDomain() = Producto(
    id, codigo, nombre, descripcion, Categoria.valueOf(categoria),
    precioCentimos, imagen, disponible, retirado, precioRegularCentimos
)

// Prepara un producto del dominio para guardarlo en Room.
fun Producto.toEntity() = ProductoEntity(
    id, codigo, nombre, descripcion, categoria.name, precioCentimos, imagen, disponible, retirado, precioRegularCentimos
)

// Convierte la cabecera del pedido a su entidad de almacenamiento.
fun Pedido.toEntity() = PedidoEntity(
    id, cliente, tipoAtencion.name, mesa, estado.name, observaciones, fechaCreacion, fechaEntrega
)

// Relaciona una línea del dominio con el pedido que la contiene.
fun DetallePedido.toEntity(pedidoId: Long) = DetallePedidoEntity(
    id, pedidoId, productoId, codigoProducto, nombreProducto, cantidad, precioUnitarioCentimos
)

// Reconstruye el pedido completo y ordena sus líneas por identificador.
fun PedidoConDetalles.toDomain() = Pedido(
    pedido.id, pedido.cliente, TipoAtencion.valueOf(pedido.tipoAtencion), pedido.mesa,
    EstadoPedido.valueOf(pedido.estado), pedido.observaciones, pedido.fechaCreacion,
    detalles.sortedBy { it.id }.map {
        DetallePedido(it.id, it.productoId, it.codigoProducto, it.nombreProducto, it.cantidad, it.precioUnitarioCentimos)
    },
    pedido.fechaEntrega
)
