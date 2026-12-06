package cl.induztek.app.viewmodel

import androidx.lifecycle.viewmodel.compose.viewModel
import cl.induztek.app.model.CodigoRol
import cl.induztek.app.model.Usuario
import cl.induztek.app.network.ResultadoRed
import cl.induztek.app.network.RolDto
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CrearCuentaMockTest {

    // El MOCK: un repositorio falso que reemplaza al real (no llama al servidor)
    private val repoFalso = mockk<UsuarioRepositorio>()

    // Datos de apoyo
    private val jefe = Usuario(
        idUsuario = 1, idRol = 3, codigoRol = CodigoRol.JEFE_TECNICO,
        rut = "11111111-1", nombre = "Jefe", correo = "jefe@induztek.cl", passwordHash = ""
    )
    private val rolTecnico = RolDto(1, "TECNICO", "Técnico de terreno")

    @Before
    fun preparar() {
        // viewModelScope usa el hilo Main de Android, que no existe en un test: lo reemplazamos
        Dispatchers.setMain(UnconfinedTestDispatcher())

        // Repositorios es un object: con mockkObject hacemos que entregue nuestro repositorio falso
        mockkObject(Repositorios)
        every { Repositorios.usuarios } returns repoFalso

        // El ViewModel pide los roles al crearse: programamos esa respuesta
        coEvery { repoFalso.roles() } returns ResultadoRed.Exito(listOf(rolTecnico))
    }

    @After
    fun limpiar() {
        unmockkAll()
        Dispatchers.resetMain()
    }

    // Llena el formulario con datos válidos; cada test cambia solo lo que quiere probar
    private fun viewModelConDatosValidos(): CrearUsuarioViewModel {
        val vm = CrearUsuarioViewModel()
        vm.onRutCambia("76.482.915-8")
        vm.onNombreCambia("Ana Pérez")
        vm.onCorreoCambia("ana@induztek.cl")
        vm.onRolCambia(rolTecnico)
        return vm
    }

    @Test
    fun sinNombre_muestraError_yNoLlamaAlServidor() {
        val vm = viewModelConDatosValidos()
        vm.onNombreCambia("")

        vm.onCrear(jefe)

        assertEquals("Ingresa el nombre (mínimo 3 caracteres)", vm.uiState.value.errorNombre)
        coVerify(exactly = 0) { repoFalso.crear(any(), any()) }
    }

    @Test
    fun sinCorreo_muestraError_yNoLlamaAlServidor() {
        val vm = viewModelConDatosValidos()
        vm.onCorreoCambia("")

        vm.onCrear(jefe)

        assertEquals("El correo es obligatorio", vm.uiState.value.errorCorreo)
        coVerify(exactly = 0) { repoFalso.crear(any(), any()) }
    }

    @Test
    fun correoSinFormato_muestraError_yNoLlamaAlServidor() {
        val vm = viewModelConDatosValidos()
        vm.onCorreoCambia("ana.induztek.cl")

        vm.onCrear(jefe)

        assertEquals("Ingresa un correo válido", vm.uiState.value.errorCorreo)
        coVerify(exactly = 0) { repoFalso.crear(any(), any()) }
    }

    @Test
    fun datosValidos_llamaAlServidor_yMuestraExito() {
        // El servidor (falso) responde que creó al usuario
        val creado = jefe.copy(idUsuario = 10, nombre = "Ana Pérez", correo = "ana@induztek.cl")
        coEvery { repoFalso.crear(any(), any()) } returns ResultadoRed.Exito(creado)
        val vm = viewModelConDatosValidos()

        vm.onCrear(jefe)

        assertNotNull(vm.uiState.value.exito)
        assertNull(vm.uiState.value.errorGeneral)
        coVerify(exactly = 1) { repoFalso.crear(1, any()) }
    }

    @Test
    fun servidorResponde409_muestraElMensajeDelServidor() {
        // El servidor (falso) responde 409: el RUT ya existe
        coEvery { repoFalso.crear(any(), any()) } returns ResultadoRed.ErrorServidor(409, "RUT ya registrado")
        val vm = viewModelConDatosValidos()

        vm.onCrear(jefe)

        assertEquals("RUT ya registrado", vm.uiState.value.errorGeneral)
        assertNull(vm.uiState.value.exito)
    }

    @Test
    fun telefonoInvalido_muestraError_yNoLlamaAlServidor(){
        val vm = viewModelConDatosValidos()
        vm.onTelefonoCambia("123")

        vm.onCrear(jefe)

        assertEquals("Teléfono inválido", vm.uiState.value.errorTelefono)
        coVerify(exactly = 0) { repoFalso.crear(any(), any()) }
    }

    @Test
    fun sinRol_muestraError_yNoLlamaAlServidor(){
        val vmSinRol = CrearUsuarioViewModel()
        vmSinRol.onRutCambia("76.482.915-8")
        vmSinRol.onNombreCambia("Ana Pérez")
        vmSinRol.onCorreoCambia("ana@induztek.cl")

        vmSinRol.onCrear(jefe)

        assertEquals("Elige un rol", vmSinRol.uiState.value.errorRol)
        coVerify(exactly = 0) { repoFalso.crear(any(), any()) }
    }

    @Test
    fun sinConexion_muestraError_yLlamaAlServidor(){
        coEvery { repoFalso.crear(any(), any()) } returns ResultadoRed.SinConexion

        val vm = viewModelConDatosValidos()
        vm.onCrear(jefe)

        assertEquals("Sin conexión con el servidor. Crear usuarios requiere internet.", vm.uiState.value.errorGeneral)
    }


}