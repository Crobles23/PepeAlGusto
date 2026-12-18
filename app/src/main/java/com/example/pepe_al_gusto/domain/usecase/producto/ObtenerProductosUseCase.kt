package com.example.pepe_al_gusto.domain.usecase.producto

import com.example.pepe_al_gusto.domain.repository.ProductoRepository
import kotlinx.coroutines.flow.map

// La carta omite los retirados. El detalle de pedidos puede consultar sus fotos.
class ObtenerProductosUseCase(private val repository: ProductoRepository) {
    operator fun invoke(incluirRetirados: Boolean = false) = repository.observar().map { productos ->
        if (incluirRetirados) productos else productos.filterNot { it.retirado }
    }
}
