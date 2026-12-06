package cl.induztek.app.viewmodel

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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InstalacionesViewModelTest {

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

    @Test
    fun cargaYFiltraPorNombreComunaOCliente() {
        coEvery { equiposFalso.instalaciones(jefe) } returns ResultadoRed.Exito(listOf(subestacion, bodega))
        val vm = InstalacionesViewModel(mockk(relaxed = true))
        vm.cargar(jefe)
        assertEquals(2, vm.uiState.value.instalaciones.size)
        vm.buscar("chillán")
        assertEquals(listOf(subestacion), vm.uiState.value.instalaciones)
        vm.buscar("aromos")
        assertEquals(listOf(bodega), vm.uiState.value.instalaciones)
        vm.buscar("central")
        assertEquals(listOf(bodega), vm.uiState.value.instalaciones)
        vm.buscar(" ")
        assertEquals(2, vm.uiState.value.instalaciones.size)
    }

    @Test
    fun sinConexionMuestraError() {
        coEvery { equiposFalso.instalaciones(any()) } returns ResultadoRed.SinConexion
        val vm = InstalacionesViewModel(mockk(relaxed = true))
        vm.cargar(jefe)
        assertEquals("Sin conexión con el servidor. Revisa tu red e intenta de nuevo.", vm.uiState.value.error)
    }
}
