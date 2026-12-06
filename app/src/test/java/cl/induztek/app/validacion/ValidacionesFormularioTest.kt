package cl.induztek.app.validacion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidacionesFormularioTest {

    @Test
    fun correoVacioOConFormatoIncorrectoDaError() {
        assertEquals("El correo es obligatorio", ValidacionesFormulario.correo(""))
        assertEquals("Ingresa un correo válido", ValidacionesFormulario.correo("ana.induztek.cl"))
        assertNull(ValidacionesFormulario.correo("ana@induztek.cl"))
    }

    @Test
    fun claveVaciaDaError() {
        assertEquals("La contraseña es obligatoria", ValidacionesFormulario.clave(""))
        assertNull(ValidacionesFormulario.clave("Induztek2026"))
    }

    @Test
    fun tagRevisaLargoYCaracteres() {
        assertEquals("El TAG es obligatorio", ValidacionesFormulario.tag(" "))
        assertEquals("Máximo 20 caracteres", ValidacionesFormulario.tag("123456789012345678901"))
        assertEquals("Solo letras, números, guion, punto o guion bajo", ValidacionesFormulario.tag("TR-01#"))
        assertNull(ValidacionesFormulario.tag("12345678901234567890"))
        assertNull(ValidacionesFormulario.tag("TR-01"))
    }

    @Test
    fun anioFabricacionUsaElAnioActualRecibido() {
        assertNull(ValidacionesFormulario.anioFabricacion("", 2026))
        assertEquals("Ingresa un año válido", ValidacionesFormulario.anioFabricacion("abc", 2026))
        assertEquals("El año debe estar entre 1900 y 2026", ValidacionesFormulario.anioFabricacion("1899", 2026))
        assertEquals("El año debe estar entre 1900 y 2026", ValidacionesFormulario.anioFabricacion("2027", 2026))
        assertNull(ValidacionesFormulario.anioFabricacion("2026", 2026))
    }

    @Test
    fun numeroPositivoOpcionalPermiteVacio() {
        assertNull(ValidacionesFormulario.numeroPositivoOpcional(""))
        assertEquals("Ingresa un número válido", ValidacionesFormulario.numeroPositivoOpcional("diez"))
        assertEquals("Debe ser mayor que cero", ValidacionesFormulario.numeroPositivoOpcional("0"))
        assertNull(ValidacionesFormulario.numeroPositivoOpcional("12,5"))
    }

    @Test
    fun temperaturaYHumedadRespetanSusRangos() {
        assertEquals("Ingresa la temperatura en °C", ValidacionesFormulario.temperatura(""))
        assertEquals("Temperatura fuera de rango (-30 a 60 °C)", ValidacionesFormulario.temperatura("61"))
        assertNull(ValidacionesFormulario.temperatura("18,5"))
        assertEquals("Ingresa la humedad en %", ValidacionesFormulario.humedad("x"))
        assertEquals("La humedad debe estar entre 0 y 100 %", ValidacionesFormulario.humedad("101"))
        assertNull(ValidacionesFormulario.humedad("55"))
    }

    @Test
    fun medicionNoAceptaNegativos() {
        assertEquals("Ingresa la lectura", ValidacionesFormulario.medicion("", "la lectura"))
        assertEquals("la lectura no puede ser negativo", ValidacionesFormulario.medicion("-1", "la lectura"))
        assertNull(ValidacionesFormulario.medicion("0", "la lectura"))
    }

    @Test
    fun medicionPositivaNoAceptaCero() {
        assertEquals("Ingresa la relación", ValidacionesFormulario.medicionPositiva("", "la relación"))
        assertEquals("la relación debe ser mayor que cero", ValidacionesFormulario.medicionPositiva("0", "la relación"))
        assertNull(ValidacionesFormulario.medicionPositiva("2,5", "la relación"))
    }

    @Test
    fun medicionEnRangoMuestraLosLimites() {
        assertEquals("Ingresa la tensión", ValidacionesFormulario.medicionEnRango("", "la tensión", 0.25, 15.0, "kV"))
        assertEquals(
            "la tensión fuera de rango (0,25 a 15 kV)",
            ValidacionesFormulario.medicionEnRango("20", "la tensión", 0.25, 15.0, "kV")
        )
        assertNull(ValidacionesFormulario.medicionEnRango("5", "la tensión", 0.25, 15.0, "kV"))
    }

    @Test
    fun posicionCambiadorEntre1y33() {
        assertEquals("Ingresa la posición como número entero", ValidacionesFormulario.posicionCambiador("3,5"))
        assertEquals("La posición debe estar entre 1 y 33", ValidacionesFormulario.posicionCambiador("34"))
        assertNull(ValidacionesFormulario.posicionCambiador("17"))
    }

    @Test
    fun motivoNecesitaAlMenosCincoCaracteres() {
        assertEquals("El motivo es obligatorio", ValidacionesFormulario.motivo(""))
        assertEquals("Describe el motivo (mínimo 5 caracteres)", ValidacionesFormulario.motivo("malo"))
        assertNull(ValidacionesFormulario.motivo("Lectura fuera de rango"))
    }

    @Test
    fun numeroOtAceptaMinusculas() {
        assertEquals("El número de OT es obligatorio", ValidacionesFormulario.numeroOt(""))
        assertEquals("Formato esperado: OT-2026-1187", ValidacionesFormulario.numeroOt("OT-26-1187"))
        assertNull(ValidacionesFormulario.numeroOt("ot-2026-1187"))
    }

    @Test
    fun receptorDelActaNecesitaNombreYCargo() {
        assertEquals("Ingresa el nombre de quien recibe", ValidacionesFormulario.nombreReceptor("Al"))
        assertNull(ValidacionesFormulario.nombreReceptor("Marcela Fuentes"))
        assertEquals("Ingresa el cargo de quien recibe", ValidacionesFormulario.cargoReceptor(""))
        assertNull(ValidacionesFormulario.cargoReceptor("Jefa de Mantenimiento"))
    }

    @Test
    fun claveNuevaRevisaLargoYQueSeaDistinta() {
        assertEquals("La nueva contraseña es obligatoria", ValidacionesFormulario.claveNueva("", "Induztek2026"))
        assertEquals("Debe tener al menos 6 caracteres", ValidacionesFormulario.claveNueva("12345", "Induztek2026"))
        assertEquals("Debe ser distinta de la contraseña actual", ValidacionesFormulario.claveNueva("Induztek2026", "Induztek2026"))
        assertNull(ValidacionesFormulario.claveNueva("123456", "Induztek2026"))
    }

    @Test
    fun confirmacionDebeCoincidir() {
        assertEquals("Repite la nueva contraseña", ValidacionesFormulario.confirmacionClave("Segura2026", ""))
        assertEquals("Las contraseñas no coinciden", ValidacionesFormulario.confirmacionClave("Segura2026", "Otra2026"))
        assertNull(ValidacionesFormulario.confirmacionClave("Segura2026", "Segura2026"))
    }

    @Test
    fun codigoRecuperacionVacioDaError() {
        assertEquals("Ingresa el código que te llegó por correo", ValidacionesFormulario.codigoRecuperacion(""))
    }

    @Test
    fun nombreUsuarioNecesitaTresCaracteres() {
        assertNotNull(ValidacionesFormulario.nombreUsuario("Al"))
        assertNull(ValidacionesFormulario.nombreUsuario("Ana Pérez"))
    }

    @Test
    fun telefonoEsOpcionalPeroDebeSerValido() {
        assertNull(ValidacionesFormulario.telefono(""))
        assertEquals("Teléfono inválido", ValidacionesFormulario.telefono("12345"))
        assertEquals("Teléfono inválido", ValidacionesFormulario.telefono("+56 9 1234 abcd"))
        assertNull(ValidacionesFormulario.telefono("+56 9 1234 5678"))
    }
}
