package cl.induztek.app.viewmodel

import cl.induztek.app.data.SesionPreferencias
import cl.induztek.app.network.ResultadoRed
import cl.induztek.app.repository.Repositorios
import cl.induztek.app.repository.Sincronizador
import cl.induztek.app.repository.UsuarioRepositorio
import io.mockk.coEvery
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkObject
import io.mockk.runs
import io.mockk.unmockkAll
import io.mockk.verify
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

@OptIn(ExperimentalCoroutinesApi::class)
class SesionViewModelTest {

    private val repoFalso = mockk<UsuarioRepositorio>()
    private val jefe = DatosDePrueba.jefe

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(Repositorios)
        every { Repositorios.usuarios } returns repoFalso
        mockkObject(Sincronizador)
        every { Sincronizador.alVolverConexion(any()) } just runs
        mockkConstructor(SesionPreferencias::class)
        every { anyConstructed<SesionPreferencias>().leer() } returns null
        every { anyConstructed<SesionPreferencias>().guardar(any()) } just runs
        every { anyConstructed<SesionPreferencias>().borrar() } just runs
    }

    @After
    fun limpiar() {
        unmockkAll()
        Dispatchers.resetMain()
    }

    @Test
    fun sinSesionGuardadaEmpiezaSinUsuario() {
        val vm = SesionViewModel(mockk(relaxed = true))
        assertNull(vm.usuarioActual.value)
    }

    @Test
    fun iniciarYCerrarSesion() {
        val vm = SesionViewModel(mockk(relaxed = true))
        vm.iniciarSesion(jefe)
        assertEquals(jefe, vm.usuarioActual.value)
        verify { anyConstructed<SesionPreferencias>().guardar(jefe) }
        vm.cerrarSesion()
        assertNull(vm.usuarioActual.value)
        verify { anyConstructed<SesionPreferencias>().borrar() }
    }

    @Test
    fun sesionGuardadaSeActualizaConLosDatosDelServidor() {
        every { anyConstructed<SesionPreferencias>().leer() } returns jefe
        coEvery { repoFalso.obtener(1) } returns ResultadoRed.Exito(jefe.copy(nombre = "Nombre nuevo"))
        val vm = SesionViewModel(mockk(relaxed = true))
        assertEquals("Nombre nuevo", vm.usuarioActual.value?.nombre)
    }

    @Test
    fun cuentaDesactivadaEnElServidorCierraLaSesion() {
        every { anyConstructed<SesionPreferencias>().leer() } returns jefe
        coEvery { repoFalso.obtener(1) } returns ResultadoRed.Exito(jefe.copy(activo = false))
        val vm = SesionViewModel(mockk(relaxed = true))
        assertNull(vm.usuarioActual.value)
    }

    @Test
    fun usuarioEliminadoCierraLaSesion() {
        every { anyConstructed<SesionPreferencias>().leer() } returns jefe
        coEvery { repoFalso.obtener(1) } returns ResultadoRed.ErrorServidor(404, "No existe")
        val vm = SesionViewModel(mockk(relaxed = true))
        assertNull(vm.usuarioActual.value)
    }

    @Test
    fun sinConexionMantieneLaSesionGuardada() {
        every { anyConstructed<SesionPreferencias>().leer() } returns jefe
        coEvery { repoFalso.obtener(1) } returns ResultadoRed.SinConexion
        val vm = SesionViewModel(mockk(relaxed = true))
        assertEquals(jefe, vm.usuarioActual.value)
    }

    @Test
    fun sesionGuardadaDeCuentaInactivaSeDescarta() {
        every { anyConstructed<SesionPreferencias>().leer() } returns jefe.copy(activo = false)
        val vm = SesionViewModel(mockk(relaxed = true))
        assertNull(vm.usuarioActual.value)
        verify { anyConstructed<SesionPreferencias>().borrar() }
    }
}
