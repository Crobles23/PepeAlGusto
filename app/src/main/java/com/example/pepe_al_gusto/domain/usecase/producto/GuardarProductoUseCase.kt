package com.example.pepe_al_gusto.domain.usecase.producto

import com.example.pepe_al_gusto.domain.model.Producto
import com.example.pepe_al_gusto.domain.model.ValidacionException
import com.example.pepe_al_gusto.domain.repository.ProductoRepository
import com.example.pepe_al_gusto.domain.util.Dinero

// Valida los datos antes de registrar o modificar un producto.
class GuardarProductoUseCase(private val repository: ProductoRepository) {
    suspend operator fun invoke(producto: Producto): Long {
        // Quita espacios sobrantes antes de validar los textos del formulario.
        val datos = producto.copy(
            nombre = producto.nombre.trim(),
            descripcion = producto.descripcion.trim()
        )
        // Revisa los campos obligatorios, sus longitudes, el precio y la imagen.
        if (datos.nombre.isBlank()) throw ValidacionException("Ingresa el nombre del producto.")
        if (datos.nombre.length > 100) throw ValidacionException("El nombre admite hasta 100 caracteres.")
        if (datos.descripcion.length > 500) throw ValidacionException("La descripción admite hasta 500 caracteres.")
        if (datos.precioCentimos !in 1..Dinero.PRECIO_MAXIMO_CENTIMOS) {
            throw ValidacionException("Ingresa un precio mayor que cero y de hasta S/ 1000000.00.")
        }
        if (datos.precioRegularCentimos != null &&
            datos.precioRegularCentimos !in (datos.precioCentimos + 1)..Dinero.PRECIO_MAXIMO_CENTIMOS) {
            throw ValidacionException("El precio regular debe ser mayor que el precio de venta.")
        }
        if (datos.imagen.isBlank()) throw ValidacionException("Selecciona una imagen para el producto.")
        if (datos.id != 0L && repository.obtener(datos.id)?.retirado != false) {
            throw ValidacionException("El producto ya no está en la carta.")
        }
        return repository.guardar(datos)
    }
}
