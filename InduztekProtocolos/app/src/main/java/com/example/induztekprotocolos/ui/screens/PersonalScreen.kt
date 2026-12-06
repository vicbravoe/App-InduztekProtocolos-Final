package com.example.induztekprotocolos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import com.example.induztekprotocolos.R
import com.example.induztekprotocolos.domain.Rol
import com.example.induztekprotocolos.domain.Validaciones
import com.example.induztekprotocolos.model.Res
import com.example.induztekprotocolos.model.Usuario
import com.example.induztekprotocolos.ui.components.BarraSuperior
import com.example.induztekprotocolos.ui.components.BotonPrincipal
import com.example.induztekprotocolos.ui.components.CampoTexto
import com.example.induztekprotocolos.ui.components.GrupoRadio
import com.example.induztekprotocolos.ui.components.TarjetaSeccion
import com.example.induztekprotocolos.ui.theme.Dimens

@Composable
fun PersonalScreen(
    personal: List<Usuario>,
    onRegistrar: (rol: Rol, rut: String, nombre: String, correo: String, telefono: String, clave: String, alTerminar: (Res<Usuario>) -> Unit) -> Unit
) {
    var rol by remember { mutableStateOf(Rol.TECNICO) }
    var rut by remember { mutableStateOf("") }
    var nombre by remember { mutableStateOf("") }
    var correo by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }
    var errorRut by remember { mutableStateOf<String?>(null) }
    var errorNombre by remember { mutableStateOf<String?>(null) }
    var errorCorreo by remember { mutableStateOf<String?>(null) }
    var errorTelefono by remember { mutableStateOf<String?>(null) }
    var errorClave by remember { mutableStateOf<String?>(null) }
    var errorGeneral by remember { mutableStateOf<String?>(null) }
    var mensaje by remember { mutableStateOf<String?>(null) }

    fun registrar() {
        errorRut = Validaciones.rut(rut)
        errorNombre = Validaciones.nombre(nombre)
        errorCorreo = Validaciones.correo(correo)
        errorTelefono = Validaciones.telefono(telefono)
        errorClave = Validaciones.claveNueva(clave)
        errorGeneral = null
        mensaje = null
        if (listOf(errorRut, errorNombre, errorCorreo, errorTelefono, errorClave).any { it != null }) return
        onRegistrar(rol, rut, nombre, correo, telefono, clave) { r ->
            val creado = r.valor
            if (r.ok && creado != null) {
                mensaje = "${creado.rol.etiqueta} ${creado.nombre} registrado. Entrega la contraseña inicial por un medio seguro."
                rut = ""
                nombre = ""
                correo = ""
                telefono = ""
                clave = ""
            } else {
                errorGeneral = r.error
            }
        }
    }

    Scaffold(
        topBar = { BarraSuperior(titulo = "Personal") },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(Dimens.espacioPantalla),
            verticalArrangement = Arrangement.spacedBy(Dimens.espacioMedio)
        ) {
            TarjetaSeccion(titulo = "Registrar usuario") {
                GrupoRadio(
                    opciones = listOf(Rol.TECNICO, Rol.INGENIERO),
                    seleccionada = rol,
                    onSeleccionar = { rol = it },
                    textoDe = { it.etiqueta }
                )
                CampoTexto(rut, { rut = it; errorRut = null }, "RUT", R.drawable.ic_etiqueta, error = errorRut)
                CampoTexto(nombre, { nombre = it; errorNombre = null }, "Nombre completo", R.drawable.ic_persona, error = errorNombre)
                CampoTexto(correo, { correo = it; errorCorreo = null }, "Correo electrónico", R.drawable.ic_correo, error = errorCorreo, tipoTeclado = KeyboardType.Email)
                CampoTexto(telefono, { telefono = it; errorTelefono = null }, "Teléfono (opcional)", R.drawable.ic_lista, error = errorTelefono, tipoTeclado = KeyboardType.Phone)
                CampoTexto(clave, { clave = it; errorClave = null }, "Contraseña inicial", R.drawable.ic_candado, error = errorClave, tipoTeclado = KeyboardType.Password, esClave = true)
                errorGeneral?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
                mensaje?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary) }
                BotonPrincipal(texto = "Registrar", icono = R.drawable.ic_agregar, onClick = { registrar() }, modifier = Modifier.fillMaxWidth())
            }
            TarjetaSeccion(titulo = "Personal registrado (${personal.size})") {
                if (personal.isEmpty()) Text("Aún no hay personal cargado.", style = MaterialTheme.typography.bodyMedium)
                personal.sortedWith(compareBy<Usuario>({ it.rol }, { it.nombre })).forEach { u ->
                    Column {
                        Text(u.nombre, style = MaterialTheme.typography.titleSmall)
                        Text("${u.rol.etiqueta} · ${u.correo}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
