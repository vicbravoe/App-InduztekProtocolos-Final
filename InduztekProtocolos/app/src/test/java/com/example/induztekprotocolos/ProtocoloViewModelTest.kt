package com.example.induztekprotocolos

import com.example.induztekprotocolos.data.ClimaRepositorio
import com.example.induztekprotocolos.data.InduztekRepositorio
import com.example.induztekprotocolos.data.LectorImagen
import com.example.induztekprotocolos.data.remoto.ClimaApi
import com.example.induztekprotocolos.data.remoto.ClimaActualDto
import com.example.induztekprotocolos.data.remoto.RespuestaClimaDto
import com.example.induztekprotocolos.domain.EstadoProtocolo
import com.example.induztekprotocolos.domain.MomentoPrueba
import com.example.induztekprotocolos.domain.ResultadoPrueba
import com.example.induztekprotocolos.domain.Rol
import com.example.induztekprotocolos.domain.TipoPrueba
import com.example.induztekprotocolos.domain.TipoVisita
import com.example.induztekprotocolos.model.Protocolo
import com.example.induztekprotocolos.model.Prueba
import com.example.induztekprotocolos.model.Usuario
import com.example.induztekprotocolos.viewmodel.ProtocoloViewModel
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class ClimaFalso : ClimaApi {

    var respuesta: RespuestaClimaDto = RespuestaClimaDto(ClimaActualDto(21.4, 48.0))
    var fallo: Throwable? = null

    override suspend fun climaActual(latitud: Double, longitud: Double, variables: String): RespuestaClimaDto {
        fallo?.let { throw it }
        return respuesta
    }
}

class LectorFalso : LectorImagen {

    override fun deBitmap(foto: android.graphics.Bitmap): ByteArray = byteArrayOf(1, 2, 3)

    override fun deUri(uri: android.net.Uri): ByteArray? = null
}

class ProtocoloViewModelTest {

    @get:Rule
    val principal = PrincipalDePrueba()

    private lateinit var api: ApiFalsa
    private lateinit var clima: ClimaFalso

    @Before
    fun preparar() {
        api = Escenario.api()
        clima = ClimaFalso()
        api.protocolos.add(Protocolo(50, "PT-50", 40, 20, 1, 1000))
    }

    private fun crear(): ProtocoloViewModel =
        ProtocoloViewModel(InduztekRepositorio { api }, ClimaRepositorio(clima), LectorFalso(), Dispatchers.Unconfined)

    private fun abierto(usuario: Usuario = Escenario.tecnico): ProtocoloViewModel {
        val vm = crear()
        vm.cargar(50, usuario)
        return vm
    }

    private fun conAmbienteYPrueba() {
        api.protocolos[0] = api.protocolos[0].copy(temperaturaC = 20.0, humedadPct = 50.0)
        api.pruebas.add(Prueba(500, 50, TipoPrueba.DEVANADOS, "AT", resultado = ResultadoPrueba.APROBADO))
    }

    private fun llenarAislacion(vm: ProtocoloViewModel, instrumento: Long = 30) {
        vm.abrirFormPrueba()
        vm.onTipoPrueba(TipoPrueba.AISLACION)
        vm.onInstrumento(instrumento)
        vm.onValor("TENSION_PRUEBA", "5")
        vm.onValor("LECTURA_1MIN", "1000")
        vm.onValor("LECTURA_10MIN", "2000")
    }

    @Test
    fun cargarArmaLaVistaYPermiteEditarAlTecnicoQueLoRegistro() {
        val vm = abierto()
        val estado = vm.uiState.value
        assertNotNull(estado.vista)
        assertEquals(Rol.TECNICO, estado.rol)
        assertTrue(estado.puedeEditar)
        assertFalse(estado.cargando)
        assertEquals("", estado.ambiente.temperatura)
    }

    @Test
    fun cargarCargaLosValoresAmbientalesExistentes() {
        api.protocolos[0] = api.protocolos[0].copy(temperaturaC = 20.0, humedadPct = 55.5, descripcionMantenimiento = "Limpieza")
        val vm = abierto()
        assertEquals("20", vm.uiState.value.ambiente.temperatura)
        assertEquals("55.5", vm.uiState.value.ambiente.humedad)
        assertEquals("Limpieza", vm.uiState.value.ambiente.descripcion)
    }

    @Test
    fun cargarDosVecesElMismoProtocoloNoRepiteLaConsulta() {
        val vm = abierto()
        val antes = api.llamadas.size
        vm.cargar(50, Escenario.tecnico)
        assertEquals(antes, api.llamadas.size)
    }

    @Test
    fun cargarUnProtocoloInexistenteDejaLaVistaVacia() {
        val vm = crear()
        vm.cargar(999, Escenario.tecnico)
        assertNull(vm.uiState.value.vista)
    }

    @Test
    fun unClienteNoPuedeEditar() {
        val vm = abierto(Escenario.cliente)
        assertFalse(vm.uiState.value.puedeEditar)
    }

    @Test
    fun loCamposDeAmbienteSeActualizanYLimpianErrores() {
        val vm = abierto()
        vm.onTemperatura("22")
        vm.onHumedad("40")
        vm.onDescripcion("Nota")
        val a = vm.uiState.value.ambiente
        assertEquals("22", a.temperatura)
        assertEquals("40", a.humedad)
        assertEquals("Nota", a.descripcion)
    }

    @Test
    fun guardarAmbienteInvalidoMuestraErroresYNoLlamaAlServidor() {
        val vm = abierto()
        vm.guardarAmbiente()
        val a = vm.uiState.value.ambiente
        assertNotNull(a.errorTemperatura)
        assertNotNull(a.errorHumedad)
        assertFalse(api.llamadas.contains("guardarAmbiente"))
    }

    @Test
    fun guardarAmbienteValidoPersisteYAvisa() {
        val vm = abierto()
        vm.onTemperatura("21.5")
        vm.onHumedad("48")
        vm.guardarAmbiente()
        assertEquals(21.5, api.protocolos[0].temperaturaC)
        assertEquals("Condiciones ambientales guardadas", vm.uiState.value.mensaje)
        assertEquals(1, vm.uiState.value.guardados)
        vm.mensajeMostrado()
        assertNull(vm.uiState.value.mensaje)
    }

    @Test
    fun obtenerClimaSinUbicacionPideRegistrarlaPrimero() {
        val vm = abierto()
        vm.obtenerClima()
        assertEquals("Registra primero la ubicación (GPS) en la sección Evidencia", vm.uiState.value.mensaje)
    }

    @Test
    fun obtenerClimaSinPermisoNoConsultaElServicio() {
        val vm = abierto(Escenario.cliente)
        vm.obtenerClima()
        assertEquals("No puedes modificar este protocolo", vm.uiState.value.mensaje)
    }

    @Test
    fun obtenerClimaConUbicacionRellenaTemperaturaYHumedad() {
        val vm = abierto()
        vm.onUbicacion(-22.4, -68.9)
        vm.obtenerClima()
        val estado = vm.uiState.value
        assertEquals("21.4", estado.ambiente.temperatura)
        assertEquals("48", estado.ambiente.humedad)
        assertNotNull(estado.climaResumen)
        assertFalse(estado.climaCargando)
    }

    @Test
    fun obtenerClimaConFalloDeRedMuestraElMensaje() {
        val vm = abierto()
        vm.onUbicacion(-22.4, -68.9)
        clima.fallo = IOException("sin red")
        vm.obtenerClima()
        assertEquals(ClimaRepositorio.MENSAJE_SIN_CONEXION, vm.uiState.value.mensaje)
        assertFalse(vm.uiState.value.climaCargando)
    }

    @Test
    fun onUbicacionGuardaLasCoordenadas() {
        val vm = abierto()
        vm.onUbicacion(-22.4, -68.9)
        assertEquals(-22.4, api.protocolos[0].latitud)
        assertEquals("Ubicación registrada", vm.uiState.value.mensaje)
    }

    @Test
    fun onUbicacionSinPermisoAvisa() {
        val vm = abierto(Escenario.cliente)
        vm.onUbicacion(1.0, 2.0)
        assertEquals("No puedes modificar este protocolo", vm.uiState.value.mensaje)
        assertNull(api.protocolos[0].latitud)
    }

    @Test
    fun onUbicacionNoDisponibleAvisa() {
        val vm = abierto()
        vm.onUbicacionNoDisponible()
        assertTrue(vm.uiState.value.mensaje!!.startsWith("No hay ubicación disponible"))
    }

    @Test
    fun abrirYCerrarElFormularioDePrueba() {
        val vm = abierto()
        vm.abrirFormPrueba()
        assertTrue(vm.uiState.value.prueba.visible)
        assertEquals(MomentoPrueba.UNICA, vm.uiState.value.prueba.momento)
        vm.cerrarFormPrueba()
        assertFalse(vm.uiState.value.prueba.visible)
    }

    @Test
    fun enVisitaConMantenimientoElMomentoInicialEsPrevio() {
        api.visitas[0] = api.visitas[0].copy(tipoVisita = TipoVisita.PRUEBAS_Y_MANTENIMIENTO)
        val vm = abierto()
        vm.abrirFormPrueba()
        assertEquals(MomentoPrueba.PREVIA, vm.uiState.value.prueba.momento)
    }

    @Test
    fun elegirTipoDePruebaSugiereElPrimerElemento() {
        val vm = abierto()
        vm.abrirFormPrueba()
        vm.onTipoPrueba(TipoPrueba.AISLACION)
        assertEquals(TipoPrueba.AISLACION, vm.uiState.value.prueba.tipo)
        assertEquals("AT-BT", vm.uiState.value.prueba.elemento)
    }

    @Test
    fun loscamposDelFormularioSeActualizan() {
        val vm = abierto()
        vm.abrirFormPrueba()
        vm.onElemento("BT-T")
        vm.onMomento(MomentoPrueba.POSTERIOR)
        vm.onRealizada(false)
        vm.onMotivo("Sin acceso")
        vm.onInstrumento(30)
        val f = vm.uiState.value.prueba
        assertEquals("BT-T", f.elemento)
        assertEquals(MomentoPrueba.POSTERIOR, f.momento)
        assertFalse(f.realizada)
        assertEquals("Sin acceso", f.motivo)
        assertEquals(30L, f.idInstrumento)
    }

    @Test
    fun ingresarTodosLosValoresCalculaElEstimado() {
        val vm = abierto()
        llenarAislacion(vm)
        assertNotNull(vm.uiState.value.prueba.estimado)
    }

    @Test
    fun valoresIncompletosNoCalculanEstimado() {
        val vm = abierto()
        vm.abrirFormPrueba()
        vm.onTipoPrueba(TipoPrueba.AISLACION)
        vm.onValor("LECTURA_1MIN", "1000")
        assertNull(vm.uiState.value.prueba.estimado)
    }

    @Test
    fun laPruebaManualNoTieneEstimado() {
        val vm = abierto()
        vm.abrirFormPrueba()
        vm.onTipoPrueba(TipoPrueba.DEVANADOS)
        vm.onValor("RESISTENCIA", "1")
        assertNull(vm.uiState.value.prueba.estimado)
    }

    @Test
    fun guardarPruebaSinDatosMarcaTodosLosErrores() {
        val vm = abierto()
        vm.abrirFormPrueba()
        vm.guardarPrueba()
        val f = vm.uiState.value.prueba
        assertNotNull(f.errorTipo)
        assertNotNull(f.errorElemento)
        assertNotNull(f.errorInstrumento)
        assertTrue(api.pruebas.isEmpty())
    }

    @Test
    fun guardarPruebaNoRealizadaExigeMotivo() {
        val vm = abierto()
        vm.abrirFormPrueba()
        vm.onTipoPrueba(TipoPrueba.AISLACION)
        vm.onRealizada(false)
        vm.guardarPrueba()
        assertNotNull(vm.uiState.value.prueba.errorMotivo)
    }

    @Test
    fun guardarPruebaConValoresInvalidosMarcaLosCampos() {
        val vm = abierto()
        vm.abrirFormPrueba()
        vm.onTipoPrueba(TipoPrueba.AISLACION)
        vm.onInstrumento(30)
        vm.onValor("TENSION_PRUEBA", "abc")
        vm.guardarPrueba()
        assertTrue(vm.uiState.value.prueba.erroresValores.isNotEmpty())
    }

    @Test
    fun guardarPruebaCorrectaLaRegistraYCierraElFormulario() {
        val vm = abierto()
        llenarAislacion(vm)
        vm.guardarPrueba()
        assertEquals(1, api.pruebas.size)
        assertFalse(vm.uiState.value.prueba.visible)
        assertEquals("Prueba guardada", vm.uiState.value.mensaje)
    }

    @Test
    fun guardarPruebaConInstrumentoVencidoMuestraErrorGeneral() {
        val vm = abierto()
        llenarAislacion(vm, instrumento = 31)
        vm.guardarPrueba()
        assertTrue(vm.uiState.value.prueba.errorGeneral!!.contains("calibración vencida"))
        assertTrue(api.pruebas.isEmpty())
    }

    @Test
    fun guardarPruebaNoRealizadaConMotivoSeRegistra() {
        val vm = abierto()
        vm.abrirFormPrueba()
        vm.onTipoPrueba(TipoPrueba.AISLACION)
        vm.onRealizada(false)
        vm.onMotivo("Equipo energizado")
        vm.guardarPrueba()
        assertEquals(1, api.pruebas.size)
        assertFalse(api.pruebas[0].realizada)
    }

    @Test
    fun fijarResultadoActualizaLaPruebaYAvisa() {
        api.pruebas.add(Prueba(500, 50, TipoPrueba.DEVANADOS, "AT"))
        val vm = abierto()
        vm.fijarResultado(500, ResultadoPrueba.OBSERVADO)
        assertEquals(ResultadoPrueba.OBSERVADO, api.pruebas[0].resultado)
        assertEquals("Resultado definido: Observado", vm.uiState.value.mensaje)
    }

    @Test
    fun cambiarEstadoSinAmbienteQuedaComoErrorDeEstado() {
        val vm = abierto()
        vm.cambiarEstado(EstadoProtocolo.REGISTRADO_TERRENO, null)
        assertNotNull(vm.uiState.value.errorEstado)
        vm.errorEstadoVisto()
        assertNull(vm.uiState.value.errorEstado)
    }

    @Test
    fun cambiarEstadoCompletoRegistraEnTerreno() {
        conAmbienteYPrueba()
        val vm = abierto()
        vm.cambiarEstado(EstadoProtocolo.REGISTRADO_TERRENO, null)
        assertEquals(EstadoProtocolo.REGISTRADO_TERRENO, api.protocolos[0].estado)
        assertEquals("Estado: Registrado en terreno", vm.uiState.value.mensaje)
        assertNull(vm.uiState.value.errorEstado)
        assertEquals(1, vm.uiState.value.historial.size)
    }

    @Test
    fun elIngenieroPuedeFormalizarUnProtocoloRegistrado() {
        conAmbienteYPrueba()
        api.protocolos[0] = api.protocolos[0].copy(estado = EstadoProtocolo.REGISTRADO_TERRENO)
        val vm = abierto(Escenario.ingeniero)
        vm.cambiarEstado(EstadoProtocolo.FORMALIZADO, null)
        assertEquals(EstadoProtocolo.FORMALIZADO, api.protocolos[0].estado)
    }

    @Test
    fun elTecnicoNoPuedeFormalizar() {
        conAmbienteYPrueba()
        api.protocolos[0] = api.protocolos[0].copy(estado = EstadoProtocolo.REGISTRADO_TERRENO)
        val vm = abierto(Escenario.tecnico)
        vm.cambiarEstado(EstadoProtocolo.FORMALIZADO, null)
        assertNotNull(vm.uiState.value.errorEstado)
        assertEquals(EstadoProtocolo.REGISTRADO_TERRENO, api.protocolos[0].estado)
    }

    @Test
    fun cambiarEstadoSinCargarElProtocoloNoHaceNada() {
        val vm = crear()
        vm.cambiarEstado(EstadoProtocolo.ANULADO, "x")
        assertFalse(api.llamadas.contains("cambiarEstado"))
    }
}
