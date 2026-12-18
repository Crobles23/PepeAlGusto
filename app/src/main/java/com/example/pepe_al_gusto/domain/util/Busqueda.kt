package com.example.pepe_al_gusto.domain.util

import java.text.Normalizer
import java.util.Locale

// Unifica mayúsculas y tildes para facilitar las búsquedas.
private fun normalizar(texto: String): String =
    Normalizer.normalize(texto.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(Regex("""\p{M}+"""), "")

// Comprueba que todas las palabras buscadas aparezcan entre los campos.
fun coincideBusqueda(consulta: String, vararg campos: String): Boolean {
    val palabras = normalizar(consulta).trim().split(Regex("""\s+"""))
    val texto = normalizar(campos.joinToString(" "))
    return palabras.all { texto.contains(it) }
}
