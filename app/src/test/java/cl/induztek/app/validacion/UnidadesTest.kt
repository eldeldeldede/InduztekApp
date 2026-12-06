package cl.induztek.app.validacion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UnidadesTest {

    @Test
    fun conviertePrefijosDeOhm() {
        assertEquals(2000.0, Unidades.aMegaOhm(2.0, UnidadAislacion.GOHM), 1e-9)
        assertEquals(0.5, Unidades.aMegaOhm(500.0, UnidadAislacion.KOHM), 1e-9)
        assertEquals(1500.0, Unidades.aMicroOhm(1.5, UnidadBaja.MOHM), 1e-9)
        assertEquals(2.0, Unidades.aMiliOhm(2000.0, UnidadBaja.UOHM), 1e-9)
    }

    @Test
    fun parseaDecimalesConComaOPunto() {
        assertEquals(12.5, Unidades.parsearDecimal("12,5")!!, 1e-9)
        assertEquals(12.5, Unidades.parsearDecimal(" 12.5 ")!!, 1e-9)
        assertNull(Unidades.parsearDecimal(""))
        assertNull(Unidades.parsearDecimal("abc"))
        assertNull(Unidades.parsearDecimal("NaN"))
    }

    @Test
    fun formateaSinCerosSobrantes() {
        assertEquals("2,5", Unidades.formatear(2.50))
        assertEquals("3", Unidades.formatear(3.0))
        assertEquals("-1.234,5", Unidades.formatearLegible(-1234.5))
    }

    @Test
    fun formateaPorcentajeConSigno() {
        assertEquals("+12,5 %", Unidades.formatearPorcentaje(12.5))
        assertEquals("-3,0 %", Unidades.formatearPorcentaje(-3.0))
    }
}
