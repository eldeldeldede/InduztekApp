package cl.induztek.app.validacion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidadorRutTest {

    @Test
    fun rutsDelAnexo9SonValidos() {
        assertTrue(ValidadorRut.esValido("76.482.915-8"))
        assertTrue(ValidadorRut.esValido("96.731.540-0"))
        assertTrue(ValidadorRut.esValido("77.105.362-9"))
    }

    @Test
    fun rechazaDigitoVerificadorIncorrecto() {
        assertFalse(ValidadorRut.esValido("76.482.915-9"))
        assertFalse(ValidadorRut.esValido("96.731.540-1"))
    }

    @Test
    fun formateaConPuntosYGuion() {
        assertEquals("76.482.915-8", ValidadorRut.formatear("764829158"))
        assertEquals("96.731.540-0", ValidadorRut.formatear("96731540-0"))
    }

    @Test
    fun calculaElDigitoVerificadorConKyCero() {
        assertEquals('8', ValidadorRut.calcularDigito("76482915"))
        assertEquals('K', ValidadorRut.calcularDigito("10000013"))
        assertEquals('0', ValidadorRut.calcularDigito("96731540"))
    }

    @Test
    fun rutMuyCortoOConLetrasNoEsValido() {
        assertFalse(ValidadorRut.esValido("1"))
        assertFalse(ValidadorRut.esValido("123-4"))
    }

    @Test
    fun formateaMientrasSeEscribe() {
        assertEquals("7", ValidadorRut.formatearEntrada("7"))
        assertEquals("76.482.915-8", ValidadorRut.formatearEntrada("7648291589"))
        assertEquals("1", ValidadorRut.formatear(" 1 "))
    }

    @Test
    fun errorDelRutVacioOInvalido() {
        assertEquals("El RUT es obligatorio", ValidadorRut.error(""))
        assertEquals("RUT inválido (revisa el dígito verificador)", ValidadorRut.error("76.482.915-9"))
        assertNull(ValidadorRut.error("76.482.915-8"))
    }
}
