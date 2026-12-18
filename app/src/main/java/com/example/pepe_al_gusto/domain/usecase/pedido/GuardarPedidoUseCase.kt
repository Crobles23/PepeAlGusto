package com.example.pepe_al_gusto.domain.usecase.pedido

import com.example.pepe_al_gusto.domain.model.*
import com.example.pepe_al_gusto.domain.repository.PedidoRepository
import com.example.pepe_al_gusto.domain.repository.ProductoRepository

// Comprueba las reglas del pedido antes de guardar la cabecera y el detalle.
class GuardarPedidoUseCase(
    private val repository: PedidoRepository,
    private val productos: ProductoRepository
) {
    suspend operator fun invoke(pedido: Pedido): Long {
        // Recupera el pedido original cuando se está modificando uno existente.
        val anterior = if (pedido.id == 0L) null else {
            repository.obtener(pedido.id) ?: throw ValidacionException("El pedido ya no está registrado.")
        }
        if (anterior != null && anterior.estado != EstadoPedido.CREADO) {
            throw ValidacionException("Solo puedes editar pedidos que todavía están en preparación.")
        }
        // Valida el cliente, la mesa y las observaciones según el tipo de atención.
        val cliente = pedido.cliente.trim()
        val mesa = if (pedido.tipoAtencion == TipoAtencion.LOCAL) pedido.mesa.trim() else ""
        if (cliente.isBlank()) throw ValidacionException("Ingresa el nombre o referencia del cliente.")
        if (cliente.length > 100) throw ValidacionException("El cliente admite hasta 100 caracteres.")
        if (pedido.tipoAtencion == TipoAtencion.LOCAL && mesa.isBlank()) {
            throw ValidacionException("Indica la mesa del pedido.")
        }
        if (mesa.length > 30) throw ValidacionException("La mesa admite hasta 30 caracteres.")
        if (pedido.observaciones.trim().length > 500) {
            throw ValidacionException("Las observaciones admiten hasta 500 caracteres.")
        }
        // Exige productos, limita las líneas y evita repetir el mismo producto.
        if (pedido.detalles.isEmpty()) throw ValidacionException("Agrega al menos un producto al pedido.")
        if (pedido.detalles.size > 50) throw ValidacionException("El pedido admite hasta 50 productos diferentes.")
        if (pedido.detalles.map { it.productoId }.distinct().size != pedido.detalles.size) {
            throw ValidacionException("Un producto solo debe aparecer una vez. Modifica su cantidad.")
        }

        // Revisa las cantidades y comprueba que cada línea corresponde a su producto.
        val detalles = pedido.detalles.map { detalle ->
            if (detalle.cantidad !in 1..99) {
                throw ValidacionException("La cantidad de cada producto debe estar entre 1 y 99.")
            }
            val producto = productos.obtener(detalle.productoId)
                ?: throw ValidacionException("Uno de los productos ya no está registrado.")
            val original = anterior?.detalles?.find { it.id == detalle.id && it.id != 0L }
            if (detalle.id != 0L && (original == null || original.productoId != detalle.productoId)) {
                throw ValidacionException("El detalle del pedido no es válido.")
            }
            if (original != null) {
                // La edición conserva el precio y nombre acordados en ese pedido.
                original.copy(cantidad = detalle.cantidad)
            } else {
                // Las líneas nuevas usan un producto disponible y su precio vigente.
                if (!producto.disponible) throw ValidacionException("Un producto seleccionado no está disponible.")
                if (detalle.precioUnitarioCentimos != producto.precioCentimos) {
                    throw ValidacionException("El precio de un producto cambió. Quítalo del detalle y vuelve a agregarlo.")
                }
                detalle.copy(
                    codigoProducto = producto.codigo,
                    nombreProducto = producto.nombre,
                    precioUnitarioCentimos = producto.precioCentimos
                )
            }
        }
        // Guarda los datos revisados y conserva la fecha de creación al editar.
        return repository.guardar(pedido.copy(
            cliente = cliente,
            mesa = mesa,
            estado = EstadoPedido.CREADO,
            observaciones = pedido.observaciones.trim(),
            fechaCreacion = anterior?.fechaCreacion ?: System.currentTimeMillis(),
            detalles = detalles,
            fechaEntrega = null
        ))
    }
}
