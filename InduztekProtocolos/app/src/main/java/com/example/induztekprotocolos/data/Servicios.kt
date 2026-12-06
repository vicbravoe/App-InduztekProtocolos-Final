package com.example.induztekprotocolos.data

import android.content.Context
import com.example.induztekprotocolos.data.remoto.InduztekApi
import com.example.induztekprotocolos.data.remoto.Red

object Servicios {

    private val cliente: InduztekApi by lazy { Red.crearApi(ConfigServidor.leer()) }

    fun api(@Suppress("UNUSED_PARAMETER") context: Context): InduztekApi = cliente

    fun proveedorApi(context: Context): () -> InduztekApi {
        val aplicacion = context.applicationContext
        return { api(aplicacion) }
    }
}
