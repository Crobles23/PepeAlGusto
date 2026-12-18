package com.example.pepe_al_gusto.presentation.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType

// Campo de formulario reutilizable con etiqueta y tipo de teclado.
@Composable
fun CampoTexto(
    valor: String, alCambiar: (String) -> Unit, etiqueta: String, tag: String,
    habilitado: Boolean = true, teclado: KeyboardType = KeyboardType.Text,
    variasLineas: Boolean = false
) {
    OutlinedTextField(
        value = valor, onValueChange = alCambiar, label = { Text(etiqueta) },
        enabled = habilitado, singleLine = !variasLineas,
        minLines = if (variasLineas) 2 else 1,
        keyboardOptions = KeyboardOptions(keyboardType = teclado, imeAction = if (variasLineas) ImeAction.Default else ImeAction.Next),
        modifier = Modifier.fillMaxWidth().testTag(tag)
    )
}

// Campo de búsqueda que cierra el teclado al pulsar la acción Listo.
@Composable
fun CampoBusqueda(valor: String, alCambiar: (String) -> Unit, etiqueta: String, tag: String) {
    val foco = LocalFocusManager.current
    OutlinedTextField(
        value = valor, onValueChange = alCambiar,
        label = { Text(etiqueta) }, singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { foco.clearFocus() }),
        modifier = Modifier.fillMaxWidth().testTag(tag)
    )
}

// Lista desplegable para elegir categorías, estados u otras opciones.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampoSeleccion(
    valor: String, etiqueta: String, opciones: List<Pair<String, String>>,
    alElegir: (String) -> Unit, tag: String, habilitado: Boolean = true
) {
    var abierto by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = abierto,
        onExpandedChange = { if (habilitado) abierto = it }
    ) {
        OutlinedTextField(
            value = valor, onValueChange = {}, readOnly = true,
            label = { Text(etiqueta) }, singleLine = true, enabled = habilitado,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(abierto) },
            modifier = Modifier.fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).testTag(tag)
        )
        ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEach { (id, nombre) ->
                DropdownMenuItem(
                    text = { Text(nombre) },
                    onClick = { alElegir(id); abierto = false },
                    modifier = Modifier.testTag(tag + "_" + id)
                )
            }
        }
    }
}
