package com.example.induztekprotocolos

import com.example.induztekprotocolos.data.InduztekRepositorio
import com.example.induztekprotocolos.data.remoto.ErrorApi
import com.example.induztekprotocolos.domain.EstadoProtocolo
import com.example.induztekprotocolos.domain.Permiso
import com.example.induztekprotocolos.domain.Rol
import com.example.induztekprotocolos.domain.TipoEquipo
import com.example.induztekprotocolos.domain.TipoVisita
import com.example.induztekprotocolos.model.Instrumento
import com.example.induztekprotocolos.model.Protocolo
import com.example.induztekprotocolos.model.Res
import com.example.induztekprotocolos.model.Usuario
import com.example.induztekprotocolos.viewmodel.InduztekViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class InduztekViewModelTest {

    @get:Rule
    val principal = PrincipalDePrueba()

    private lateinit var api: ApiFalsa
    private lateinit var sesion: SesionFalsa

    @Before
    fun preparar() {
        api = Escenario.api()
        sesion = SesionFalsa()
    }

    private fun crear(): InduztekViewModel = InduztekViewModel(InduztekRepositorio { api }, sesion)

    private fun entrar(vm: InduztekViewModel, usuario: Usuario): Res<Usuario> {
        var resultado: Res<Usuario>? = null
        vm.iniciarSesion(usuario.correo, "Induztek2026") { resultado = it }
        return resultado!!
    }

    private fun protocolo(id: Long = 50, estado: EstadoProtocolo = EstadoProtocolo.BORRADOR) =
        Protocolo(id, "PT-$id", 40, 20, 1, 1000, estado = estado)

    @Test
    fun alIniciarSinSesionGuardadaQuedaListoYSinUsuario() {
        val vm = crear()
        assertTrue(vm.sesionLista.value)
        assertNull(vm.usuarioActual.value)
        assertFalse(vm.cargando.value)
    }

    @Test
    fun alIniciarConSesionGuardadaRestauraAlUsuarioYCargaSusListas() {
        sesion.id = 1
        val vm = crear()
        assertEquals(Escenario.tecnico, vm.usuarioActual.value)
        assertEquals(1, vm.visitas.value.size)
        assertEquals(2, vm.instrumentos.value.size)
    }

    @Test
    fun siLaSesionGuardadaYaNoExisteNoSeRestauraNada() {
        sesion.id = 999
        val vm = crear()
        assertNull(vm.usuarioActual.value)
    }

    @Test
    fun iniciarSesionGuardaLaSesionYCargaListas() {
        val vm = crear()
        val r = entrar(vm, Escenario.ingeniero)
        assertTrue(r.ok)
        assertEquals(Escenario.ingeniero, vm.usuarioActual.value)
        assertEquals(2L, sesion.id)
        assertEquals(1, vm.visitas.value.size)
    }

    @Test
    fun iniciarSesionConClaveMalaDevuelveErrorYNoGuardaNada() {
        val vm = crear()
        var r: Res<Usuario>? = null
        vm.iniciarSesion("tecnico@x.cl", "mala") { r = it }
        assertEquals("Credenciales inválidas", r!!.error)
        assertNull(vm.usuarioActual.value)
        assertEquals(-1L, sesion.id)
    }

    @Test
    fun cerrarSesionLimpiaElUsuarioYLaSesion() {
        val vm = crear()
        entrar(vm, Escenario.tecnico)
        vm.cerrarSesion()
        assertNull(vm.usuarioActual.value)
        assertEquals(-1L, sesion.id)
    }

    @Test
    fun elTecnicoSoloVeSusVisitas() {
        api.visitas.add(Escenario.visita.copy(id = 41, participantes = listOf(99L)))
        val vm = crear()
        entrar(vm, Escenario.tecnico)
        assertEquals(listOf(40L), vm.visitas.value.map { it.visita.id })
        val vm2 = crear()
        entrar(vm2, Escenario.ingeniero)
        assertEquals(2, vm2.visitas.value.size)
    }

    @Test
    fun puedeDependeDelRolDelUsuarioActual() {
        val vm = crear()
        assertFalse(vm.puede(Permiso.CREAR_VISITA))
        entrar(vm, Escenario.ingeniero)
        assertTrue(vm.puede(Permiso.CREAR_VISITA))
        assertFalse(vm.puede(Permiso.GESTIONAR_PERSONAL))
        entrar(vm, Escenario.jefe)
        assertTrue(vm.puede(Permiso.GESTIONAR_PERSONAL))
        assertFalse(vm.puede(Permiso.FORMALIZAR_OBSERVAR))
    }

    @Test
    fun avisarYAvisoMostrado() {
        val vm = crear()
        vm.avisar("Hola")
        assertEquals("Hola", vm.aviso.value)
        vm.avisoMostrado()
        assertNull(vm.aviso.value)
    }

    @Test
    fun unErrorDeRedAlRecargarQuedaComoAviso() {
        val vm = crear()
        entrar(vm, Escenario.tecnico)
        api.fallo = IOException("caído")
        vm.recargar()
        assertEquals(ErrorApi.SIN_CONEXION, vm.aviso.value)
        assertFalse(vm.cargando.value)
    }

    @Test
    fun recargarActualizaLasListas() {
        val vm = crear()
        entrar(vm, Escenario.ingeniero)
        api.protocolos.add(protocolo(estado = EstadoProtocolo.REGISTRADO_TERRENO))
        vm.recargar()
        assertEquals(1, vm.porRevisar.value.size)
    }

    @Test
    fun solicitarRecuperacionDevuelveOkOError() {
        val vm = crear()
        var r: Res<Unit>? = null
        vm.solicitarRecuperacion("tecnico@x.cl") { r = it }
        assertTrue(r!!.ok)
        vm.solicitarRecuperacion("malo") { r = it }
        assertNotNull(r!!.error)
    }

    @Test
    fun confirmarRecuperacionDevuelveOkOError() {
        val vm = crear()
        var r: Res<Unit>? = null
        vm.confirmarRecuperacion("tecnico@x.cl", "123456", "NuevaClave9", "NuevaClave9") { r = it }
        assertTrue(r!!.ok)
        vm.confirmarRecuperacion("tecnico@x.cl", "12", "NuevaClave9", "NuevaClave9") { r = it }
        assertNotNull(r!!.error)
    }

    @Test
    fun cambiarClaveExigeSesion() {
        val vm = crear()
        var r: Res<Unit>? = null
        vm.cambiarClave("Induztek2026", "NuevaClave9", "NuevaClave9") { r = it }
        assertEquals("Inicia sesión primero", r!!.error)
    }

    @Test
    fun cambiarClaveConSesionOk() {
        val vm = crear()
        entrar(vm, Escenario.tecnico)
        var r: Res<Unit>? = null
        vm.cambiarClave("Induztek2026", "NuevaClave9", "NuevaClave9") { r = it }
        assertTrue(r!!.ok)
        assertEquals("NuevaClave9", api.claveValida)
    }

    @Test
    fun cambiarClaveConActualIncorrectaMuestraElMensaje() {
        val vm = crear()
        entrar(vm, Escenario.tecnico)
        var r: Res<Unit>? = null
        vm.cambiarClave("Otra1234", "NuevaClave9", "NuevaClave9") { r = it }
        assertEquals("La contraseña actual no es correcta", r!!.error)
    }

    @Test
    fun actualizarPerfilExigeSesionYActualizaAlUsuarioActual() {
        val vm = crear()
        var r: Res<Usuario>? = null
        vm.actualizarPerfil("Matías G.", "nuevo@x.cl", "") { r = it }
        assertEquals("Inicia sesión primero", r!!.error)
        entrar(vm, Escenario.tecnico)
        vm.actualizarPerfil("Matías G.", "nuevo@x.cl", "+56 9 1111 2222") { r = it }
        assertTrue(r!!.ok)
        assertEquals("Matías G.", vm.usuarioActual.value?.nombre)
        assertEquals("nuevo@x.cl", vm.usuarioActual.value?.correo)
    }

    @Test
    fun actualizarPerfilInvalidoNoCambiaAlUsuario() {
        val vm = crear()
        entrar(vm, Escenario.tecnico)
        var r: Res<Usuario>? = null
        vm.actualizarPerfil("Matías", "malo", "") { r = it }
        assertNotNull(r!!.error)
        assertEquals(Escenario.tecnico, vm.usuarioActual.value)
    }

    @Test
    fun cargarPersonalTraeIngenierosYTecnicos() {
        val vm = crear()
        vm.cargarPersonal()
        assertEquals(setOf(1L, 2L), vm.personal.value.map { it.id }.toSet())
    }

    @Test
    fun registrarPersonalCreaYActualizaLaLista() {
        val vm = crear()
        var r: Res<Usuario>? = null
        vm.registrarPersonal(Rol.TECNICO, Escenario.RUT_VALIDO, "Nuevo Técnico", "nuevo@x.cl", "", "Inicial123") { r = it }
        assertTrue(r!!.ok)
        assertTrue(vm.personal.value.any { it.nombre == "Nuevo Técnico" })
    }

    @Test
    fun registrarPersonalConDatosMalosDevuelveError() {
        val vm = crear()
        var r: Res<Usuario>? = null
        vm.registrarPersonal(Rol.CLIENTE, Escenario.RUT_VALIDO, "Alguien", "a@x.cl", "", "Inicial123") { r = it }
        assertNotNull(r!!.error)
        assertTrue(vm.personal.value.isEmpty())
    }

    @Test
    fun fechaVencimientoOkCompararConAhora() {
        val vm = crear()
        assertTrue(vm.fechaVencimientoOk(Escenario.instrumentoVigente))
        assertFalse(vm.fechaVencimientoOk(Instrumento(1, "X", fechaUltimaCalibracion = 1, fechaVencimiento = 2)))
    }

    @Test
    fun cargarCatalogosDeVisita() {
        val vm = crear()
        vm.cargarCatalogosDeVisita()
        assertEquals(1, vm.instalaciones.value.size)
        assertEquals(listOf(2L), vm.ingenieros.value.map { it.id })
        assertEquals(listOf(1L), vm.tecnicos.value.map { it.id })
    }

    @Test
    fun cargarEquiposDelClienteSinSesionNoHaceNada() {
        val vm = crear()
        vm.cargarEquiposDelCliente()
        assertTrue(vm.instalaciones.value.isEmpty())
    }

    @Test
    fun cargarEquiposDelClienteTraeSusInstalacionesYEquipos() {
        val vm = crear()
        entrar(vm, Escenario.cliente)
        vm.cargarEquiposDelCliente()
        assertEquals(1, vm.instalaciones.value.size)
        assertEquals(1, vm.equiposPorInstalacion.value[10L]?.size)
    }

    @Test
    fun crearVisitaOkRecargaLasVisitas() {
        val vm = crear()
        entrar(vm, Escenario.ingeniero)
        var r: Res<Long>? = null
        vm.crearVisita(10, TipoVisita.SOLO_PRUEBAS, 2, listOf(1L)) { r = it }
        assertTrue(r!!.ok)
        assertEquals(2, vm.visitas.value.size)
    }

    @Test
    fun crearVisitaSinTecnicosDevuelveError() {
        val vm = crear()
        entrar(vm, Escenario.ingeniero)
        var r: Res<Long>? = null
        vm.crearVisita(10, TipoVisita.SOLO_PRUEBAS, 2, emptyList()) { r = it }
        assertEquals("Asigna al menos un técnico a la visita", r!!.error)
        assertEquals(1, vm.visitas.value.size)
    }

    @Test
    fun cargarDetalleArmaLaVisitaConSusEquipos() {
        val vm = crear()
        entrar(vm, Escenario.ingeniero)
        api.protocolos.add(protocolo())
        vm.cargarDetalle(40)
        val detalle = vm.detalle.value
        assertNotNull(detalle)
        assertEquals("Andrea Contreras", detalle!!.ingeniero)
        assertEquals(1, detalle.equipos.size)
        assertEquals(50L, detalle.equipos[0].protocolo?.id)
    }

    @Test
    fun cargarDetalleDeVisitaInexistenteNoCambiaNada() {
        val vm = crear()
        vm.cargarDetalle(999)
        assertNull(vm.detalle.value)
    }

    @Test
    fun cerrarVisitaOkYConError() {
        val vm = crear()
        entrar(vm, Escenario.tecnico)
        var r: Res<Unit>? = null
        vm.cerrarVisita(40, "", Escenario.RUT_VALIDO, "Jefe") { r = it }
        assertNotNull(r!!.error)
        vm.cerrarVisita(40, "Pedro", Escenario.RUT_VALIDO, "Jefe") { r = it }
        assertTrue(r!!.ok)
    }

    @Test
    fun registrarEquipoYRegistrarInstrumento() {
        val vm = crear()
        entrar(vm, Escenario.jefe)
        var r: Res<Long>? = null
        vm.registrarEquipo(10, "IN-01", TipoEquipo.INTERRUPTOR, "ABB", "S", 80.0) { r = it }
        assertTrue(r!!.ok)
        vm.registrarEquipo(10, "", TipoEquipo.INTERRUPTOR, "ABB", "S", null) { r = it }
        assertNotNull(r!!.error)
        vm.registrarInstrumento("Pinza", "M", "X", "S", 1, 5) { r = it }
        assertTrue(r!!.ok)
        assertEquals(3, vm.instrumentos.value.size)
        vm.registrarInstrumento("", "M", "X", "S", 1, 5) { r = it }
        assertNotNull(r!!.error)
    }

    @Test
    fun abrirProtocoloExigeSesion() {
        val vm = crear()
        var r: Res<Long>? = null
        vm.abrirProtocolo(40, 20) { r = it }
        assertEquals("Inicia sesión primero", r!!.error)
    }

    @Test
    fun abrirProtocoloConSesionCreaElProtocolo() {
        val vm = crear()
        entrar(vm, Escenario.tecnico)
        var r: Res<Long>? = null
        vm.abrirProtocolo(40, 20) { r = it }
        assertTrue(r!!.ok)
        assertEquals(1, api.protocolos.size)
    }

    @Test
    fun historialDeUnClienteSoloMuestraFormalizados() {
        api.protocolos.add(protocolo(50, EstadoProtocolo.FORMALIZADO))
        api.protocolos.add(protocolo(51, EstadoProtocolo.BORRADOR))
        val vm = crear()
        entrar(vm, Escenario.cliente)
        vm.cargarHistorial(20)
        assertEquals(listOf(50L), vm.historial.value.map { it.protocolo.id })
        assertEquals("TR-001 · Transformador", vm.nombreEquipo.value)
    }

    @Test
    fun historialDelPersonalMuestraTodos() {
        api.protocolos.add(protocolo(50, EstadoProtocolo.FORMALIZADO))
        api.protocolos.add(protocolo(51, EstadoProtocolo.BORRADOR))
        val vm = crear()
        entrar(vm, Escenario.ingeniero)
        vm.cargarHistorial(20)
        assertEquals(2, vm.historial.value.size)
    }

    @Test
    fun historialDeEquipoInexistenteDejaNombreGenerico() {
        val vm = crear()
        vm.cargarHistorial(999)
        assertEquals("Equipo", vm.nombreEquipo.value)
        assertTrue(vm.historial.value.isEmpty())
    }
}
