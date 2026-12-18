package com.example.pepe_al_gusto

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.pepe_al_gusto.data.local.PepeDatabase
import com.example.pepe_al_gusto.data.local.ImagenesProducto
import com.example.pepe_al_gusto.data.repository.*
import com.example.pepe_al_gusto.domain.usecase.pedido.*
import com.example.pepe_al_gusto.domain.usecase.producto.*
import com.example.pepe_al_gusto.presentation.navigation.AppNavigation
import com.example.pepe_al_gusto.presentation.pedido.PedidoViewModel
import com.example.pepe_al_gusto.presentation.producto.ProductoViewModel
import com.example.pepe_al_gusto.ui.theme.PepeTheme

// Punto de entrada de la aplicación Android.
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Abre Room y conecta los repositorios con los datos y las imágenes.
        val database = PepeDatabase.obtener(applicationContext)
        val productos = ProductoRepositoryImpl(database.productoDao(), ImagenesProducto(applicationContext))
        val pedidos = PedidoRepositoryImpl(database.pedidoDao())
        // Crea los ViewModels y les entrega los casos de uso que necesitan.
        val factory = viewModelFactory {
            initializer {
                ProductoViewModel(
                    ObtenerProductosUseCase(productos), GuardarProductoUseCase(productos),
                    EliminarProductoUseCase(productos)
                )
            }
            initializer {
                PedidoViewModel(
                    ObtenerPedidosUseCase(pedidos), ObtenerProductosUseCase(productos),
                    GuardarPedidoUseCase(pedidos, productos), MarcarPedidoListoUseCase(pedidos),
                    EntregarPedidoUseCase(pedidos), EliminarPedidoUseCase(pedidos)
                )
            }
        }
        // Carga el tema de Pepe al gusto y la navegación de las pantallas.
        setContent {
            PepeTheme {
                val productoViewModel: ProductoViewModel = viewModel(factory = factory)
                val pedidoViewModel: PedidoViewModel = viewModel(factory = factory)
                AppNavigation(productoViewModel, pedidoViewModel)
            }
        }
    }
}
