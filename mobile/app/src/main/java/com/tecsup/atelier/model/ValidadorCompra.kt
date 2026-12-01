package com.tecsup.atelier.model

import java.util.Calendar

/** Validaciones puras (sin Android) para los formularios de direcciones y pagos. */
object ValidadorCompra {
    fun soloDigitos(texto: String): String = texto.filter(Char::isDigit)

    fun luhnValido(numero: String): Boolean {
        val d = soloDigitos(numero)
        if (d.length !in 13..19) return false
        var suma = 0
        d.reversed().forEachIndexed { i, c ->
            var n = c - '0'
            if (i % 2 == 1) {
                n *= 2
                if (n > 9) n -= 9
            }
            suma += n
        }
        return suma % 10 == 0
    }

    fun marcaTarjeta(numero: String): String {
        val d = soloDigitos(numero)
        return when {
            d.startsWith("4") -> "Visa"
            d.length >= 2 && d.take(2).toInt() in 51..55 -> "Mastercard"
            d.length >= 4 && d.take(4).toInt() in 2221..2720 -> "Mastercard"
            d.startsWith("34") || d.startsWith("37") -> "American Express"
            d.startsWith("36") || d.startsWith("38") -> "Diners Club"
            else -> "Tarjeta"
        }
    }

    /** Acepta MM/AA. [mesActual] y [anioActual] (2 dígitos) se inyectan para poder probarlo. */
    fun vencimientoValido(
        texto: String,
        mesActual: Int = Calendar.getInstance().get(Calendar.MONTH) + 1,
        anioActual: Int = Calendar.getInstance().get(Calendar.YEAR) % 100
    ): Boolean {
        val m = Regex("^(\\d{2})/(\\d{2})$").matchEntire(texto.trim()) ?: return false
        val mes = m.groupValues[1].toInt()
        val anio = m.groupValues[2].toInt()
        if (mes !in 1..12) return false
        return anio > anioActual || (anio == anioActual && mes >= mesActual)
    }

    fun celularPeruValido(texto: String): Boolean =
        soloDigitos(texto).let { it.length == 9 && it.startsWith("9") }
}
