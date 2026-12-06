package com.example.induztekprotocolos.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import com.example.induztekprotocolos.R
import com.example.induztekprotocolos.navigation.Seccion

@DrawableRes
private fun iconoDe(seccion: Seccion): Int = when (seccion) {
    Seccion.INICIO -> R.drawable.ic_inicio
    Seccion.VISITAS -> R.drawable.ic_ubicacion
    Seccion.REVISION -> R.drawable.ic_check
    Seccion.INSTRUMENTOS -> R.drawable.ic_instrumento
    Seccion.PERSONAL -> R.drawable.ic_grupo
    Seccion.MIS_EQUIPOS -> R.drawable.ic_historial
    Seccion.PERFIL -> R.drawable.ic_persona
}

@Composable
fun BarraInferior(
    secciones: List<Seccion>,
    seleccionada: Seccion?,
    pendientesRevision: Int,
    onSeleccionar: (Seccion) -> Unit
) {
    NavigationBar {
        secciones.forEach { seccion ->
            NavigationBarItem(
                selected = seccion == seleccionada,
                onClick = { onSeleccionar(seccion) },
                icon = {
                    if (seccion == Seccion.REVISION && pendientesRevision > 0) {
                        BadgedBox(badge = { Badge { Text(pendientesRevision.toString()) } }) {
                            Icon(painter = painterResource(iconoDe(seccion)), contentDescription = seccion.etiqueta)
                        }
                    } else {
                        Icon(painter = painterResource(iconoDe(seccion)), contentDescription = seccion.etiqueta)
                    }
                },
                label = { Text(seccion.etiqueta) }
            )
        }
    }
}
