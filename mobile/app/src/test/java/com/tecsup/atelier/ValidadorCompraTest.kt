package com.tecsup.atelier

import com.tecsup.atelier.model.ValidadorCompra
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidadorCompraTest {
    @Test
    fun luhn_aceptaTarjetasDePruebaYRechazaInvalidas() {
        assertTrue(ValidadorCompra.luhnValido("4242 4242 4242 4242"))
        assertTrue(ValidadorCompra.luhnValido("5555555555554444"))
        assertFalse(ValidadorCompra.luhnValido("4242424242424241"))
        assertFalse(ValidadorCompra.luhnValido("1234"))
    }

    @Test
    fun marca_sePuedeDetectarPorPrefijo() {
        assertEquals("Visa", ValidadorCompra.marcaTarjeta("4242424242424242"))
        assertEquals("Mastercard", ValidadorCompra.marcaTarjeta("5555555555554444"))
        assertEquals("American Express", ValidadorCompra.marcaTarjeta("378282246310005"))
        assertEquals("Tarjeta", ValidadorCompra.marcaTarjeta("9999"))
    }

    @Test
    fun vencimiento_validaFormatoYVigencia() {
        assertTrue(ValidadorCompra.vencimientoValido("12/30", mesActual = 6, anioActual = 26))
        assertTrue(ValidadorCompra.vencimientoValido("06/26", mesActual = 6, anioActual = 26))
        assertFalse(ValidadorCompra.vencimientoValido("05/26", mesActual = 6, anioActual = 26))
        assertFalse(ValidadorCompra.vencimientoValido("13/30", mesActual = 6, anioActual = 26))
        assertFalse(ValidadorCompra.vencimientoValido("1230", mesActual = 6, anioActual = 26))
    }

    @Test
    fun celular_debeTener9DigitosYEmpezarEn9() {
        assertTrue(ValidadorCompra.celularPeruValido("987 654 321"))
        assertFalse(ValidadorCompra.celularPeruValido("887654321"))
        assertFalse(ValidadorCompra.celularPeruValido("98765"))
    }
}
