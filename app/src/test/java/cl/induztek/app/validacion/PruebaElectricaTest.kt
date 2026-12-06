package cl.induztek.app.validacion

import cl.induztek.app.model.Instrumento
import cl.induztek.app.model.TipoResultado.APROBADO
import cl.induztek.app.model.TipoResultado.OBSERVADO
import cl.induztek.app.model.TipoResultado.RECHAZADO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PruebaElectricaTest {

    @Test
    fun cadaCodigoEntregaSuPrueba() {
        assertEquals(PruebaAislacion, PruebaElectrica.desdeCodigo("AISLACION"))
        assertEquals(PruebaContactos, PruebaElectrica.desdeCodigo("CONTACTOS"))
        assertNull(PruebaElectrica.desdeCodigo("NO_EXISTE"))
        assertEquals(5, PruebaElectrica.todas.size)
    }

    @Test
    fun aislacionCalculaElIndiceDePolarizacion() {
        val evaluacion = EvaluadorPrueba.evaluar("AISLACION", mapOf("LECTURA_1MIN" to 1000.0, "LECTURA_10MIN" to 2500.0))
        assertEquals(APROBADO, evaluacion.resultado)
        assertEquals("IP = 2,5", evaluacion.detalle)
    }

    @Test
    fun aislacionSinLecturasNoTieneResultado() {
        assertNull(EvaluadorPrueba.evaluar("AISLACION", emptyMap()).resultado)
        assertNull(EvaluadorPrueba.evaluar("AISLACION", mapOf("LECTURA_1MIN" to 1000.0)).resultado)
    }

    @Test
    fun aislacionSoloUnMinutoParaAlgunosEquipos() {
        assertEquals(
            RECHAZADO,
            EvaluadorPrueba.evaluar("AISLACION", mapOf("LECTURA_1MIN" to 50.0), soloUnMinuto = true).resultado
        )
        assertTrue(EvaluadorPrueba.aislacionSoloUnMinuto(2))
        assertFalse(EvaluadorPrueba.aislacionSoloUnMinuto(1))
    }

    @Test
    fun ttrCalculaElErrorDeRelacion() {
        val evaluacion = EvaluadorPrueba.evaluar("TTR", mapOf("RELACION_TEORICA" to 100.0, "RELACION_MEDIDA" to 100.8))
        assertEquals(OBSERVADO, evaluacion.resultado)
        assertEquals("Error = 0,8 %", evaluacion.detalle)
        assertNull(EvaluadorPrueba.evaluar("TTR", mapOf("RELACION_TEORICA" to 100.0)).resultado)
    }

    @Test
    fun releQueNoOperaQuedaRechazado() {
        val evaluacion = EvaluadorPrueba.evaluar("OPERACION_RELE", emptyMap(), opero = false)
        assertEquals(RECHAZADO, evaluacion.resultado)
        assertEquals("El relé no operó", evaluacion.detalle)
    }

    @Test
    fun releComparaTiempoEsperadoYMedido() {
        val evaluacion = EvaluadorPrueba.evaluar("OPERACION_RELE", mapOf("TIEMPO_ESPERADO" to 100.0, "TIEMPO_MEDIDO" to 103.0))
        assertEquals(APROBADO, evaluacion.resultado)
        assertEquals("Diferencia = 3 %", evaluacion.detalle)
        assertNull(EvaluadorPrueba.evaluar("OPERACION_RELE", mapOf("TIEMPO_ESPERADO" to 100.0)).resultado)
    }

    @Test
    fun contactosNecesitanElMaximoDePlaca() {
        val evaluacion = EvaluadorPrueba.evaluar("CONTACTOS", mapOf("RESISTENCIA_CONTACTO" to 110.0), maxContactosUohm = 100.0)
        assertEquals(OBSERVADO, evaluacion.resultado)
        assertEquals("110 % del máximo de placa", evaluacion.detalle)
        assertNull(EvaluadorPrueba.evaluar("CONTACTOS", mapOf("RESISTENCIA_CONTACTO" to 110.0)).resultado)
    }

    @Test
    fun devanadosYContactosSinMaximoSonManuales() {
        assertTrue(EvaluadorPrueba.requiereResultadoManual("DEVANADOS", null))
        assertNull(EvaluadorPrueba.evaluar("DEVANADOS", mapOf("RESISTENCIA" to 2.0)).resultado)
        assertTrue(EvaluadorPrueba.requiereResultadoManual("CONTACTOS", null))
        assertFalse(EvaluadorPrueba.requiereResultadoManual("CONTACTOS", 100.0))
        assertFalse(EvaluadorPrueba.requiereResultadoManual("AISLACION", null))
        assertFalse(EvaluadorPrueba.requiereResultadoManual("NO_EXISTE", null))
    }

    @Test
    fun codigoDesconocidoNoTieneResultado() {
        assertNull(EvaluadorPrueba.evaluar("NO_EXISTE", mapOf("X" to 1.0)).resultado)
    }

    @Test
    fun cadaPruebaValidaSusParametros() {
        assertEquals(
            "la tensión fuera de rango (0,25 a 15 kV)",
            PruebaAislacion.errorParametro("TENSION_PRUEBA", "la tensión", "20")
        )
        assertEquals("la lectura debe ser mayor que cero", PruebaAislacion.errorParametro("LECTURA_1MIN", "la lectura", "0"))
        assertEquals("la lectura no puede ser negativo", PruebaAislacion.errorParametro("LECTURA_10MIN", "la lectura", "-1"))
        assertEquals("La posición debe estar entre 1 y 33", PruebaTtr.errorParametro("POSICION_TAP", "la posición", "40"))
        assertEquals("la relación debe ser mayor que cero", PruebaTtr.errorParametro("RELACION_MEDIDA", "la relación", "0"))
        assertNull(PruebaTtr.errorParametro("OTRO", "el valor", "3"))
        assertEquals("el tiempo debe ser mayor que cero", PruebaOperacionRele.errorParametro("TIEMPO_MEDIDO", "el tiempo", "0"))
        assertNull(PruebaOperacionRele.errorParametro("OTRO", "el valor", "1"))
        assertEquals("la resistencia debe ser mayor que cero", PruebaDevanados.errorParametro("RESISTENCIA", "la resistencia", "0"))
        assertNull(PruebaContactos.errorParametro("OTRO", "el valor", "0"))
    }

    @Test
    fun parametroPrincipalDeCadaPrueba() {
        assertTrue(ParametrosPrincipales.esPrincipal("TTR", "RELACION_MEDIDA"))
        assertFalse(ParametrosPrincipales.esPrincipal("TTR", "POSICION_TAP"))
        assertFalse(ParametrosPrincipales.esPrincipal("NO_EXISTE", "X"))
    }

    @Test
    fun instrumentosSeFiltranSinImportarTildes() {
        val vigentes = listOf(
            Instrumento(1, "Megóhmetro digital", numeroSerie = "A1"),
            Instrumento(2, "Microhmímetro 100 A", numeroSerie = "B2"),
            Instrumento(3, "Probador de relés", numeroSerie = "C3")
        )
        assertEquals(listOf(1L), InstrumentosPorPrueba.filtrar("AISLACION", vigentes).map { it.idInstrumento })
        assertEquals(listOf(2L), InstrumentosPorPrueba.filtrar("DEVANADOS", vigentes).map { it.idInstrumento })
        assertEquals(emptyList<Instrumento>(), InstrumentosPorPrueba.filtrar("NO_EXISTE", vigentes))
    }
}
