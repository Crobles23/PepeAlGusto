package com.example.pepe_al_gusto.domain.usecase.pedido

import com.example.pepe_al_gusto.domain.repository.PedidoRepository

// Quita la orden y sus líneas después de confirmar en pantalla.
class EliminarPedidoUseCase(private val repository: PedidoRepository) {
    suspend operator fun invoke(id: Long) = repository.eliminar(id)
}
