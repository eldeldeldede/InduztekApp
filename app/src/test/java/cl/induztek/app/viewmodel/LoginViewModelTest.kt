package cl.induztek.app.viewmodel

import cl.induztek.app.data.SesionPreferencias
import cl.induztek.app.model.Usuario
import cl.induztek.app.network.ResultadoRed
import cl.induztek.app.repository.Repositorios
import cl.induztek.app.repository.UsuarioRepositorio
import cl.induztek.app.data.Seguridad
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val repoFalso = mockk<UsuarioRepositorio>()
    private val jefe = DatosDePrueba.jefe

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(Repositorios)
        every { Repositorios.usuarios } returns repoFalso
        mockkConstructor(SesionPreferencias::class)
        every { anyConstructed<SesionPreferencias>().leerUltimoIngreso() } returns null
    }

    @After
    fun limpiar() {
        unmockkAll()
        Dispatchers.resetMain()
    }

    private fun viewModelCon(correo: String, clave: String): LoginViewModel {
        val vm = LoginViewModel(mockk(relaxed = true))
        vm.onCorreoCambia(correo)
        vm.onClaveCambia(clave)
        return vm
    }

    @Test
    fun onIngresarCumpleLosTresCriterios() {
        // Criterio 1: credenciales correctas -> ingresa y no muestra ningún error
        coEvery { repoFalso.iniciarSesion("jefe@induztek.cl", "Induztek2026") } returns ResultadoRed.Exito(jefe)
        val vmCorrecto = viewModelCon("jefe@induztek.cl", "Induztek2026")
        var ingreso: Usuario? = null
        vmCorrecto.onIngresar { ingreso = it }
        assertNotNull(ingreso)
        assertNull(vmCorrecto.uiState.value.errorGeneral)

        // Criterio 2: contraseña incorrecta -> el servidor responde 401 y se muestra su mensaje
        coEvery { repoFalso.iniciarSesion("jefe@induztek.cl", "Mala2026") } returns
            ResultadoRed.ErrorServidor(401, "Correo o contraseña incorrectos")
        val vmIncorrecto = viewModelCon("jefe@induztek.cl", "Mala2026")
        vmIncorrecto.onIngresar { }
        assertEquals("Correo o contraseña incorrectos", vmIncorrecto.uiState.value.errorGeneral)

        // Criterio 3: campos vacíos -> error en cada campo y no llama al servidor
        val vmVacio = viewModelCon("", "")
        vmVacio.onIngresar { }
        assertEquals("El correo es obligatorio", vmVacio.uiState.value.errorCorreo)
        assertEquals("La contraseña es obligatoria", vmVacio.uiState.value.errorClave)
        coVerify(exactly = 0) { repoFalso.iniciarSesion("", "") }
    }

    @Test
    fun camposVaciosMuestranErroresYNoLlamaAlServidor() {
        val vm = viewModelCon("", "")
        vm.onIngresar { }
        assertEquals("El correo es obligatorio", vm.uiState.value.errorCorreo)
        assertEquals("La contraseña es obligatoria", vm.uiState.value.errorClave)
        coVerify(exactly = 0) { repoFalso.iniciarSesion(any(), any()) }
    }

    @Test
    fun credencialesCorrectasIngresanSinMostrarErrores() {
        coEvery { repoFalso.iniciarSesion("jefe@induztek.cl", "Induztek2026") } returns ResultadoRed.Exito(jefe)
        val vm = viewModelCon("jefe@induztek.cl", "Induztek2026")
        var ingreso: Usuario? = null
        vm.onIngresar { ingreso = it }
        assertNotNull(ingreso)
        assertNull(vm.uiState.value.errorGeneral)
        assertEquals("", vm.uiState.value.clave)
    }

    @Test
    fun claveIncorrectaMuestraElMensajeDelServidor() {
        coEvery { repoFalso.iniciarSesion(any(), any()) } returns ResultadoRed.ErrorServidor(401, "Correo o contraseña incorrectos")
        val vm = viewModelCon("jefe@induztek.cl", "Mala2026")
        vm.onIngresar { }
        assertEquals("Correo o contraseña incorrectos", vm.uiState.value.errorGeneral)
        assertFalse(vm.uiState.value.cargando)
    }

    @Test
    fun cuentaDesactivadaNoIngresa() {
        coEvery { repoFalso.iniciarSesion(any(), any()) } returns ResultadoRed.Exito(jefe.copy(activo = false))
        val vm = viewModelCon("jefe@induztek.cl", "Induztek2026")
        var ingreso: Usuario? = null
        vm.onIngresar { ingreso = it }
        assertNull(ingreso)
        assertEquals("Tu cuenta está desactivada. Contacta al Jefe técnico.", vm.uiState.value.errorGeneral)
    }

    @Test
    fun sinConexionYSinIngresoPrevioNoPermiteEntrar() {
        coEvery { repoFalso.iniciarSesion(any(), any()) } returns ResultadoRed.SinConexion
        val vm = viewModelCon("jefe@induztek.cl", "Induztek2026")
        vm.onIngresar { }
        assertEquals(
            "Sin conexión con el servidor. Para ingresar sin señal debes haber iniciado sesión antes en este teléfono.",
            vm.uiState.value.errorGeneral
        )
    }

    @Test
    fun sinConexionIngresaConLaUltimaSesionGuardada() {
        coEvery { repoFalso.iniciarSesion(any(), any()) } returns ResultadoRed.SinConexion
        every { anyConstructed<SesionPreferencias>().leerUltimoIngreso() } returns
            SesionPreferencias.UltimoIngreso(jefe, Seguridad.sha256("Induztek2026"))
        val vm = viewModelCon("JEFE@induztek.cl", "Induztek2026")
        var ingreso: Usuario? = null
        vm.onIngresar { ingreso = it }
        assertEquals(jefe, ingreso)
    }

    @Test
    fun sinConexionConClaveDistintaALaGuardada() {
        coEvery { repoFalso.iniciarSesion(any(), any()) } returns ResultadoRed.SinConexion
        every { anyConstructed<SesionPreferencias>().leerUltimoIngreso() } returns
            SesionPreferencias.UltimoIngreso(jefe, Seguridad.sha256("Induztek2026"))
        val vm = viewModelCon("jefe@induztek.cl", "Mala2026")
        vm.onIngresar { }
        assertEquals("Correo o contraseña incorrectos", vm.uiState.value.errorGeneral)
    }

    @Test
    fun sinConexionNoPermiteUsarLaClaveTemporal() {
        coEvery { repoFalso.iniciarSesion(any(), any()) } returns ResultadoRed.SinConexion
        every { anyConstructed<SesionPreferencias>().leerUltimoIngreso() } returns
            SesionPreferencias.UltimoIngreso(jefe.copy(debeCambiarContrasena = true), Seguridad.sha256("Induztek2026"))
        val vm = viewModelCon("jefe@induztek.cl", "Induztek2026")
        vm.onIngresar { }
        assertEquals("Debes cambiar tu contraseña temporal con conexión a internet.", vm.uiState.value.errorGeneral)
    }

    @Test
    fun elOjoMuestraYOcultaLaClave() {
        val vm = viewModelCon("jefe@induztek.cl", "Induztek2026")
        vm.onAlternarVisibilidad()
        assertTrue(vm.uiState.value.claveVisible)
        vm.onAlternarVisibilidad()
        assertFalse(vm.uiState.value.claveVisible)
    }
}
