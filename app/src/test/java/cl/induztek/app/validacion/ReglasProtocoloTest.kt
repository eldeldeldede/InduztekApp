package cl.induztek.app.validacion

import cl.induztek.app.model.CodigoRol
import cl.induztek.app.model.TipoEstadoProtocolo.ANULADO
import cl.induztek.app.model.TipoEstadoProtocolo.BORRADOR
import cl.induztek.app.model.TipoEstadoProtocolo.FORMALIZADO
import cl.induztek.app.model.TipoEstadoProtocolo.OBSERVADO
import cl.induztek.app.model.TipoEstadoProtocolo.REGISTRADO_TERRENO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReglasProtocoloTest {

    @Test
    fun formalizadoYAnuladoNoSePuedenModificar() {
        assertEquals(
            "Un protocolo formalizado no se puede modificar ni anular. Emite uno nuevo que lo reemplace.",
            ReglasProtocolo.errorTransicion(FORMALIZADO, ANULADO, CodigoRol.JEFE_TECNICO, "motivo")
        )
        assertEquals(
            "Un protocolo anulado no se puede modificar.",
            ReglasProtocolo.errorTransicion(ANULADO, BORRADOR, CodigoRol.JEFE_TECNICO)
        )
    }

    @Test
    fun anularPideRevisorYMotivo() {
        assertEquals(
            "Solo un Ingeniero o el Jefe técnico puede anular un protocolo.",
            ReglasProtocolo.errorTransicion(BORRADOR, ANULADO, CodigoRol.TECNICO, "motivo")
        )
        assertEquals(
            "Debes indicar el motivo de la anulación.",
            ReglasProtocolo.errorTransicion(BORRADOR, ANULADO, CodigoRol.INGENIERO, "")
        )
        assertNull(ReglasProtocolo.errorTransicion(BORRADOR, ANULADO, CodigoRol.INGENIERO, "Equipo equivocado"))
    }

    @Test
    fun registrarEnTerrenoRevisaEstadoRolYDatos() {
        assertEquals(
            "Solo se puede registrar desde Borrador u Observado.",
            ReglasProtocolo.errorTransicion(REGISTRADO_TERRENO, REGISTRADO_TERRENO, CodigoRol.TECNICO)
        )
        assertEquals(
            "Solo un Técnico o un Ingeniero puede registrar en terreno.",
            ReglasProtocolo.errorTransicion(BORRADOR, REGISTRADO_TERRENO, CodigoRol.JEFE_TECNICO)
        )
        assertEquals(
            "Debes completar al menos una prueba antes de registrar en terreno.",
            ReglasProtocolo.errorTransicion(BORRADOR, REGISTRADO_TERRENO, CodigoRol.TECNICO, tienePruebaCompleta = false)
        )
        assertEquals(
            "Debes ingresar la temperatura y la humedad.",
            ReglasProtocolo.errorTransicion(BORRADOR, REGISTRADO_TERRENO, CodigoRol.TECNICO, tieneCondicionesAmbientales = false)
        )
        assertNull(ReglasProtocolo.errorTransicion(OBSERVADO, REGISTRADO_TERRENO, CodigoRol.TECNICO))
    }

    @Test
    fun formalizarRevisaEstadoRolYComentario() {
        assertEquals(
            "Solo se puede formalizar un protocolo registrado en terreno.",
            ReglasProtocolo.errorTransicion(BORRADOR, FORMALIZADO, CodigoRol.INGENIERO)
        )
        assertEquals(
            "Solo un Ingeniero o el Jefe técnico puede formalizar.",
            ReglasProtocolo.errorTransicion(REGISTRADO_TERRENO, FORMALIZADO, CodigoRol.TECNICO)
        )
        assertEquals(
            "Hay una variación significativa: deja un comentario antes de formalizar.",
            ReglasProtocolo.errorTransicion(REGISTRADO_TERRENO, FORMALIZADO, CodigoRol.INGENIERO, faltaComentarioVariacion = true)
        )
        assertNull(ReglasProtocolo.errorTransicion(REGISTRADO_TERRENO, FORMALIZADO, CodigoRol.JEFE_TECNICO))
    }

    @Test
    fun observarRevisaEstadoRolYMotivo() {
        assertEquals(
            "Solo se puede observar un protocolo registrado en terreno.",
            ReglasProtocolo.errorTransicion(BORRADOR, OBSERVADO, CodigoRol.INGENIERO, "motivo")
        )
        assertEquals(
            "Solo un Ingeniero o el Jefe técnico puede observar un protocolo.",
            ReglasProtocolo.errorTransicion(REGISTRADO_TERRENO, OBSERVADO, CodigoRol.TECNICO, "motivo")
        )
        assertEquals(
            "Debes indicar el motivo de la observación.",
            ReglasProtocolo.errorTransicion(REGISTRADO_TERRENO, OBSERVADO, CodigoRol.INGENIERO, " ")
        )
        assertNull(ReglasProtocolo.errorTransicion(REGISTRADO_TERRENO, OBSERVADO, CodigoRol.INGENIERO, "Falta la foto"))
    }

    @Test
    fun noSePuedeVolverABorrador() {
        assertEquals(
            "Un protocolo no puede volver a Borrador.",
            ReglasProtocolo.errorTransicion(OBSERVADO, BORRADOR, CodigoRol.JEFE_TECNICO)
        )
    }

    @Test
    fun estadosPosiblesSegunElRol() {
        assertEquals(listOf(REGISTRADO_TERRENO), ReglasProtocolo.estadosPosibles(BORRADOR, CodigoRol.TECNICO))
        assertEquals(
            listOf(OBSERVADO, FORMALIZADO, ANULADO),
            ReglasProtocolo.estadosPosibles(REGISTRADO_TERRENO, CodigoRol.INGENIERO)
        )
        assertEquals(emptyList<Any>(), ReglasProtocolo.estadosPosibles(FORMALIZADO, CodigoRol.JEFE_TECNICO))
    }

    @Test
    fun puedeModificarSegunRolDuenoYEstado() {
        assertFalse(ReglasProtocolo.puedeModificar(CodigoRol.CLIENTE, 1, 1, BORRADOR))
        assertTrue(ReglasProtocolo.puedeModificar(CodigoRol.TECNICO, 5, 5, OBSERVADO))
        assertFalse(ReglasProtocolo.puedeModificar(CodigoRol.TECNICO, 5, 6, BORRADOR))
        assertTrue(ReglasProtocolo.puedeModificar(CodigoRol.INGENIERO, 5, 6, BORRADOR))
        assertFalse(ReglasProtocolo.puedeModificar(CodigoRol.JEFE_TECNICO, 1, 1, REGISTRADO_TERRENO))
    }

    @Test
    fun soloElJefeGestionaInstrumentos() {
        assertTrue(ReglasProtocolo.puedeGestionarInstrumentos(CodigoRol.JEFE_TECNICO))
        assertFalse(ReglasProtocolo.puedeGestionarInstrumentos(CodigoRol.INGENIERO))
    }

    @Test
    fun cierreVisitaNecesitaProtocolosRegistrados() {
        assertEquals("La visita no tiene protocolos.", ReglasProtocolo.errorCierreVisita(emptyList()))
        assertEquals(
            "Hay 2 protocolo(s) sin registrar en terreno (Borrador u Observado).",
            ReglasProtocolo.errorCierreVisita(listOf(BORRADOR, REGISTRADO_TERRENO, OBSERVADO))
        )
        assertNull(ReglasProtocolo.errorCierreVisita(listOf(REGISTRADO_TERRENO, ANULADO)))
    }

    @Test
    fun diasHabilesNoCuentanFinDeSemana() {
        val viernes = LocalDate.of(2026, 12, 4)
        val martes = LocalDate.of(2026, 12, 8)
        assertEquals(2, ReglasProtocolo.diasHabilesEntre(viernes, martes))
        assertEquals(0, ReglasProtocolo.diasHabilesEntre(viernes, viernes))
    }

    @Test
    fun protocoloAtrasadoDespuesDeDosDiasHabiles() {
        val viernes = LocalDate.of(2026, 12, 4)
        val martes = LocalDate.of(2026, 12, 8)
        val miercoles = LocalDate.of(2026, 12, 9)
        assertFalse(ReglasProtocolo.estaAtrasado(viernes, martes, BORRADOR))
        assertTrue(ReglasProtocolo.estaAtrasado(viernes, miercoles, BORRADOR))
        assertFalse(ReglasProtocolo.estaAtrasado(viernes, miercoles, FORMALIZADO))
        assertFalse(ReglasProtocolo.estaAtrasado(viernes, miercoles, ANULADO))
    }
}
