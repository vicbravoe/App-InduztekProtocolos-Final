package com.example.induztekprotocolos.data

import com.example.induztekprotocolos.BuildConfig

object ConfigServidor {

    fun leer(): String = BuildConfig.URL_SERVIDOR
}
