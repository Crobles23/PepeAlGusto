package com.example.pepe_al_gusto.domain.repository

import com.example.pepe_al_gusto.domain.model.Pedido
import kotlinx.coroutines.flow.Flow

// Define cómo consultar, guardar y despachar pedidos.
interface PedidoRepository {
    // Entrega los pedidos actualizados a quienes observan la lista.
    fun observar(): Flow<List<Pedido>>
    suspend fun obtener(id: Long): Pedido?
    suspend fun guardar(pedido: Pedido): Long
    suspend fun marcarListo(id: Long)
    suspend fun entregar(id: Long, fecha: Long)
    suspend fun eliminar(id: Long)
}
