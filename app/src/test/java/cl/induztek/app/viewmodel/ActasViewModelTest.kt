package cl.induztek.app.viewmodel

import cl.induztek.app.model.EstadoActa
import cl.induztek.app.model.Instalacion
import cl.induztek.app.model.TipoVisita
import cl.induztek.app.model.Visita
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
import java.time.LocalDate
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
class ActasViewModelTest {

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

    private fun visita(id: Long) = Visita(
        idVisita = id, numeroOt = "OT-2026-10$id", idInstalacion = 1,
        fecha = LocalDate.of(2026, 11, id.toInt()), tipoVisita = TipoVisita.SOLO_PRUEBAS, idUsuario = 1
    )

    @Test
    fun lasActasPendientesAparecenPrimero() {
        coEvery { equiposFalso.instalacion(1, cliente) } returns ResultadoRed.Exito(subestacion)
        coEvery { protocolosFalso.visitas(1, cliente) } returns ResultadoRed.Exito(listOf(visita(1), visita(2)))
        coEvery { protocolosFalso.estadosDeActas(1, cliente) } returns mapOf(2L to EstadoActa(pendiente = true))
        val vm = ActasViewModel(mockk(relaxed = true))
        vm.cargar(1, cliente)
        assertEquals(listOf(2L, 1L), vm.uiState.value.visitas.map { it.idVisita })
        assertTrue(vm.uiState.value.esCliente)
        assertTrue(vm.uiState.value.cargado)
    }

    @Test
    fun errorAlCargarLasVisitas() {
        coEvery { equiposFalso.instalacion(any(), any()) } returns ResultadoRed.Exito(subestacion)
        coEvery { protocolosFalso.visitas(any(), any()) } returns ResultadoRed.SinConexion
        coEvery { protocolosFalso.estadosDeActas(any(), any()) } returns emptyMap()
        val vm = ActasViewModel(mockk(relaxed = true))
        vm.cargar(1, jefe)
        assertEquals("Sin conexión con el servidor. Revisa tu red e intenta de nuevo.", vm.uiState.value.error)
        assertEquals(0, vm.uiState.value.visitas.size)
    }
}
