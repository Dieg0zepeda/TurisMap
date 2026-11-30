package com.turismap.app.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.turismap.app.components.RemoteImage
import com.turismap.app.data.accionLocalizada
import com.turismap.app.data.descripcionLocalizada
import com.turismap.app.data.etiquetaLocalizada
import com.turismap.app.data.models.Atractivo
import com.turismap.app.data.tituloLocalizado
import com.turismap.app.theme.FondoBlancoAdaptable
import com.turismap.app.theme.GrisBorde
import com.turismap.app.theme.GrisTextoSecundario
import com.turismap.app.theme.TerracotaAcentoBoton
import com.turismap.app.theme.TerracotaTextoAdaptable
import com.turismap.app.theme.TextoPrincipalOscuro
import com.turismap.app.theme.VerdePrimario
import org.jetbrains.compose.resources.stringResource
import turismap.shared.generated.resources.Res
import turismap.shared.generated.resources.detalle_lugar_btn_explorar_guia
import turismap.shared.generated.resources.detalle_lugar_btn_ver_guia
import turismap.shared.generated.resources.detalle_lugar_directorio_alojamientos
import turismap.shared.generated.resources.detalle_lugar_directorio_artesanias
import turismap.shared.generated.resources.detalle_lugar_directorio_badge
import turismap.shared.generated.resources.detalle_lugar_directorio_cafeterias
import turismap.shared.generated.resources.detalle_lugar_directorio_cargando
import turismap.shared.generated.resources.detalle_lugar_directorio_desc_con_comercios
import turismap.shared.generated.resources.detalle_lugar_directorio_desc_sin_comercios
import turismap.shared.generated.resources.detalle_lugar_directorio_guias
import turismap.shared.generated.resources.detalle_lugar_directorio_titulo

@Composable
internal fun TarjetaDirectorioLocalLugar(
    nombreLugar: String,
    cargandoComercios: Boolean,
    totalComercios: Int,
    cantCafes: Int,
    cantAlojamientos: Int,
    cantArtesanias: Int,
    cantExperiencias: Int,
    onIrAGuia: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = VerdePrimario)
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text(
                text = stringResource(Res.string.detalle_lugar_directorio_badge),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.7f),
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(Res.string.detalle_lugar_directorio_titulo, nombreLugar),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (cargandoComercios) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(vertical = 12.dp)
                ) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(Res.string.detalle_lugar_directorio_cargando, nombreLugar),
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            } else {
                Text(
                    text = if (totalComercios > 0) {
                        stringResource(
                            Res.string.detalle_lugar_directorio_desc_con_comercios,
                            totalComercios,
                            nombreLugar
                        )
                    } else {
                        stringResource(
                            Res.string.detalle_lugar_directorio_desc_sin_comercios,
                            nombreLugar
                        )
                    },
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.8f),
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DirectorioIconoGen(
                        icono = Icons.Default.LocalCafe,
                        texto = stringResource(Res.string.detalle_lugar_directorio_cafeterias, cantCafes),
                        modifier = Modifier.weight(1f)
                    )
                    DirectorioIconoGen(
                        icono = Icons.Default.Home,
                        texto = stringResource(Res.string.detalle_lugar_directorio_alojamientos, cantAlojamientos),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DirectorioIconoGen(
                        icono = Icons.Default.Palette,
                        texto = stringResource(Res.string.detalle_lugar_directorio_artesanias, cantArtesanias),
                        modifier = Modifier.weight(1f)
                    )
                    DirectorioIconoGen(
                        icono = Icons.Default.DirectionsWalk,
                        texto = stringResource(Res.string.detalle_lugar_directorio_guias, cantExperiencias),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onIrAGuia,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TerracotaAcentoBoton),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = stringResource(
                        if (totalComercios > 0) {
                            Res.string.detalle_lugar_btn_ver_guia
                        } else {
                            Res.string.detalle_lugar_btn_explorar_guia
                        }
                    ),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
internal fun AtractivoCardBase(
    atractivo: Atractivo,
    onVerEnMapa: () -> Unit = {}
) {
    val colorEtiqueta = remember(atractivo.etiquetaColorHex) {
        val fallbackSeguro = Color(0xFF1B4934)
        val hex = atractivo.etiquetaColorHex
        if (hex == 0L) {
            fallbackSeguro
        } else {
            try {
                val hexConAlpha = if ((hex and 0xFF000000L) == 0L) hex or 0xFF000000L else hex
                val colorParseado = Color(hexConAlpha)
                if (colorParseado.luminance() <= 0.35f) colorParseado else fallbackSeguro
            } catch (_: Exception) {
                fallbackSeguro
            }
        }
    }
    val tituloTexto = atractivo.tituloLocalizado()
    val etiquetaTexto = atractivo.etiquetaLocalizada()
    val descripcionTexto = atractivo.descripcionLocalizada()
    val accionTexto = atractivo.accionLocalizada()

    Card(
        modifier = Modifier
            .width(200.dp)
            .heightIn(min = 240.dp)
            .clickable { onVerEnMapa() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = FondoBlancoAdaptable),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(110.dp).background(GrisBorde)) {
                val imagenUrl = atractivo.imagenUrl
                if (imagenUrl.isNotEmpty()) {
                    RemoteImage(
                        url = imagenUrl,
                        contentDescription = tituloTexto,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (etiquetaTexto.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.padding(10.dp).align(Alignment.TopEnd)
                    ) {
                        Text(
                            text = etiquetaTexto,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorEtiqueta,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(14.dp)) {
                Text(text = tituloTexto, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextoPrincipalOscuro)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = descripcionTexto, fontSize = 12.sp, color = GrisTextoSecundario, maxLines = 2)
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$accionTexto 🗺️",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TerracotaTextoAdaptable
                    )
                }
            }
        }
    }
}

@Composable
internal fun DirectorioIconoGen(icono: ImageVector, texto: String, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Surface(shape = RoundedCornerShape(8.dp), color = Color.White.copy(alpha = 0.15f), modifier = Modifier.size(36.dp)) {
            Icon(icono, contentDescription = null, tint = Color.White, modifier = Modifier.padding(8.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(texto, fontSize = 12.sp, color = Color.White, lineHeight = 16.sp, modifier = Modifier.weight(1f))
    }
}
