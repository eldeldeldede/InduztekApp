package cl.induztek.app.viewmodel

import cl.induztek.app.model.Equipo
import cl.induztek.app.model.Instalacion
import cl.induztek.app.model.PuntoHistorial
import cl.induztek.app.model.ResumenProtocolo
import cl.induztek.app.model.SerieMedicion
import cl.induztek.app.model.TipoEstadoProtocolo
import cl.induztek.app.model.TipoResultado
import cl.induztek.app.network.ResultadoRed
import cl.induztek.app.repository.EquipoRepositorio
import cl.induztek.app.repository.ProtocoloRepositorio
import cl.induztek.app.repository.Repositorios
import cl.induztek.app.repository.UsuarioRepositorio
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import java.time.LocalDateTime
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
class HistorialEquipoViewModelTest {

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

    private val transformador = Equipo(idEquipo = 5, idInstalacion = 1, tag = "TR-01", idTipoEquipo = 1)
    private val fecha = LocalDateTime.of(2026, 11, 20, 10, 0)
    private val resumen = ResumenProtocolo(
        idProtocolo = 20, numero = "P-020", idEquipo = 5, tagEquipo = "TR-01", fechaHoraPrueba = fecha,
        estado = TipoEstadoProtocolo.FORMALIZADO, resultadoGlobal = TipoResultado.APROBADO, tecnicoNombre = "Diego Soto"
    )
    private val lectura = SerieMedicion("AISLACION", "Aislación", "AT-T", "LECTURA_1MIN", "Lectura 1 min", "MΩ")
    private val tension = SerieMedicion("AISLACION", "Aislación", "AT-T", "TENSION_PRUEBA", "Tensión", "kV")

    @Test
    fun equipoInexistenteMuestraError() {
        coEvery { equiposFalso.equipo(9, jefe) } returns ResultadoRed.ErrorServidor(404, "Equipo no encontrado")
        val vm = HistorialEquipoViewModel(mockk(relaxed = true))
        vm.cargar(9, jefe)
        assertNull(vm.uiState.value.equipo)
        assertEquals("Equipo no encontrado", vm.uiState.value.error)
    }

    @Test
    fun personalVeLaComparacionConLaMedicionAnterior() {
        coEvery { equiposFalso.equipo(5, jefe) } returns ResultadoRed.Exito(transformador)
        coEvery { protocolosFalso.protocolosPorEquipo(5, jefe, "TR-01") } returns ResultadoRed.Exito(listOf(resumen))
        coEvery { protocolosFalso.seriesDeEquipo(5) } returns ResultadoRed.Exito(
            listOf(
                lectura to listOf(PuntoHistorial(20, "P-020", fecha, 1300.0), PuntoHistorial(10, "P-010", fecha, 1000.0)),
                tension to listOf(PuntoHistorial(20, "P-020", fecha, 5.0))
            )
        )
        val vm = HistorialEquipoViewModel(mockk(relaxed = true))
        vm.cargar(5, jefe)
        val comparaciones = vm.uiState.value.comparaciones
        assertEquals(1, comparaciones.size)
        assertEquals(30.0, comparaciones.first().variacionPct!!, 1e-9)
        assertTrue(comparaciones.first().significativa)
        assertEquals(listOf(resumen), vm.uiState.value.protocolos)
    }

    @Test
    fun medicionSinAnteriorNoEsSignificativa() {
        coEvery { equiposFalso.equipo(5, jefe) } returns ResultadoRed.Exito(transformador)
        coEvery { protocolosFalso.protocolosPorEquipo(any(), any(), any()) } returns ResultadoRed.Exito(listOf(resumen))
        coEvery { protocolosFalso.seriesDeEquipo(5) } returns ResultadoRed.Exito(
            listOf(lectura to listOf(PuntoHistorial(20, "P-020", fecha, 1300.0)), lectura to emptyList())
        )
        val vm = HistorialEquipoViewModel(mockk(relaxed = true))
        vm.cargar(5, jefe)
        assertEquals(1, vm.uiState.value.comparaciones.size)
        assertFalse(vm.uiState.value.comparaciones.first().significativa)
    }

    @Test
    fun clienteNoVeComparaciones() {
        coEvery { equiposFalso.equipo(5, cliente) } returns ResultadoRed.Exito(transformador)
        coEvery { protocolosFalso.protocolosPorEquipo(any(), any(), any()) } returns ResultadoRed.SinConexion
        val vm = HistorialEquipoViewModel(mockk(relaxed = true))
        vm.cargar(5, cliente)
        assertEquals(0, vm.uiState.value.comparaciones.size)
        coVerify(exactly = 0) { protocolosFalso.seriesDeEquipo(any()) }
    }

    @Test
    fun sinSeriesNoHayComparaciones() {
        coEvery { equiposFalso.equipo(5, jefe) } returns ResultadoRed.Exito(transformador)
        coEvery { protocolosFalso.protocolosPorEquipo(any(), any(), any()) } returns ResultadoRed.Exito(emptyList())
        coEvery { protocolosFalso.seriesDeEquipo(5) } returns ResultadoRed.SinConexion
        val vm = HistorialEquipoViewModel(mockk(relaxed = true))
        vm.cargar(5, jefe)
        assertEquals(0, vm.uiState.value.comparaciones.size)
    }

    @Test
    fun equipoConFotoDescargaLaImagenDelServidor() {
        val conFoto = transformador.copy(fotoUrl = "/api/equipos/5/foto")
        coEvery { equiposFalso.equipo(5, cliente) } returns ResultadoRed.Exito(conFoto)
        coEvery { protocolosFalso.protocolosPorEquipo(any(), any(), any()) } returns ResultadoRed.Exito(emptyList())
        coEvery { equiposFalso.fotoPlaca("/api/equipos/5/foto", cliente) } returns ResultadoRed.Exito(byteArrayOf(1, 2, 3))
        val vm = HistorialEquipoViewModel(mockk(relaxed = true))
        vm.cargar(5, cliente)
        assertEquals(3, vm.uiState.value.fotoPlaca?.size)
        coVerify(exactly = 1) { equiposFalso.fotoPlaca("/api/equipos/5/foto", cliente) }
    }

    @Test
    fun equipoSinFotoNoLaDescarga() {
        coEvery { equiposFalso.equipo(5, cliente) } returns ResultadoRed.Exito(transformador)
        coEvery { protocolosFalso.protocolosPorEquipo(any(), any(), any()) } returns ResultadoRed.Exito(emptyList())
        val vm = HistorialEquipoViewModel(mockk(relaxed = true))
        vm.cargar(5, cliente)
        assertNull(vm.uiState.value.fotoPlaca)
        coVerify(exactly = 0) { equiposFalso.fotoPlaca(any(), any()) }
    }
}
