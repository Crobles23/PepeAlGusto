package com.example.pepe_al_gusto.presentation.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

// Estructura compartida de los formularios, con contenido desplazable y botón Guardar.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularioBase(
    titulo: String, procesando: Boolean, error: String?,
    alVolver: () -> Unit, alGuardar: () -> Unit, tagGuardar: String,
    total: String? = null, textoGuardar: String = "Guardar",
    contenido: @Composable ColumnScope.() -> Unit
) {
    val foco = LocalFocusManager.current
    // Evita salir con el botón Atrás mientras se está guardando.
    BackHandler { if (!procesando) alVolver() }
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(titulo) }, windowInsets = WindowInsets(0),
                navigationIcon = {
                    TextButton(onClick = alVolver, enabled = !procesando) { Text("Volver") }
                }
            )
        },
        // Mantiene visibles el total, los errores y la acción de guardar.
        bottomBar = {
            Surface(shadowElevation = 2.dp) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (total != null) Text("Total: " + total, style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.secondary)
                    if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
                    Button(
                        enabled = !procesando, modifier = Modifier.fillMaxWidth().testTag(tagGuardar),
                        onClick = { foco.clearFocus(); alGuardar() }
                    ) { Text(if (procesando) "Guardando..." else textoGuardar) }
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) { contenido() }
    }
}
