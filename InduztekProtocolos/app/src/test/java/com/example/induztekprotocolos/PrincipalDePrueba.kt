package com.example.induztekprotocolos

import com.example.induztekprotocolos.data.AlmacenSesion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class PrincipalDePrueba : TestWatcher() {

    override fun starting(description: Description) {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

class SesionFalsa(var id: Long = -1L) : AlmacenSesion {

    override fun guardar(idUsuario: Long) {
        id = idUsuario
    }

    override fun leer(): Long = id

    override fun borrar() {
        id = -1L
    }
}
