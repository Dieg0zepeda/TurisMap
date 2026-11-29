package com.turismap.app

import android.Manifest
import android.app.Activity
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMapOptions
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MapColorScheme
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MapsComposeExperimentalApi
import com.google.maps.android.compose.clustering.Clustering
import com.google.maps.android.compose.rememberCameraPositionState
import com.turismap.app.screens.mapa.MarcadorMapa
import com.turismap.app.theme.GrisFondo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import turismap.shared.generated.resources.Res
import turismap.shared.generated.resources.mapa_cd_mi_ubicacion
import turismap.shared.generated.resources.mapa_marcador_tu_ubicacion

@Volatile
private var permisoUbicacionSolicitadoEnSesion: Boolean = false

@Volatile
private var verificacionGpsAutomaticaEnSesion: Boolean = false

@Composable
@OptIn(MapsComposeExperimentalApi::class)
actual fun MapaTuristico(
    marcadores: List<MarcadorMapa>,
    latInicial: Double?,
    lngInicial: Double?,
    zoomInicial: Float?,
    camaraGuardada: EstadoCamaraMapa?,
    onCamaraCambiada: (EstadoCamaraMapa) -> Unit,
    onMarcadorClick: (MarcadorMapa) -> Unit,
    modifier: Modifier
) {
    val centroRuta = remember(marcadores) {
        if (marcadores.isNotEmpty()) {
            var sumaLat = 0.0
            var sumaLng = 0.0
            marcadores.forEach { marcador ->
                sumaLat += marcador.coordenadas.latitud
                sumaLng += marcador.coordenadas.longitud
            }
            LatLng(sumaLat / marcadores.size, sumaLng / marcadores.size)
        } else {
            CENTRO_RUTA_PREDETERMINADO
        }
    }

    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapLifecycle = lifecycleOwner.lifecycle
    val onCamaraCambiadaActual by rememberUpdatedState(onCamaraCambiada)
    val onMarcadorClickActual by rememberUpdatedState(onMarcadorClick)
    val paddingClusterPx = remember(density) { with(density) { 48.dp.roundToPx() } }

    val esOscuro = isSystemInDarkTheme()
    val fondoMapa = if (esOscuro) Color(0xFF14181B) else GrisFondo
    var userLocation by remember { mutableStateOf<LatLng?>(null) }
    var hasPermission by remember(context) { mutableStateOf(tienePermisoUbicacion(context)) }
    var senalReinicioUbicacion by remember { mutableIntStateOf(0) }
    var dialogoGpsEnCurso by remember { mutableStateOf(false) }
    var centrarTrasPermisoManual by remember { mutableStateOf(false) }
    var centrarTrasResolucionGpsManual by remember { mutableStateOf(false) }
    var esperandoUbicacionParaCentrarManual by remember { mutableStateOf(false) }
    var mapaCargado by remember(mapLifecycle) { mutableStateOf(false) }
    var esperaCargaAgotada by remember(mapLifecycle) { mutableStateOf(false) }

    LaunchedEffect(mapLifecycle) {
        delay(1_500L)
        esperaCargaAgotada = true
    }

    val tieneObjetivoInicial = latInicial != null && lngInicial != null
    var centradoInicialRealizado by remember {
        mutableStateOf(camaraGuardada != null || tieneObjetivoInicial)
    }
    var ultimoObjetivoAnimado by remember {
        mutableStateOf(
            if (latInicial != null && lngInicial != null) {
                Triple(latInicial, lngInicial, zoomInicial)
            } else {
                null
            }
        )
    }

    // Restaura la última cámara de sesión o posiciona directamente en coordenadas de destino sin saltos
    val posicionCamaraInicial = remember {
        when {
            latInicial != null && lngInicial != null -> CameraPosition.Builder()
                .target(LatLng(latInicial, lngInicial))
                .zoom(zoomInicial ?: 15.5f)
                .tilt(45f)
                .build()
            camaraGuardada != null -> CameraPosition.Builder()
                .target(LatLng(camaraGuardada.latitud, camaraGuardada.longitud))
                .zoom(camaraGuardada.zoom)
                .tilt(camaraGuardada.tilt)
                .bearing(camaraGuardada.bearing)
                .build()
            else -> CameraPosition.Builder()
                .target(centroRuta)
                .zoom(11.5f)
                .tilt(0f)
                .build()
        }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = posicionCamaraInicial
    }

    val launcherResolucionGps = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { resultado ->
        dialogoGpsEnCurso = false
        val debeCentrar = centrarTrasResolucionGpsManual
        centrarTrasResolucionGpsManual = false
        if (resultado.resultCode == Activity.RESULT_OK) {
            senalReinicioUbicacion++
            if (debeCentrar) {
                esperandoUbicacionParaCentrarManual = true
            }
        } else {
            esperandoUbicacionParaCentrarManual = false
        }
    }

    fun solicitarVerificacionGps(esAccionManual: Boolean) {
        verificarAjustesUbicacionGps(
            context = context,
            onGpsActivo = {
                if (esAccionManual) {
                    val ubicacion = userLocation
                    if (ubicacion != null && mapaCargado) {
                        esperandoUbicacionParaCentrarManual = false
                        coroutineScope.launch {
                            animarCamaraAViajero(cameraPositionState, ubicacion)
                        }
                    } else {
                        esperandoUbicacionParaCentrarManual = true
                        senalReinicioUbicacion++
                    }
                } else {
                    senalReinicioUbicacion++
                }
            },
            onRequiereResolucion = { resolvable ->
                if (!dialogoGpsEnCurso) {
                    dialogoGpsEnCurso = true
                    centrarTrasResolucionGpsManual = esAccionManual
                    try {
                        launcherResolucionGps.launch(
                            IntentSenderRequest.Builder(resolvable.resolution).build()
                        )
                    } catch (_: Exception) {
                        dialogoGpsEnCurso = false
                        centrarTrasResolucionGpsManual = false
                    }
                } else if (esAccionManual) {
                    centrarTrasResolucionGpsManual = true
                }
            },
            onNoResolvable = {
                if (esAccionManual) {
                    val ubicacion = userLocation
                    if (ubicacion != null && mapaCargado) {
                        coroutineScope.launch {
                            animarCamaraAViajero(cameraPositionState, ubicacion)
                        }
                    }
                }
            }
        )
    }

    val launcherPermisoUbicacion = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { resultados ->
        val concedido = resultados[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            resultados[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            tienePermisoUbicacion(context)
        hasPermission = concedido
        val eraManual = centrarTrasPermisoManual
        centrarTrasPermisoManual = false
        if (concedido && eraManual) {
            verificacionGpsAutomaticaEnSesion = true
            solicitarVerificacionGps(esAccionManual = true)
        } else if (!concedido) {
            esperandoUbicacionParaCentrarManual = false
        }
    }

    // Verificación automática única por sesión: pide permiso si falta y valida GPS una sola vez sin bucles
    LaunchedEffect(hasPermission) {
        if (!hasPermission && !permisoUbicacionSolicitadoEnSesion) {
            permisoUbicacionSolicitadoEnSesion = true
            try {
                launcherPermisoUbicacion.launch(PERMISOS_UBICACION_MAPA)
            } catch (_: Exception) {
                // Manejo seguro si la Activity está en transición
            }
        } else if (hasPermission && !verificacionGpsAutomaticaEnSesion) {
            verificacionGpsAutomaticaEnSesion = true
            solicitarVerificacionGps(esAccionManual = false)
        }
    }

    // Rastreo en tiempo real ligado a ON_RESUME / ON_PAUSE / onDispose (solo mueve el marcador, nunca la cámara)
    EfectoRastreoUbicacionViajero(
        context = context,
        lifecycle = mapLifecycle,
        tienePermiso = hasPermission,
        senalReinicio = senalReinicioUbicacion,
        onPermisoActualizado = { concedido -> hasPermission = concedido },
        onUbicacionActualizada = { nuevaUbicacion -> userLocation = nuevaUbicacion }
    )

    // Centrado diferido únicamente cuando el usuario pulsó manualmente el botón "Mi ubicación"
    LaunchedEffect(esperandoUbicacionParaCentrarManual, userLocation, mapaCargado) {
        val destino = userLocation
        if (esperandoUbicacionParaCentrarManual && mapaCargado && destino != null) {
            esperandoUbicacionParaCentrarManual = false
            animarCamaraAViajero(cameraPositionState, destino)
        }
    }

    // Guarda automáticamente la cámara cuando el usuario termina de mover el mapa
    LaunchedEffect(cameraPositionState) {
        snapshotFlow { cameraPositionState.isMoving }
            .distinctUntilChanged()
            .filter { moviendose -> !moviendose }
            .collect {
                if (mapaCargado || centradoInicialRealizado) {
                    val pos = cameraPositionState.position
                    onCamaraCambiadaActual(pos.aEstadoCamaraMapa())
                }
            }
    }

    DisposableEffect(cameraPositionState) {
        onDispose {
            if (mapaCargado || centradoInicialRealizado) {
                onCamaraCambiadaActual(cameraPositionState.position.aEstadoCamaraMapa())
            }
        }
    }

    // Anima solo ante un nuevo objetivo explícito (búsqueda/ruta); sin coordenadas explícitas
    // mantiene la cámara enfocada en la Ruta de las Flores sin saltar automáticamente al GPS.
    LaunchedEffect(mapaCargado, latInicial, lngInicial, zoomInicial) {
        if (!mapaCargado) return@LaunchedEffect

        if (latInicial != null && lngInicial != null) {
            val objetivo = Triple(latInicial, lngInicial, zoomInicial)
            if (objetivo != ultimoObjetivoAnimado) {
                ultimoObjetivoAnimado = objetivo
                centradoInicialRealizado = true
                cameraPositionState.animate(
                    CameraUpdateFactory.newCameraPosition(
                        CameraPosition.Builder()
                            .target(LatLng(latInicial, lngInicial))
                            .zoom(zoomInicial ?: 15.5f)
                            .tilt(45f)
                            .build()
                    ),
                    durationMs = 650
                )
            }
        } else if (!centradoInicialRealizado) {
            centradoInicialRealizado = true
            onCamaraCambiadaActual(cameraPositionState.position.aEstadoCamaraMapa())
        }
    }

    val mapStyleOptions = remember(esOscuro) {
        MapStyleOptions(if (esOscuro) ESTILO_MAPA_OSCURO else ESTILO_MAPA_CLARO)
    }

    val mapProperties = remember(mapStyleOptions) {
        MapProperties(
            isMyLocationEnabled = false,
            mapStyleOptions = mapStyleOptions,
            isBuildingEnabled = false,
            isIndoorEnabled = false,
            latLngBoundsForCameraTarget = LIMITES_EL_SALVADOR,
            minZoomPreference = 11f
        )
    }

    val mapUiSettings = remember {
        MapUiSettings(
            compassEnabled = true,
            zoomControlsEnabled = false,
            myLocationButtonEnabled = false,
            rotationGesturesEnabled = true,
            tiltGesturesEnabled = true,
            mapToolbarEnabled = false
        )
    }

    val clusterItems = remember(marcadores) { marcadores.map(::MarcadorClusterItem) }
    val densityDpi = context.resources.configuration.densityDpi
    val iconoViajero = remember(mapaCargado, densityDpi) {
        if (mapaCargado) {
            CacheIconoViajeroMochila.obtenerOCrear(
                context = context,
                densityDpi = densityDpi,
                density = density.density
            )
        } else {
            null
        }
    }
    val tituloMarcadorViajero = stringResource(Res.string.mapa_marcador_tu_ubicacion)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(fondoMapa)
    ) {
        // Vincula el MapView y Clustering a la instancia exacta de Lifecycle para evitar
        // reutilizar un MapView destruido (sin pines) si un NavBackStackEntry se recrea con el mismo id.
        key(mapLifecycle) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                googleMapOptionsFactory = {
                    GoogleMapOptions()
                        .backgroundColor(fondoMapa.toArgb())
                        .mapColorScheme(if (esOscuro) MapColorScheme.DARK else MapColorScheme.LIGHT)
                },
                properties = mapProperties,
                uiSettings = mapUiSettings,
                contentPadding = PaddingValues(top = 72.dp),
                onMapLoaded = { mapaCargado = true }
            ) {
                Clustering(
                    items = clusterItems,
                    onClusterClick = { cluster ->
                        esperandoUbicacionParaCentrarManual = false
                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        coroutineScope.launch {
                            val zoomActual = cameraPositionState.position.zoom
                            val posicionesDistintas = cluster.items.map { it.position }.distinct()
                            val animarPorZoom: suspend (Float) -> Unit = { zoomObjetivo ->
                                cameraPositionState.animate(
                                    CameraUpdateFactory.newCameraPosition(
                                        CameraPosition.Builder()
                                            .target(cluster.position)
                                            .zoom(zoomObjetivo.coerceAtMost(19f))
                                            .tilt(0f)
                                            .bearing(0f)
                                            .build()
                                    ),
                                    durationMs = 450
                                )
                            }

                            if (posicionesDistintas.size > 1 && zoomActual < 17.5f) {
                                val limitesBuilder = LatLngBounds.Builder()
                                posicionesDistintas.forEach { limitesBuilder.include(it) }
                                val animoLimites = try {
                                    cameraPositionState.animate(
                                        CameraUpdateFactory.newLatLngBounds(
                                            limitesBuilder.build(),
                                            paddingClusterPx
                                        ),
                                        durationMs = 450
                                    )
                                    true
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (_: Exception) {
                                    false
                                }
                                if (!animoLimites || cameraPositionState.position.zoom <= zoomActual + 0.75f) {
                                    animarPorZoom(zoomActual + 2.5f)
                                }
                            } else {
                                animarPorZoom(zoomActual + 2.5f)
                            }
                        }
                        true
                    },
                    onClusterItemClick = { item ->
                        esperandoUbicacionParaCentrarManual = false
                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        onMarcadorClickActual(item.marcador)
                        coroutineScope.launch {
                            cameraPositionState.animate(
                                CameraUpdateFactory.newCameraPosition(
                                    CameraPosition.Builder()
                                        .target(item.position)
                                        .zoom(17.5f)
                                        .tilt(60f)
                                        .bearing(cameraPositionState.position.bearing)
                                        .build()
                                ),
                                durationMs = 450
                            )
                        }
                        true
                    },
                    clusterContent = { cluster ->
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .shadow(6.dp, CircleShape)
                                .border(3.dp, Color.White, CircleShape)
                                .background(Color(0xFF1B4934), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cluster.size.toString(),
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    },
                    clusterItemContent = { item ->
                        ContenidoMarcadorMapa(item = item)
                    }
                )

                val ubicacionViajero = userLocation
                if (hasPermission && ubicacionViajero != null && iconoViajero != null) {
                    MarcadorViajeroTiempoReal(
                        posicion = ubicacionViajero,
                        icono = iconoViajero,
                        titulo = tituloMarcadorViajero
                    )
                }
            }
        }

        // Velo acorde al tema mientras cargan los primeros tiles para evitar flash claro en modo oscuro
        AnimatedVisibility(
            visible = !mapaCargado && !esperaCargaAgotada,
            exit = fadeOut(animationSpec = tween(durationMillis = 180)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(fondoMapa)
            )
        }

        // Botón propio "Mi ubicación" siempre accesible bajo el botón de capas
        BotonMiUbicacionMapa(
            ubicacionActiva = hasPermission && userLocation != null,
            contentDescription = stringResource(Res.string.mapa_cd_mi_ubicacion),
            onClick = {
                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                val permisoVigente = tienePermisoUbicacion(context)
                hasPermission = permisoVigente
                if (!permisoVigente) {
                    permisoUbicacionSolicitadoEnSesion = true
                    centrarTrasPermisoManual = true
                    try {
                        launcherPermisoUbicacion.launch(PERMISOS_UBICACION_MAPA)
                    } catch (_: Exception) {
                        centrarTrasPermisoManual = false
                    }
                } else {
                    verificacionGpsAutomaticaEnSesion = true
                    solicitarVerificacionGps(esAccionManual = true)
                }
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 132.dp, end = 16.dp)
        )
    }
}
