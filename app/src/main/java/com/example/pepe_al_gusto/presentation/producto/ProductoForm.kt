package com.example.pepe_al_gusto.presentation.producto

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.pepe_al_gusto.domain.model.Categoria
import com.example.pepe_al_gusto.presentation.components.*

// Formulario para registrar o editar los datos y la foto de un producto.
@Composable
fun ProductoForm(state: ProductoState, viewModel: ProductoViewModel) {
    val form = state.formulario
    val habilitado = !state.procesando
    var fotosAbiertas by remember { mutableStateOf(false) }
    // El selector concede acceso a la imagen elegida. Al guardar se copia al espacio privado de la app.
    val elegirFoto = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) viewModel.cambiarImagen(uri.toString())
    }

    // Conecta los campos del producto con el borrador del ViewModel.
    FormularioBase(
        titulo = if (form.id == 0L) "Registrar producto" else "Editar producto",
        procesando = state.procesando, error = state.error,
        alVolver = viewModel::cancelar, alGuardar = viewModel::guardar, tagGuardar = "guardar_producto"
    ) {
        ImagenProducto(form.imagen, "Foto del producto",
            Modifier.fillMaxWidth().height(180.dp).testTag("producto_imagen"))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                enabled = habilitado, modifier = Modifier.weight(1f).testTag("seleccionar_foto"),
                onClick = { elegirFoto.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }
            ) { Text("Elegir foto") }
            TextButton(
                enabled = habilitado, modifier = Modifier.weight(1f).testTag("fotos_incluidas"),
                onClick = { fotosAbiertas = true }
            ) { Text("Imágenes incluidas") }
        }
        // El código se asigna al guardar el producto por primera vez.
        Text(
            text = if (form.id == 0L) "El código se generará al guardar." else "Código: ${form.codigo}",
            style = MaterialTheme.typography.bodyMedium
        )
        CampoTexto(form.nombre, { viewModel.cambiarFormulario(form.copy(nombre = it)) },
            "Nombre", "producto_nombre", habilitado)
        CampoSeleccion(
            form.categoria.nombre, "Categoría", Categoria.entries.map { it.name to it.nombre },
            { viewModel.cambiarFormulario(form.copy(categoria = Categoria.valueOf(it))) },
            "producto_categoria", habilitado
        )
        CampoTexto(form.precio, { viewModel.cambiarFormulario(form.copy(precio = it)) },
            "Precio (S/)", "producto_precio", habilitado, KeyboardType.Decimal)
        CampoTexto(form.precioRegular, { viewModel.cambiarFormulario(form.copy(precioRegular = it)) },
            "Precio regular (opcional)", "producto_precio_regular", habilitado, KeyboardType.Decimal)
        CampoTexto(form.descripcion, { viewModel.cambiarFormulario(form.copy(descripcion = it)) },
            "Descripción (opcional)", "producto_descripcion", habilitado, variasLineas = true)
    }
    // Actualiza la foto del borrador al elegir una imagen incluida.
    if (fotosAbiertas) ElegirFotoIncluida(
        alElegir = { viewModel.cambiarImagen(it); fotosAbiertas = false },
        alCerrar = { fotosAbiertas = false }
    )
}
