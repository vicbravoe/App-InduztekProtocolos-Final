package com.example.induztekprotocolos

import com.example.induztekprotocolos.domain.Rol
import com.example.induztekprotocolos.navigation.Ruta
import com.example.induztekprotocolos.navigation.Seccion
import com.example.induztekprotocolos.navigation.Secciones
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeccionesTest {

    @Test
    fun todosLosRolesTienenInicioYPerfil() {
        Rol.entries.forEach { rol ->
            val secciones = Secciones.paraRol(rol)
            assertEquals(Seccion.INICIO, secciones.first())
            assertEquals(Seccion.PERFIL, secciones.last())
        }
    }

    @Test
    fun soloElIngenieroVeLaRevision() {
        assertTrue(Seccion.REVISION in Secciones.paraRol(Rol.INGENIERO))
        assertFalse(Seccion.REVISION in Secciones.paraRol(Rol.TECNICO))
        assertFalse(Seccion.REVISION in Secciones.paraRol(Rol.JEFE_TECNICO))
    }

    @Test
    fun soloElJefeVeElPersonal() {
        assertTrue(Seccion.PERSONAL in Secciones.paraRol(Rol.JEFE_TECNICO))
        Rol.entries.filter { it != Rol.JEFE_TECNICO }.forEach { assertFalse(Seccion.PERSONAL in Secciones.paraRol(it)) }
    }

    @Test
    fun elClienteSoloVeSusEquipos() {
        assertEquals(listOf(Seccion.INICIO, Seccion.MIS_EQUIPOS, Seccion.PERFIL), Secciones.paraRol(Rol.CLIENTE))
    }

    @Test
    fun laBarraNoCabeConMasDeCincoItems() {
        Rol.entries.forEach { assertTrue(Secciones.paraRol(it).size <= 5) }
    }

    @Test
    fun lasPantallasInternasMarcanSuSeccion() {
        assertEquals(Seccion.VISITAS, Secciones.deRuta(Ruta.Visita.ruta, Rol.TECNICO))
        assertEquals(Seccion.VISITAS, Secciones.deRuta(Ruta.Protocolo.ruta, Rol.INGENIERO))
        assertEquals(Seccion.VISITAS, Secciones.deRuta(Ruta.NuevaVisita.ruta, Rol.INGENIERO))
        assertEquals(Seccion.VISITAS, Secciones.deRuta(Ruta.Historial.ruta, Rol.TECNICO))
        assertEquals(Seccion.MIS_EQUIPOS, Secciones.deRuta(Ruta.Historial.ruta, Rol.CLIENTE))
        assertEquals(Seccion.PERFIL, Secciones.deRuta(Ruta.Perfil.ruta, Rol.CLIENTE))
        assertNull(Secciones.deRuta(Ruta.Login.ruta, Rol.TECNICO))
        assertNull(Secciones.deRuta(null, Rol.TECNICO))
    }

    @Test
    fun laBarraSeOcultaEnLoginYRecuperacionOSinSesion() {
        assertFalse(Secciones.mostrarBarra(Ruta.Login.ruta, true))
        assertFalse(Secciones.mostrarBarra(Ruta.Recuperar.ruta, true))
        assertFalse(Secciones.mostrarBarra(Ruta.Inicio.ruta, false))
        assertFalse(Secciones.mostrarBarra(null, true))
        assertTrue(Secciones.mostrarBarra(Ruta.Inicio.ruta, true))
        assertTrue(Secciones.mostrarBarra(Ruta.Visita.ruta, true))
    }
}
