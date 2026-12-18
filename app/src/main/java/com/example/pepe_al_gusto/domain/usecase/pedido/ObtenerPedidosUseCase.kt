package com.example.pepe_al_gusto.domain.usecase.pedido

import com.example.pepe_al_gusto.domain.repository.PedidoRepository

// Obtiene los pedidos y sus líneas como una lista que se actualiza.
class ObtenerPedidosUseCase(private val repository: PedidoRepository) {
    operator fun invoke() = repository.observar()
}
