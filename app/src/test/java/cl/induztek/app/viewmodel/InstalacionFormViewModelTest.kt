package cl.induztek.app.viewmodel

import cl.induztek.app.model.Comuna
import cl.induztek.app.model.Instalacion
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InstalacionFormViewModelTest {

    private val equiposFalso = mockk<EquipoRepositorio>()
    private val protocolosFalso = mockk<ProtocoloRepositorio>()
    private val usuariosFalso = mockk<UsuarioRepositorio>()
    private val jefe = DatosDePrueba.jefe
    private val cliente = DatosDePrueba.cliente

    private val subestacion = Instalacion(
        idInstalacion = 1, idUsuario = 7, nombre = "Subestación Norte", ubicacion = "Ruta 5 km 12",
        idComuna = 10, comunaNombre = "Chillán", clienteNombre = "Envasadora del Pacífico"
    )
    private val bodega = Instalacion(
        idInstalacion = 2, idUsuario = 8, nombre = "Bodega Central", ubicacion = "Calle 2",
        idComuna = 11, comunaNombre = "Concepción", clienteNombre = "Clínica Los Aromos"
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(Repositorios)
        every { Repositorios.equipos } returns equiposFalso
        every { Repositorios.protocolos } returns protocolosFalso
        every { Repositorios.usuarios } returns usuariosFalso
    }

    @After
    fun limpiar() {
        unmockkAll()
        Dispatchers.resetMain()
    }

    private val chillan = Comuna(10, 16, "Chillán")

    private fun viewModelCargado(idInstalacion: Long): InstalacionFormViewModel {
        coEvery { equiposFalso.comunas() } returns ResultadoRed.Exito(listOf(chillan))
        coEvery { usuariosFalso.listarClientes() } returns ResultadoRed.Exito(listOf(cliente, cliente.copy(idUsuario = 9, activo = false)))
        val vm = InstalacionFormViewModel()
        vm.cargar(idInstalacion, jefe)
        return vm
    }

    @Test
    fun nuevaInstalacionSoloOfreceClientesActivos() {
        val vm = viewModelCargado(0)
        assertTrue(vm.uiState.value.esNueva)
        assertEquals(listOf(cliente), vm.uiState.value.clientes)
    }

    @Test
    fun formularioIncompletoMuestraErrores() {
        val vm = viewModelCargado(0)
        vm.onNombreCambia("Su")
        vm.onGuardar()
        assertEquals("Elige el cliente", vm.uiState.value.errorCliente)
        assertEquals("Ingresa el nombre (mínimo 3 caracteres)", vm.uiState.value.errorNombre)
        assertEquals("Elige la comuna", vm.uiState.value.errorComuna)
        coVerify(exactly = 0) { equiposFalso.crearInstalacion(any()) }
    }

    @Test
    fun creaUnaInstalacionNueva() {
        coEvery { equiposFalso.crearInstalacion(any()) } returns ResultadoRed.Exito(subestacion)
        val vm = viewModelCargado(0)
        vm.onClienteCambia(cliente)
        vm.onNombreCambia("Subestación Norte")
        vm.onUbicacionCambia("Ruta 5 km 12")
        vm.onComunaCambia(chillan)
        vm.onObservacionesCambia("Pedir llave en portería")
        vm.onGuardar()
        assertTrue(vm.uiState.value.guardado)
        coVerify { equiposFalso.crearInstalacion(match { it.clienteId == 7L && it.comunaId == 10L }) }
    }

    @Test
    fun editarCargaLosDatosYActualiza() {
        coEvery { equiposFalso.instalacion(1, jefe) } returns ResultadoRed.Exito(subestacion)
        coEvery { equiposFalso.actualizarInstalacion(1, any()) } returns ResultadoRed.Exito(subestacion)
        val vm = viewModelCargado(1)
        assertEquals("Subestación Norte", vm.uiState.value.nombre)
        assertEquals(chillan, vm.uiState.value.comuna)
        vm.onGuardar()
        assertTrue(vm.uiState.value.guardado)
        coVerify { equiposFalso.actualizarInstalacion(1, any()) }
    }

    @Test
    fun errorAlCargarYAlGuardar() {
        coEvery { equiposFalso.instalacion(1, jefe) } returns ResultadoRed.ErrorServidor(404, "No existe")
        val vm = viewModelCargado(1)
        assertEquals("No existe", vm.uiState.value.errorGeneral)
        coEvery { equiposFalso.actualizarInstalacion(any(), any()) } returns ResultadoRed.SinConexion
        vm.onNombreCambia("Subestación Norte")
        vm.onComunaCambia(chillan)
        vm.onGuardar()
        assertEquals("Sin conexión con el servidor. Revisa tu red e intenta de nuevo.", vm.uiState.value.errorGeneral)
        assertNull(vm.uiState.value.errorNombre)
    }
}
