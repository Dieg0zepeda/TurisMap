package com.turismap.app.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.turismap.app.data.models.formatearBadgeNotificaciones
import com.turismap.app.theme.GrisBorde
import com.turismap.app.theme.ObsidianaFondo
import com.turismap.app.theme.SuperficieContenedorAdaptable
import com.turismap.app.theme.TerracotaAcentoBoton
import com.turismap.app.theme.VerdeTextoAdaptable
import org.jetbrains.compose.resources.stringResource
import turismap.shared.generated.resources.Res
import turismap.shared.generated.resources.notificaciones_cd_abrir
import turismap.shared.generated.resources.notificaciones_cd_abrir_con_pendientes

enum class VarianteBotonNotificaciones {
    ESTANDAR,
    SOBRE_IMAGEN
}

@Composable
fun BotonNotificaciones(
    cantidadNoLeidas: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variante: VarianteBotonNotificaciones = VarianteBotonNotificaciones.ESTANDAR
) {
    val textoBadge = formatearBadgeNotificaciones(cantidadNoLeidas)
    val descripcion = if (cantidadNoLeidas > 0) {
        stringResource(Res.string.notificaciones_cd_abrir_con_pendientes, cantidadNoLeidas)
    } else {
        stringResource(Res.string.notificaciones_cd_abrir)
    }

    val esSobreImagen = variante == VarianteBotonNotificaciones.SOBRE_IMAGEN
    val colorFondo = if (esSobreImagen) ObsidianaFondo.copy(alpha = 0.52f) else SuperficieContenedorAdaptable
    val borde = if (esSobreImagen) null else BorderStroke(1.dp, GrisBorde)
    val colorIcono = if (esSobreImagen) Color.White else VerdeTextoAdaptable
    val tamanoBoton = if (esSobreImagen) 36.dp else 42.dp
    val tamanoIcono = if (esSobreImagen) 20.dp else 22.dp
    val offsetBadgeX = if (esSobreImagen) (-2).dp else (-3).dp
    val offsetBadgeY = 2.dp
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        BadgedBox(
            badge = {
                if (textoBadge != null) {
                    Badge(
                        modifier = Modifier.offset(x = offsetBadgeX, y = offsetBadgeY),
                        containerColor = TerracotaAcentoBoton,
                        contentColor = Color.White
                    ) {
                        Text(
                            text = textoBadge,
                            fontSize = 10.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        ) {
            Surface(
                modifier = Modifier.size(tamanoBoton),
                shape = CircleShape,
                color = colorFondo,
                border = borde
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .indication(
                            interactionSource = interactionSource,
                            indication = ripple()
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (cantidadNoLeidas > 0) {
                            Icons.Filled.Notifications
                        } else {
                            Icons.Outlined.Notifications
                        },
                        contentDescription = descripcion,
                        tint = colorIcono,
                        modifier = Modifier.size(tamanoIcono)
                    )
                }
            }
        }
    }
}
