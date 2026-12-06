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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ClientesViewModelTest {

    private val repoFalso = mockk<UsuarioRepositorio>()
    private val cliente = DatosDePrueba.cliente

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(Repositorios)
        every { Repositorios.usuarios } returns repoFalso
        coEvery { repoFalso.listarClientes() } returns ResultadoRed.Exito(listOf(cliente))
    }

    @After
    fun limpiar() {
        unmockkAll()
        Dispatchers.resetMain()
    }

    @Test
    fun soloElJefePuedeDesactivarClientes() {
        val vm = ClientesViewModel()
        vm.cargar(DatosDePrueba.jefe)
        assertTrue(vm.uiState.value.puedeDesactivar)
        assertEquals(1, vm.uiState.value.clientes.size)
        vm.cargar(DatosDePrueba.tecnico)
        assertFalse(vm.uiState.value.puedeDesactivar)
    }

    @Test
    fun sinConexionMantieneLaListaYMuestraError() {
        val vm = ClientesViewModel()
        vm.cargar(DatosDePrueba.jefe)
        coEvery { repoFalso.listarClientes() } returns ResultadoRed.SinConexion
        vm.cargar(DatosDePrueba.jefe)
        assertEquals(1, vm.uiState.value.clientes.size)
        assertEquals("Sin conexión con el servidor. Revisa tu red e intenta de nuevo.", vm.uiState.value.error)
    }

    @Test
    fun desactivarClienteActualizaLaLista() {
        coEvery { repoFalso.cambiarEstado(1, 7, false) } returns ResultadoRed.Exito(cliente.copy(activo = false))
        val vm = ClientesViewModel()
        vm.cargar(DatosDePrueba.jefe)
        vm.onCambiarEstado(cliente)
        assertFalse(vm.uiState.value.clientes.first().activo)
        assertEquals("Cuenta desactivada", vm.uiState.value.mensaje)
    }

    @Test
    fun errorAlCambiarEstado() {
        coEvery { repoFalso.cambiarEstado(any(), any(), any()) } returns ResultadoRed.ErrorServidor(403, "Solo el Jefe técnico")
        val vm = ClientesViewModel()
        vm.cargar(DatosDePrueba.jefe)
        vm.onCambiarEstado(cliente)
        assertEquals("Solo el Jefe técnico", vm.uiState.value.error)
    }

    @Test
    fun editarCargaLosDatosYValidaAntesDeGuardar() {
        val vm = ClientesViewModel()
        vm.cargar(DatosDePrueba.jefe)
        vm.onBuscar("envasadora")
        vm.onEditar(cliente)
        assertEquals("Envasadora del Pacífico", vm.uiState.value.nombre)
        vm.onNombreCambia("E")
        vm.onTelefonoCambia("12")
        vm.onGuardarEdicion()
        assertEquals("Ingresa el nombre (mínimo 3 caracteres)", vm.uiState.value.errorNombre)
        assertEquals("Teléfono inválido", vm.uiState.value.errorTelefono)
        coVerify(exactly = 0) { repoFalso.actualizarPerfil(any(), any(), any()) }
        vm.onCancelarEdicion()
        assertNull(vm.uiState.value.clienteEnEdicion)
    }

    @Test
    fun guardarEdicionActualizaElCliente() {
        coEvery { repoFalso.actualizarPerfil(1, 7, any()) } returns ResultadoRed.Exito(cliente.copy(nombre = "Envasadora Sur"))
        val vm = ClientesViewModel()
        vm.cargar(DatosDePrueba.jefe)
        vm.onEditar(cliente)
        vm.onNombreCambia("Envasadora Sur")
        vm.onGiroCambia("Agroindustria")
        vm.onContactoNombreCambia("Marcela Fuentes")
        vm.onContactoCargoCambia("Jefa")
        vm.onGuardarEdicion()
        assertEquals("Cliente actualizado", vm.uiState.value.mensaje)
        assertEquals("Envasadora Sur", vm.uiState.value.clientes.first().nombre)
        assertNull(vm.uiState.value.clienteEnEdicion)
    }

    @Test
    fun errorAlGuardarEdicion() {
        coEvery { repoFalso.actualizarPerfil(any(), any(), any()) } returns ResultadoRed.SinConexion
        val vm = ClientesViewModel()
        vm.cargar(DatosDePrueba.jefe)
        vm.onEditar(cliente)
        vm.onGuardarEdicion()
        assertEquals("Sin conexión con el servidor. Revisa tu red e intenta de nuevo.", vm.uiState.value.errorEdicion)
    }
}
