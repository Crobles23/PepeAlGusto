package com.example.pepe_al_gusto.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.pepe_al_gusto.domain.model.Categoria

// La carta se carga una sola vez, al crear la base de datos.
internal object CartaInicial {
    private data class Entrada(
        val nombre: String, val categoria: Categoria, val precio: Long,
        val foto: String, val descripcion: String, val precioRegular: Long? = null
    )

    private val entradas = listOf(
        Entrada("Spaghetti a la boloñesa", Categoria.PASTAS, 2890, "spaghetti_bolonesa.jpg",
            "Salsa de tomate y carne de res con parmesano y albahaca fresca."),
        Entrada("Fettuccine Alfredo con pollo", Categoria.PASTAS, 3290, "fettuccine_alfredo.jpg",
            "Salsa cremosa de mantequilla y parmesano con pollo a la parrilla."),
        Entrada("Spaghetti a la carbonara", Categoria.PASTAS, 3090, "spaghetti_carbonara.jpg",
            "Huevo, guanciale, queso pecorino y un toque de pimienta negra."),
        Entrada("Lasaña clásica italiana", Categoria.PASTAS, 3490, "lasana_clasica.jpg",
            "Capas de pasta artesanal, carne de res, salsa boloñesa, bechamel y queso gratinado."),
        Entrada("Ravioles al pesto", Categoria.PASTAS, 3390, "ravioles_al_pesto.jpg",
            "Pasta rellena de ricotta y espinaca con pesto de albahaca y parmesano."),
        Entrada("Pizza Margherita", Categoria.PIZZAS, 2990, "pizza_margherita.jpg",
            "Tomate, mozzarella y albahaca fresca."),
        Entrada("Pizza Pepperoni", Categoria.PIZZAS, 3490, "pizza_pepperoni.jpg",
            "Mozzarella, salsa de tomate y pepperoni."),
        Entrada("Pizza cuatro quesos", Categoria.PIZZAS, 3690, "pizza_cuatro_quesos.jpg",
            "Mozzarella, parmesano, gorgonzola y provolone."),
        Entrada("Pizza Prosciutto e Funghi", Categoria.PIZZAS, 3590, "pizza_prosciutto_funghi.jpg",
            "Jamón, champiñones y mozzarella."),
        Entrada("Pizza vegetariana", Categoria.PIZZAS, 3290, "pizza_vegetariana.jpg",
            "Pimientos, champiñones, aceitunas y vegetales frescos."),
        Entrada("Combo Personal", Categoria.COMBOS, 3290, "combo_personal.jpg",
            "Spaghetti a la boloñesa\nLimonada clásica", 3680),
        Entrada("Combo Italiano", Categoria.COMBOS, 3990, "combo_italiano.jpg",
            "Fettuccine Alfredo con pollo\nPan al ajo\nMaracuyá natural", 4870),
        Entrada("Combo Amore", Categoria.COMBOS, 7990, "combo_amore.jpg",
            "Spaghetti a la carbonara\nRavioles al pesto\n2 limonadas frozen\n1 tiramisú clásico", 9950),
        Entrada("Combo Famiglia", Categoria.COMBOS, 14990, "combo_famiglia.jpg",
            "Spaghetti a la boloñesa\nFettuccine Alfredo con pollo\nSpaghetti a la carbonara\nLasaña clásica italiana\nPan al ajo\nPalitos de mozzarella\n4 limonadas clásicas", 17840),
        Entrada("Combo Especial Pepe al gusto", Categoria.COMBOS, 5490, "combo_especial_pepe.jpg",
            "Lasaña clásica italiana\nEnsalada caprese\nTé helado de durazno\nPanna cotta", 6860),
        Entrada("Pan al ajo", Categoria.COMPLEMENTOS, 690, "pan_al_ajo.jpg",
            "Pan artesanal tostado con mantequilla, ajo y perejil."),
        Entrada("Bruschettas italianas", Categoria.COMPLEMENTOS, 990, "bruschettas.jpg",
            "Pan crujiente con tomate fresco, albahaca y aceite de oliva."),
        Entrada("Ensalada caprese", Categoria.COMPLEMENTOS, 1290, "ensalada_caprese.jpg",
            "Tomate fresco, mozzarella, albahaca y aceite de oliva."),
        Entrada("Focaccia artesanal", Categoria.COMPLEMENTOS, 790, "focaccia.jpg",
            "Pan italiano al horno con aceite de oliva, romero y sal marina."),
        Entrada("Palitos de mozzarella", Categoria.COMPLEMENTOS, 1190, "palitos_mozzarella.jpg",
            "Mozzarella empanizada, acompañada de salsa de tomate."),
        Entrada("Tiramisú clásico", Categoria.POSTRES, 1490, "tiramisu.jpg",
            "Bizcocho al café con crema de mascarpone y cacao."),
        Entrada("Panna cotta", Categoria.POSTRES, 1290, "panna_cotta.jpg",
            "Postre cremoso de vainilla con salsa de frutos rojos."),
        Entrada("Cannoli sicilianos", Categoria.POSTRES, 1390, "cannoli.jpg",
            "Masa crujiente rellena de crema dulce de ricotta."),
        Entrada("Gelato artesanal", Categoria.POSTRES, 1090, "gelato.jpg",
            "Helado italiano de chocolate, vainilla o fresa."),
        Entrada("Volcán de chocolate", Categoria.POSTRES, 1690, "volcan_chocolate.jpg",
            "Bizcocho caliente con centro de chocolate fundido y helado de vainilla."),
        Entrada("Limonada clásica", Categoria.BEBIDAS, 790, "limonada_clasica.jpg",
            "Limón recién exprimido, azúcar y hielo. 400 ml."),
        Entrada("Limonada frozen", Categoria.BEBIDAS, 990, "limonada_frozen.jpg",
            "Limonada natural licuada con hielo. 400 ml."),
        Entrada("Maracuyá natural", Categoria.BEBIDAS, 890, "maracuya.jpg",
            "Pulpa de maracuyá, de sabor tropical y ligeramente ácido. 400 ml."),
        Entrada("Té helado de durazno", Categoria.BEBIDAS, 790, "te_durazno.jpg",
            "Té frío de durazno con hielo y rodajas de fruta. 400 ml."),
        Entrada("Agua mineral", Categoria.BEBIDAS, 490, "agua_mineral.jpg",
            "Agua mineral con gas o sin gas. 500 ml.")
    )

    fun cargar(db: SupportSQLiteDatabase) {
        entradas.forEachIndexed { indice, entrada ->
            val codigo = "P" + (indice + 1).toString().padStart(3, '0')
            db.execSQL(
                "INSERT INTO productos (codigo, nombre, descripcion, categoria, precioCentimos, imagen, disponible, precioRegularCentimos) " +
                    "VALUES (?, ?, ?, ?, ?, ?, 1, ?)",
                arrayOf<Any?>(codigo, entrada.nombre, entrada.descripcion, entrada.categoria.name, entrada.precio,
                    "file:///android_asset/carta/" + entrada.foto, entrada.precioRegular)
            )
        }
    }
}
