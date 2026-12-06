package cl.induztek.app.viewmodel

import cl.induztek.app.network.ResultadoRed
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
class CrearUsuarioViewModelTest {

    private val repoFalso = mockk<UsuarioRepositorio>()
    private val jefe = DatosDePrueba.jefe

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(Repositorios)
        every { Repositorios.usuarios } returns repoFalso
        coEvery { repoFalso.roles() } returns ResultadoRed.Exito(listOf(DatosDePrueba.rolTecnico, DatosDePrueba.rolCliente))
    }

    @After
    fun limpiar() {
        unmockkAll()
        Dispatchers.resetMain()
    }

    private fun viewModelConDatosValidos(): CrearUsuarioViewModel {
        val vm = CrearUsuarioViewModel()
        vm.onRutCambia("764829158")
        vm.onRutTermina()
        vm.onNombreCambia("Ana Pérez")
        vm.onCorreoCambia("ana@induztek.cl")
        vm.onRolCambia(DatosDePrueba.rolTecnico)
        return vm
    }

    @Test
    fun alCrearseCargaLosRoles() {
        val vm = CrearUsuarioViewModel()
        assertEquals(2, vm.uiState.value.roles.size)
    }

    @Test
    fun rutSeFormateaAlTerminarDeEscribir() {
        val vm = viewModelConDatosValidos()
        assertEquals("76.482.915-8", vm.uiState.value.rut)
    }

    @Test
    fun formularioVacioMuestraErroresYNoLlamaAlServidor() {
        val vm = CrearUsuarioViewModel()
        vm.onCrear(jefe)
        assertEquals("El RUT es obligatorio", vm.uiState.value.errorRut)
        assertEquals("Ingresa el nombre (mínimo 3 caracteres)", vm.uiState.value.errorNombre)
        assertEquals("El correo es obligatorio", vm.uiState.value.errorCorreo)
        assertEquals("Elige un rol", vm.uiState.value.errorRol)
        coVerify(exactly = 0) { repoFalso.crear(any(), any()) }
    }

    @Test
    fun telefonoInvalidoNoLlamaAlServidor() {
        val vm = viewModelConDatosValidos()
        vm.onTelefonoCambia("123")
        vm.onCrear(jefe)
        assertEquals("Teléfono inválido", vm.uiState.value.errorTelefono)
        coVerify(exactly = 0) { repoFalso.crear(any(), any()) }
    }

    @Test
    fun usuarioCreadoMuestraMensajeYLimpiaElFormulario() {
        coEvery { repoFalso.crear(1, any()) } returns
            ResultadoRed.Exito(DatosDePrueba.usuario(id = 10, nombre = "Ana Pérez", correo = "ana@induztek.cl"))
        val vm = viewModelConDatosValidos()
        vm.onCrear(jefe)
        assertEquals("Usuario creado. Se envió una contraseña temporal a ana@induztek.cl.", vm.uiState.value.exito)
        assertEquals("", vm.uiState.value.nombre)
        assertNull(vm.uiState.value.rol)
    }

    @Test
    fun clienteEnviaLosDatosDeLaEmpresa() {
        coEvery { repoFalso.crear(any(), any()) } returns ResultadoRed.Exito(DatosDePrueba.cliente)
        val vm = viewModelConDatosValidos()
        vm.onRolCambia(DatosDePrueba.rolCliente)
        vm.onGiroCambia("Agroindustria")
        vm.onContactoNombreCambia("Marcela Fuentes")
        vm.onContactoCargoCambia("Jefa de Mantenimiento")
        vm.onCrear(jefe)
        coVerify { repoFalso.crear(1, match { it.giro == "Agroindustria" && it.rolId == 4L }) }
    }

    @Test
    fun rutRepetidoMuestraElMensajeDelServidor() {
        coEvery { repoFalso.crear(any(), any()) } returns ResultadoRed.ErrorServidor(409, "Ese RUT ya está registrado")
        val vm = viewModelConDatosValidos()
        vm.onCrear(jefe)
        assertEquals("Ese RUT ya está registrado", vm.uiState.value.errorGeneral)
    }

    @Test
    fun sinConexionNoSePuedeCrear() {
        coEvery { repoFalso.crear(any(), any()) } returns ResultadoRed.SinConexion
        val vm = viewModelConDatosValidos()
        vm.onCrear(jefe)
        assertEquals("Sin conexión con el servidor. Crear usuarios requiere internet.", vm.uiState.value.errorGeneral)
    }

    @Test
    fun tecnicoSoloPuedeCrearClientes() {
        val vm = CrearUsuarioViewModel()
        vm.soloClientes()
        assertTrue(vm.uiState.value.rolFijo)
        assertEquals(DatosDePrueba.rolCliente, vm.uiState.value.rol)
        vm.onNombreCambia("Empresa X")
        vm.onLimpiar()
        assertEquals("", vm.uiState.value.nombre)
        assertEquals(DatosDePrueba.rolCliente, vm.uiState.value.rol)
    }
}
