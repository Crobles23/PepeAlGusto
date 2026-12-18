package com.example.pepe_al_gusto.domain.model

// Indica si el pedido se atiende en la tienda o es para llevar.
enum class TipoAtencion(val nombre: String) {
    LOCAL("En la tienda"), LLEVAR("Para llevar")
}

// La preparación y la entrega quedan registradas por separado.
enum class EstadoPedido(val nombre: String) {
    CREADO("Creado"), LISTO("Listo"), ENTREGADO("Entregado")
}

// Una línea del pedido conserva el producto, la cantidad y el precio acordado.
data class DetallePedido(
    val id: Long = 0,
    val productoId: Long,
    val codigoProducto: String,
    val nombreProducto: String,
    val cantidad: Int,
    val precioUnitarioCentimos: Long
) {
    // Calcula el importe de la línea usando céntimos enteros.
    val subtotalCentimos: Long get() = cantidad * precioUnitarioCentimos
}

// Reúne los datos del cliente y las líneas que forman el pedido.
data class Pedido(
    val id: Long = 0,
    val cliente: String,
    val tipoAtencion: TipoAtencion,
    val mesa: String,
    val estado: EstadoPedido = EstadoPedido.CREADO,
    val observaciones: String,
    val fechaCreacion: Long = 0,
    val detalles: List<DetallePedido>,
    val fechaEntrega: Long? = null
) {
    // Suma los importes y las unidades de todas las líneas.
    val totalCentimos: Long get() = detalles.sumOf { it.subtotalCentimos }
    val cantidadUnidades: Int get() = detalles.sumOf { it.cantidad }
}
