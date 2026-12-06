package com.example.induztekprotocolos

import com.example.induztekprotocolos.data.InduztekRepositorio
import com.example.induztekprotocolos.data.remoto.ErrorApi
import com.example.induztekprotocolos.domain.ErrorNegocio
import com.example.induztekprotocolos.domain.EstadoProtocolo
import com.example.induztekprotocolos.domain.MomentoPrueba
import com.example.induztekprotocolos.domain.ResultadoPrueba
import com.example.induztekprotocolos.domain.Rol
import com.example.induztekprotocolos.domain.TipoEquipo
import com.example.induztekprotocolos.domain.TipoPrueba
import com.example.induztekprotocolos.domain.TipoVisita
import com.example.induztekprotocolos.model.Protocolo
import com.example.induztekprotocolos.model.Prueba
import com.google.gson.JsonParseException
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import kotlin.test.assertFailsWith

class RepositorioCompletoTest {

    private lateinit var api: ApiFalsa
    private lateinit var repo: InduztekRepositorio

    @Before
    fun preparar() {
        api = Escenario.api()
        repo = InduztekRepositorio { api }
    }

    private fun protocolo(id: Long = 50, estado: EstadoProtocolo = EstadoProtocolo.BORRADOR, fecha: Long = 1000, idEquipo: Long = 20) =
        Protocolo(id, "PT-$id", 40, idEquipo, 1, fecha, estado = estado)

    private fun pruebaAislacion(idProtocolo: Long, id: Long = 70, resultado: ResultadoPrueba? = ResultadoPrueba.APROBADO) =
        Prueba(id, idProtocolo, TipoPrueba.AISLACION, "AT-BT", resultado = resultado, valorDerivado = 2.5, idInstrumento = 30)

    @Test
    fun iniciarSesionDevuelveElUsuario() = runBlocking<Unit> {
        assertEquals(Escenario.tecnico, repo.iniciarSesion("tecnico@x.cl", "Induztek2026"))
    }

    @Test
    fun iniciarSesionConClaveMalaMuestraElMensajeDelServidor() = runBlocking<Unit> {
        val e = assertFailsWith<ErrorNegocio> { repo.iniciarSesion("tecnico@x.cl", "mala") }
        assertEquals("Credenciales inválidas", e.message)
        assertEquals(401, e.codigo)
    }

    @Test
    fun iniciarSesionValidaCorreoYClaveAntesDeLlamar() = runBlocking<Unit> {
        assertFailsWith<ErrorNegocio> { repo.iniciarSesion("sin-arroba", "x") }
        assertFailsWith<ErrorNegocio> { repo.iniciarSesion("tecnico@x.cl", "") }
        assertTrue(api.llamadas.isEmpty())
    }

    @Test
    fun sinConexionSeTraduceAMensajeAmigable() = runBlocking<Unit> {
        api.fallo = IOException("caído")
        val e = assertFailsWith<ErrorNegocio> { repo.listarInstrumentos() }
        assertEquals(ErrorApi.SIN_CONEXION, e.message)
    }

    @Test
    fun respuestaIlegibleSeTraduceAMensajeAmigable() = runBlocking<Unit> {
        api.fallo = JsonParseException("raro")
        val e = assertFailsWith<ErrorNegocio> { repo.listarInstrumentos() }
        assertEquals(ErrorApi.RESPUESTA_INVALIDA, e.message)
    }

    @Test
    fun buscarDevuelveNuloSiNoExiste() = runBlocking<Unit> {
        assertNull(repo.buscarUsuario(999))
        assertNull(repo.buscarInstalacion(999))
        assertNull(repo.buscarEquipo(999))
        assertNull(repo.buscarInstrumento(999))
        assertNull(repo.buscarVisita(999))
        assertNull(repo.buscarProtocolo(999))
        assertNull(repo.obtenerFoto(50))
    }

    @Test
    fun buscarDevuelveElRegistroSiExiste() = runBlocking<Unit> {
        assertEquals(Escenario.tecnico, repo.buscarUsuario(1))
        assertEquals(Escenario.instalacion, repo.buscarInstalacion(10))
        assertEquals(Escenario.equipo, repo.buscarEquipo(20))
        assertEquals(Escenario.instrumentoVigente, repo.buscarInstrumento(30))
        assertEquals(Escenario.visita, repo.buscarVisita(40))
    }

    @Test
    fun otrosErroresHttpNoSeTratanComoNoEncontrado() = runBlocking<Unit> {
        api.fallo = retrofit2.HttpException(retrofit2.Response.error<Any>(500, "".toResponseBody(null)))
        val e = assertFailsWith<ErrorNegocio> { repo.buscarUsuario(1) }
        assertEquals(500, e.codigo)
    }

    @Test
    fun listadosFiltranCorrectamente() = runBlocking<Unit> {
        assertEquals(4, repo.listarUsuariosActivos().size)
        assertEquals(listOf(Escenario.ingeniero), repo.listarPersonalPorRol(Rol.INGENIERO))
        assertEquals(listOf(Escenario.instalacion), repo.listarInstalaciones())
        assertEquals(listOf(Escenario.instalacion), repo.listarInstalacionesDeCliente(4))
        assertTrue(repo.listarInstalacionesDeCliente(99).isEmpty())
        assertEquals(listOf(Escenario.equipo), repo.listarEquiposDeInstalacion(10))
        assertEquals(2, repo.listarInstrumentos().size)
    }

    @Test
    fun registrarEquipoValidaYCrea() = runBlocking<Unit> {
        assertFailsWith<ErrorNegocio> { repo.registrarEquipo(10, " ", TipoEquipo.INTERRUPTOR, "", "", null) }
        val id = repo.registrarEquipo(10, " IN-01 ", TipoEquipo.INTERRUPTOR, " ABB ", " S2 ", 80.0)
        val creado = api.equipos.first { it.id == id }
        assertEquals("IN-01", creado.tag)
        assertEquals("ABB", creado.marca)
        assertEquals(80.0, creado.maxContactosUohm)
    }

    @Test
    fun registrarInstrumentoValidaYCrea() = runBlocking<Unit> {
        assertFailsWith<ErrorNegocio> { repo.registrarInstrumento(" ", "", "", "", 1, 2) }
        assertFailsWith<ErrorNegocio> { repo.registrarInstrumento("Pinza", "", "", "", 5, 5) }
        val id = repo.registrarInstrumento(" Pinza ", "M", "X", "S", 5, 10)
        assertEquals("Pinza", api.instrumentos.first { it.id == id }.nombre)
    }

    @Test
    fun calibracionVigenteSegunVencimiento() = runBlocking<Unit> {
        assertTrue(repo.calibracionVigente(30, 100))
        assertFalse(repo.calibracionVigente(31, 100))
        assertFalse(repo.calibracionVigente(999, 100))
    }

    @Test
    fun listarVisitasTraeNombreDeInstalacionYTotales() = runBlocking<Unit> {
        api.protocolos.add(protocolo())
        api.protocolos.add(protocolo(51, EstadoProtocolo.FORMALIZADO))
        val lista = repo.listarVisitas()
        assertEquals(1, lista.size)
        assertEquals("Subestación Norte", lista[0].instalacion)
        assertEquals(2, lista[0].totalProtocolos)
        assertEquals(1, lista[0].formalizados)
    }

    @Test
    fun listarVisitasMarcaGuionSiLaInstalacionNoExiste() = runBlocking<Unit> {
        api.instalaciones.clear()
        assertEquals("—", repo.listarVisitas().first().instalacion)
    }

    @Test
    fun iniciarVisitaCreaConParticipantes() = runBlocking<Unit> {
        val id = repo.iniciarVisita(10, TipoVisita.PRUEBAS_Y_MANTENIMIENTO, 2, listOf(1L))
        val creada = api.visitas.first { it.id == id }
        assertEquals(listOf(1L), creada.participantes)
        assertEquals(TipoVisita.PRUEBAS_Y_MANTENIMIENTO, creada.tipoVisita)
        assertTrue(creada.numeroOt.startsWith("OT-"))
    }

    @Test
    fun cerrarVisitaInexistenteFalla() = runBlocking<Unit> {
        val e = assertFailsWith<ErrorNegocio> { repo.cerrarVisita(999, "Pedro", Escenario.RUT_VALIDO, "Jefe") }
        assertEquals("La visita no existe", e.message)
    }

    @Test
    fun cerrarVisitaConProtocolosPendientesFalla() = runBlocking<Unit> {
        api.protocolos.add(protocolo())
        val e = assertFailsWith<ErrorNegocio> { repo.cerrarVisita(40, "Pedro", Escenario.RUT_VALIDO, "Jefe") }
        assertTrue(e.message!!.startsWith("Faltan 1 protocolo"))
    }

    @Test
    fun cerrarVisitaExigeNombreCargoYRutValido() = runBlocking<Unit> {
        assertFailsWith<ErrorNegocio> { repo.cerrarVisita(40, " ", Escenario.RUT_VALIDO, "Jefe") }
        assertFailsWith<ErrorNegocio> { repo.cerrarVisita(40, "Pedro", Escenario.RUT_VALIDO, " ") }
        assertFailsWith<ErrorNegocio> { repo.cerrarVisita(40, "Pedro", "11.111.111-2", "Jefe") }
    }

    @Test
    fun cerrarVisitaOkYLuegoNoSePuedeCerrarDeNuevo() = runBlocking<Unit> {
        api.protocolos.add(protocolo(estado = EstadoProtocolo.REGISTRADO_TERRENO))
        api.protocolos.add(protocolo(51, EstadoProtocolo.ANULADO))
        repo.cerrarVisita(40, " Pedro ", "172845193", " Jefe ")
        val cerrada = api.visitas.first { it.id == 40L }
        assertTrue(cerrada.cerrada)
        assertEquals("Pedro", cerrada.receptorNombre)
        assertEquals(Escenario.RUT_VALIDO, cerrada.receptorRut)
        val e = assertFailsWith<ErrorNegocio> { repo.cerrarVisita(40, "Pedro", Escenario.RUT_VALIDO, "Jefe") }
        assertEquals("La visita ya está cerrada", e.message)
    }

    @Test
    fun listarProtocolosPorVisitaYPorEstado() = runBlocking<Unit> {
        api.protocolos.add(protocolo())
        api.protocolos.add(protocolo(51, EstadoProtocolo.FORMALIZADO))
        assertEquals(2, repo.listarProtocolosDeVisita(40).size)
        assertEquals(1, repo.listarProtocolosPorEstado(EstadoProtocolo.FORMALIZADO).size)
        assertEquals(50L, repo.buscarProtocolo(50)?.id)
    }

    @Test
    fun iniciarProtocoloReutilizaElExistente() = runBlocking<Unit> {
        api.protocolos.add(protocolo())
        assertEquals(50L, repo.iniciarProtocolo(40, 20, 1))
        assertEquals(1, api.protocolos.size)
    }

    @Test
    fun iniciarProtocoloCreaUnoNuevo() = runBlocking<Unit> {
        val id = repo.iniciarProtocolo(40, 20, 1)
        val nuevo = api.protocolos.first { it.id == id }
        assertTrue(nuevo.numero.startsWith("PT-"))
        assertEquals(1L, nuevo.idUsuarioRegistra)
    }

    @Test
    fun iniciarProtocoloFallaSiLaVisitaNoExisteOEstaCerrada() = runBlocking<Unit> {
        assertFailsWith<ErrorNegocio> { repo.iniciarProtocolo(999, 20, 1) }
        api.visitas[0] = Escenario.visita.copy(fechaHoraCierre = 5L)
        val e = assertFailsWith<ErrorNegocio> { repo.iniciarProtocolo(40, 20, 1) }
        assertEquals("La visita está cerrada", e.message)
    }

    @Test
    fun guardarAmbienteYEvidenciaActualizanElProtocolo() = runBlocking<Unit> {
        val p = protocolo()
        api.protocolos.add(p)
        repo.guardarAmbiente(p, 21.5, 40.0, " ")
        repo.guardarEvidencia(p, null, -33.4, -70.6)
        val guardado = api.protocolos.first()
        assertEquals(21.5, guardado.temperaturaC)
        assertEquals(40.0, guardado.humedadPct)
        assertNull(guardado.descripcionMantenimiento)
        assertEquals(-33.4, guardado.latitud)
        assertEquals(-70.6, guardado.longitud)
    }

    @Test
    fun registrarPruebaValidaLosCamposObligatorios() = runBlocking<Unit> {
        val p = protocolo()
        val valores = mapOf("TENSION_PRUEBA" to 5.0, "LECTURA_1MIN" to 1000.0, "LECTURA_10MIN" to 2500.0)
        assertFailsWith<ErrorNegocio> { repo.registrarPrueba(p, Escenario.equipo, TipoPrueba.AISLACION, " ", MomentoPrueba.UNICA, true, null, 30, valores) }
        assertFailsWith<ErrorNegocio> { repo.registrarPrueba(p, Escenario.equipo, TipoPrueba.AISLACION, "AT-BT", MomentoPrueba.UNICA, false, " ", null, emptyMap()) }
        assertFailsWith<ErrorNegocio> { repo.registrarPrueba(p, Escenario.equipo, TipoPrueba.AISLACION, "AT-BT", MomentoPrueba.UNICA, true, null, null, valores) }
        val e = assertFailsWith<ErrorNegocio> { repo.registrarPrueba(p, Escenario.equipo, TipoPrueba.AISLACION, "AT-BT", MomentoPrueba.UNICA, true, null, 31, valores) }
        assertEquals("El instrumento seleccionado tiene la calibración vencida", e.message)
    }

    @Test
    fun registrarPruebaRealizadaCalculaElResultado() = runBlocking<Unit> {
        val p = protocolo()
        val valores = mapOf("TENSION_PRUEBA" to 5.0, "LECTURA_1MIN" to 1000.0, "LECTURA_10MIN" to 2500.0)
        repo.registrarPrueba(p, Escenario.equipo, TipoPrueba.AISLACION, " AT-BT ", MomentoPrueba.UNICA, true, null, 30, valores)
        val guardada = api.pruebas.single()
        assertEquals("AT-BT", guardada.elemento)
        assertEquals(ResultadoPrueba.APROBADO, guardada.resultado)
        assertEquals(2.5, guardada.valorDerivado)
        assertEquals(3, guardada.mediciones.size)
    }

    @Test
    fun registrarPruebaNoRealizadaGuardaElMotivoSinMediciones() = runBlocking<Unit> {
        repo.registrarPrueba(protocolo(), Escenario.equipo, TipoPrueba.AISLACION, "AT-BT", MomentoPrueba.UNICA, false, " Sin acceso ", 30, emptyMap())
        val guardada = api.pruebas.single()
        assertEquals("Sin acceso", guardada.motivoNoRealizada)
        assertNull(guardada.idInstrumento)
        assertTrue(guardada.mediciones.isEmpty())
        assertNull(guardada.resultado)
    }

    @Test
    fun fijarResultadoManualActualizaLaPrueba() = runBlocking<Unit> {
        api.pruebas.add(pruebaAislacion(50, 70, null))
        repo.fijarResultadoManual(70, ResultadoPrueba.OBSERVADO)
        assertEquals(ResultadoPrueba.OBSERVADO, api.pruebas.single().resultado)
    }

    @Test
    fun cambiarEstadoRechazaTransicionesNoPermitidas() = runBlocking<Unit> {
        val e = assertFailsWith<ErrorNegocio> { repo.cambiarEstado(protocolo(), EstadoProtocolo.FORMALIZADO, Escenario.ingeniero) }
        assertTrue(e.message!!.startsWith("No puedes mover"))
        assertFailsWith<ErrorNegocio> { repo.cambiarEstado(protocolo(estado = EstadoProtocolo.REGISTRADO_TERRENO), EstadoProtocolo.FORMALIZADO, Escenario.tecnico) }
    }

    @Test
    fun cambiarEstadoExigeMotivoParaObservarYAnular() = runBlocking<Unit> {
        val p = protocolo(estado = EstadoProtocolo.REGISTRADO_TERRENO)
        assertFailsWith<ErrorNegocio> { repo.cambiarEstado(p, EstadoProtocolo.OBSERVADO, Escenario.ingeniero, " ") }
        assertFailsWith<ErrorNegocio> { repo.cambiarEstado(p, EstadoProtocolo.ANULADO, Escenario.ingeniero, null) }
    }

    @Test
    fun registrarEnTerrenoExigeAmbienteYPruebas() = runBlocking<Unit> {
        val sinAmbiente = protocolo()
        val e1 = assertFailsWith<ErrorNegocio> { repo.cambiarEstado(sinAmbiente, EstadoProtocolo.REGISTRADO_TERRENO, Escenario.tecnico) }
        assertTrue(e1.message!!.startsWith("Temperatura y humedad"))
        val conAmbiente = sinAmbiente.copy(temperaturaC = 20.0, humedadPct = 50.0)
        api.protocolos.add(conAmbiente)
        val e2 = assertFailsWith<ErrorNegocio> { repo.cambiarEstado(conAmbiente, EstadoProtocolo.REGISTRADO_TERRENO, Escenario.tecnico) }
        assertTrue(e2.message!!.startsWith("Registra al menos una prueba"))
    }

    @Test
    fun registrarEnTerrenoOkConUnaPrueba() = runBlocking<Unit> {
        val p = protocolo().copy(temperaturaC = 20.0, humedadPct = 50.0)
        api.protocolos.add(p)
        api.pruebas.add(pruebaAislacion(50))
        repo.cambiarEstado(p, EstadoProtocolo.REGISTRADO_TERRENO, Escenario.tecnico)
        assertEquals(EstadoProtocolo.REGISTRADO_TERRENO, api.protocolos.single().estado)
        assertEquals(1, api.historial.size)
    }

    @Test
    fun formalizarExigeResultadoEnLasPruebasManuales() = runBlocking<Unit> {
        val p = protocolo(estado = EstadoProtocolo.REGISTRADO_TERRENO)
        api.protocolos.add(p)
        api.pruebas.add(pruebaAislacion(50, 70, null))
        val e = assertFailsWith<ErrorNegocio> { repo.cambiarEstado(p, EstadoProtocolo.FORMALIZADO, Escenario.ingeniero) }
        assertTrue(e.message!!.startsWith("Define el resultado de 1"))
    }

    @Test
    fun ingenieroFormalizaYObservaConMotivo() = runBlocking<Unit> {
        val p = protocolo(estado = EstadoProtocolo.REGISTRADO_TERRENO)
        api.protocolos.add(p)
        api.pruebas.add(pruebaAislacion(50))
        repo.cambiarEstado(p, EstadoProtocolo.OBSERVADO, Escenario.ingeniero, " Revisar lecturas ")
        assertEquals(EstadoProtocolo.OBSERVADO, api.protocolos.single().estado)
        assertEquals("Revisar lecturas", api.historial.single().motivo)
        repo.cambiarEstado(p, EstadoProtocolo.FORMALIZADO, Escenario.ingeniero)
        assertEquals(EstadoProtocolo.FORMALIZADO, api.protocolos.single().estado)
    }

    @Test
    fun armarVistaIncluyeEquipoPruebasEInstrumento() = runBlocking<Unit> {
        val p = protocolo()
        api.protocolos.add(p)
        api.pruebas.add(pruebaAislacion(50))
        val vista = repo.armarVista(p)
        assertNotNull(vista)
        assertEquals(Escenario.equipo, vista!!.equipo)
        assertEquals(1, vista.pruebas.size)
        assertEquals("Megóhmetro", vista.pruebas[0].instrumento)
        assertEquals(ResultadoPrueba.APROBADO, vista.global)
    }

    @Test
    fun armarVistaDevuelveNuloSiElEquipoNoExiste() = runBlocking<Unit> {
        assertNull(repo.armarVista(protocolo(idEquipo = 999)))
    }

    @Test
    fun armarVistasDeEquipoFiltraYOrdena() = runBlocking<Unit> {
        api.protocolos.add(protocolo(50, EstadoProtocolo.FORMALIZADO, 1000))
        api.protocolos.add(protocolo(51, EstadoProtocolo.BORRADOR, 2000))
        api.protocolos.add(protocolo(52, EstadoProtocolo.FORMALIZADO, 3000))
        assertEquals(listOf(52L, 51L, 50L), repo.armarVistasDeEquipo(20, false).map { it.protocolo.id })
        assertEquals(listOf(52L, 50L), repo.armarVistasDeEquipo(20, true).map { it.protocolo.id })
        assertTrue(repo.armarVistasDeEquipo(999, false).isEmpty())
    }

    @Test
    fun armarVistasPorRevisarSoloTraeRegistradosEnTerreno() = runBlocking<Unit> {
        assertTrue(repo.armarVistasPorRevisar().isEmpty())
        api.protocolos.add(protocolo(50, EstadoProtocolo.REGISTRADO_TERRENO, 2000))
        api.protocolos.add(protocolo(51, EstadoProtocolo.REGISTRADO_TERRENO, 1000))
        api.protocolos.add(protocolo(52, EstadoProtocolo.BORRADOR, 500))
        assertEquals(listOf(51L, 50L), repo.armarVistasPorRevisar().map { it.protocolo.id })
    }

    @Test
    fun armarVistasPorRevisarIgnoraEquiposInexistentes() = runBlocking<Unit> {
        api.protocolos.add(protocolo(50, EstadoProtocolo.REGISTRADO_TERRENO, 2000, idEquipo = 999))
        assertTrue(repo.armarVistasPorRevisar().isEmpty())
    }

    @Test
    fun puedeEditarNoPermiteEditarProtocolosFinales() {
        assertFalse(repo.puedeEditar(protocolo(estado = EstadoProtocolo.REGISTRADO_TERRENO), Escenario.ingeniero))
        assertTrue(repo.puedeEditar(protocolo(estado = EstadoProtocolo.OBSERVADO), Escenario.tecnico))
    }
}
