package com.turismap.app

import android.Manifest
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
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
import com.turismap.app.theme.GrisBorde
import com.turismap.app.theme.GrisFondo
import com.turismap.app.theme.SuperficieContenedorAdaptable
import com.turismap.app.theme.TextoPrincipalOscuro
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import turismap.shared.generated.resources.Res
import turismap.shared.generated.resources.mapa_cd_mi_ubicacion

@Volatile
private var permisoUbicacionSolicitadoEnSesion: Boolean = false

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

    val launcherPermisoUbicacion = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { resultados ->
        hasPermission = resultados[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            resultados[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            tienePermisoUbicacion(context)
    }

    DisposableEffect(mapLifecycle, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = tienePermisoUbicacion(context)
            }
        }
        mapLifecycle.addObserver(observer)
        onDispose {
            mapLifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(hasPermission) {
        if (!hasPermission && !permisoUbicacionSolicitadoEnSesion) {
            permisoUbicacionSolicitadoEnSesion = true
            launcherPermisoUbicacion.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    DisposableEffect(context, hasPermission) {
        if (!hasPermission) {
            userLocation = null
            onDispose { }
        } else {
            val detenerUbicacion = iniciarActualizacionUbicacion(context) { location ->
                userLocation = location
            }
            onDispose {
                detenerUbicacion()
            }
        }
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

    val mapProperties = remember(hasPermission, mapStyleOptions) {
        MapProperties(
            isMyLocationEnabled = hasPermission,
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

        // Centrado manual en la ubicación del usuario (debajo del botón de capas, sin invadir la vista inicial)
        val ubicacionActual = userLocation
        if (hasPermission && ubicacionActual != null) {
            Surface(
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    coroutineScope.launch {
                        cameraPositionState.animate(
                            CameraUpdateFactory.newCameraPosition(
                                CameraPosition.Builder()
                                    .target(ubicacionActual)
                                    .zoom(15.5f)
                                    .tilt(0f)
                                    .bearing(0f)
                                    .build()
                            ),
                            durationMs = 600
                        )
                    }
                },
                shape = RoundedCornerShape(16.dp),
                color = SuperficieContenedorAdaptable,
                shadowElevation = 5.dp,
                border = BorderStroke(1.dp, GrisBorde),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 132.dp, end = 16.dp)
                    .size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = stringResource(Res.string.mapa_cd_mi_ubicacion),
                        tint = TextoPrincipalOscuro,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
