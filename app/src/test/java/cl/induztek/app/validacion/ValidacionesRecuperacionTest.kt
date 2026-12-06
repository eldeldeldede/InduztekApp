package cl.induztek.app.validacion

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidacionesRecuperacionTest {

    @Test
    fun codigoDeSeisDigitosEsValido() {
        assertNull(ValidacionesFormulario.codigoRecuperacion("123456"))
        assertNull(ValidacionesFormulario.codigoRecuperacion(" 004821 "))
    }

    @Test
    fun codigoConLetrasODeOtroLargoSeRechaza() {
        assertNotNull(ValidacionesFormulario.codigoRecuperacion("12345"))
        assertNotNull(ValidacionesFormulario.codigoRecuperacion("1234567"))
        assertNotNull(ValidacionesFormulario.codigoRecuperacion("12a456"))
    }
}
