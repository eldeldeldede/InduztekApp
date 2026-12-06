package cl.induztek.app.validacion

import junit.framework.TestCase.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CrearCuentaTest {
    @Test
    fun nombreUsuiarioVacioDaError(){
        assertEquals("Ingresa el nombre (mínimo 3 caracteres)", ValidacionesFormulario.nombreUsuario(""))
    }

    @Test
    fun correoVacioDaError(){
        assertEquals("El correo es obligatorio", ValidacionesFormulario.correo(""))
    }

    @Test
    fun correoSinFormatoDaError(){
        assertEquals("Ingresa un correo válido", ValidacionesFormulario.correo("ana.induztek.cl"))
    }

    @Test
    fun contrasenaVaciaDaError(){
        assertEquals("La contraseña es obligatoria", ValidacionesFormulario.clave(""))
    }

    @Test
    fun datosCorrectos(){
        assertNull(ValidacionesFormulario.nombreUsuario("Gonzalo"))
        assertNull(ValidacionesFormulario.correo("gonzalo@induztek.cl"))
        assertNull(ValidacionesFormulario.clave("Induztek2027."))
    }

    @Test
    fun claveNuevaBuena(){
        assertNull(ValidacionesFormulario.claveNueva("Induztek2027","1234567"))
    }

    @Test
    fun claveNuevaMala(){
        assertEquals("Debe tener al menos 8 caracteres", ValidacionesFormulario.claveNueva("Induzet", "1234567"))
    }
}