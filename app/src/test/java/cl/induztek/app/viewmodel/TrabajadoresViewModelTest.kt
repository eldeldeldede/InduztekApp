package cl.induztek.app.viewmodel

import cl.induztek.app.network.ResultadoRed
import cl.induztek.app.repository.Repositorios
import cl.induztek.app.repository.UsuarioRepositorio
import io.mockk.coEvery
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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TrabajadoresViewModelTest {

    private val repoFalso = mockk<UsuarioRepositorio>()
    private val tecnico = DatosDePrueba.tecnico

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(Repositorios)
        every { Repositorios.usuarios } returns repoFalso
        coEvery { repoFalso.listarPersonal() } returns ResultadoRed.Exito(listOf(DatosDePrueba.jefe, tecnico))
    }

    @After
    fun limpiar() {
        unmockkAll()
        Dispatchers.resetMain()
    }

    @Test
    fun cargaElPersonal() {
        val vm = TrabajadoresViewModel()
        vm.cargar(DatosDePrueba.jefe)
        vm.onBuscar("diego")
        assertEquals(2, vm.uiState.value.trabajadores.size)
        assertEquals(1L, vm.uiState.value.idActor)
    }

    @Test
    fun verYCerrarElPerfilDeUnTrabajador() {
        val vm = TrabajadoresViewModel()
        vm.onVerPerfil(tecnico)
        assertEquals(tecnico, vm.uiState.value.seleccionado)
        vm.onCerrarPerfil()
        assertNull(vm.uiState.value.seleccionado)
    }

    @Test
    fun desactivarActualizaLaListaYElPerfilAbierto() {
        coEvery { repoFalso.cambiarEstado(1, 3, false) } returns ResultadoRed.Exito(tecnico.copy(activo = false))
        val vm = TrabajadoresViewModel()
        vm.cargar(DatosDePrueba.jefe)
        vm.onVerPerfil(tecnico)
        vm.onCambiarEstado(tecnico)
        assertFalse(vm.uiState.value.trabajadores[1].activo)
        assertFalse(vm.uiState.value.seleccionado!!.activo)
        assertEquals("Cuenta desactivada", vm.uiState.value.mensaje)
    }

    @Test
    fun activarCuentaMuestraMensaje() {
        val inactivo = tecnico.copy(activo = false)
        coEvery { repoFalso.cambiarEstado(1, 3, true) } returns ResultadoRed.Exito(tecnico)
        val vm = TrabajadoresViewModel()
        vm.cargar(DatosDePrueba.jefe)
        vm.onCambiarEstado(inactivo)
        assertEquals("Cuenta activada", vm.uiState.value.mensaje)
    }

    @Test
    fun errorAlCambiarEstado() {
        coEvery { repoFalso.cambiarEstado(any(), any(), any()) } returns ResultadoRed.SinConexion
        val vm = TrabajadoresViewModel()
        vm.cargar(DatosDePrueba.jefe)
        vm.onCambiarEstado(tecnico)
        assertEquals("Sin conexión con el servidor. Revisa tu red e intenta de nuevo.", vm.uiState.value.error)
        assertNull(vm.uiState.value.mensaje)
    }
}
