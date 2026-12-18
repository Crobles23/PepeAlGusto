package com.example.pepe_al_gusto.presentation.producto

import com.example.pepe_al_gusto.domain.model.Categoria
import com.example.pepe_al_gusto.domain.model.Producto
import com.example.pepe_al_gusto.domain.util.coincideBusqueda

// Mantiene los valores que se están escribiendo en el formulario.
data class ProductoFormState(
    val id: Long = 0,
    val codigo: String = "",
    val nombre: String = "",
    val descripcion: String = "",
    val categoria: Categoria = Categoria.PASTAS,
    val precio: String = "",
    val imagen: String = "",
    val disponible: Boolean = true,
    val precioRegular: String = ""
)

// Reúne los productos, los filtros y los mensajes que necesita la pantalla.
data class ProductoState(
    val productos: List<Producto> = emptyList(),
    val busqueda: String = "",
    val categoria: Categoria? = null,
    val mostrarFormulario: Boolean = false,
    val formulario: ProductoFormState = ProductoFormState(),
    val cargando: Boolean = true,
    val procesando: Boolean = false,
    val error: String? = null,
    val errorCarga: String? = null,
    val mensaje: String? = null
) {
    // Aplica la categoría elegida y la búsqueda sobre la carta cargada.
    val resultados get() = productos.filter {
        (categoria == null || it.categoria == categoria) &&
            coincideBusqueda(busqueda, it.codigo, it.nombre, it.descripcion, it.categoria.nombre)
    }
}
