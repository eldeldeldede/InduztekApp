package cl.induztek.app.viewmodel

import cl.induztek.app.model.PasoRecuperacion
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecuperarClaveViewModelTest {

    private val repoFalso = mockk<UsuarioRepositorio>()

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

    private fun viewModelEnPasoConfirmar(): RecuperarClaveViewModel {
        coEvery { repoFalso.solicitarRecuperacion(any()) } returns ResultadoRed.Exito("Te enviamos un código")
        val vm = RecuperarClaveViewModel()
        vm.onCorreoCambia("jefe@induztek.cl")
        vm.onSolicitarCodigo()
        vm.onCodigoCambia("123456")
        vm.onNuevaCambia("Segura2026")
        vm.onConfirmacionCambia("Segura2026")
        return vm
    }

    @Test
    fun correoInvalidoNoPideElCodigo() {
        val vm = RecuperarClaveViewModel()
        vm.onCorreoCambia("jefe.induztek.cl")
        vm.onSolicitarCodigo()
        assertEquals("Ingresa un correo válido", vm.uiState.value.errorCorreo)
        coVerify(exactly = 0) { repoFalso.solicitarRecuperacion(any()) }
    }

    @Test
    fun alPedirElCodigoPasaAlSegundoPaso() {
        val vm = viewModelEnPasoConfirmar()
        assertEquals(PasoRecuperacion.CONFIRMAR, vm.uiState.value.paso)
        assertEquals("Te enviamos un código", vm.uiState.value.informacion)
    }

    @Test
    fun sinConexionAlPedirElCodigoMuestraError() {
        coEvery { repoFalso.solicitarRecuperacion(any()) } returns ResultadoRed.SinConexion
        val vm = RecuperarClaveViewModel()
        vm.onCorreoCambia("jefe@induztek.cl")
        vm.onSolicitarCodigo()
        assertEquals(PasoRecuperacion.SOLICITAR, vm.uiState.value.paso)
        assertEquals("Sin conexión con el servidor. Revisa tu red e intenta de nuevo.", vm.uiState.value.errorGeneral)
    }

    @Test
    fun codigoYClavesInvalidasNoConfirman() {
        val vm = viewModelEnPasoConfirmar()
        vm.onCodigoCambia("12a")
        vm.onNuevaCambia("123")
        vm.onConfirmacionCambia("456")
        vm.onConfirmar { }
        assertEquals("El código tiene 6 dígitos", vm.uiState.value.errorCodigo)
        assertEquals("Debe tener al menos 6 caracteres", vm.uiState.value.errorNueva)
        assertEquals("Las contraseñas no coinciden", vm.uiState.value.errorConfirmacion)
        coVerify(exactly = 0) { repoFalso.confirmarRecuperacion(any(), any(), any()) }
    }

    @Test
    fun confirmacionExitosaLimpiaLosCampos() {
        val vm = viewModelEnPasoConfirmar()
        coEvery { repoFalso.confirmarRecuperacion("jefe@induztek.cl", "123456", "Segura2026") } returns ResultadoRed.Exito(Unit)
        var terminado = false
        vm.onConfirmar { terminado = true }
        assertTrue(terminado)
        assertEquals("", vm.uiState.value.codigo)
        assertEquals("", vm.uiState.value.nueva)
    }

    @Test
    fun codigoVencidoMuestraElMensajeDelServidor() {
        val vm = viewModelEnPasoConfirmar()
        coEvery { repoFalso.confirmarRecuperacion(any(), any(), any()) } returns ResultadoRed.ErrorServidor(400, "El código expiró")
        vm.onConfirmar { }
        assertEquals("El código expiró", vm.uiState.value.errorGeneral)
    }

    @Test
    fun pedirOtroCodigoVuelveAlPrimerPaso() {
        val vm = viewModelEnPasoConfirmar()
        vm.onPedirOtroCodigo()
        assertEquals(PasoRecuperacion.SOLICITAR, vm.uiState.value.paso)
        assertEquals("", vm.uiState.value.codigo)
    }

    @Test
    fun cadaOjoCambiaSoloSuCampo() {
        val vm = RecuperarClaveViewModel()
        vm.onAlternarNueva()
        assertTrue(vm.uiState.value.nuevaVisible)
        assertFalse(vm.uiState.value.confirmacionVisible)
        vm.onAlternarConfirmacion()
        vm.onAlternarNueva()
        assertFalse(vm.uiState.value.nuevaVisible)
        assertTrue(vm.uiState.value.confirmacionVisible)
    }
}
