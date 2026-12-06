package com.example.induztekprotocolos

import com.example.induztekprotocolos.data.InduztekRepositorio
import com.example.induztekprotocolos.data.remoto.Red
import com.example.induztekprotocolos.domain.ErrorNegocio
import com.example.induztekprotocolos.domain.EstadoProtocolo
import com.example.induztekprotocolos.domain.Rol
import com.example.induztekprotocolos.model.Protocolo
import com.example.induztekprotocolos.model.Usuario
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.test.assertFailsWith

class UsuariosRemotoTest {

    private lateinit var servidor: MockWebServer
    private lateinit var repo: InduztekRepositorio

    @Before
    fun preparar() {
        servidor = MockWebServer()
        servidor.start()
        val api = Red.crearApi(servidor.url("/").toString())
        repo = InduztekRepositorio { api }
    }

    @After
    fun cerrar() {
        servidor.shutdown()
    }

    private fun json(cuerpo: String, codigo: Int = 200) =
        MockResponse().setResponseCode(codigo).setHeader("Content-Type", "application/json").setBody(cuerpo)

    private val usuarioJson = """{"id":4,"rol":"TECNICO","rut":"17.284.519-3","nombre":"Matías Godoy","correo":"m@x.cl","telefono":"","activo":true}"""

    private fun usuario(rol: Rol, id: Long = 4) = Usuario(id = id, rol = rol, rut = "17.284.519-3", nombre = "Matías", correo = "m@x.cl")

    @Test
    fun solicitarRecuperacionEnviaElCorreoLimpio() = runBlocking {
        servidor.enqueue(MockResponse().setResponseCode(204))
        repo.solicitarRecuperacion("  m@x.cl ")
        val pedido = servidor.takeRequest()
        assertEquals("POST", pedido.method)
        assertEquals("/api/usuarios/recuperacion/solicitar", pedido.path)
        assertTrue(pedido.body.readUtf8().contains("\"correo\":\"m@x.cl\""))
    }

    @Test
    fun solicitarRecuperacionConCorreoInvalidoNoLlegaAlServidor() = runBlocking {
        assertFailsWith<ErrorNegocio> { repo.solicitarRecuperacion("sin-arroba") }
        assertEquals(0, servidor.requestCount)
    }

    @Test
    fun solicitarRecuperacionMuestraElErrorDelServidorDeCorreo() = runBlocking {
        servidor.enqueue(json("""{"estado":503,"mensaje":"No se pudo enviar el correo"}""", 503))
        val error = assertFailsWith<ErrorNegocio> { repo.solicitarRecuperacion("m@x.cl") }
        assertEquals("No se pudo enviar el correo", error.message)
    }

    @Test
    fun confirmarRecuperacionEnviaCodigoYClaveNueva() = runBlocking {
        servidor.enqueue(MockResponse().setResponseCode(204))
        repo.confirmarRecuperacion("m@x.cl", " 123456 ", "NuevaClave9", "NuevaClave9")
        val pedido = servidor.takeRequest()
        val cuerpo = pedido.body.readUtf8()
        assertEquals("/api/usuarios/recuperacion/confirmar", pedido.path)
        assertTrue(cuerpo.contains("\"codigo\":\"123456\""))
        assertTrue(cuerpo.contains("\"claveNueva\":\"NuevaClave9\""))
    }

    @Test
    fun confirmarRecuperacionValidaAntesDeLlamar() = runBlocking {
        assertFailsWith<ErrorNegocio> { repo.confirmarRecuperacion("m@x.cl", "12", "NuevaClave9", "NuevaClave9") }
        assertFailsWith<ErrorNegocio> { repo.confirmarRecuperacion("m@x.cl", "123456", "abc", "abc") }
        assertFailsWith<ErrorNegocio> { repo.confirmarRecuperacion("m@x.cl", "123456", "NuevaClave9", "OtraClave99") }
        assertEquals(0, servidor.requestCount)
    }

    @Test
    fun confirmarRecuperacionConCodigoMaloMuestraElMensaje() = runBlocking {
        servidor.enqueue(json("""{"estado":400,"mensaje":"El código es incorrecto o ya venció"}""", 400))
        val error = assertFailsWith<ErrorNegocio> { repo.confirmarRecuperacion("m@x.cl", "000000", "NuevaClave9", "NuevaClave9") }
        assertEquals("El código es incorrecto o ya venció", error.message)
    }

    @Test
    fun cambiarClaveUsaElIdDelUsuario() = runBlocking {
        servidor.enqueue(MockResponse().setResponseCode(204))
        repo.cambiarClave(4, "Induztek2026", "NuevaClave9", "NuevaClave9")
        val pedido = servidor.takeRequest()
        assertEquals("PUT", pedido.method)
        assertEquals("/api/usuarios/4/clave", pedido.path)
        assertTrue(pedido.body.readUtf8().contains("\"claveActual\":\"Induztek2026\""))
    }

    @Test
    fun cambiarClaveRechazaIgualALaActualOCortaOQueNoCoincide() = runBlocking {
        assertFailsWith<ErrorNegocio> { repo.cambiarClave(4, "Induztek2026", "Induztek2026", "Induztek2026") }
        assertFailsWith<ErrorNegocio> { repo.cambiarClave(4, "Induztek2026", "abc", "abc") }
        assertFailsWith<ErrorNegocio> { repo.cambiarClave(4, "Induztek2026", "NuevaClave9", "Otra") }
        assertFailsWith<ErrorNegocio> { repo.cambiarClave(4, "", "NuevaClave9", "NuevaClave9") }
        assertEquals(0, servidor.requestCount)
    }

    @Test
    fun actualizarPerfilEnviaLosDatosYDevuelveElUsuario() = runBlocking {
        servidor.enqueue(json(usuarioJson))
        val u = repo.actualizarPerfil(4, " Matías G. ", " nuevo@x.cl ", " +56 9 1111 2222 ")
        val pedido = servidor.takeRequest()
        val cuerpo = pedido.body.readUtf8()
        assertEquals("/api/usuarios/4/perfil", pedido.path)
        assertTrue(cuerpo.contains("\"nombre\":\"Matías G.\""))
        assertTrue(cuerpo.contains("\"correo\":\"nuevo@x.cl\""))
        assertEquals(Rol.TECNICO, u.rol)
    }

    @Test
    fun actualizarPerfilValidaLosCampos() = runBlocking {
        assertFailsWith<ErrorNegocio> { repo.actualizarPerfil(4, "Al", "m@x.cl", "") }
        assertFailsWith<ErrorNegocio> { repo.actualizarPerfil(4, "Matías", "malo", "") }
        assertFailsWith<ErrorNegocio> { repo.actualizarPerfil(4, "Matías", "m@x.cl", "abc") }
        assertEquals(0, servidor.requestCount)
    }

    @Test
    fun registrarPersonalCreaUnTecnicoConRutFormateado() = runBlocking {
        servidor.enqueue(json(usuarioJson, 201))
        val u = repo.registrarPersonal(Rol.TECNICO, "172845193", "Matías Godoy", "m@x.cl", "", "Inicial123")
        val pedido = servidor.takeRequest()
        val cuerpo = pedido.body.readUtf8()
        assertEquals("POST", pedido.method)
        assertEquals("/api/usuarios", pedido.path)
        assertTrue(cuerpo.contains("\"rol\":\"TECNICO\""))
        assertTrue(cuerpo.contains("\"rut\":\"17.284.519-3\""))
        assertTrue(cuerpo.contains("\"clave\":\"Inicial123\""))
        assertEquals(4L, u.id)
    }

    @Test
    fun registrarPersonalSoloPermiteTecnicosEIngenieros() = runBlocking {
        assertFailsWith<ErrorNegocio> { repo.registrarPersonal(Rol.JEFE_TECNICO, "17.284.519-3", "Matías Godoy", "m@x.cl", "", "Inicial123") }
        assertFailsWith<ErrorNegocio> { repo.registrarPersonal(Rol.CLIENTE, "17.284.519-3", "Matías Godoy", "m@x.cl", "", "Inicial123") }
        assertEquals(0, servidor.requestCount)
    }

    @Test
    fun registrarPersonalValidaRutCorreoYClave() = runBlocking {
        assertFailsWith<ErrorNegocio> { repo.registrarPersonal(Rol.TECNICO, "17.284.519-4", "Matías Godoy", "m@x.cl", "", "Inicial123") }
        assertFailsWith<ErrorNegocio> { repo.registrarPersonal(Rol.TECNICO, "17.284.519-3", "Matías Godoy", "malo", "", "Inicial123") }
        assertFailsWith<ErrorNegocio> { repo.registrarPersonal(Rol.TECNICO, "17.284.519-3", "Matías Godoy", "m@x.cl", "", "123") }
        assertEquals(0, servidor.requestCount)
    }

    @Test
    fun registrarPersonalConCorreoRepetidoMuestraElConflicto() = runBlocking {
        servidor.enqueue(json("""{"estado":409,"mensaje":"Ya existe un usuario con el correo m@x.cl"}""", 409))
        val error = assertFailsWith<ErrorNegocio> { repo.registrarPersonal(Rol.INGENIERO, "17.284.519-3", "Matías Godoy", "m@x.cl", "", "Inicial123") }
        assertEquals(409, error.codigo)
    }

    private val visitasJson = """[]"""

    @Test
    fun elTecnicoPideSoloSusVisitas() = runBlocking {
        servidor.enqueue(json("[]"))
        servidor.enqueue(json(visitasJson))
        repo.listarVisitas(usuario(Rol.TECNICO, 11))
        servidor.takeRequest()
        assertEquals("/api/visitas?idParticipante=11", servidor.takeRequest().path)
    }

    @Test
    fun elIngenieroPideTodasLasVisitas() = runBlocking {
        servidor.enqueue(json("[]"))
        servidor.enqueue(json(visitasJson))
        repo.listarVisitas(usuario(Rol.INGENIERO, 5))
        servidor.takeRequest()
        assertEquals("/api/visitas", servidor.takeRequest().path)
    }

    @Test
    fun crearVisitaExigeAlMenosUnTecnico() = runBlocking {
        assertFailsWith<ErrorNegocio> { repo.iniciarVisita(1, com.example.induztekprotocolos.domain.TipoVisita.SOLO_PRUEBAS, 5, emptyList()) }
        assertEquals(0, servidor.requestCount)
    }

    @Test
    fun soloElIngenieroYElTecnicoDuenoEditanProtocolos() {
        val protocolo = Protocolo(id = 5, numero = "PT-1", idVisita = 1, idEquipo = 1, idUsuarioRegistra = 3, fechaHoraPrueba = 1L)
        assertTrue(repo.puedeEditar(protocolo, usuario(Rol.INGENIERO, 9)))
        assertTrue(repo.puedeEditar(protocolo, usuario(Rol.TECNICO, 3)))
        assertFalse(repo.puedeEditar(protocolo, usuario(Rol.TECNICO, 8)))
        assertFalse(repo.puedeEditar(protocolo, usuario(Rol.JEFE_TECNICO, 2)))
        assertFalse(repo.puedeEditar(protocolo, usuario(Rol.CLIENTE, 7)))
        assertFalse(repo.puedeEditar(protocolo.copy(estado = EstadoProtocolo.FORMALIZADO), usuario(Rol.INGENIERO, 9)))
    }
}
