package cl.induztek.app.viewmodel

import cl.induztek.app.model.CodigoRol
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CambiarClaveViewModelTest {

    private val repoFalso= mockk<UsuarioRepositorio>()

    private val jefe= Usuario(
        idUsuario = 1, idRol = 3, codigoRol = CodigoRol.JEFE_TECNICO,
        rut = "11111111-1", nombre = "jefe", correo = "jefe@induztek.cl", passwordHash = "",
        debeCambiarContrasena = true
    )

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

    private fun viewModelConDatosValidos(): CambiarClaveViewModel {
        val vm = CambiarClaveViewModel(application = mockk(relaxed = true))
        vm.onActualCambia("Induztek2026")
        vm.onNuevaCambia("Induztek2027")
        vm.onConfirmacionCambia("Induztek2027")
        return vm
    }

    @Test
    fun confirmacionDistintaMuestraErrorYNoLlamaAlServidor() {
        val vm = viewModelConDatosValidos()
        vm.onConfirmacionCambia("induztek2027")
        vm.onGuardar(jefe) {}
        assertEquals("Las contraseñas no coinciden", vm.uiState.value.errorConfirmacion)
        coVerify(exactly = 0) { repoFalso.cambiarContrasena(any(), any(), any()) }
    }

    @Test
    fun nuevaIgualALaActualMuestraErrorYNoLlamaAlServidor() {
        val vm = viewModelConDatosValidos()
        vm.onNuevaCambia("Induztek2026")
        vm.onGuardar(jefe) {}
        assertEquals("Debe ser distinta de la contraseña actual", vm.uiState.value.errorNueva)
        coVerify(exactly = 0) { repoFalso.cambiarContrasena(any(), any(), any()) }
    }

    @Test
    fun claveActualIncorrectaMuestraElMensajeDelServidor() {
        coEvery { repoFalso.cambiarContrasena(any(), any(), any()) } returns ResultadoRed.ErrorServidor(401, "Contraseña incorrecta")
        val vm = viewModelConDatosValidos()
        vm.onActualCambia("Induztek202016")
        vm.onGuardar(jefe) {}
        assertEquals("Contraseña incorrecta", vm.uiState.value.errorGeneral)
    }

    @Test
    fun cambioContrasenaExitoso() {
        coEvery { repoFalso.cambiarContrasena(any(), any(), any()) } returns ResultadoRed.Exito(Unit)
        val vm = viewModelConDatosValidos()
        var recibido: Usuario? = null
        vm.onGuardar(jefe) { recibido = it }
        assertNotNull(recibido)
        assertFalse(recibido!!.debeCambiarContrasena)
    }
}
