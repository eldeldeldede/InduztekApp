package cl.induztek.app.viewmodel

import cl.induztek.app.model.Equipo
import cl.induztek.app.model.Instalacion
import cl.induztek.app.network.ResultadoRed
import cl.induztek.app.repository.EquipoRepositorio
import cl.induztek.app.repository.ProtocoloRepositorio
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EquiposViewModelTest {

    private val equiposFalso = mockk<EquipoRepositorio>()
    private val protocolosFalso = mockk<ProtocoloRepositorio>()
    private val usuariosFalso = mockk<UsuarioRepositorio>()
    private val jefe = DatosDePrueba.jefe
    private val cliente = DatosDePrueba.cliente

    private val subestacion = Instalacion(
        idInstalacion = 1, idUsuario = 7, nombre = "Subestación Norte", ubicacion = "Ruta 5 km 12",
        idComuna = 10, comunaNombre = "Chillán", clienteNombre = "Envasadora del Pacífico"
    )
    private val bodega = Instalacion(
        idInstalacion = 2, idUsuario = 8, nombre = "Bodega Central", ubicacion = "Calle 2",
        idComuna = 11, comunaNombre = "Concepción", clienteNombre = "Clínica Los Aromos"
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(Repositorios)
        every { Repositorios.equipos } returns equiposFalso
        every { Repositorios.protocolos } returns protocolosFalso
        every { Repositorios.usuarios } returns usuariosFalso
    }

    @After
    fun limpiar() {
        unmockkAll()
        Dispatchers.resetMain()
    }

    private val transformador = Equipo(idEquipo = 5, idInstalacion = 1, tag = "TR-01", idTipoEquipo = 1, marca = "ABB", tipoEquipoNombre = "Transformador")
    private val interruptor = Equipo(idEquipo = 6, idInstalacion = 1, tag = "INT-02", idTipoEquipo = 2, tipoEquipoNombre = "Interruptor")

    @Test
    fun cargaLaInstalacionYFiltraEquipos() {
        coEvery { equiposFalso.instalacion(1, jefe) } returns ResultadoRed.Exito(subestacion)
        coEvery { equiposFalso.equipos(1, jefe) } returns ResultadoRed.Exito(listOf(transformador, interruptor))
        val vm = EquiposViewModel(mockk(relaxed = true))
        vm.cargar(1, jefe)
        assertEquals(subestacion, vm.uiState.value.instalacion)
        vm.buscar("abb")
        assertEquals(listOf(transformador), vm.uiState.value.equipos)
        vm.buscar("interruptor")
        assertEquals(listOf(interruptor), vm.uiState.value.equipos)
        vm.buscar("int-02")
        assertEquals(listOf(interruptor), vm.uiState.value.equipos)
    }

    @Test
    fun errorAlCargarLaInstalacion() {
        coEvery { equiposFalso.instalacion(any(), any()) } returns ResultadoRed.ErrorServidor(404, "Instalación no encontrada")
        coEvery { equiposFalso.equipos(any(), any()) } returns ResultadoRed.SinConexion
        val vm = EquiposViewModel(mockk(relaxed = true))
        vm.cargar(9, jefe)
        assertNull(vm.uiState.value.instalacion)
        assertEquals("Instalación no encontrada", vm.uiState.value.error)
    }
}
