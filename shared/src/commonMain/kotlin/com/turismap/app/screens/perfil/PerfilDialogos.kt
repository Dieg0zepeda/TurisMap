package com.turismap.app.screens.perfil

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.turismap.app.theme.TerracotaTextoAdaptable
import org.jetbrains.compose.resources.stringResource
import turismap.shared.generated.resources.Res
import turismap.shared.generated.resources.auth_cd_mostrar_contrasena
import turismap.shared.generated.resources.auth_cd_ocultar_contrasena
import turismap.shared.generated.resources.btn_cancelar
import turismap.shared.generated.resources.btn_guardar
import turismap.shared.generated.resources.perfil_editar_error_nombre_corto
import turismap.shared.generated.resources.perfil_editar_guardando
import turismap.shared.generated.resources.perfil_editar_nombre_label
import turismap.shared.generated.resources.perfil_editar_titulo
import turismap.shared.generated.resources.perfil_eliminar_confirmar
import turismap.shared.generated.resources.perfil_eliminar_contrasena_label
import turismap.shared.generated.resources.perfil_eliminar_descripcion
import turismap.shared.generated.resources.perfil_eliminar_instruccion_contrasena
import turismap.shared.generated.resources.perfil_eliminar_instruccion_google
import turismap.shared.generated.resources.perfil_eliminar_procesando
import turismap.shared.generated.resources.perfil_eliminar_titulo
import turismap.shared.generated.resources.perfil_privacidad_enviando
import turismap.shared.generated.resources.perfil_restablecer_dialogo_confirmar
import turismap.shared.generated.resources.perfil_restablecer_dialogo_mensaje_correo
import turismap.shared.generated.resources.perfil_restablecer_dialogo_mensaje_general
import turismap.shared.generated.resources.perfil_restablecer_dialogo_titulo

@Composable
internal fun DialogoEditarPerfil(
    nombreInicial: String,
    guardandoPerfil: Boolean,
    paleta: PerfilPaleta,
    onGuardarClick: (nombre: String) -> Unit,
    onDismiss: () -> Unit
) {
    var tempNombre by remember(nombreInicial) { mutableStateOf(nombreInicial.take(120)) }
    val nombreInvalido = tempNombre.trim().length < 2

    AlertDialog(
        onDismissRequest = { if (!guardandoPerfil) onDismiss() },
        containerColor = paleta.fondoTarjeta,
        title = { Text(stringResource(Res.string.perfil_editar_titulo), fontWeight = FontWeight.Bold, color = paleta.colorTextoPrincipal) },
        text = {
            Column {
                OutlinedTextField(
                    value = tempNombre,
                    onValueChange = { if (it.length <= 120) tempNombre = it },
                    label = { Text(stringResource(Res.string.perfil_editar_nombre_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !guardandoPerfil,
                    singleLine = true,
                    isError = nombreInvalido,
                    supportingText = {
                        if (nombreInvalido) {
                            Text(
                                stringResource(Res.string.perfil_editar_error_nombre_corto),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    textStyle = LocalTextStyle.current.copy(color = paleta.colorTextoPrincipal)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onGuardarClick(tempNombre) },
                enabled = !nombreInvalido && !guardandoPerfil,
                colors = ButtonDefaults.buttonColors(containerColor = paleta.verdeEsmeralda)
            ) {
                Text(
                    stringResource(
                        if (guardandoPerfil) Res.string.perfil_editar_guardando else Res.string.btn_guardar
                    ),
                    color = Color.White
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !guardandoPerfil
            ) {
                Text(stringResource(Res.string.btn_cancelar), color = TerracotaTextoAdaptable)
            }
        }
    )
}

@Composable
internal fun DialogoEliminarCuenta(
    requiereContrasena: Boolean,
    eliminandoCuenta: Boolean,
    errorEliminacion: String?,
    paleta: PerfilPaleta,
    onConfirmarClick: (contrasenaActual: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var contrasenaActual by remember { mutableStateOf("") }
    var contrasenaVisible by remember { mutableStateOf(false) }
    val puedeConfirmar = !eliminandoCuenta && (!requiereContrasena || contrasenaActual.isNotBlank())

    AlertDialog(
        onDismissRequest = { if (!eliminandoCuenta) onDismiss() },
        containerColor = paleta.fondoTarjeta,
        title = {
            Text(
                text = stringResource(Res.string.perfil_eliminar_titulo),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(Res.string.perfil_eliminar_descripcion),
                    fontSize = 14.sp,
                    color = paleta.colorTextoPrincipal,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(
                        if (requiereContrasena) {
                            Res.string.perfil_eliminar_instruccion_contrasena
                        } else {
                            Res.string.perfil_eliminar_instruccion_google
                        }
                    ),
                    fontSize = 13.sp,
                    color = paleta.colorTextoSecundario,
                    lineHeight = 18.sp
                )
                if (requiereContrasena) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = contrasenaActual,
                        onValueChange = { contrasenaActual = it },
                        label = { Text(stringResource(Res.string.perfil_eliminar_contrasena_label)) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !eliminandoCuenta,
                        singleLine = true,
                        isError = errorEliminacion != null,
                        visualTransformation = if (contrasenaVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { contrasenaVisible = !contrasenaVisible }) {
                                Icon(
                                    imageVector = if (contrasenaVisible) {
                                        Icons.Filled.Visibility
                                    } else {
                                        Icons.Filled.VisibilityOff
                                    },
                                    contentDescription = stringResource(
                                        if (contrasenaVisible) {
                                            Res.string.auth_cd_ocultar_contrasena
                                        } else {
                                            Res.string.auth_cd_mostrar_contrasena
                                        }
                                    )
                                )
                            }
                        },
                        textStyle = LocalTextStyle.current.copy(color = paleta.colorTextoPrincipal)
                    )
                }
                if (!errorEliminacion.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = errorEliminacion,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.error,
                        lineHeight = 18.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmarClick(if (requiereContrasena) contrasenaActual else null) },
                enabled = puedeConfirmar,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                if (eliminandoCuenta) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onError
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(Res.string.perfil_eliminar_procesando))
                } else {
                    Text(stringResource(Res.string.perfil_eliminar_confirmar))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !eliminandoCuenta,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(Res.string.btn_cancelar), color = paleta.colorTextoPrincipal)
            }
        }
    )
}

@Composable
internal fun DialogoConfirmarRestablecerContrasena(
    correoUsuario: String?,
    enviando: Boolean,
    paleta: PerfilPaleta,
    onConfirmarClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val correoLimpio = correoUsuario?.trim()?.takeIf(String::isNotEmpty)
    val mensaje = if (correoLimpio != null) {
        stringResource(Res.string.perfil_restablecer_dialogo_mensaje_correo, correoLimpio)
    } else {
        stringResource(Res.string.perfil_restablecer_dialogo_mensaje_general)
    }

    AlertDialog(
        onDismissRequest = { if (!enviando) onDismiss() },
        containerColor = paleta.fondoTarjeta,
        title = {
            Text(
                text = stringResource(Res.string.perfil_restablecer_dialogo_titulo),
                fontWeight = FontWeight.Bold,
                color = paleta.colorTextoPrincipal
            )
        },
        text = {
            Text(
                text = mensaje,
                fontSize = 14.sp,
                color = paleta.colorTextoPrincipal,
                lineHeight = 20.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmarClick,
                enabled = !enviando,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                if (enviando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(Res.string.perfil_privacidad_enviando))
                } else {
                    Text(stringResource(Res.string.perfil_restablecer_dialogo_confirmar))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !enviando,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(Res.string.btn_cancelar), color = paleta.colorTextoPrincipal)
            }
        }
    )
}
