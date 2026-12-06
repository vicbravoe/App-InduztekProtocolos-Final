package com.example.induztekprotocolos

import com.example.induztekprotocolos.data.remoto.AmbienteDto
import com.example.induztekprotocolos.data.remoto.CambioClaveDto
import com.example.induztekprotocolos.data.remoto.CambioEstadoDto
import com.example.induztekprotocolos.data.remoto.CierreVisitaDto
import com.example.induztekprotocolos.data.remoto.ConfirmacionRecuperacionDto
import com.example.induztekprotocolos.data.remoto.CredencialesDto
import com.example.induztekprotocolos.data.remoto.EvidenciaDto
import com.example.induztekprotocolos.data.remoto.FotoDto
import com.example.induztekprotocolos.data.remoto.InduztekApi
import com.example.induztekprotocolos.data.remoto.NuevoProtocoloDto
import com.example.induztekprotocolos.data.remoto.NuevoUsuarioDto
import com.example.induztekprotocolos.data.remoto.PerfilDto
import com.example.induztekprotocolos.data.remoto.ProtocoloDetalleDto
import com.example.induztekprotocolos.data.remoto.ResultadoPruebaDto
import com.example.induztekprotocolos.data.remoto.SolicitudRecuperacionDto
import com.example.induztekprotocolos.data.remoto.VisitaResumenDto
import com.example.induztekprotocolos.model.Equipo
import com.example.induztekprotocolos.model.HistorialEstado
import com.example.induztekprotocolos.model.Instalacion
import com.example.induztekprotocolos.model.Instrumento
import com.example.induztekprotocolos.model.Protocolo
import com.example.induztekprotocolos.model.Prueba
import com.example.induztekprotocolos.model.Usuario
import com.example.induztekprotocolos.model.Visita
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

class ApiFalsa : InduztekApi {

    val usuarios = mutableListOf<Usuario>()
    val instalaciones = mutableListOf<Instalacion>()
    val equipos = mutableListOf<Equipo>()
    val instrumentos = mutableListOf<Instrumento>()
    val visitas = mutableListOf<Visita>()
    val protocolos = mutableListOf<Protocolo>()
    val pruebas = mutableListOf<Prueba>()
    val historial = mutableListOf<HistorialEstado>()
    val llamadas = mutableListOf<String>()
    var fallo: Throwable? = null
    var claveValida = "Induztek2026"
    private var siguienteId = 100L

    private fun entrar(nombre: String) {
        llamadas.add(nombre)
        fallo?.let { throw it }
    }

    private fun nuevoId(): Long {
        siguienteId += 1
        return siguienteId
    }

    private fun error(codigo: Int, cuerpo: String = ""): HttpException =
        HttpException(Response.error<Any>(codigo, cuerpo.toResponseBody(null)))

    override suspend fun usuarios(rol: String?, activos: Boolean?): List<Usuario> {
        entrar("usuarios")
        return usuarios.filter { (rol == null || it.rol.name == rol) && (activos != true || it.activo) }
    }

    override suspend fun login(credenciales: CredencialesDto): Usuario {
        entrar("login")
        val usuario = usuarios.firstOrNull { it.correo == credenciales.correo }
        if (usuario == null || credenciales.clave != claveValida) throw error(401, """{"estado":401,"mensaje":"Credenciales inválidas"}""")
        return usuario
    }

    override suspend fun crearUsuario(usuario: NuevoUsuarioDto): Usuario {
        entrar("crearUsuario")
        val nuevo = Usuario(nuevoId(), usuario.rol, usuario.rut, usuario.nombre, usuario.correo, usuario.telefono)
        usuarios.add(nuevo)
        return nuevo
    }

    override suspend fun solicitarRecuperacion(cuerpo: SolicitudRecuperacionDto) {
        entrar("solicitarRecuperacion")
    }

    override suspend fun confirmarRecuperacion(cuerpo: ConfirmacionRecuperacionDto) {
        entrar("confirmarRecuperacion")
    }

    override suspend fun cambiarClave(id: Long, cuerpo: CambioClaveDto) {
        entrar("cambiarClave")
        if (cuerpo.claveActual != claveValida) throw error(400, """{"estado":400,"mensaje":"La contraseña actual no es correcta"}""")
        claveValida = cuerpo.claveNueva
    }

    override suspend fun actualizarPerfil(id: Long, cuerpo: PerfilDto): Usuario {
        entrar("actualizarPerfil")
        val actual = usuarios.firstOrNull { it.id == id } ?: throw error(404)
        val nuevo = actual.copy(nombre = cuerpo.nombre, correo = cuerpo.correo, telefono = cuerpo.telefono)
        usuarios[usuarios.indexOf(actual)] = nuevo
        return nuevo
    }

    override suspend fun usuario(id: Long): Usuario {
        entrar("usuario")
        return usuarios.firstOrNull { it.id == id } ?: throw error(404)
    }

    override suspend fun instalaciones(idCliente: Long?): List<Instalacion> {
        entrar("instalaciones")
        return instalaciones.filter { idCliente == null || it.idUsuarioCliente == idCliente }
    }

    override suspend fun instalacion(id: Long): Instalacion {
        entrar("instalacion")
        return instalaciones.firstOrNull { it.id == id } ?: throw error(404)
    }

    override suspend fun equipos(idInstalacion: Long?): List<Equipo> {
        entrar("equipos")
        return equipos.filter { idInstalacion == null || it.idInstalacion == idInstalacion }
    }

    override suspend fun equipo(id: Long): Equipo {
        entrar("equipo")
        return equipos.firstOrNull { it.id == id } ?: throw error(404)
    }

    override suspend fun crearEquipo(equipo: Equipo): Equipo {
        entrar("crearEquipo")
        val nuevo = equipo.copy(id = nuevoId())
        equipos.add(nuevo)
        return nuevo
    }

    override suspend fun instrumentos(): List<Instrumento> {
        entrar("instrumentos")
        return instrumentos.toList()
    }

    override suspend fun instrumento(id: Long): Instrumento {
        entrar("instrumento")
        return instrumentos.firstOrNull { it.id == id } ?: throw error(404)
    }

    override suspend fun crearInstrumento(instrumento: Instrumento): Instrumento {
        entrar("crearInstrumento")
        val nuevo = instrumento.copy(id = nuevoId())
        instrumentos.add(nuevo)
        return nuevo
    }

    override suspend fun visitas(idParticipante: Long?): List<VisitaResumenDto> {
        entrar("visitas")
        return visitas
            .filter { idParticipante == null || it.participantes.contains(idParticipante) }
            .map { v ->
                val propios = protocolos.filter { it.idVisita == v.id }
                VisitaResumenDto(v, propios.size, propios.count { it.estado == com.example.induztekprotocolos.domain.EstadoProtocolo.FORMALIZADO })
            }
    }

    override suspend fun visita(id: Long): Visita {
        entrar("visita")
        return visitas.firstOrNull { it.id == id } ?: throw error(404)
    }

    override suspend fun crearVisita(visita: Visita): Visita {
        entrar("crearVisita")
        val nueva = visita.copy(id = nuevoId())
        visitas.add(nueva)
        return nueva
    }

    override suspend fun cerrarVisita(id: Long, cierre: CierreVisitaDto): Visita {
        entrar("cerrarVisita")
        val actual = visitas.firstOrNull { it.id == id } ?: throw error(404)
        val cerrada = actual.copy(fechaHoraCierre = 1L, receptorNombre = cierre.receptorNombre, receptorRut = cierre.receptorRut, receptorCargo = cierre.receptorCargo)
        visitas[visitas.indexOf(actual)] = cerrada
        return cerrada
    }

    override suspend fun protocolos(idVisita: Long?, idEquipo: Long?, estado: String?): List<Protocolo> {
        entrar("protocolos")
        return protocolos.filter {
            (idVisita == null || it.idVisita == idVisita) && (idEquipo == null || it.idEquipo == idEquipo) && (estado == null || it.estado.name == estado)
        }
    }

    override suspend fun protocolo(id: Long): Protocolo {
        entrar("protocolo")
        return protocolos.firstOrNull { it.id == id } ?: throw error(404)
    }

    private fun detalle(p: Protocolo) = ProtocoloDetalleDto(p, pruebas.filter { it.idProtocolo == p.id }, historial.filter { it.idProtocolo == p.id })

    override suspend fun detalleProtocolo(id: Long): ProtocoloDetalleDto {
        entrar("detalleProtocolo")
        return detalle(protocolos.firstOrNull { it.id == id } ?: throw error(404))
    }

    override suspend fun detalleDeEquipo(idEquipo: Long): List<ProtocoloDetalleDto> {
        entrar("detalleDeEquipo")
        return protocolos.filter { it.idEquipo == idEquipo }.map { detalle(it) }
    }

    override suspend fun iniciarProtocolo(cuerpo: NuevoProtocoloDto): Protocolo {
        entrar("iniciarProtocolo")
        val nuevo = Protocolo(nuevoId(), cuerpo.numero, cuerpo.idVisita, cuerpo.idEquipo, cuerpo.idUsuarioRegistra, cuerpo.fechaHoraPrueba)
        protocolos.add(nuevo)
        return nuevo
    }

    private fun reemplazar(id: Long, cambio: (Protocolo) -> Protocolo): Protocolo {
        val actual = protocolos.firstOrNull { it.id == id } ?: throw error(404)
        val nuevo = cambio(actual)
        protocolos[protocolos.indexOf(actual)] = nuevo
        return nuevo
    }

    override suspend fun guardarAmbiente(id: Long, cuerpo: AmbienteDto): Protocolo {
        entrar("guardarAmbiente")
        return reemplazar(id) { it.copy(temperaturaC = cuerpo.temperaturaC, humedadPct = cuerpo.humedadPct, descripcionMantenimiento = cuerpo.descripcionMantenimiento) }
    }

    override suspend fun guardarEvidencia(id: Long, cuerpo: EvidenciaDto): Protocolo {
        entrar("guardarEvidencia")
        return reemplazar(id) { it.copy(latitud = cuerpo.latitud ?: it.latitud, longitud = cuerpo.longitud ?: it.longitud) }
    }

    override suspend fun foto(id: Long): FotoDto {
        entrar("foto")
        throw error(404)
    }

    override suspend fun cambiarEstado(id: Long, cuerpo: CambioEstadoDto): Protocolo {
        entrar("cambiarEstado")
        val anterior = protocolos.firstOrNull { it.id == id }?.estado
        historial.add(HistorialEstado(nuevoId(), id, anterior, cuerpo.estado, cuerpo.idUsuario, 1L, cuerpo.motivo))
        return reemplazar(id) { it.copy(estado = cuerpo.estado) }
    }

    override suspend fun registrarPrueba(idProtocolo: Long, prueba: Prueba): Prueba {
        entrar("registrarPrueba")
        val nueva = prueba.copy(id = nuevoId())
        pruebas.add(nueva)
        return nueva
    }

    override suspend fun fijarResultado(id: Long, cuerpo: ResultadoPruebaDto): Prueba {
        entrar("fijarResultado")
        val actual = pruebas.firstOrNull { it.id == id } ?: throw error(404)
        val nueva = actual.copy(resultado = cuerpo.resultado)
        pruebas[pruebas.indexOf(actual)] = nueva
        return nueva
    }
}
