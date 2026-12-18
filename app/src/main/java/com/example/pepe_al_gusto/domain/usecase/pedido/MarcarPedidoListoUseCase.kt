package com.example.pepe_al_gusto.domain.usecase.pedido

import com.example.pepe_al_gusto.domain.repository.PedidoRepository

// Registra que el pedido terminó de prepararse.
class MarcarPedidoListoUseCase(private val repository: PedidoRepository) {
    suspend operator fun invoke(id: Long) = repository.marcarListo(id)
}
