package com.example.induztekprotocolos

import com.example.induztekprotocolos.domain.Rol
import com.example.induztekprotocolos.domain.TipoEquipo
import com.example.induztekprotocolos.domain.TipoVisita
import com.example.induztekprotocolos.model.Equipo
import com.example.induztekprotocolos.model.Instalacion
import com.example.induztekprotocolos.model.Instrumento
import com.example.induztekprotocolos.model.Usuario
import com.example.induztekprotocolos.model.Visita

object Escenario {

    const val RUT_VALIDO = "17.284.519-3"

    val tecnico = Usuario(1, Rol.TECNICO, RUT_VALIDO, "Matías Godoy", "tecnico@x.cl")
    val ingeniero = Usuario(2, Rol.INGENIERO, "15.906.334-8", "Andrea Contreras", "ingeniero@x.cl")
    val jefe = Usuario(3, Rol.JEFE_TECNICO, "12.345.678-5", "Jefe Técnico", "jefe@x.cl")
    val cliente = Usuario(4, Rol.CLIENTE, "76.123.456-K", "Minera Sur", "cliente@x.cl")

    val instalacion = Instalacion(10, 4, "Subestación Norte", "Calama")
    val equipo = Equipo(20, 10, "TR-001", TipoEquipo.TRANSFORMADOR, "ABB", "S1", "", null)
    val instrumentoVigente = Instrumento(30, "Megóhmetro", "Fluke", "1550", "M1", 1L, Long.MAX_VALUE)
    val instrumentoVencido = Instrumento(31, "Viejo", "Fluke", "1500", "M0", 1L, 2L)
    val visita = Visita(40, "OT-1", 10, 1L, TipoVisita.SOLO_PRUEBAS, 2, participantes = listOf(1L))

    fun api(): ApiFalsa {
        val api = ApiFalsa()
        api.usuarios.addAll(listOf(tecnico, ingeniero, jefe, cliente))
        api.instalaciones.add(instalacion)
        api.equipos.add(equipo)
        api.instrumentos.addAll(listOf(instrumentoVigente, instrumentoVencido))
        api.visitas.add(visita)
        return api
    }
}
