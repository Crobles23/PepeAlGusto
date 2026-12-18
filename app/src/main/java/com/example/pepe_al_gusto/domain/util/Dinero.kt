package com.example.pepe_al_gusto.domain.util

import java.math.BigDecimal
import java.util.Locale

// Convierte y muestra importes sin usar decimales de tipo Double.
object Dinero {
    const val PRECIO_MAXIMO_CENTIMOS = 100_000_000L

    // Acepta punto o coma decimal y convierte el texto a céntimos exactos.
    fun leer(texto: String): Long? {
        val valor = texto.trim()
        if (!valor.matches(Regex("""[0-9]+([.,][0-9]{1,2})?"""))) return null
        return try {
            BigDecimal(valor.replace(',', '.')).movePointRight(2).longValueExact()
        } catch (_: ArithmeticException) {
            null
        } catch (_: NumberFormatException) {
            null
        }
    }

    // Devuelve el importe sin símbolo para cargarlo en el formulario.
    fun editar(centimos: Long): String = BigDecimal.valueOf(centimos, 2).toPlainString()

    // Presenta el importe en soles con dos decimales.
    fun mostrar(centimos: Long): String =
        "S/ " + String.format(Locale.ROOT, "%.2f", BigDecimal.valueOf(centimos, 2))
}
