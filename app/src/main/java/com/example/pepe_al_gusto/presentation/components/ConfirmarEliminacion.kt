package com.example.pepe_al_gusto.presentation.components

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

// Pide confirmar la eliminación antes de ejecutar la acción recibida.
@Composable
fun ConfirmarEliminacion(
    descripcion: String, alCancelar: () -> Unit, alConfirmar: () -> Unit,
    titulo: String = "Eliminar registro", textoConfirmar: String = "Eliminar"
) {
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text(titulo) },
        text = { Text(descripcion) },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar") } },
        confirmButton = {
            TextButton(onClick = alConfirmar, modifier = Modifier.testTag("confirmar_eliminar")) {
                Text(textoConfirmar, color = MaterialTheme.colorScheme.error)
            }
        }
    )
}
