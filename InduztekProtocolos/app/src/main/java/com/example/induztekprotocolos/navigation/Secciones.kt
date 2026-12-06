package com.example.induztekprotocolos.navigation

import com.example.induztekprotocolos.domain.Rol

enum class Seccion(val ruta: String, val etiqueta: String) {
    INICIO(Ruta.Inicio.ruta, "Inicio"),
    VISITAS(Ruta.Visitas.ruta, "Visitas"),
    REVISION(Ruta.Revision.ruta, "Revisión"),
    INSTRUMENTOS(Ruta.Instrumentos.ruta, "Instrumentos"),
    PERSONAL(Ruta.Personal.ruta, "Personal"),
    MIS_EQUIPOS(Ruta.MisEquipos.ruta, "Mis equipos"),
    PERFIL(Ruta.Perfil.ruta, "Perfil")
}

object Secciones {

    private val rutasSinBarra = setOf(Ruta.Login.ruta, Ruta.Recuperar.ruta)

    fun paraRol(rol: Rol): List<Seccion> = when (rol) {
        Rol.TECNICO -> listOf(Seccion.INICIO, Seccion.VISITAS, Seccion.INSTRUMENTOS, Seccion.PERFIL)
        Rol.INGENIERO -> listOf(Seccion.INICIO, Seccion.VISITAS, Seccion.REVISION, Seccion.INSTRUMENTOS, Seccion.PERFIL)
        Rol.JEFE_TECNICO -> listOf(Seccion.INICIO, Seccion.VISITAS, Seccion.INSTRUMENTOS, Seccion.PERSONAL, Seccion.PERFIL)
        Rol.CLIENTE -> listOf(Seccion.INICIO, Seccion.MIS_EQUIPOS, Seccion.PERFIL)
    }

    fun deRuta(ruta: String?, rol: Rol): Seccion? = when (ruta) {
        Ruta.Inicio.ruta -> Seccion.INICIO
        Ruta.Visitas.ruta, Ruta.NuevaVisita.ruta, Ruta.Visita.ruta, Ruta.Protocolo.ruta -> Seccion.VISITAS
        Ruta.Historial.ruta -> if (rol == Rol.CLIENTE) Seccion.MIS_EQUIPOS else Seccion.VISITAS
        Ruta.Revision.ruta -> Seccion.REVISION
        Ruta.Instrumentos.ruta -> Seccion.INSTRUMENTOS
        Ruta.Personal.ruta -> Seccion.PERSONAL
        Ruta.MisEquipos.ruta -> Seccion.MIS_EQUIPOS
        Ruta.Perfil.ruta -> Seccion.PERFIL
        else -> null
    }

    fun mostrarBarra(ruta: String?, hayUsuario: Boolean): Boolean =
        hayUsuario && ruta != null && ruta !in rutasSinBarra
}
