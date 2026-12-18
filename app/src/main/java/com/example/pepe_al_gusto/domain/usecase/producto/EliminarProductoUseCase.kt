package com.example.pepe_al_gusto.domain.usecase.producto

import com.example.pepe_al_gusto.domain.model.Producto
import com.example.pepe_al_gusto.domain.repository.ProductoRepository

// Quita un producto de la carta.
class EliminarProductoUseCase(private val repository: ProductoRepository) {
    suspend operator fun invoke(producto: Producto) = repository.eliminar(producto)
}
