package cl.induztek.app.viewmodel

import cl.induztek.app.model.Equipo
import cl.induztek.app.model.Instalacion
import cl.induztek.app.model.RecepcionActa
import cl.induztek.app.model.ResumenProtocolo
import cl.induztek.app.model.TipoEstadoProtocolo
import cl.induztek.app.model.TipoPrueba
import cl.induztek.app.model.TipoResultado
import cl.induztek.app.model.TipoVisita
import cl.induztek.app.model.Visita
import cl.induztek.app.network.HistorialDto
import cl.induztek.app.network.MedicionDto
import cl.induztek.app.network.ProtocoloDto
import cl.induztek.app.network.PruebaDto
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
import java.time.LocalDate
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class CierreVisitaViewModelTest {

    private val usuariosFalso = mockk<UsuarioRepositorio>()
    private val equiposFalso = mockk<EquipoRepositorio>()
    private val protocolosFalso = mockk<ProtocoloRepositorio>()
    private val jefe = DatosDePrueba.jefe
    private val fecha = LocalDateTime.of(2026, 12, 7, 10, 0)

    private val visita = Visita(
        idVisita = 30, numeroOt = "OT-2026-1187", idInstalacion = 1, fecha = LocalDate.of(2026, 12, 7),
        tipoVisita = TipoVisita.SOLO_PRUEBAS, idUsuario = 2
    )
    private val instalacion = Instalacion(idInstalacion = 1, idUsuario = 7, nombre = "Subestación Norte", ubicacion = "Ruta 5", idComuna = 10)

    private fun resumen(id: Long, estado: TipoEstadoProtocolo) = ResumenProtocolo(
        idProtocolo = id, numero = "P-0$id", idEquipo = 5, tagEquipo = "TR-01", fechaHoraPrueba = fecha,
        estado = estado, resultadoGlobal = TipoResultado.APROBADO, tecnicoNombre = "Diego Soto"
    )

    private fun detalle(id: Long, pruebas: List<PruebaDto>, historial: List<HistorialDto> = emptyList()) = ProtocoloDto(
        id = id, numero = "P-0$id", visitaId = 30, visitaNumeroOt = "OT-2026-1187", equipoId = 5, usuarioRegistraId = 3,
        fechaHoraPrueba = "2026-12-07T10:00:00", temperaturaC = 18.0, humedadPct = 55.0, descripcionMantenimiento = null,
        observaciones = null, estado = "BORRADOR", protocoloReemplazadoId = null, resultadoGlobal = null, atrasado = false,
        pruebas = pruebas, historial = historial
    )

    private val aislacion = PruebaDto(
        id = 1, tipoPruebaId = 1, tipoPruebaCodigo = "AISLACION", tipoPruebaNombre = "Aislación", elemento = "AT-T",
        momento = "ANTES", realizada = true, motivoNoRealizada = null, instrumentoId = 1, resultado = "APROBADO",
        valorCalculado = 2.5, comentario = null,
        mediciones = listOf(MedicionDto("LECTURA_1MIN", "Lectura 1 min", "MΩ", 1500.0), MedicionDto("IP", "IP", "—", 2.5))
    )
    private val ttrNoRealizada = PruebaDto(
        id = 2, tipoPruebaId = 2, tipoPruebaCodigo = "TTR", tipoPruebaNombre = null, elemento = "Fase A",
        momento = "ANTES", realizada = false, motivoNoRealizada = "Equipo energizado", instrumentoId = null,
        resultado = null, valorCalculado = null, comentario = null, mediciones = null
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(Repositorios)
        every { Repositorios.usuarios } returns usuariosFalso
        every { Repositorios.equipos } returns equiposFalso
        every { Repositorios.protocolos } returns protocolosFalso
        coEvery { protocolosFalso.visita(30) } returns ResultadoRed.Exito(visita)
        coEvery { equiposFalso.instalacion(1, any()) } returns ResultadoRed.Exito(instalacion)
        coEvery { usuariosFalso.nombres() } returns mapOf(2L to "Camila Rojas", 3L to "Diego Soto", 4L to "Pablo Ruiz")
        coEvery { usuariosFalso.idsIngenieros() } returns setOf(2L, 4L)
        coEvery { protocolosFalso.participantes(30) } returns ResultadoRed.Exito(listOf(2L, 3L, 4L))
        coEvery { protocolosFalso.recepcion(30) } returns ResultadoRed.Exito(null)
        coEvery { equiposFalso.equipo(5, any()) } returns ResultadoRed.Exito(Equipo(idEquipo = 5, idInstalacion = 1, tag = "TR-01", idTipoEquipo = 1))
        coEvery { protocolosFalso.pruebasDeTipoEquipo(1) } returns ResultadoRed.Exito(
            listOf(TipoPrueba(1, "AISLACION", "Aislación"), TipoPrueba(2, "TTR", "TTR"), TipoPrueba(3, "DEVANADOS", "Devanados"))
        )
    }

    @After
    fun limpiar() {
        unmockkAll()
        Dispatchers.resetMain()
    }

    private fun conProtocolos(vararg protocolos: Pair<ResumenProtocolo, ProtocoloDto>) {
        coEvery { protocolosFalso.protocolosPorVisita(30, 1, any()) } returns ResultadoRed.Exito(protocolos.map { it.first })
        protocolos.forEach { (r, d) -> coEvery { protocolosFalso.protocoloDetalle(r.idProtocolo) } returns ResultadoRed.Exito(d) }
    }

    @Test
    fun visitaInexistenteMuestraError() {
        coEvery { protocolosFalso.visita(99) } returns ResultadoRed.ErrorServidor(404, "Visita no encontrada")
        val vm = CierreVisitaViewModel(mockk(relaxed = true))
        vm.cargar(99, jefe)
        assertEquals("Visita no encontrada", vm.uiState.value.errorGeneral)
        assertTrue(vm.uiState.value.cargado)
    }

    @Test
    fun sinAccesoALaInstalacionNoMuestraLaVisita() {
        coEvery { equiposFalso.instalacion(1, any()) } returns ResultadoRed.ErrorServidor(404, "No existe")
        val vm = CierreVisitaViewModel(mockk(relaxed = true))
        vm.cargar(30, jefe)
        assertNull(vm.uiState.value.visita)
    }

    @Test
    fun armaElActaConParticipantesYMediciones() {
        conProtocolos(resumen(11, TipoEstadoProtocolo.REGISTRADO_TERRENO) to detalle(11, listOf(aislacion, ttrNoRealizada)))
        val vm = CierreVisitaViewModel(mockk(relaxed = true))
        vm.cargar(30, jefe)
        val estado = vm.uiState.value
        assertEquals("Camila Rojas", estado.ingenieroNombre)
        assertEquals(listOf("Diego Soto"), estado.participantes)
        assertEquals(listOf("Pablo Ruiz"), estado.otrosIngenieros)
        assertTrue(estado.puedeFormalizar)
        assertFalse(estado.soloConsulta)
        val lineas = estado.acta.first().lineas
        assertEquals("Aislación · AT-T · Aprobado", lineas[0])
        assertEquals("    Lectura 1 min: 1.500 MΩ", lineas[1])
        assertEquals("    IP: 2,5", lineas[2])
        assertEquals("TTR · Fase A · No realizada", lineas[3])
        assertEquals("    Motivo: Equipo energizado", lineas[4])
        assertEquals(0, estado.pendientes.size)
    }

    @Test
    fun protocoloObservadoYAnuladoMuestranSuMotivo() {
        val historialObs = listOf(HistorialDto(1, "REGISTRADO_TERRENO", "OBSERVADO", 2, "2026-12-07T11:00", "Falta foto"))
        val historialAnul = listOf(HistorialDto(2, "BORRADOR", "ANULADO", 2, "2026-12-07T11:00", "Equipo equivocado"))
        conProtocolos(
            resumen(11, TipoEstadoProtocolo.OBSERVADO) to detalle(11, listOf(aislacion), historialObs),
            resumen(12, TipoEstadoProtocolo.ANULADO) to detalle(12, emptyList(), historialAnul)
        )
        val vm = CierreVisitaViewModel(mockk(relaxed = true))
        vm.cargar(30, jefe)
        val acta = vm.uiState.value.acta
        assertEquals("Motivo de la observación: Falta foto", acta[0].lineas.last())
        assertEquals(listOf("Motivo de la anulación: Equipo equivocado"), acta[1].lineas)
        assertEquals(listOf("TTR", "Devanados"), vm.uiState.value.pendientes.first().pruebasFaltantes)
    }

    @Test
    fun noSePuedeCerrarConProtocolosPendientes() {
        conProtocolos(resumen(11, TipoEstadoProtocolo.BORRADOR) to detalle(11, listOf(aislacion)))
        val vm = CierreVisitaViewModel(mockk(relaxed = true))
        vm.cargar(30, jefe)
        vm.onCerrarVisita()
        assertEquals(
            "Hay 1 protocolo(s) sin registrar en terreno (Borrador u Observado). Faltan: P-011 (Borrador): faltan TTR, Devanados",
            vm.uiState.value.errorGeneral
        )
        coVerify(exactly = 0) { protocolosFalso.cerrarVisita(any(), any()) }
    }

    @Test
    fun cerrarLaVisitaYRegistrarLaRecepcion() {
        conProtocolos(resumen(11, TipoEstadoProtocolo.REGISTRADO_TERRENO) to detalle(11, listOf(aislacion)))
        val cerrada = visita.copy(fechaHoraCierre = fecha)
        coEvery { protocolosFalso.cerrarVisita(30, 1) } returns ResultadoRed.Exito(cerrada)
        val vm = CierreVisitaViewModel(mockk(relaxed = true))
        vm.cargar(30, jefe)
        vm.onRegistrarRecepcion()
        assertEquals("Primero debes cerrar la visita.", vm.uiState.value.errorGeneral)

        coEvery { protocolosFalso.visita(30) } returns ResultadoRed.Exito(cerrada)
        vm.onCerrarVisita()
        assertEquals("Visita cerrada. Entrega el acta al cliente.", vm.uiState.value.mensaje)

        vm.onNombreCambia("Al")
        vm.onRutCambia("1")
        vm.onRegistrarRecepcion()
        assertEquals("Ingresa el nombre de quien recibe", vm.uiState.value.errorNombre)
        assertEquals("Ingresa el cargo de quien recibe", vm.uiState.value.errorCargo)

        coEvery { protocolosFalso.registrarRecepcion(30, any()) } returns
            ResultadoRed.Exito(RecepcionActa(30, "Marcela Fuentes", "76.482.915-8", "Jefa", fecha))
        vm.onNombreCambia("Marcela Fuentes")
        vm.onRutCambia("764829158")
        vm.onRutTermina()
        vm.onCargoCambia("Jefa de Mantenimiento")
        vm.onRegistrarRecepcion()
        assertEquals("Recepción del acta registrada", vm.uiState.value.mensaje)
        coVerify { protocolosFalso.registrarRecepcion(30, match { it.receptorRut == "76.482.915-8" }) }
    }

    @Test
    fun erroresAlCerrarYAlRegistrar() {
        conProtocolos(resumen(11, TipoEstadoProtocolo.REGISTRADO_TERRENO) to detalle(11, listOf(aislacion)))
        coEvery { protocolosFalso.cerrarVisita(any(), any()) } returns ResultadoRed.SinConexion
        val vm = CierreVisitaViewModel(mockk(relaxed = true))
        vm.cargar(30, jefe)
        vm.onCerrarVisita()
        assertEquals("Sin conexión con el servidor. Revisa tu red e intenta de nuevo.", vm.uiState.value.errorGeneral)

        coEvery { protocolosFalso.visita(30) } returns ResultadoRed.Exito(visita.copy(fechaHoraCierre = fecha))
        vm.cargar(30, jefe)
        coEvery { protocolosFalso.registrarRecepcion(any(), any()) } returns ResultadoRed.ErrorServidor(409, "Ya registrada")
        vm.onNombreCambia("Marcela Fuentes")
        vm.onRutCambia("76.482.915-8")
        vm.onCargoCambia("Jefa")
        vm.onRegistrarRecepcion()
        assertEquals("Ya registrada", vm.uiState.value.errorGeneral)
    }

    @Test
    fun clienteSoloConsultaElActa() {
        conProtocolos(resumen(11, TipoEstadoProtocolo.REGISTRADO_TERRENO) to detalle(11, listOf(aislacion)))
        val vm = CierreVisitaViewModel(mockk(relaxed = true))
        vm.cargar(30, DatosDePrueba.cliente)
        assertTrue(vm.uiState.value.soloConsulta)
        assertFalse(vm.uiState.value.puedeFormalizar)
    }
}
