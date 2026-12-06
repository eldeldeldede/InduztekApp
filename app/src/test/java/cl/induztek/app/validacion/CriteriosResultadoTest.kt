package cl.induztek.app.validacion

import cl.induztek.app.model.Instrumento
import cl.induztek.app.model.TipoResultado.APROBADO
import cl.induztek.app.model.TipoResultado.OBSERVADO
import cl.induztek.app.model.TipoResultado.RECHAZADO
import cl.induztek.app.network.ClimaActualDto
import cl.induztek.app.network.ClimaDto
import cl.induztek.app.repository.aCondicion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CriteriosResultadoTest {

    @Test
    fun tr01_2026_ip18Observado() {
        assertEquals(1.8, CriteriosResultado.indicePolarizacion(6100.0, 10980.0)!!, 1e-9)
        assertEquals(OBSERVADO, CriteriosResultado.resultadoAislacion(6100.0, 10980.0))
    }

    @Test
    fun aislacionBordesDelIp() {
        assertEquals(APROBADO, CriteriosResultado.resultadoAislacion(1000.0, 2000.0))
        assertEquals(OBSERVADO, CriteriosResultado.resultadoAislacion(1000.0, 1000.0))
        assertEquals(RECHAZADO, CriteriosResultado.resultadoAislacion(1000.0, 990.0))
    }

    @Test
    fun resultadoGlobalEsElPeor() {
        assertEquals(RECHAZADO, CriteriosResultado.resultadoGlobal(listOf(APROBADO, RECHAZADO, OBSERVADO)))
        assertEquals(OBSERVADO, CriteriosResultado.resultadoGlobal(listOf(APROBADO, OBSERVADO)))
        assertEquals(APROBADO, CriteriosResultado.resultadoGlobal(listOf(APROBADO, APROBADO)))
    }

    @Test
    fun valoresGrandesSeMuestranConSeparadorDeMiles() {
        assertEquals("1.500.000.000", Unidades.formatearLegible(1500000000.0))
        assertEquals("1.350", Unidades.formatearLegible(1350.0))
        assertEquals("33,05", Unidades.formatearLegible(33.05))
        assertEquals("812,4", Unidades.formatearLegible(812.4))
    }

    @Test
    fun cadaPruebaMuestraSoloSuInstrumento() {
        val vigentes = listOf(
            Instrumento(1, "Megóhmetro", "Megger", "MIT1025", "MG-100245"),
            Instrumento(2, "Microhmímetro", "Megger", "DLRO10", "DL-778812"),
            Instrumento(3, "Medidor de relación de transformación", "Megger", "TTR330", "TT-330991"),
            Instrumento(4, "Probador de relés", "Omicron", "CMC356", "OM-356120")
        )
        assertEquals(listOf(4L), InstrumentosPorPrueba.filtrar("OPERACION_RELE", vigentes).map { it.idInstrumento })
        assertEquals(listOf(1L), InstrumentosPorPrueba.filtrar("AISLACION", vigentes).map { it.idInstrumento })
        assertEquals(listOf(3L), InstrumentosPorPrueba.filtrar("TTR", vigentes).map { it.idInstrumento })
        assertEquals(listOf(2L), InstrumentosPorPrueba.filtrar("CONTACTOS", vigentes).map { it.idInstrumento })
        assertEquals(listOf(2L), InstrumentosPorPrueba.filtrar("DEVANADOS", vigentes).map { it.idInstrumento })
    }

    @Test
    fun climaDeLaApiExternaSeRedondeaParaElFormulario() {
        val condicion = ClimaDto(ClimaActualDto(temperatura = 18.26, humedad = 54.6)).aCondicion()
        assertEquals(18.3, condicion!!.temperatura, 0.0001)
        assertEquals(55.0, condicion.humedad, 0.0001)
    }

    @Test
    fun climaSinHumedadNoGeneraCondicion() {
        assertNull(ClimaDto(ClimaActualDto(temperatura = 20.0, humedad = null)).aCondicion())
        assertNull(ClimaDto(null).aCondicion())
    }

    @Test
    fun aislacionConLecturaBajaOInvalida() {
        assertEquals(RECHAZADO, CriteriosResultado.resultadoAislacion(50.0, 200.0))
        assertNull(CriteriosResultado.resultadoAislacion(0.0, 200.0))
        assertEquals(APROBADO, CriteriosResultado.resultadoAislacionSoloUnMinuto(150.0))
        assertNull(CriteriosResultado.resultadoAislacionSoloUnMinuto(-1.0))
    }

    @Test
    fun ttrSegunElErrorDeRelacion() {
        assertEquals(APROBADO, CriteriosResultado.resultadoTtr(100.0, 100.5))
        assertEquals(OBSERVADO, CriteriosResultado.resultadoTtr(100.0, 101.0))
        assertEquals(RECHAZADO, CriteriosResultado.resultadoTtr(100.0, 102.0))
        assertNull(CriteriosResultado.resultadoTtr(0.0, 100.0))
    }

    @Test
    fun contactosSegunElMaximoDePlaca() {
        assertEquals(APROBADO, CriteriosResultado.resultadoContactos(100.0, 100.0))
        assertEquals(OBSERVADO, CriteriosResultado.resultadoContactos(120.0, 100.0))
        assertEquals(RECHAZADO, CriteriosResultado.resultadoContactos(121.0, 100.0))
        assertNull(CriteriosResultado.resultadoContactos(50.0, 0.0))
    }

    @Test
    fun releSegunLaDiferenciaDeTiempo() {
        assertEquals(APROBADO, CriteriosResultado.resultadoRele(100.0, 105.0))
        assertEquals(OBSERVADO, CriteriosResultado.resultadoRele(100.0, 110.0))
        assertEquals(RECHAZADO, CriteriosResultado.resultadoRele(100.0, 111.0))
        assertEquals(RECHAZADO, CriteriosResultado.resultadoRele(100.0, 100.0, opero = false))
        assertNull(CriteriosResultado.resultadoRele(0.0, 100.0))
    }

    @Test
    fun variacionSignificativaSobreVeinticincoPorCiento() {
        assertEquals(30.0, CriteriosResultado.variacionPorcentual(100.0, 130.0)!!, 1e-9)
        assertNull(CriteriosResultado.variacionPorcentual(0.0, 130.0))
        assertEquals(true, CriteriosResultado.esVariacionSignificativa(100.0, 130.0))
        assertEquals(false, CriteriosResultado.esVariacionSignificativa(100.0, 120.0))
        assertEquals(false, CriteriosResultado.esVariacionSignificativa(0.0, 120.0))
    }

    @Test
    fun resultadoGlobalSinResultadosEsNulo() {
        assertNull(CriteriosResultado.resultadoGlobal(listOf(null, null)))
    }
}
