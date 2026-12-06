package com.example.induztekprotocolos.data

interface AlmacenSesion {

    fun guardar(idUsuario: Long)

    fun leer(): Long

    fun borrar()
}
