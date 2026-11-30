package com.turismap.app.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.turismap.app.components.RemoteImage
import com.turismap.app.components.rememberCompartirTexto
import com.turismap.app.data.climaLocalizado
import com.turismap.app.data.historiaLocalizada
import com.turismap.app.data.mejorTemporadaDescLocalizada
import com.turismap.app.data.mejorTemporadaTituloLocalizado
import com.turismap.app.data.models.Atractivo
import com.turismap.app.data.models.Lugar
import com.turismap.app.data.repository.Comercio
import com.turismap.app.data.repository.ComercioRepository
import com.turismap.app.data.subtituloLocalizado
import com.turismap.app.screens.mapa.normalizarTextoMapa
import com.turismap.app.theme.*
import kotlinx.coroutines.CancellationException
import org.jetbrains.compose.resources.stringResource
import turismap.shared.generated.resources.Res
import turismap.shared.generated.resources.detalle_lugar_atractivos_destacados
import turismap.shared.generated.resources.detalle_lugar_atractivos_titulo
import turismap.shared.generated.resources.detalle_lugar_cd_atras
import turismap.shared.generated.resources.detalle_lugar_cd_compartir
import turismap.shared.generated.resources.detalle_lugar_cd_fondo
import turismap.shared.generated.resources.detalle_lugar_cd_guardar_favorito
import turismap.shared.generated.resources.detalle_lugar_cd_quitar_favorito
import turismap.shared.generated.resources.detalle_lugar_compartir_texto
import turismap.shared.generated.resources.detalle_lugar_historia_titulo

@Composable
fun DetalleLugarScreen(
    lugar: Lugar,
    onBackClick: () -> Unit = {},
    favoritoGuardado: Boolean = false,
    favoritoCargando: Boolean = false,
    onToggleFavorito: () -> Unit = {},
    onIrAGuia: () -> Unit = {},
    onVerAtractivoEnMapa: (Atractivo) -> Unit = {}
) {
    // 1. Carga reactiva protegida contra nulos desde Firestore
    var comerciosDelLugar by remember(lugar.id) { mutableStateOf<List<Comercio>>(emptyList()) }
    var cargandoComercios by remember(lugar.id) { mutableStateOf(true) }
    val compartirTexto = rememberCompartirTexto()
    val textoCompartirBase = stringResource(Res.string.detalle_lugar_compartir_texto, lugar.nombre)
    val subtituloTexto = lugar.subtituloLocalizado()
    val climaTexto = lugar.climaLocalizado()
    val historiaTexto = lugar.historiaLocalizada()
    val mejorTemporadaTituloTexto = lugar.mejorTemporadaTituloLocalizado()
    val mejorTemporadaDescTexto = lugar.mejorTemporadaDescLocalizada()

    LaunchedEffect(lugar.id, lugar.nombre) {
        cargandoComercios = true
        try {
            val candidatos = ComercioRepository.obtenerPublicadosPorLugar(
                lugarId = lugar.id,
                nombreLugar = lugar.nombre
            )
            val idNorm = normalizarTextoMapa(lugar.id)
            val nombreNorm = normalizarTextoMapa(lugar.nombre)

            comerciosDelLugar = candidatos.filter { comercio ->
                val refsComercio = listOf(comercio.lugarId, comercio.municipio)
                    .map(::normalizarTextoMapa)
                    .filter(String::isNotEmpty)
                refsComercio.any { ref ->
                    (idNorm.isNotEmpty() && (ref == idNorm || ref.contains(idNorm) || idNorm.contains(ref))) ||
                        (nombreNorm.isNotEmpty() && (ref == nombreNorm || ref.contains(nombreNorm) || nombreNorm.contains(ref)))
                }
            }
        } catch (cancelacion: CancellationException) {
            throw cancelacion
        } catch (_: Exception) {
            comerciosDelLugar = emptyList()
        } finally {
            cargandoComercios = false
        }
    }

    // 2. Conteo seguro normalizado (incluye tildes y ñ -> n)
    val totalComercios = comerciosDelLugar.size
    val cantCafes = comerciosDelLugar.count {
        val cat = normalizarTextoMapa(it.categoria)
        cat.contains("restaurante") || cat.contains("cafe") || cat.contains("comida") || cat.contains("gastronom")
    }
    val cantAlojamientos = comerciosDelLugar.count {
        val cat = normalizarTextoMapa(it.categoria)
        cat.contains("hotel") || cat.contains("alojamiento") || cat.contains("hostal") || cat.contains("cabana") || cat.contains("hosped")
    }
    val cantArtesanias = comerciosDelLugar.count {
        val cat = normalizarTextoMapa(it.categoria)
        cat.contains("artesania") || cat.contains("tienda") || cat.contains("souvenir")
    }
    val cantExperiencias = comerciosDelLugar.count {
        val cat = normalizarTextoMapa(it.categoria)
        cat.contains("atractivo") || cat.contains("experiencia") || cat.contains("tour") || cat.contains("aventura")
    }

    val listaAtractivos = remember(lugar.atractivos) { lugar.atractivos }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GrisFondo)
            .verticalScroll(rememberScrollState())
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().height(300.dp).background(GrisBorde)
        ) {
            val urlImagen = lugar.imagenPortadaUrl.ifEmpty {
                listaAtractivos.firstOrNull { it.imagenUrl.isNotEmpty() }?.imagenUrl.orEmpty()
            }
            if (urlImagen.isNotEmpty()) {
                RemoteImage(
                    url = urlImagen,
                    contentDescription = stringResource(Res.string.detalle_lugar_cd_fondo, lugar.nombre),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 36.dp, start = 12.dp, end = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Surface(
                        shape = CircleShape,
                        color = FondoBlancoAdaptable.copy(alpha = 0.9f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = stringResource(Res.string.detalle_lugar_cd_atras),
                            modifier = Modifier.padding(8.dp),
                            tint = TextoPrincipalOscuro
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = {
                            val textoCompleto = listOf(
                                textoCompartirBase,
                                subtituloTexto.trim()
                            ).filter(String::isNotBlank).joinToString(" — ")
                            compartirTexto(textoCompleto, lugar.nombre)
                        }
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = FondoBlancoAdaptable.copy(alpha = 0.9f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = stringResource(Res.string.detalle_lugar_cd_compartir),
                                modifier = Modifier.padding(10.dp),
                                tint = TextoPrincipalOscuro
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleFavorito,
                        enabled = !favoritoCargando
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = FondoBlancoAdaptable.copy(alpha = 0.9f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                if (favoritoGuardado) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = stringResource(
                                    if (favoritoGuardado) {
                                        Res.string.detalle_lugar_cd_quitar_favorito
                                    } else {
                                        Res.string.detalle_lugar_cd_guardar_favorito
                                    }
                                ),
                                modifier = Modifier.padding(10.dp),
                                tint = if (favoritoGuardado) TerracotaAcento else TextoPrincipalOscuro
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = FondoBlancoAdaptable.copy(alpha = 0.9f),
                modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)
                    .widthIn(max = 300.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 15.dp, vertical = 6.dp)) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = VerdeTextoAdaptable, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(9.dp))
                    Text(
                        text = lugar.ubicacionCorta,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = VerdeTextoAdaptable
                    )
                }
            }
        }

        Column(modifier = Modifier.offset(y = (-20).dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = FondoBlancoAdaptable,
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = GrisTextoSecundario, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = lugar.ubicacionLarga,
                            fontSize = 12.sp,
                            color = GrisTextoSecundario,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = lugar.nombre, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = TextoPrincipalOscuro)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = subtituloTexto, fontSize = 14.sp, color = GrisTextoSecundario)

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = null, tint = GrisTextoSecundario, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = lugar.elevacion, fontSize = 12.sp, color = TextoPrincipalOscuro, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = GrisTextoSecundario, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = climaTexto, fontSize = 12.sp, color = TextoPrincipalOscuro, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = TerracotaAcento, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            val resenaTexto = if (lugar.cantidadResenas > 0) "${lugar.calificacion} (${lugar.cantidadResenas})" else "${lugar.calificacion}"
                            Text(text = resenaTexto, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))
                    Text(
                        text = stringResource(Res.string.detalle_lugar_historia_titulo),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextoPrincipalOscuro
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = historiaTexto, fontSize = 14.sp, lineHeight = 22.sp, color = GrisTextoSecundario)
                    Spacer(modifier = Modifier.height(20.dp))

                    Surface(shape = RoundedCornerShape(12.dp), color = VerdeTextoAdaptable.copy(alpha = 0.1f), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.DateRange, contentDescription = null, tint = VerdeTextoAdaptable)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = mejorTemporadaTituloTexto, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = VerdeTextoAdaptable)
                                Text(text = mejorTemporadaDescTexto, fontSize = 13.sp, color = TextoPrincipalOscuro)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(Res.string.detalle_lugar_atractivos_titulo),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextoPrincipalOscuro,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(Res.string.detalle_lugar_atractivos_destacados, listaAtractivos.size),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = VerdeTextoAdaptable
                        )
                    }
                }
            }

            // Carrusel de Atractivos
            LazyRow(
                contentPadding = PaddingValues(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.offset(y = (-20).dp)
            ) {
                itemsIndexed(
                    items = listaAtractivos,
                    key = { index, atractivo ->
                        val base = atractivo.id.trim().ifEmpty { atractivo.titulo.trim() }
                        if (base.isNotEmpty()) "${base}_$index" else "atractivo_$index"
                    }
                ) { _, atractivo ->
                    AtractivoCardBase(
                        atractivo = atractivo,
                        onVerEnMapa = { onVerAtractivoEnMapa(atractivo) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Directorio 100% conectado a Firebase Firestore
            TarjetaDirectorioLocalLugar(
                nombreLugar = lugar.nombre,
                cargandoComercios = cargandoComercios,
                totalComercios = totalComercios,
                cantCafes = cantCafes,
                cantAlojamientos = cantAlojamientos,
                cantArtesanias = cantArtesanias,
                cantExperiencias = cantExperiencias,
                onIrAGuia = onIrAGuia
            )
            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}
