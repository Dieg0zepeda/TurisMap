package com.turismap.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Looper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapsInitializer
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberMarkerState
import com.turismap.app.theme.GrisBorde
import com.turismap.app.theme.SuperficieContenedorAdaptable
import com.turismap.app.theme.TextoPrincipalOscuro
import com.turismap.app.theme.VerdeTextoAdaptable
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException

internal val PERMISOS_UBICACION_MAPA = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION
)

private const val INTERVALO_UBICACION_MS = 4_000L
private const val INTERVALO_MINIMO_UBICACION_MS = 2_000L
private const val DESPLAZAMIENTO_MINIMO_METROS = 2.5f

internal fun tienePermisoUbicacion(context: Context): Boolean =
    ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

internal fun crearSolicitudUbicacionTiempoReal(): LocationRequest =
    LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, INTERVALO_UBICACION_MS)
        .setMinUpdateIntervalMillis(INTERVALO_MINIMO_UBICACION_MS)
        .setMinUpdateDistanceMeters(DESPLAZAMIENTO_MINIMO_METROS)
        .setWaitForAccurateLocation(false)
        .build()

internal fun verificarAjustesUbicacionGps(
    context: Context,
    onGpsActivo: () -> Unit = {},
    onRequiereResolucion: (ResolvableApiException) -> Unit,
    onNoResolvable: () -> Unit = {}
) {
    val solicitudAjustes = LocationSettingsRequest.Builder()
        .addLocationRequest(crearSolicitudUbicacionTiempoReal())
        .setAlwaysShow(true)
        .build()

    LocationServices.getSettingsClient(context)
        .checkLocationSettings(solicitudAjustes)
        .addOnSuccessListener {
            onGpsActivo()
        }
        .addOnFailureListener { error ->
            if (error is ResolvableApiException) {
                onRequiereResolucion(error)
            } else {
                onNoResolvable()
            }
        }
}

private fun esLatLngUbicacionValida(latitud: Double, longitud: Double): Boolean =
    latitud.isFinite() &&
        longitud.isFinite() &&
        latitud in -90.0..90.0 &&
        longitud in -180.0..180.0 &&
        (latitud != 0.0 || longitud != 0.0)

/**
 * Suscribe `FusedLocationProviderClient` respetando estrictamente el ciclo de vida:
 * - `ON_RESUME`: verifica permisos, consulta `lastLocation` para respuesta inmediata e inicia `requestLocationUpdates`.
 * - `ON_PAUSE` y `onDispose`: ejecuta `removeLocationUpdates` siempre para evitar fugas de memoria y drenaje de batería.
 */
@Composable
internal fun EfectoRastreoUbicacionViajero(
    context: Context,
    lifecycle: Lifecycle,
    tienePermiso: Boolean,
    senalReinicio: Int,
    onPermisoActualizado: (Boolean) -> Unit,
    onUbicacionActualizada: (LatLng?) -> Unit
) {
    val onPermisoActual by rememberUpdatedState(onPermisoActualizado)
    val onUbicacionActual by rememberUpdatedState(onUbicacionActualizada)
    val fusedLocationClient = remember(context) {
        LocationServices.getFusedLocationProviderClient(context.applicationContext)
    }

    DisposableEffect(fusedLocationClient, lifecycle, tienePermiso, senalReinicio) {
        var efectoActivo = true
        var actualizacionesSuscritas = false

        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                if (!efectoActivo) return
                val ubicacion = locationResult.lastLocation
                    ?: locationResult.locations.lastOrNull()
                    ?: return
                if (esLatLngUbicacionValida(ubicacion.latitude, ubicacion.longitude)) {
                    onUbicacionActual(LatLng(ubicacion.latitude, ubicacion.longitude))
                }
            }
        }

        fun detenerActualizaciones() {
            actualizacionesSuscritas = false
            try {
                fusedLocationClient.removeLocationUpdates(locationCallback)
            } catch (_: Exception) {
                // Manejo seguro si el cliente ya había desregistrado el callback
            }
        }

        @SuppressLint("MissingPermission")
        fun iniciarActualizacionesSiPermitido() {
            val permisoVigente = tienePermisoUbicacion(context)
            onPermisoActual(permisoVigente)
            if (!permisoVigente) {
                detenerActualizaciones()
                onUbicacionActual(null)
                return
            }

            try {
                fusedLocationClient.lastLocation.addOnSuccessListener { ultimaConocida ->
                    if (!efectoActivo || !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                        return@addOnSuccessListener
                    }
                    if (ultimaConocida != null &&
                        esLatLngUbicacionValida(ultimaConocida.latitude, ultimaConocida.longitude)
                    ) {
                        onUbicacionActual(LatLng(ultimaConocida.latitude, ultimaConocida.longitude))
                    }
                }
            } catch (_: SecurityException) {
                detenerActualizaciones()
                return
            }

            if (!actualizacionesSuscritas) {
                try {
                    fusedLocationClient.requestLocationUpdates(
                        crearSolicitudUbicacionTiempoReal(),
                        locationCallback,
                        Looper.getMainLooper()
                    )
                    actualizacionesSuscritas = true
                } catch (_: SecurityException) {
                    actualizacionesSuscritas = false
                }
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> iniciarActualizacionesSiPermitido()
                Lifecycle.Event.ON_PAUSE -> detenerActualizaciones()
                else -> Unit
            }
        }

        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            iniciarActualizacionesSiPermitido()
        }

        onDispose {
            efectoActivo = false
            lifecycle.removeObserver(observer)
            detenerActualizaciones()
        }
    }
}

/**
 * Cachea en memoria una única instancia de [BitmapDescriptor] por densidad de pantalla (`densityDpi`)
 * para evitar recrear el bitmap del viajero en recomposiciones o actualizaciones de GPS.
 */
internal object CacheIconoViajeroMochila {
    @Volatile
    private var cachePorDpi: Pair<Int, BitmapDescriptor>? = null

    fun obtenerOCrear(
        context: Context,
        densityDpi: Int,
        density: Float
    ): BitmapDescriptor? {
        cachePorDpi?.let { (dpiGuardado, descriptor) ->
            if (dpiGuardado == densityDpi) return descriptor
        }
        synchronized(this) {
            cachePorDpi?.let { (dpiGuardado, descriptor) ->
                if (dpiGuardado == densityDpi) return descriptor
            }
            return try {
                MapsInitializer.initialize(context.applicationContext)
                val bitmap = renderizarBitmapViajeroMochila(density)
                val descriptor = BitmapDescriptorFactory.fromBitmap(bitmap)
                cachePorDpi = densityDpi to descriptor
                descriptor
            } catch (_: Exception) {
                null
            }
        }
    }
}

/**
 * Dibuja en `Canvas` un marcador 2D nítido:
 * 1. Halo circular translúcido de ubicación en verde esmeralda TurisMap.
 * 2. Sombra suave radial bajo el medallón.
 * 3. Borde blanco grueso de alto contraste.
 * 4. Avatar circular con gradiente verde vibrante TurisMap (`#28A76E` -> `#1B4934`).
 * 5. Silueta blanca central de un viajero/explorador en marcha con mochila y bastón.
 */
private fun renderizarBitmapViajeroMochila(density: Float): Bitmap {
    val escala = density.coerceAtLeast(1f)
    val ladoPx = (56f * escala).roundToInt().coerceAtLeast(48)
    val bitmap = Bitmap.createBitmap(ladoPx, ladoPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val cx = ladoPx / 2f
    val cy = ladoPx / 2f

    // 1. Halo translúcido sutil de ubicación
    val radioHalo = 26f * escala
    val paintHalo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        shader = RadialGradient(
            cx,
            cy,
            radioHalo,
            intArrayOf(0x3828A76E, 0x2228A76E, 0x0A28A76E),
            floatArrayOf(0f, 0.72f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawCircle(cx, cy, radioHalo, paintHalo)

    val paintAnilloHalo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.15f * escala
        color = 0x4D2BAE76
    }
    canvas.drawCircle(cx, cy, radioHalo - 0.6f * escala, paintAnilloHalo)

    // 2. Sombra suave inferior
    val radioSombra = 21.5f * escala
    val cySombra = cy + 1.8f * escala
    val paintSombra = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        shader = RadialGradient(
            cx,
            cySombra,
            radioSombra,
            intArrayOf(0x4A000000, 0x26000000, 0x00000000),
            floatArrayOf(0f, 0.74f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawCircle(cx, cySombra, radioSombra, paintSombra)

    // 3. Borde blanco grueso
    val radioBordeBlanco = 18.5f * escala
    val paintBordeBlanco = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFFFFFFFF.toInt()
    }
    canvas.drawCircle(cx, cy, radioBordeBlanco, paintBordeBlanco)

    // 4. Fondo circular verde vibrante TurisMap
    val radioFondoVerde = 15.2f * escala
    val paintFondoVerde = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        shader = LinearGradient(
            cx,
            cy - radioFondoVerde,
            cx,
            cy + radioFondoVerde,
            intArrayOf(0xFF2BAE76.toInt(), 0xFF1F7A53.toInt(), 0xFF1B4934.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawCircle(cx, cy, radioFondoVerde, paintFondoVerde)

    // Brillo interior sutil para definición 2D
    val paintBrilloInterno = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 0.85f * escala
        color = 0x2EFFFFFF
    }
    canvas.drawCircle(cx, cy, radioFondoVerde - 0.45f * escala, paintBrilloInterno)

    // 5. Silueta blanca de viajero/explorador con mochila (viewport base 24x24)
    val pathViajero = construirPathViajeroConMochila()
    val factorIcono = (19.5f * escala) / 22.5f
    val matrizIcono = Matrix().apply {
        postTranslate(-11.75f, -12.25f)
        postScale(factorIcono, factorIcono)
        postTranslate(cx, cy)
    }
    pathViajero.transform(matrizIcono)

    val paintSilueta = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFFFFFFFF.toInt()
    }
    canvas.drawPath(pathViajero, paintSilueta)

    return bitmap
}

private fun construirPathViajeroConMochila(): Path = Path().apply {
    // Cabeza del viajero
    addCircle(13.5f, 3.5f, 2.0f, Path.Direction.CW)

    // Mochila redondeada en la espalda (separada por espacio negativo nítido)
    moveTo(7.43f, 13.13f)
    lineTo(5.31f, 12.72f)
    cubicTo(4.77f, 12.61f, 4.41f, 12.09f, 4.52f, 11.55f)
    lineTo(5.28f, 7.62f)
    cubicTo(5.49f, 6.54f, 6.54f, 5.83f, 7.62f, 6.04f)
    lineTo(8.78f, 6.27f)
    lineTo(7.43f, 13.13f)
    close()

    // Cuerpo del explorador caminando con bastón de ruta
    moveTo(17.5f, 10.78f)
    cubicTo(16.27f, 10.41f, 15.28f, 9.61f, 14.7f, 8.6f)
    lineTo(13.7f, 7.0f)
    cubicTo(13.29f, 6.35f, 12.59f, 6.0f, 11.86f, 6.0f)
    cubicTo(11.08f, 6.0f, 10.27f, 6.5f, 10.08f, 7.44f)
    cubicTo(9.89f, 8.38f, 7.0f, 23.0f, 7.0f, 23.0f)
    lineTo(9.1f, 23.0f)
    lineTo(10.9f, 15.0f)
    lineTo(13.0f, 17.0f)
    lineTo(13.0f, 23.0f)
    lineTo(15.0f, 23.0f)
    lineTo(15.0f, 15.5f)
    lineTo(12.9f, 13.5f)
    lineTo(13.5f, 10.5f)
    cubicTo(14.5f, 11.65f, 15.91f, 12.51f, 17.5f, 12.84f)
    lineTo(17.5f, 23.0f)
    lineTo(19.0f, 23.0f)
    lineTo(19.0f, 9.0f)
    lineTo(17.5f, 9.0f)
    lineTo(17.5f, 10.78f)
    close()
}

@Composable
internal fun MarcadorViajeroTiempoReal(
    posicion: LatLng,
    icono: BitmapDescriptor,
    titulo: String
) {
    val markerState = rememberMarkerState(position = posicion)
    SideEffect {
        if (markerState.position != posicion) {
            markerState.position = posicion
        }
    }

    Marker(
        state = markerState,
        icon = icono,
        anchor = Offset(0.5f, 0.5f),
        zIndex = 10f,
        flat = false,
        title = titulo,
        onClick = { marker ->
            marker.showInfoWindow()
            true
        }
    )
}

internal suspend fun animarCamaraAViajero(
    cameraPositionState: CameraPositionState,
    ubicacionViajero: LatLng
) {
    val posicionActual = cameraPositionState.position
    val zoomObjetivo = posicionActual.zoom.coerceAtLeast(16f)
    val tiltObjetivo = if (posicionActual.tilt > 5f) posicionActual.tilt else 45f
    try {
        cameraPositionState.animate(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder()
                    .target(ubicacionViajero)
                    .zoom(zoomObjetivo)
                    .tilt(tiltObjetivo)
                    .bearing(posicionActual.bearing)
                    .build()
            ),
            durationMs = 650
        )
    } catch (cancelacion: CancellationException) {
        throw cancelacion
    } catch (_: Exception) {
        // Protección ante interrupción o MapView aún no proyectado
    }
}

@Composable
internal fun BotonMiUbicacionMapa(
    ubicacionActiva: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = SuperficieContenedorAdaptable,
        shadowElevation = 5.dp,
        border = BorderStroke(1.dp, GrisBorde),
        modifier = modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Default.MyLocation,
                contentDescription = contentDescription,
                tint = if (ubicacionActiva) VerdeTextoAdaptable else TextoPrincipalOscuro,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
