package cl.induztek.app.viewmodel

import cl.induztek.app.model.Usuario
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PerfilViewModelTest {

    private val repoFalso = mockk<UsuarioRepositorio>()
    private val cliente = DatosDePrueba.cliente

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(Repositorios)
        every { Repositorios.usuarios } returns repoFalso
    }

    @After
    fun limpiar() {
        unmockkAll()
        Dispatchers.resetMain()
    }

    private fun viewModelCargado(usuario: Usuario): PerfilViewModel {
        val vm = PerfilViewModel(mockk(relaxed = true))
        vm.cargar(usuario)
        return vm
    }

    @Test
    fun alCargarMuestraLosDatosDelUsuario() {
        val vm = viewModelCargado(cliente)
        assertEquals("Envasadora del Pacífico", vm.uiState.value.nombre)
        assertTrue(vm.uiState.value.esCliente)
        vm.onNombreCambia("Otro nombre")
        vm.cargar(cliente)
        assertEquals("Otro nombre", vm.uiState.value.nombre)
    }

    @Test
    fun nombreYTelefonoInvalidosNoSeGuardan() {
        val vm = viewModelCargado(cliente)
        vm.onNombreCambia("A")
        vm.onTelefonoCambia("12")
        vm.onGuardar(cliente) { }
        assertEquals("Ingresa el nombre (mínimo 3 caracteres)", vm.uiState.value.errorNombre)
        assertEquals("Teléfono inválido", vm.uiState.value.errorTelefono)
        coVerify(exactly = 0) { repoFalso.actualizarPerfil(any(), any(), any()) }
    }

    @Test
    fun clienteGuardaLosDatosDeSuEmpresa() {
        coEvery { repoFalso.actualizarPerfil(7, 7, any()) } returns ResultadoRed.Exito(cliente.copy(giro = "Agroindustria"))
        val vm = viewModelCargado(cliente)
        vm.onGiroCambia("Agroindustria")
        vm.onContactoNombreCambia("Marcela Fuentes")
        vm.onContactoCargoCambia("Jefa de Mantenimiento")
        var actualizado: Usuario? = null
        vm.onGuardar(cliente) { actualizado = it }
        assertEquals("Agroindustria", actualizado?.giro)
        assertEquals("Perfil actualizado", vm.uiState.value.exito)
        coVerify { repoFalso.actualizarPerfil(7, 7, match { it.contactoNombre == "Marcela Fuentes" }) }
    }

    @Test
    fun personalNoEnviaDatosDeEmpresa() {
        val tecnico = DatosDePrueba.tecnico
        coEvery { repoFalso.actualizarPerfil(any(), any(), any()) } returns ResultadoRed.Exito(tecnico)
        val vm = viewModelCargado(tecnico)
        vm.onGiroCambia("No corresponde")
        vm.onGuardar(tecnico) { }
        coVerify { repoFalso.actualizarPerfil(3, 3, match { it.giro == null }) }
    }

    @Test
    fun errorDelServidorAlGuardar() {
        coEvery { repoFalso.actualizarPerfil(any(), any(), any()) } returns ResultadoRed.SinConexion
        val vm = viewModelCargado(cliente)
        vm.onGuardar(cliente) { }
        assertEquals("Sin conexión con el servidor. Revisa tu red e intenta de nuevo.", vm.uiState.value.errorGeneral)
    }
}
