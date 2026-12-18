package com.example.pepe_al_gusto.domain.model

// Categorías disponibles para organizar la carta.
enum class Categoria(val nombre: String) {
    PASTAS("Pastas"), PIZZAS("Pizzas"), COMBOS("Combos"),
    COMPLEMENTOS("Complementos"), POSTRES("Postres"), BEBIDAS("Bebidas")
}

// Datos del producto que utilizan los casos de uso y las pantallas.
data class Producto(
    val id: Long = 0,
    val codigo: String,
    val nombre: String,
    val descripcion: String,
    val categoria: Categoria,
    // Los precios se guardan en céntimos para evitar redondeos con Double.
    val precioCentimos: Long,
    val imagen: String,
    val disponible: Boolean = true,
    val retirado: Boolean = false,
    val precioRegularCentimos: Long? = null
)
