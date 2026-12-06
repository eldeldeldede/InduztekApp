package cl.induztek.app.viewmodel

import cl.induztek.app.model.CodigoRol
import cl.induztek.app.model.Equipo
import cl.induztek.app.model.Protocolo
import cl.induztek.app.model.TipoVisita
import cl.induztek.app.model.Visita
import cl.induztek.app.network.ResultadoRed
import cl.induztek.app.repository.EquipoRepositorio
import cl.induztek.app.repository.ProtocoloRepositorio
import cl.induztek.app.repository.Repositorios
import cl.induztek.app.repository.UsuarioRepositorio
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class NuevoProtocoloViewModelTest {

    private val usuariosFalso = mockk<UsuarioRepositorio>()
    private val equiposFalso = mockk<EquipoRepositorio>()
    private val protocolosFalso = mockk<ProtocoloRepositorio>()
    private val tecnico = DatosDePrueba.tecnico
    private val ingeniera = DatosDePrueba.usuario(id = 2, rol = CodigoRol.INGENIERO, nombre = "Camila Rojas")
    private val equipo = Equipo(idEquipo = 5, idInstalacion = 1, tag = "TR-01", idTipoEquipo = 1)
    private val visita = Visita(
        idVisita = 30, numeroOt = "OT-2026-1187", idInstalacion = 1, fecha = LocalDate.of(2026, 12, 7),
        tipoVisita = TipoVisita.SOLO_PRUEBAS, idUsuario = 2
    )
    private val protocolo = Protocolo(
        idProtocolo = 40, uuid = "u", numero = "P-040", idVisita = 30, idEquipo = 5, idUsuario = 3,
        fechaHoraPrueba = LocalDateTime.of(2026, 12, 7, 10, 0), idEstadoProtocolo = 1
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(Repositorios)
        every { Repositorios.usuarios } returns usuariosFalso
        every { Repositorios.equipos } returns equiposFalso
        every { Repositorios.protocolos } returns protocolosFalso
        coEvery { usuariosFalso.listarActivosPorRol(CodigoRol.INGENIERO) } returns ResultadoRed.Exito(listOf(ingeniera))
        coEvery { usuariosFalso.listarActivosPorRol(CodigoRol.TECNICO) } returns ResultadoRed.Exito(listOf(tecnico))
        coEvery { equiposFalso.equipo(5, tecnico) } returns ResultadoRed.Exito(equipo)
    }

    @After
    fun limpiar() {
        unmockkAll()
        Dispatchers.resetMain()
    }

    private fun viewModelConDatosValidos(): NuevoProtocoloViewModel {
        val vm = NuevoProtocoloViewModel(mockk(relaxed = true))
        vm.cargar(5, tecnico)
        vm.onOtCambia("ot-2026-1187")
        vm.onTipoVisitaCambia(TipoVisita.PRUEBAS_Y_MANT)
        vm.onIngenieroSeleccionado(2)
        return vm
    }

    @Test
    fun cargaIngenierosTecnicosYElEquipo() {
        val vm = viewModelConDatosValidos()
        assertEquals(listOf(ingeniera), vm.uiState.value.ingenieros)
        assertEquals(listOf(tecnico), vm.uiState.value.tecnicos)
        assertEquals(equipo, vm.uiState.value.equipo)
        assertEquals("OT-2026-1187", vm.uiState.value.numeroOt)
    }

    @Test
    fun sinConexionAlCargarIngenieros() {
        coEvery { usuariosFalso.listarActivosPorRol(CodigoRol.INGENIERO) } returns ResultadoRed.SinConexion
        val vm = NuevoProtocoloViewModel(mockk(relaxed = true))
        assertEquals("Sin conexión con el servidor. Revisa tu red e intenta de nuevo.", vm.uiState.value.errorGeneral)
    }

    @Test
    fun otEIngenieroSonObligatorios() {
        val vm = NuevoProtocoloViewModel(mockk(relaxed = true))
        vm.cargar(5, tecnico)
        vm.onOtCambia("OT-26")
        vm.onGuardar(tecnico)
        assertEquals("Formato esperado: OT-2026-1187", vm.uiState.value.errorOt)
        assertEquals("Elige el ingeniero a cargo de la visita", vm.uiState.value.errorIngeniero)
        coVerify(exactly = 0) { protocolosFalso.crearVisita(any(), any(), any()) }
    }

    @Test
    fun participantesSeAgreganYQuitan() {
        val vm = viewModelConDatosValidos()
        vm.onParticipanteAlternado(8)
        assertEquals(setOf(8L), vm.uiState.value.idsOtrosParticipantes.toSet())
        vm.onParticipanteAlternado(8)
        assertEquals(0, vm.uiState.value.idsOtrosParticipantes.size)
    }

    @Test
    fun creaLaVisitaYElProtocolo() {
        coEvery { protocolosFalso.crearVisita(any(), any(), 3) } returns ResultadoRed.Exito(visita)
        coEvery { protocolosFalso.crearProtocolo(30, 5, 3) } returns ResultadoRed.Exito(protocolo)
        val vm = viewModelConDatosValidos()
        vm.onParticipanteAlternado(8)
        vm.onGuardar(tecnico)
        assertEquals(40L, vm.uiState.value.idProtocoloCreado)
        coVerify { protocolosFalso.crearVisita(match { it.idUsuario == 2L }, listOf(3L, 8L), 3) }
        vm.onNavegado()
        assertNull(vm.uiState.value.idProtocoloCreado)
    }

    @Test
    fun otExistenteDeLaMismaInstalacionSeReutiliza() {
        coEvery { protocolosFalso.crearVisita(any(), any(), any()) } returns ResultadoRed.ErrorServidor(409, "OT repetida")
        coEvery { protocolosFalso.visitaPorOt("OT-2026-1187") } returns ResultadoRed.Exito(visita)
        coEvery { protocolosFalso.crearProtocolo(30, 5, 3) } returns ResultadoRed.ErrorServidor(409, "Ya existe")
        coEvery { protocolosFalso.idProtocoloExistente(30, 5) } returns 40
        val vm = viewModelConDatosValidos()
        vm.onGuardar(tecnico)
        assertEquals(40L, vm.uiState.value.idProtocoloCreado)
    }

    @Test
    fun otDeOtraInstalacionOCerradaNoSeUsa() {
        coEvery { protocolosFalso.crearVisita(any(), any(), any()) } returns ResultadoRed.ErrorServidor(409, "OT repetida")
        coEvery { protocolosFalso.visitaPorOt(any()) } returns ResultadoRed.Exito(visita.copy(idInstalacion = 9))
        val vm = viewModelConDatosValidos()
        vm.onGuardar(tecnico)
        assertEquals("Esa OT pertenece a otra instalación", vm.uiState.value.errorOt)
        coEvery { protocolosFalso.visitaPorOt(any()) } returns ResultadoRed.Exito(visita.copy(fechaHoraCierre = LocalDateTime.now()))
        vm.onGuardar(tecnico)
        assertEquals("Esa visita ya está cerrada", vm.uiState.value.errorOt)
    }

    @Test
    fun erroresAlCrearLaVisitaOElProtocolo() {
        coEvery { protocolosFalso.crearVisita(any(), any(), any()) } returns ResultadoRed.ErrorServidor(403, "Sin permiso")
        val vm = viewModelConDatosValidos()
        vm.onGuardar(tecnico)
        assertEquals("Sin permiso", vm.uiState.value.errorGeneral)
        coEvery { protocolosFalso.crearVisita(any(), any(), any()) } returns ResultadoRed.SinConexion
        vm.onGuardar(tecnico)
        assertEquals("Sin conexión con el servidor. Revisa tu red e intenta de nuevo.", vm.uiState.value.errorGeneral)
        coEvery { protocolosFalso.crearVisita(any(), any(), any()) } returns ResultadoRed.Exito(visita)
        coEvery { protocolosFalso.crearProtocolo(any(), any(), any()) } returns ResultadoRed.ErrorServidor(400, "Equipo inválido")
        vm.onGuardar(tecnico)
        assertEquals("Equipo inválido", vm.uiState.value.errorGeneral)
        coEvery { protocolosFalso.crearProtocolo(any(), any(), any()) } returns ResultadoRed.ErrorServidor(409, "Ya existe")
        coEvery { protocolosFalso.idProtocoloExistente(any(), any()) } returns null
        vm.onGuardar(tecnico)
        assertEquals("Ya existe", vm.uiState.value.errorGeneral)
        coEvery { protocolosFalso.crearProtocolo(any(), any(), any()) } returns ResultadoRed.SinConexion
        vm.onGuardar(tecnico)
        assertEquals("Sin conexión con el servidor. Revisa tu red e intenta de nuevo.", vm.uiState.value.errorGeneral)
    }
}
