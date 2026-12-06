package cl.induztek.app.viewmodel

import cl.induztek.app.model.CodigoRol
import cl.induztek.app.model.CondicionClima
import cl.induztek.app.model.Equipo
import cl.induztek.app.model.Instrumento
import cl.induztek.app.model.Momento
import cl.induztek.app.model.Parametro
import cl.induztek.app.model.PruebaRegistrada
import cl.induztek.app.model.TipoEstadoProtocolo
import cl.induztek.app.model.TipoPrueba
import cl.induztek.app.model.TipoResultado
import cl.induztek.app.model.TipoVisita
import cl.induztek.app.model.Usuario
import cl.induztek.app.model.Visita
import cl.induztek.app.network.HistorialDto
import cl.induztek.app.network.ProtocoloDto
import cl.induztek.app.network.ResultadoRed
import cl.induztek.app.repository.ClimaRepositorio
import cl.induztek.app.repository.EquipoRepositorio
import cl.induztek.app.repository.ProtocoloRepositorio
import cl.induztek.app.repository.Repositorios
import cl.induztek.app.validacion.UnidadAislacion
import cl.induztek.app.validacion.UnidadBaja
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class MedicionesViewModelTest {

    private val equiposFalso = mockk<EquipoRepositorio>()
    private val protocolosFalso = mockk<ProtocoloRepositorio>()
    private val climaFalso = mockk<ClimaRepositorio>()
    private val tecnico = DatosDePrueba.tecnico
    private val ingeniera = DatosDePrueba.usuario(id = 2, rol = CodigoRol.INGENIERO, nombre = "Camila Rojas")

    private val equipo = Equipo(idEquipo = 5, idInstalacion = 1, tag = "TR-01", idTipoEquipo = 1)
    private val visita = Visita(
        idVisita = 30, numeroOt = "OT-2026-1187", idInstalacion = 1, fecha = LocalDate.of(2026, 12, 7),
        tipoVisita = TipoVisita.SOLO_PRUEBAS, idUsuario = 2
    )
    private val aislacion = TipoPrueba(1, "AISLACION", "Aislación")
    private val parametros = listOf(
        Parametro(10, 1, "TENSION_PRUEBA", "la tensión", "kV"),
        Parametro(11, 1, "LECTURA_1MIN", "la lectura a 1 min", "MΩ"),
        Parametro(12, 1, "LECTURA_10MIN", "la lectura a 10 min", "MΩ")
    )
    private val megohmetro = Instrumento(1, "Megóhmetro digital", numeroSerie = "M1")
    private val pruebaGuardada = PruebaRegistrada(
        idPrueba = 50, nombreTipoPrueba = "Aislación", elemento = "AT-T", momento = Momento.UNICA,
        realizada = true, motivoNoRealizada = null, resultado = TipoResultado.APROBADO, lineas = emptyList()
    )

    private fun detalle(estado: String, temperatura: Double? = null, historial: List<HistorialDto> = emptyList()) = ProtocoloDto(
        id = 40, numero = "P-040", visitaId = 30, visitaNumeroOt = "OT-2026-1187", equipoId = 5, usuarioRegistraId = 3,
        fechaHoraPrueba = "2026-12-07T10:00:00", temperaturaC = temperatura, humedadPct = temperatura?.let { 55.0 },
        descripcionMantenimiento = null, observaciones = null, estado = estado, protocoloReemplazadoId = null,
        resultadoGlobal = null, atrasado = false, pruebas = emptyList(), historial = historial
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(Repositorios)
        every { Repositorios.equipos } returns equiposFalso
        every { Repositorios.protocolos } returns protocolosFalso
        every { Repositorios.clima } returns climaFalso
        coEvery { protocolosFalso.protocoloDetalle(40) } returns ResultadoRed.Exito(detalle("BORRADOR"))
        coEvery { equiposFalso.equipo(5, any()) } returns ResultadoRed.Exito(equipo)
        coEvery { protocolosFalso.visita(30) } returns ResultadoRed.Exito(visita)
        coEvery { protocolosFalso.pruebasDeTipoEquipo(1) } returns ResultadoRed.Exito(listOf(aislacion))
        coEvery { protocolosFalso.instrumentosVigentes() } returns ResultadoRed.Exito(listOf(megohmetro))
        coEvery { protocolosFalso.parametrosDeTipoPrueba(1, 1) } returns ResultadoRed.Exito(parametros)
    }

    @After
    fun limpiar() {
        unmockkAll()
        Dispatchers.resetMain()
    }

    private fun viewModelCargado(usuario: Usuario = tecnico): MedicionesViewModel {
        val vm = MedicionesViewModel(mockk(relaxed = true))
        vm.cargar(40, usuario)
        return vm
    }

    private fun llenarAislacion(vm: MedicionesViewModel) {
        vm.onTipoPruebaSeleccionado(1)
        vm.onElementoCambia("at-t")
        vm.onInstrumentoSeleccionado(1)
        vm.onValorCambia("TENSION_PRUEBA", "5")
        vm.onValorCambia("LECTURA_1MIN", "1")
        vm.onUnidadAislacionCambia(UnidadAislacion.GOHM)
        vm.onValorCambia("LECTURA_10MIN", "2,5")
    }

    @Test
    fun protocoloInexistenteMuestraError() {
        coEvery { protocolosFalso.protocoloDetalle(99) } returns ResultadoRed.ErrorServidor(404, "Protocolo no encontrado")
        val vm = MedicionesViewModel(mockk(relaxed = true))
        vm.cargar(99, tecnico)
        assertEquals("Protocolo no encontrado", vm.uiState.value.errorGeneral)
    }

    @Test
    fun tecnicoDuenoPuedeModificarElBorrador() {
        val vm = viewModelCargado()
        assertTrue(vm.uiState.value.puedeModificar)
        assertFalse(vm.uiState.value.puedeRevisar)
        assertEquals(Momento.UNICA, vm.uiState.value.formulario.momento)
        assertEquals(listOf(aislacion), vm.uiState.value.tiposPrueba)
    }

    @Test
    fun visitaConMantenimientoEmpiezaEnMedicionPrevia() {
        coEvery { protocolosFalso.visita(30) } returns ResultadoRed.Exito(visita.copy(tipoVisita = TipoVisita.PRUEBAS_Y_MANT))
        val vm = viewModelCargado()
        assertEquals(Momento.PREVIA, vm.uiState.value.formulario.momento)
        vm.onMomentoCambia(Momento.POSTERIOR)
        assertEquals(Momento.POSTERIOR, vm.uiState.value.formulario.momento)
    }

    @Test
    fun climaDeLaApiSugiereLasCondiciones() {
        coEvery { climaFalso.actual() } returns ResultadoRed.Exito(CondicionClima(18.26, 54.6))
        val vm = viewModelCargado()
        vm.onSugerirClima()
        assertEquals("18,3", vm.uiState.value.temperatura)
        assertEquals("55", vm.uiState.value.humedad)
        coEvery { climaFalso.actual() } returns ResultadoRed.SinConexion
        vm.onSugerirClima()
        assertEquals("No se pudo consultar el clima. Ingresa los valores manualmente", vm.uiState.value.errorGeneral)
    }

    @Test
    fun condicionesAmbientalesSeValidanYGuardan() {
        val vm = viewModelCargado()
        vm.onTemperaturaCambia("80")
        vm.onHumedadCambia("abc")
        vm.onGuardarCondiciones()
        assertEquals("Temperatura fuera de rango (-30 a 60 °C)", vm.uiState.value.errorTemperatura)
        assertEquals("Ingresa la humedad en %", vm.uiState.value.errorHumedad)

        val protocolo = vm.uiState.value.protocolo!!
        coEvery { protocolosFalso.actualizarCondiciones(protocolo, 18.5, 55.0, 3) } returns
            ResultadoRed.Exito(protocolo.copy(temperaturaAmbiente = 18.5, pctHumedad = 55.0))
        vm.onTemperaturaCambia("18,5")
        vm.onHumedadCambia("55")
        vm.onGuardarCondiciones()
        assertTrue(vm.uiState.value.condicionesGuardadas)
        assertEquals("Condiciones ambientales guardadas", vm.uiState.value.mensaje)

        coEvery { protocolosFalso.actualizarCondiciones(any(), any(), any(), any()) } returns ResultadoRed.SinConexion
        vm.onGuardarCondiciones()
        assertEquals("Sin conexión con el servidor. Revisa tu red e intenta de nuevo.", vm.uiState.value.errorGeneral)
    }

    @Test
    fun vistaPreviaCalculaElResultadoMientrasSeEscribe() {
        val vm = viewModelCargado()
        llenarAislacion(vm)
        assertEquals("AT-T", vm.uiState.value.formulario.elemento)
        assertEquals(TipoResultado.APROBADO, vm.uiState.value.formulario.vistaPrevia?.resultado)
        vm.onUnidadBajaCambia(UnidadBaja.MOHM)
        vm.onOperoCambia(true)
        vm.onResultadoManualSeleccionado(TipoResultado.OBSERVADO)
        assertEquals(TipoResultado.OBSERVADO, vm.uiState.value.formulario.resultadoManual)
    }

    @Test
    fun guardarPruebaSinTipoOSinPermiso() {
        val vm = viewModelCargado()
        vm.onGuardarPrueba()
        assertEquals("Elige el tipo de prueba.", vm.uiState.value.errorGeneral)

        val otro = DatosDePrueba.usuario(id = 9, rol = CodigoRol.TECNICO)
        val vmAjeno = viewModelCargado(otro)
        vmAjeno.onGuardarPrueba()
        assertEquals("No tienes permiso para modificar este protocolo.", vmAjeno.uiState.value.errorGeneral)
    }

    @Test
    fun pruebaIncompletaMuestraErroresPorCampo() {
        val vm = viewModelCargado()
        vm.onTipoPruebaSeleccionado(1)
        vm.onValorCambia("TENSION_PRUEBA", "20")
        vm.onGuardarPrueba()
        val errores = vm.uiState.value.formulario.errores
        assertEquals("Indica el elemento medido (ej.: AT-T, Fase H1-X1)", errores["elemento"])
        assertEquals("Elige el instrumento (calibración vigente, RN-11)", errores["instrumento"])
        assertEquals("la tensión fuera de rango (0,25 a 15 kV)", errores["TENSION_PRUEBA"])
        assertEquals("Ingresa la lectura a 1 min", errores["LECTURA_1MIN"])
        coVerify(exactly = 0) { protocolosFalso.registrarPrueba(any(), any(), any(), any()) }
    }

    @Test
    fun guardarPruebaRealizadaEnviaLosValoresEnLaUnidadBase() {
        coEvery { protocolosFalso.registrarPrueba(40, any(), 3, any()) } returns ResultadoRed.Exito(pruebaGuardada)
        coEvery { protocolosFalso.pruebas(40) } returns ResultadoRed.Exito(listOf(pruebaGuardada))
        val vm = viewModelCargado()
        llenarAislacion(vm)
        vm.onGuardarPrueba()
        assertEquals("Prueba guardada", vm.uiState.value.mensaje)
        assertEquals(listOf(pruebaGuardada), vm.uiState.value.pruebas)
        coVerify {
            protocolosFalso.registrarPrueba(40, match { s -> s.mediciones!!.any { it.parametro == "LECTURA_1MIN" && it.valor == 1000.0 } }, 3, any())
        }
    }

    @Test
    fun pruebaNoRealizadaPideMotivo() {
        coEvery { protocolosFalso.registrarPrueba(any(), any(), any(), any()) } returns ResultadoRed.Exito(pruebaGuardada)
        coEvery { protocolosFalso.pruebas(40) } returns ResultadoRed.SinConexion
        val vm = viewModelCargado()
        vm.onTipoPruebaSeleccionado(1)
        vm.onElementoCambia("AT-T")
        vm.onRealizadaCambia(false)
        vm.onGuardarPrueba()
        assertEquals("El motivo es obligatorio", vm.uiState.value.formulario.errores["motivo"])
        vm.onMotivoCambia("Equipo energizado")
        vm.onGuardarPrueba()
        assertEquals(listOf(pruebaGuardada), vm.uiState.value.pruebas)
        coVerify { protocolosFalso.registrarPrueba(40, match { !it.realizada && it.motivoNoRealizada == "Equipo energizado" }, 3, any()) }
    }

    @Test
    fun pruebaRepetidaOErrorDelServidor() {
        coEvery { protocolosFalso.registrarPrueba(any(), any(), any(), any()) } returns ResultadoRed.ErrorServidor(409, "Repetida")
        val vm = viewModelCargado()
        llenarAislacion(vm)
        vm.onGuardarPrueba()
        assertEquals("Ya registraste esta prueba para ese elemento y momento", vm.uiState.value.formulario.errores["elemento"])
        coEvery { protocolosFalso.registrarPrueba(any(), any(), any(), any()) } returns ResultadoRed.ErrorServidor(400, "Instrumento vencido")
        vm.onGuardarPrueba()
        assertEquals("Instrumento vencido", vm.uiState.value.errorGeneral)
        coEvery { protocolosFalso.registrarPrueba(any(), any(), any(), any()) } returns ResultadoRed.SinConexion
        vm.onGuardarPrueba()
        assertEquals("Sin conexión con el servidor. Revisa tu red e intenta de nuevo.", vm.uiState.value.errorGeneral)
    }

    @Test
    fun eliminarPrueba() {
        coEvery { protocolosFalso.registrarPrueba(any(), any(), any(), any()) } returns ResultadoRed.Exito(pruebaGuardada)
        coEvery { protocolosFalso.pruebas(40) } returns ResultadoRed.Exito(listOf(pruebaGuardada))
        coEvery { protocolosFalso.eliminarPrueba(40, 50, 3) } returns ResultadoRed.Exito(Unit)
        val vm = viewModelCargado()
        llenarAislacion(vm)
        vm.onGuardarPrueba()
        vm.onEliminarPrueba(50)
        assertEquals(0, vm.uiState.value.pruebas.size)
        assertEquals("Prueba eliminada", vm.uiState.value.mensaje)
        coEvery { protocolosFalso.eliminarPrueba(any(), any(), any()) } returns ResultadoRed.ErrorServidor(403, "Sin permiso")
        vm.onEliminarPrueba(50)
        assertEquals("Sin permiso", vm.uiState.value.errorGeneral)
    }

    @Test
    fun registrarEnTerrenoExigeCondicionesYPruebas() {
        val vm = viewModelCargado()
        vm.onRegistrarEnTerreno()
        assertEquals("Debes completar al menos una prueba antes de registrar en terreno.", vm.uiState.value.errorGeneral)
    }

    @Test
    fun registrarEnTerrenoConTodoCompleto() {
        coEvery { protocolosFalso.protocoloDetalle(40) } returns ResultadoRed.Exito(detalle("BORRADOR", temperatura = 18.0))
        coEvery { protocolosFalso.registrarPrueba(any(), any(), any(), any()) } returns ResultadoRed.Exito(pruebaGuardada)
        coEvery { protocolosFalso.pruebas(40) } returns ResultadoRed.Exito(listOf(pruebaGuardada))
        coEvery { protocolosFalso.cambiarEstado(40, TipoEstadoProtocolo.REGISTRADO_TERRENO, 3) } returns
            ResultadoRed.ErrorServidor(409, "Faltan datos")
        val vm = viewModelCargado()
        llenarAislacion(vm)
        vm.onGuardarPrueba()
        vm.onRegistrarEnTerreno()
        assertEquals("Faltan datos", vm.uiState.value.errorGeneral)
        coEvery { protocolosFalso.cambiarEstado(40, TipoEstadoProtocolo.REGISTRADO_TERRENO, 3) } returns
            ResultadoRed.Exito(vm.uiState.value.protocolo!!)
        vm.onRegistrarEnTerreno()
        assertEquals("Protocolo registrado en terreno", vm.uiState.value.mensaje)
    }

    @Test
    fun ingenieraRevisaElProtocoloRegistrado() {
        coEvery { protocolosFalso.protocoloDetalle(40) } returns ResultadoRed.Exito(detalle("REGISTRADO_TERRENO", 18.0))
        val vm = viewModelCargado(ingeniera)
        assertTrue(vm.uiState.value.puedeRevisar)
        assertTrue(vm.uiState.value.puedeAnular)

        vm.onObservar()
        assertEquals("El motivo es obligatorio", vm.uiState.value.errorMotivoRevision)

        coEvery { protocolosFalso.cambiarEstado(40, TipoEstadoProtocolo.OBSERVADO, 2, "Falta la foto") } returns
            ResultadoRed.Exito(vm.uiState.value.protocolo!!)
        vm.onMotivoRevisionCambia("Falta la foto")
        vm.onObservar()
        assertEquals("Protocolo devuelto con observaciones", vm.uiState.value.mensaje)
        assertEquals("", vm.uiState.value.motivoRevision)

        coEvery { protocolosFalso.cambiarEstado(40, TipoEstadoProtocolo.FORMALIZADO, 2, null) } returns ResultadoRed.SinConexion
        vm.onFormalizar()
        assertEquals("Sin conexión con el servidor. Revisa tu red e intenta de nuevo.", vm.uiState.value.errorGeneral)
    }

    @Test
    fun tecnicoNoPuedeAnular() {
        val vm = viewModelCargado()
        vm.onMotivoRevisionCambia("Equipo equivocado")
        vm.onAnular()
        assertEquals("Solo un Ingeniero o el Jefe técnico puede anular un protocolo.", vm.uiState.value.errorGeneral)
    }

    @Test
    fun protocoloObservadoMuestraElMotivo() {
        val historial = listOf(HistorialDto(1, "REGISTRADO_TERRENO", "OBSERVADO", 2, "2026-12-07T11:00", "Falta la foto"))
        coEvery { protocolosFalso.protocoloDetalle(40) } returns ResultadoRed.Exito(detalle("OBSERVADO", 18.0, historial))
        val vm = viewModelCargado()
        assertEquals("Falta la foto", vm.uiState.value.motivoUltimoCambio)
    }
}
