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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.example.induztekprotocolos.R
import com.example.induztekprotocolos.domain.Validaciones
import com.example.induztekprotocolos.model.Res
import com.example.induztekprotocolos.ui.components.BarraSuperior
import com.example.induztekprotocolos.ui.components.BotonPrincipal
import com.example.induztekprotocolos.ui.components.BotonSecundario
import com.example.induztekprotocolos.ui.components.CampoTexto
import com.example.induztekprotocolos.ui.components.TarjetaSeccion
import com.example.induztekprotocolos.ui.theme.Dimens

@Composable
fun RecuperarClaveScreen(
    onVolver: () -> Unit,
    onSolicitar: (correo: String, alTerminar: (Res<Unit>) -> Unit) -> Unit,
    onConfirmar: (correo: String, codigo: String, claveNueva: String, repetida: String, alTerminar: (Res<Unit>) -> Unit) -> Unit,
    onTerminado: () -> Unit
) {
    var codigoEnviado by remember { mutableStateOf(false) }
    var correo by remember { mutableStateOf("") }
    var codigo by remember { mutableStateOf("") }
    var claveNueva by remember { mutableStateOf("") }
    var repetida by remember { mutableStateOf("") }
    var errorCorreo by remember { mutableStateOf<String?>(null) }
    var errorCodigo by remember { mutableStateOf<String?>(null) }
    var errorClave by remember { mutableStateOf<String?>(null) }
    var errorRepetida by remember { mutableStateOf<String?>(null) }
    var errorGeneral by remember { mutableStateOf<String?>(null) }
    var enviando by remember { mutableStateOf(false) }

    fun enviarCodigo() {
        errorCorreo = Validaciones.correo(correo)
        errorGeneral = null
        if (errorCorreo != null) return
        enviando = true
        onSolicitar(correo) { r ->
            enviando = false
            if (r.ok) codigoEnviado = true else errorGeneral = r.error
        }
    }

    fun cambiarClave() {
        errorCodigo = Validaciones.codigo(codigo)
        errorClave = Validaciones.claveNueva(claveNueva)
        errorRepetida = Validaciones.repetirClave(claveNueva, repetida)
        errorGeneral = null
        if (errorCodigo != null || errorClave != null || errorRepetida != null) return
        enviando = true
        onConfirmar(correo, codigo, claveNueva, repetida) { r ->
            enviando = false
            if (r.ok) onTerminado() else errorGeneral = r.error
        }
    }

    Scaffold(
        topBar = { BarraSuperior(titulo = "Recuperar contraseña", onVolver = onVolver) },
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
            if (!codigoEnviado) {
                Text("Escribe el correo de tu cuenta y te enviaremos un código de 6 dígitos.", style = MaterialTheme.typography.bodyMedium)
                TarjetaSeccion(titulo = "Paso 1: tu correo") {
                    CampoTexto(
                        valor = correo,
                        onValorCambia = { correo = it; errorCorreo = null; errorGeneral = null },
                        etiqueta = "Correo electrónico",
                        icono = R.drawable.ic_correo,
                        error = errorCorreo,
                        tipoTeclado = KeyboardType.Email,
                        imeAction = ImeAction.Done,
                        onListo = { enviarCodigo() }
                    )
                    errorGeneral?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
                    BotonPrincipal(
                        texto = if (enviando) "Enviando..." else "Enviar código",
                        icono = R.drawable.ic_correo,
                        habilitado = !enviando,
                        onClick = { enviarCodigo() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Text(
                    "Si el correo está registrado, te enviamos un código de 6 dígitos. Es válido por 15 minutos.",
                    style = MaterialTheme.typography.bodyMedium
                )
                TarjetaSeccion(titulo = "Paso 2: código y nueva contraseña") {
                    CampoTexto(
                        valor = codigo,
                        onValorCambia = { codigo = it.filter(Char::isDigit).take(6); errorCodigo = null; errorGeneral = null },
                        etiqueta = "Código de 6 dígitos",
                        icono = R.drawable.ic_etiqueta,
                        error = errorCodigo,
                        tipoTeclado = KeyboardType.NumberPassword
                    )
                    CampoTexto(
                        valor = claveNueva,
                        onValorCambia = { claveNueva = it; errorClave = null; errorGeneral = null },
                        etiqueta = "Nueva contraseña",
                        icono = R.drawable.ic_candado,
                        error = errorClave,
                        tipoTeclado = KeyboardType.Password,
                        esClave = true
                    )
                    CampoTexto(
                        valor = repetida,
                        onValorCambia = { repetida = it; errorRepetida = null; errorGeneral = null },
                        etiqueta = "Repite la nueva contraseña",
                        icono = R.drawable.ic_candado,
                        error = errorRepetida,
                        tipoTeclado = KeyboardType.Password,
                        esClave = true,
                        imeAction = ImeAction.Done,
                        onListo = { cambiarClave() }
                    )
                    errorGeneral?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
                    BotonPrincipal(
                        texto = if (enviando) "Procesando..." else "Cambiar contraseña",
                        icono = R.drawable.ic_check,
                        habilitado = !enviando,
                        onClick = { cambiarClave() },
                        modifier = Modifier.fillMaxWidth()
                    )
                    BotonSecundario(
                        texto = "Reenviar código",
                        onClick = { enviarCodigo() },
                        modifier = Modifier.fillMaxWidth()
                    )
                    BotonSecundario(
                        texto = "Usar otro correo",
                        onClick = { codigoEnviado = false; codigo = ""; errorGeneral = null },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
