package com.example.pepe_al_gusto.domain.usecase.pedido

import com.example.pepe_al_gusto.domain.repository.PedidoRepository

// Registra cuándo se entregó un pedido listo.
class EntregarPedidoUseCase(private val repository: PedidoRepository) {
    suspend operator fun invoke(id: Long) = repository.entregar(id, System.currentTimeMillis())
}
