package com.turismap.app.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.turismap.app.MapaTuristico
import com.turismap.app.components.rememberIniciarRutaExterna
import com.turismap.app.data.models.Lugar
import com.turismap.app.screens.mapa.CabeceraMapa
import com.turismap.app.screens.mapa.ModalCapasMapa
import com.turismap.app.screens.mapa.TarjetaMarcadorMapa
import com.turismap.app.screens.mapa.rememberMapaPaleta
import com.turismap.app.screens.mapa.rememberMapaState
import com.turismap.app.theme.GrisFondo
import org.jetbrains.compose.resources.stringResource
import turismap.shared.generated.resources.Res
import turismap.shared.generated.resources.btn_reintentar
import turismap.shared.generated.resources.mapa_error_abrir_google_maps
import turismap.shared.generated.resources.mapa_error_iniciar_ruta
import turismap.shared.generated.resources.mapa_sin_datos_publicados
import turismap.shared.generated.resources.mapa_sin_ubicaciones

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapaScreen(
    latInicial: Double? = null,
    lngInicial: Double? = null,
    zoomInicial: Float? = null,
    onAbrirDetalle: (Lugar) -> Unit = {},
    onComercioClick: (String) -> Unit = {}
) {
    val uriHandler = LocalUriHandler.current
    val iniciarRutaExterna = rememberIniciarRutaExterna()
    val paleta = rememberMapaPaleta(isSystemInDarkTheme())
    val state = rememberMapaState(
        latInicial = latInicial,
        lngInicial = lngInicial,
        zoomInicial = zoomInicial
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(GrisFondo)
    ) {
        val alturaMaximaTarjeta = maxHeight * 0.65f

        // 1. Google Maps / Mapa Turístico con marcadores tipados y preservación de cámara
        MapaTuristico(
            marcadores = state.marcadoresParaElMapa,
            latInicial = state.camaraLatObjetivo,
            lngInicial = state.camaraLngObjetivo,
            zoomInicial = state.camaraZoomObjetivo,
            camaraGuardada = state.camaraGuardada,
            onCamaraCambiada = state::guardarEstadoCamara,
            onMarcadorClick = state::seleccionarMarcadorEnMapa,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Cabecera limpia con buscador superior, sugerencias y botón de capas
        CabeceraMapa(
            textoBusqueda = state.textoBusqueda,
            resultadosBusqueda = state.resultadosBusqueda,
            mostrarSugerencias = state.mostrarSugerencias,
            filtroTipoMarcadores = state.filtroTipoMarcadores,
            categoriaAtractivoSeleccionada = state.categoriaAtractivoSeleccionada,
            cantidadLugaresEnMapa = state.marcadoresParaElMapa.size,
            paleta = paleta,
            onBusquedaChange = state::actualizarBusqueda,
            onFocoBusqueda = state::abrirSugerenciasSiHayTexto,
            onSeleccionarResultado = state::seleccionarResultadoBusqueda,
            onBuscarAccionTeclado = state::buscarPrimerResultado,
            onLimpiarBusqueda = state::limpiarBusqueda,
            onAbrirMenuCapas = {
                state.mostrarSugerencias = false
                state.mostrarMenuWaze = true
            }
        )

        // 3. Modal estilo Waze con la mascota y filtros de capa
        if (state.mostrarMenuWaze) {
            ModalCapasMapa(
                filtroTipoMarcadores = state.filtroTipoMarcadores,
                categoriaAtractivoSeleccionada = state.categoriaAtractivoSeleccionada,
                cantidadLugares = state.lugaresFiltrados.size,
                cantidadComercios = state.comerciosFiltrados.size,
                cantidadAtractivos = state.atractivosPorBusqueda.size,
                conteoPorCategoriaAtractivo = state.conteoAtractivosPorCategoria,
                paleta = paleta,
                onSeleccionarFiltro = state::seleccionarFiltro,
                onSeleccionarCategoriaAtractivo = state::seleccionarCategoriaAtractivo,
                onDismiss = { state.mostrarMenuWaze = false }
            )
        }

        // 4. Tarjeta flotante inferior al seleccionar un marcador
        TarjetaMarcadorMapa(
            marcadorSeleccionado = state.marcadorSeleccionado,
            municipiosMap = state.municipiosMap,
            categoriasMap = state.categoriasMap,
            alturaMaximaTarjeta = alturaMaximaTarjeta,
            paleta = paleta,
            onCerrar = { state.marcadorSeleccionado = null },
            onAbrirGoogleMaps = { url ->
                try {
                    uriHandler.openUri(url)
                } catch (error: Exception) {
                    state.mostrarMensajeError(error.message, Res.string.mapa_error_abrir_google_maps)
                }
            },
            onIniciarRutaAtractivo = { latitud, longitud, nombreDestino ->
                val abierto = iniciarRutaExterna(latitud, longitud, nombreDestino)
                if (!abierto) {
                    state.mostrarMensajeError(null, Res.string.mapa_error_iniciar_ruta)
                }
            },
            onAbrirDetalle = onAbrirDetalle,
            onComercioClick = onComercioClick,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        if (state.cargando) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = paleta.turismapPrimario
            )
        } else if (state.marcadoresParaElMapa.isEmpty() && state.textoBusqueda.isBlank()) {
            val mensajeEstado = state.errorCargaDetalle
                ?: if (state.sinDatosPublicados) {
                    stringResource(Res.string.mapa_sin_datos_publicados)
                } else {
                    stringResource(Res.string.mapa_sin_ubicaciones)
                }
            Column(
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = mensajeEstado,
                    color = paleta.airbnbOscuro
                )
                if (state.hayErrorOEstadoVacioCarga) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = state::reintentarCarga) {
                        Text(stringResource(Res.string.btn_reintentar))
                    }
                }
            }
        }

        SnackbarHost(
            hostState = state.snackbarHostState,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 132.dp)
        )
    }
}
