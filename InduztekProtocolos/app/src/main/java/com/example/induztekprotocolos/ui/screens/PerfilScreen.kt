package com.example.induztekprotocolos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import com.example.induztekprotocolos.R
import com.example.induztekprotocolos.domain.Validaciones
import com.example.induztekprotocolos.model.Res
import com.example.induztekprotocolos.model.Usuario
import com.example.induztekprotocolos.ui.components.BarraSuperior
import com.example.induztekprotocolos.ui.components.BotonPrincipal
import com.example.induztekprotocolos.ui.components.BotonSecundario
import com.example.induztekprotocolos.ui.components.CampoTexto
import com.example.induztekprotocolos.ui.components.FilaDato
import com.example.induztekprotocolos.ui.components.TarjetaSeccion
import com.example.induztekprotocolos.ui.theme.Dimens

@Composable
fun PerfilScreen(
    usuario: Usuario,
    onGuardar: (nombre: String, correo: String, telefono: String, alTerminar: (Res<Usuario>) -> Unit) -> Unit,
    onCambiarClave: (actual: String, nueva: String, repetida: String, alTerminar: (Res<Unit>) -> Unit) -> Unit,
    onCerrarSesion: () -> Unit
) {
    var nombre by remember(usuario) { mutableStateOf(usuario.nombre) }
    var correo by remember(usuario) { mutableStateOf(usuario.correo) }
    var telefono by remember(usuario) { mutableStateOf(usuario.telefono) }
    var errorNombre by remember { mutableStateOf<String?>(null) }
    var errorCorreo by remember { mutableStateOf<String?>(null) }
    var errorTelefono by remember { mutableStateOf<String?>(null) }
    var mensajePerfil by remember { mutableStateOf<String?>(null) }
    var errorPerfil by remember { mutableStateOf<String?>(null) }

    var actual by remember { mutableStateOf("") }
    var nueva by remember { mutableStateOf("") }
    var repetida by remember { mutableStateOf("") }
    var errorActual by remember { mutableStateOf<String?>(null) }
    var errorNueva by remember { mutableStateOf<String?>(null) }
    var errorRepetida by remember { mutableStateOf<String?>(null) }
    var mensajeClave by remember { mutableStateOf<String?>(null) }
    var errorClave by remember { mutableStateOf<String?>(null) }

    var confirmarSalida by remember { mutableStateOf(false) }

    fun guardarPerfil() {
        errorNombre = Validaciones.nombre(nombre)
        errorCorreo = Validaciones.correo(correo)
        errorTelefono = Validaciones.telefono(telefono)
        mensajePerfil = null
        errorPerfil = null
        if (errorNombre != null || errorCorreo != null || errorTelefono != null) return
        onGuardar(nombre, correo, telefono) { r ->
            if (r.ok) mensajePerfil = "Perfil actualizado" else errorPerfil = r.error
        }
    }

    fun guardarClave() {
        errorActual = Validaciones.clave(actual)
        errorNueva = Validaciones.claveNueva(nueva)
        errorRepetida = Validaciones.repetirClave(nueva, repetida)
        mensajeClave = null
        errorClave = null
        if (errorActual != null || errorNueva != null || errorRepetida != null) return
        onCambiarClave(actual, nueva, repetida) { r ->
            if (r.ok) {
                mensajeClave = "Contraseña actualizada"
                actual = ""
                nueva = ""
                repetida = ""
            } else {
                errorClave = r.error
            }
        }
    }

    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            title = { Text("Cerrar sesión") },
            text = { Text("¿Quieres salir de la cuenta de ${usuario.nombre}?") },
            confirmButton = { TextButton(onClick = { confirmarSalida = false; onCerrarSesion() }) { Text("Salir") } },
            dismissButton = { TextButton(onClick = { confirmarSalida = false }) { Text("Cancelar") } }
        )
    }

    Scaffold(
        topBar = { BarraSuperior(titulo = "Mi perfil") },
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
            TarjetaSeccion(titulo = "Mis datos") {
                FilaDato("Rol", usuario.rol.etiqueta)
                FilaDato("RUT", usuario.rut)
                FilaDato("Correo", usuario.correo)
                FilaDato("Teléfono", usuario.telefono.ifBlank { "—" })
            }
            TarjetaSeccion(titulo = "Editar perfil") {
                CampoTexto(nombre, { nombre = it; errorNombre = null; mensajePerfil = null }, "Nombre", R.drawable.ic_persona, error = errorNombre)
                CampoTexto(correo, { correo = it; errorCorreo = null; mensajePerfil = null }, "Correo electrónico", R.drawable.ic_correo, error = errorCorreo, tipoTeclado = KeyboardType.Email)
                CampoTexto(telefono, { telefono = it; errorTelefono = null; mensajePerfil = null }, "Teléfono", R.drawable.ic_lista, error = errorTelefono, tipoTeclado = KeyboardType.Phone)
                errorPerfil?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
                mensajePerfil?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary) }
                BotonPrincipal(texto = "Guardar cambios", icono = R.drawable.ic_check, onClick = { guardarPerfil() }, modifier = Modifier.fillMaxWidth())
            }
            TarjetaSeccion(titulo = "Cambiar contraseña") {
                CampoTexto(actual, { actual = it; errorActual = null; mensajeClave = null }, "Contraseña actual", R.drawable.ic_candado, error = errorActual, tipoTeclado = KeyboardType.Password, esClave = true)
                CampoTexto(nueva, { nueva = it; errorNueva = null; mensajeClave = null }, "Nueva contraseña", R.drawable.ic_candado, error = errorNueva, tipoTeclado = KeyboardType.Password, esClave = true)
                CampoTexto(repetida, { repetida = it; errorRepetida = null; mensajeClave = null }, "Repite la nueva contraseña", R.drawable.ic_candado, error = errorRepetida, tipoTeclado = KeyboardType.Password, esClave = true)
                errorClave?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
                mensajeClave?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary) }
                BotonPrincipal(texto = "Cambiar contraseña", icono = R.drawable.ic_candado, onClick = { guardarClave() }, modifier = Modifier.fillMaxWidth())
            }
            BotonSecundario(texto = "Cerrar sesión", onClick = { confirmarSalida = true }, modifier = Modifier.fillMaxWidth())
        }
    }
}
