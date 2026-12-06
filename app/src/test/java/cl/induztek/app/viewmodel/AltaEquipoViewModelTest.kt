package cl.induztek.app.viewmodel

import cl.induztek.app.model.ClasificacionEquipo
import cl.induztek.app.model.Equipo
import cl.induztek.app.model.TipoEquipo
import cl.induztek.app.network.ResultadoRed
import cl.induztek.app.repository.EquipoRepositorio
import cl.induztek.app.repository.Repositorios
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
class AltaEquipoViewModelTest {

    private val equiposFalso = mockk<EquipoRepositorio>()
    private val jefe = DatosDePrueba.jefe
    private val transformador = TipoEquipo(1, "Transformador", ClasificacionEquipo.PRIMARIO)
    private val interruptor = TipoEquipo(2, "Interruptor", ClasificacionEquipo.PRIMARIO)

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(Repositorios)
        every { Repositorios.equipos } returns equiposFalso
        coEvery { equiposFalso.tiposEquipo() } returns ResultadoRed.Exito(listOf(transformador, interruptor))
    }

    @After
    fun limpiar() {
        unmockkAll()
        Dispatchers.resetMain()
    }

    private fun viewModelConDatosValidos(): AltaEquipoViewModel {
        val vm = AltaEquipoViewModel(mockk(relaxed = true))
        vm.onTagCambia("tr-01")
        vm.onMarcaCambia("ABB")
        vm.onModeloCambia("T-500")
        vm.onSerieCambia("S123")
        vm.onAnioCambia("2015")
        vm.onPotenciaCambia("500")
        vm.onTensionPrimariaCambia("13,2")
        vm.onTensionSecundariaCambia("0,4")
        vm.onObservacionesCambia("Sin novedades")
        return vm
    }

    @Test
    fun alCrearseCargaLosTiposYEligeElPrimero() {
        val vm = AltaEquipoViewModel(mockk(relaxed = true))
        assertEquals(2, vm.uiState.value.tipos.size)
        assertEquals(1L, vm.uiState.value.idTipoEquipo)
    }

    @Test
    fun sinConexionNoCargaLosTipos() {
        coEvery { equiposFalso.tiposEquipo() } returns ResultadoRed.SinConexion
        val vm = AltaEquipoViewModel(mockk(relaxed = true))
        assertEquals("No se pudieron cargar los tipos de equipo. Revisa tu conexión.", vm.uiState.value.errorGeneral)
    }

    @Test
    fun tagSeGuardaEnMayusculas() {
        val vm = viewModelConDatosValidos()
        assertEquals("TR-01", vm.uiState.value.tag)
    }

    @Test
    fun datosInvalidosNoSeGuardan() {
        val vm = viewModelConDatosValidos()
        vm.onTagCambia("")
        vm.onAnioCambia("1800")
        vm.onPotenciaCambia("0")
        vm.onGuardar(1) { }
        assertEquals("El TAG es obligatorio", vm.uiState.value.errorTag)
        assertEquals("Debe ser mayor que cero", vm.uiState.value.errorPotencia)
        assertTrue(vm.uiState.value.errorAnio != null)
        coVerify(exactly = 0) { equiposFalso.crearEquipo(any()) }
    }

    @Test
    fun interruptorValidaCorrienteYContactos() {
        val vm = viewModelConDatosValidos()
        vm.onTipoSeleccionado(2)
        vm.onCorrienteCambia("abc")
        vm.onMaxContactosCambia("-5")
        vm.onGuardar(1) { }
        assertEquals("Ingresa un número válido", vm.uiState.value.errorCorriente)
        assertEquals("Debe ser mayor que cero", vm.uiState.value.errorMaxContactos)
    }

    @Test
    fun equipoNuevoSeGuardaConSusDatos() {
        coEvery { equiposFalso.crearEquipo(any()) } returns ResultadoRed.Exito(Equipo(idEquipo = 5, idInstalacion = 1, tag = "TR-01", idTipoEquipo = 1))
        val vm = viewModelConDatosValidos()
        var guardado = false
        vm.onGuardar(1) { guardado = true }
        assertTrue(guardado)
        assertTrue(vm.uiState.value.guardadoExitoso)
        coVerify { equiposFalso.crearEquipo(match { it.tag == "TR-01" && it.potenciaKva == 500.0 && it.tensionPrimariaKv == 13.2 }) }
    }

    @Test
    fun tagRepetidoOfreceElEquipoExistente() {
        coEvery { equiposFalso.crearEquipo(any()) } returns ResultadoRed.ErrorServidor(409, "TAG repetido")
        coEvery { equiposFalso.idEquipoPorTag(1, "TR-01") } returns 5
        val vm = viewModelConDatosValidos()
        vm.onGuardar(1) { }
        assertEquals("Ya existe un equipo con este TAG en la instalación", vm.uiState.value.errorTag)
        assertEquals(5L, vm.uiState.value.idEquipoExistente)
    }

    @Test
    fun otrosErroresDelServidor() {
        coEvery { equiposFalso.crearEquipo(any()) } returns ResultadoRed.ErrorServidor(403, "Sin permiso")
        val vm = viewModelConDatosValidos()
        vm.onGuardar(1) { }
        assertEquals("Sin permiso", vm.uiState.value.errorGeneral)
        coEvery { equiposFalso.crearEquipo(any()) } returns ResultadoRed.SinConexion
        vm.onGuardar(1) { }
        assertEquals("Sin conexión con el servidor. Revisa tu red e intenta de nuevo.", vm.uiState.value.errorGeneral)
    }

    @Test
    fun editarCargaElEquipoYLoActualiza() {
        val existente = Equipo(
            idEquipo = 5, idInstalacion = 1, tag = "TR-01", idTipoEquipo = 1, marca = "ABB",
            anioFabricacion = 2015, potenciaKva = 500.0, tensionPrimariaKv = 13.2, observaciones = "Revisar"
        )
        coEvery { equiposFalso.equipo(5, jefe) } returns ResultadoRed.Exito(existente)
        coEvery { equiposFalso.actualizarEquipo(1, any()) } returns ResultadoRed.Exito(existente)
        val vm = AltaEquipoViewModel(mockk(relaxed = true))
        vm.cargarParaEditar(5, jefe)
        vm.cargarParaEditar(5, jefe)
        assertTrue(vm.uiState.value.modoEdicion)
        assertEquals("13,2", vm.uiState.value.tensionPrimariaKv)
        vm.onGuardar(1) { }
        coVerify(exactly = 1) { equiposFalso.equipo(5, jefe) }
        coVerify { equiposFalso.actualizarEquipo(1, match { it.idEquipo == 5L }) }
    }

    @Test
    fun errorAlCargarParaEditar() {
        coEvery { equiposFalso.equipo(9, jefe) } returns ResultadoRed.ErrorServidor(404, "No existe")
        val vm = AltaEquipoViewModel(mockk(relaxed = true))
        vm.cargarParaEditar(9, jefe)
        assertEquals("No existe", vm.uiState.value.errorGeneral)
    }

    @Test
    fun fotoDeLaPlaca() {
        val vm = viewModelConDatosValidos()
        vm.onFotoTomada("/no/existe/placa1.jpg")
        assertEquals("/no/existe/placa1.jpg", vm.uiState.value.fotoPlaca)
        vm.onFotoCancelada("/no/existe/placa2.jpg")
        vm.onErrorFoto("No se pudo abrir la cámara")
        assertEquals("No se pudo abrir la cámara", vm.uiState.value.errorFoto)
        vm.onQuitarFoto()
        assertNull(vm.uiState.value.fotoPlaca)
        vm.onLimpiar()
        assertEquals("", vm.uiState.value.tag)
        assertEquals(2, vm.uiState.value.tipos.size)
    }

    @Test
    fun equipoConFotoSubeLaFotoDespuesDeCrearlo() {
        val creado = Equipo(idEquipo = 5, idInstalacion = 1, tag = "TR-01", idTipoEquipo = 1)
        coEvery { equiposFalso.crearEquipo(any()) } returns ResultadoRed.Exito(creado)
        coEvery { equiposFalso.subirFoto(3, 5, "/no/existe/placa.jpg") } returns
            ResultadoRed.Exito(creado.copy(fotoUrl = "/api/equipos/5/foto"))
        val vm = viewModelConDatosValidos()
        vm.onFotoTomada("/no/existe/placa.jpg")
        var guardado = false
        vm.onGuardar(1, 3) { guardado = true }
        assertTrue(guardado)
        assertNull(vm.uiState.value.fotoPlaca)
        coVerify(exactly = 1) { equiposFalso.subirFoto(3, 5, "/no/existe/placa.jpg") }
    }

    @Test
    fun siLaFotoNoSeSubeSoloSeReintentaLaFoto() {
        val creado = Equipo(idEquipo = 5, idInstalacion = 1, tag = "TR-01", idTipoEquipo = 1)
        coEvery { equiposFalso.crearEquipo(any()) } returns ResultadoRed.Exito(creado)
        coEvery { equiposFalso.subirFoto(any(), any(), any()) } returns ResultadoRed.SinConexion
        val vm = viewModelConDatosValidos()
        vm.onFotoTomada("/no/existe/placa.jpg")
        var guardado = false
        vm.onGuardar(1, 3) { guardado = true }
        assertFalse(guardado)
        assertEquals(
            "El equipo quedó guardado, pero la foto no se pudo subir (sin conexión con el servidor). " +
                "Toca Guardar para reintentar o Quitar foto para terminar sin ella.",
            vm.uiState.value.errorFoto
        )

        coEvery { equiposFalso.subirFoto(any(), any(), any()) } returns ResultadoRed.ErrorServidor(400, "La foto debe ser una imagen JPG")
        vm.onGuardar(1, 3) { guardado = true }
        assertFalse(guardado)

        vm.onQuitarFoto()
        vm.onGuardar(1, 3) { guardado = true }
        assertTrue(guardado)
        coVerify(exactly = 1) { equiposFalso.crearEquipo(any()) }
    }
}
