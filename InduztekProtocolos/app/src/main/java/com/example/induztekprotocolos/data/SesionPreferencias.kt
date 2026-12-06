package com.example.induztekprotocolos.data

import android.content.Context
import androidx.core.content.edit

class SesionPreferencias(context: Context) : AlmacenSesion {

    private val prefs = context.getSharedPreferences("sesion", Context.MODE_PRIVATE)

    companion object {
        private const val CLAVE_ID_USUARIO = "id_usuario"
        private const val SIN_SESION = -1L
    }

    override fun guardar(idUsuario: Long) {
        prefs.edit { putLong(CLAVE_ID_USUARIO, idUsuario) }
    }

    override fun leer(): Long = prefs.getLong(CLAVE_ID_USUARIO, SIN_SESION)

    override fun borrar() {
        prefs.edit { remove(CLAVE_ID_USUARIO) }
    }
}
