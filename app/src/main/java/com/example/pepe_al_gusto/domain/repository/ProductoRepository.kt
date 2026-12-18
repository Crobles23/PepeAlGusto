package com.example.pepe_al_gusto.domain.repository

import com.example.pepe_al_gusto.domain.model.Producto
import kotlinx.coroutines.flow.Flow

// Define las operaciones de productos sin depender de Room ni de Android.
interface ProductoRepository {
    // Entrega la lista de productos cada vez que cambian los datos.
    fun observar(): Flow<List<Producto>>
    suspend fun obtener(id: Long): Producto?
    suspend fun buscarPorCodigo(codigo: String): Producto?
    // Asigna un código al registrar y conserva el código al editar.
    suspend fun guardar(producto: Producto): Long
    // Quita el producto de la carta y conserva su vínculo con los pedidos guardados.
    suspend fun eliminar(producto: Producto)
}
