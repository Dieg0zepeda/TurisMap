package com.turismap.app.components

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.turismap.app.theme.FondoBlancoAdaptable
import com.turismap.app.theme.GrisBorde
import com.turismap.app.theme.GrisTextoSecundario
import com.turismap.app.theme.TextoPrincipalOscuro
import com.turismap.app.theme.VerdeBosqueMarca
import com.turismap.app.theme.VerdeTextoAdaptable
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import turismap.shared.generated.resources.Res
import turismap.shared.generated.resources.btn_cerrar
import turismap.shared.generated.resources.legal_btn_entendido
import turismap.shared.generated.resources.legal_politica_privacidad
import turismap.shared.generated.resources.legal_privacidad_1_cuerpo
import turismap.shared.generated.resources.legal_privacidad_1_titulo
import turismap.shared.generated.resources.legal_privacidad_2_cuerpo
import turismap.shared.generated.resources.legal_privacidad_2_titulo
import turismap.shared.generated.resources.legal_privacidad_3_cuerpo
import turismap.shared.generated.resources.legal_privacidad_3_titulo
import turismap.shared.generated.resources.legal_privacidad_4_cuerpo
import turismap.shared.generated.resources.legal_privacidad_4_titulo
import turismap.shared.generated.resources.legal_privacidad_5_cuerpo
import turismap.shared.generated.resources.legal_privacidad_5_titulo
import turismap.shared.generated.resources.legal_terminos_1_cuerpo
import turismap.shared.generated.resources.legal_terminos_1_titulo
import turismap.shared.generated.resources.legal_terminos_2_cuerpo
import turismap.shared.generated.resources.legal_terminos_2_titulo
import turismap.shared.generated.resources.legal_terminos_3_cuerpo
import turismap.shared.generated.resources.legal_terminos_3_titulo
import turismap.shared.generated.resources.legal_terminos_4_cuerpo
import turismap.shared.generated.resources.legal_terminos_4_titulo
import turismap.shared.generated.resources.legal_terminos_5_cuerpo
import turismap.shared.generated.resources.legal_terminos_5_titulo
import turismap.shared.generated.resources.legal_terminos_condiciones
import turismap.shared.generated.resources.legal_ultima_actualizacion

enum class TipoDocumentoLegal {
    POLITICA_PRIVACIDAD,
    TERMINOS_CONDICIONES
}

private data class SeccionLegalRes(
    val tituloRes: StringResource,
    val cuerpoRes: StringResource
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentoLegalSheet(
    tipo: TipoDocumentoLegal,
    onDismiss: () -> Unit
) {
    key(tipo) {
        val esModoOscuro = isSystemInDarkTheme()
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val scrollState = rememberScrollState()
        val coroutineScope = rememberCoroutineScope()
        val colorBotonAccion = if (esModoOscuro) Color(0xFF2E7D57) else VerdeBosqueMarca

        val cerrarConAnimacion: () -> Unit = {
            coroutineScope.launch {
                sheetState.hide()
            }.invokeOnCompletion {
                if (!sheetState.isVisible) {
                    onDismiss()
                }
            }
        }

        val esPrivacidad = tipo == TipoDocumentoLegal.POLITICA_PRIVACIDAD
        val iconoCabecera = if (esPrivacidad) Icons.Default.PrivacyTip else Icons.Default.Description
        val tituloCabeceraRes = if (esPrivacidad) {
            Res.string.legal_politica_privacidad
        } else {
            Res.string.legal_terminos_condiciones
        }

        val secciones = remember(tipo) {
            if (esPrivacidad) {
                listOf(
                    SeccionLegalRes(Res.string.legal_privacidad_1_titulo, Res.string.legal_privacidad_1_cuerpo),
                    SeccionLegalRes(Res.string.legal_privacidad_2_titulo, Res.string.legal_privacidad_2_cuerpo),
                    SeccionLegalRes(Res.string.legal_privacidad_3_titulo, Res.string.legal_privacidad_3_cuerpo),
                    SeccionLegalRes(Res.string.legal_privacidad_4_titulo, Res.string.legal_privacidad_4_cuerpo),
                    SeccionLegalRes(Res.string.legal_privacidad_5_titulo, Res.string.legal_privacidad_5_cuerpo)
                )
            } else {
                listOf(
                    SeccionLegalRes(Res.string.legal_terminos_1_titulo, Res.string.legal_terminos_1_cuerpo),
                    SeccionLegalRes(Res.string.legal_terminos_2_titulo, Res.string.legal_terminos_2_cuerpo),
                    SeccionLegalRes(Res.string.legal_terminos_3_titulo, Res.string.legal_terminos_3_cuerpo),
                    SeccionLegalRes(Res.string.legal_terminos_4_titulo, Res.string.legal_terminos_4_cuerpo),
                    SeccionLegalRes(Res.string.legal_terminos_5_titulo, Res.string.legal_terminos_5_cuerpo)
                )
            }
        }

        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            containerColor = FondoBlancoAdaptable,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            dragHandle = { BottomSheetDefaults.DragHandle(color = GrisBorde) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(VerdeTextoAdaptable.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = iconoCabecera,
                                contentDescription = null,
                                tint = VerdeTextoAdaptable,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(tituloCabeceraRes),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextoPrincipalOscuro,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(Res.string.legal_ultima_actualizacion),
                                fontSize = 12.sp,
                                color = GrisTextoSecundario,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(onClick = cerrarConAnimacion) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(Res.string.btn_cerrar),
                            tint = GrisTextoSecundario
                        )
                    }
                }

                HorizontalDivider(color = GrisBorde, thickness = 1.dp)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(scrollState)
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    secciones.forEach { seccion ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(seccion.tituloRes),
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextoPrincipalOscuro,
                                lineHeight = 20.sp
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = stringResource(seccion.cuerpoRes),
                                fontSize = 13.5.sp,
                                color = TextoPrincipalOscuro.copy(alpha = 0.86f),
                                lineHeight = 20.sp
                            )
                        }
                    }
                }

                HorizontalDivider(color = GrisBorde, thickness = 1.dp)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = cerrarConAnimacion,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colorBotonAccion,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = stringResource(Res.string.legal_btn_entendido),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
