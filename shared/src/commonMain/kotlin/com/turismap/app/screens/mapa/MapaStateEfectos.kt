package com.turismap.app.screens.mapa

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.turismap.app.MapaCamaraCache
import com.turismap.app.data.repository.AtractivosPublicosRepository
import com.turismap.app.data.repository.ComercioRepository
import com.turismap.app.data.repository.EstadoPublicados
import com.turismap.app.data.repository.LugaresRepository
import com.turismap.app.data.repository.UsuarioRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import org.jetbrains.compose.resources.getString
import turismap.shared.generated.resources.Res
import turismap.shared.generated.resources.mapa_error_cargar_atractivos
import turismap.shared.generated.resources.mapa_error_cargar_comercios
import turismap.shared.generated.resources.mapa_error_cargar_destinos
import turismap.shared.generated.resources.mapa_sin_datos_publicados

/**
 * Preserva en memoria la capa/subcategoría activa del mapa durante la sesión del usuario,
 * evitando perder los filtros reales del usuario al cambiar entre pestañas y limpiándose
 * al cerrar sesión o cambiar de UID.
 */
internal object MapaFiltrosCache {
    private val estadoFlow = MutableStateFlow<Pair<String?, EstadoFiltrosMapa>?>(null)

    fun obtener(uidActual: String?): EstadoFiltrosMapa {
        val actual = estadoFlow.value ?: return EstadoFiltrosMapa()
        return if (actual.first == uidActual) actual.second else EstadoFiltrosMapa()
    }

    fun guardar(uidActual: String?, estado: EstadoFiltrosMapa) {
        estadoFlow.value = uidActual to estado
    }

    fun limpiar() {
        estadoFlow.value = null
    }
}

@Composable
internal fun rememberMapaState(
    latInicial: Double?,
    lngInicial: Double?,
    zoomInicial: Float?
): MapaState {
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val uidActual = UsuarioRepository.obtenerIdUsuarioActual()
    val filtrosGuardados = remember(uidActual) { MapaFiltrosCache.obtener(uidActual) }
    val textoBusquedaState = rememberSaveable(uidActual) { mutableStateOf("") }
    val filtroNombreState = rememberSaveable(uidActual) { mutableStateOf(filtrosGuardados.filtro.name) }
    val categoriaAtractivoNombreState = rememberSaveable(uidActual) {
        mutableStateOf(filtrosGuardados.categoriaAtractivo?.name)
    }

    val state = remember(uidActual) {
        val lugaresCache = LugaresRepository.lugaresEnCache
        val comerciosCache = ComercioRepository.publicadosEnCache
        val atractivosCache = AtractivosPublicosRepository.atractivosEnCache
        val categoriasCache = ComercioRepository.categoriasEnCache
            ?.associate { it.id.trim() to it.etiqueta.trim() }
            .orEmpty()
        MapaState(
            latInicial = latInicial,
            lngInicial = lngInicial,
            zoomInicial = zoomInicial,
            uidActual = uidActual,
            lugaresIniciales = lugaresCache,
            comerciosIniciales = comerciosCache,
            atractivosIniciales = atractivosCache,
            categoriasIniciales = categoriasCache,
            camaraGuardadaInicial = MapaCamaraCache.obtener(uidActual),
            textoBusquedaState = textoBusquedaState,
            filtroNombreState = filtroNombreState,
            categoriaAtractivoNombreState = categoriaAtractivoNombreState,
            scope = coroutineScope,
            snackbarHostState = snackbarHostState
        )
    }

    LaunchedEffect(latInicial, lngInicial, zoomInicial) {
        if (latInicial != null && lngInicial != null) {
            state.prepararFocoExterno(
                lat = latInicial,
                lng = lngInicial,
                zoom = zoomInicial
            )
        } else {
            state.limpiarFocoExterno()
        }
    }

    LaunchedEffect(state.intentoCarga) {
        val esReintentoManual = state.intentoCarga > 0
        if (!esReintentoManual &&
            LugaresRepository.lugaresEnCache != null &&
            ComercioRepository.categoriasEnCache != null
        ) {
            val cacheLugares = LugaresRepository.lugaresEnCache.orEmpty()
            state.lugaresTuristicos = cacheLugares
            state.municipiosMap = cacheLugares.associateBy { it.id.trim() }
            state.categoriasMap = ComercioRepository.categoriasEnCache
                .orEmpty()
                .associate { it.id.trim() to it.etiqueta.trim() }
            state.errorLugares = null
            state.lugaresCargados = true
            return@LaunchedEffect
        }

        val tieneDatosVisibles = state.lugaresTuristicos.isNotEmpty()
        if (!tieneDatosVisibles) {
            state.lugaresCargados = false
        }
        state.errorLugares = null
        try {
            val (lugares, categorias) = coroutineScope {
                val tareaLugares = async {
                    LugaresRepository.obtenerTodos(forzarRecarga = esReintentoManual)
                }
                val tareaCategorias = async {
                    try {
                        ComercioRepository.obtenerCategorias(forzarRecarga = esReintentoManual)
                            .associate { it.id.trim() to it.etiqueta.trim() }
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        null
                    }
                }
                tareaLugares.await() to tareaCategorias.await()
            }
            state.lugaresTuristicos = lugares
            state.municipiosMap = lugares.associateBy { it.id.trim() }
            categorias?.let { state.categoriasMap = it }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            if (!tieneDatosVisibles) {
                state.errorLugares = error.message ?: getString(Res.string.mapa_error_cargar_destinos)
            }
        } finally {
            state.lugaresCargados = true
        }
    }

    // Carga independiente de atractivos naturales públicos (con fallback seed si Firestore está vacío/sin permisos)
    LaunchedEffect(state.intentoCarga) {
        val esReintentoManual = state.intentoCarga > 0
        if (!esReintentoManual && AtractivosPublicosRepository.atractivosEnCache != null) {
            state.atractivosPublicos = AtractivosPublicosRepository.atractivosEnCache.orEmpty()
            state.errorAtractivos = null
            state.atractivosCargados = true
            return@LaunchedEffect
        }

        val tieneDatosVisibles = state.atractivosPublicos.isNotEmpty()
        if (!tieneDatosVisibles) {
            state.atractivosCargados = false
        }
        state.errorAtractivos = null
        try {
            state.atractivosPublicos = AtractivosPublicosRepository.obtenerActivos(
                forzarRecarga = esReintentoManual
            )
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            if (!tieneDatosVisibles) {
                state.errorAtractivos = error.message ?: getString(Res.string.mapa_error_cargar_atractivos)
            }
        } finally {
            state.atractivosCargados = true
        }
    }

    // Suscripción al StateFlow compartido de comercios publicados (sin recrear listener al volver a Mapa)
    LaunchedEffect(state.intentoCarga) {
        val esReintentoManual = state.intentoCarga > 0
        if (esReintentoManual) {
            ComercioRepository.reintentarObservacionPublicados()
        }
        if (state.todosLosComercios.isEmpty() && ComercioRepository.publicadosEnCache == null) {
            state.comerciosCargados = false
        }
        state.errorComercios = null

        ComercioRepository.publicadosStateFlow.collect { estado ->
            when (estado) {
                is EstadoPublicados.Cargando -> {
                    val cache = ComercioRepository.publicadosEnCache
                    if (cache != null) {
                        state.todosLosComercios = cache
                        state.comerciosCargados = true
                    }
                }
                is EstadoPublicados.Exito -> {
                    state.todosLosComercios = estado.comercios
                    state.errorComercios = null
                    state.comerciosCargados = true
                }
                is EstadoPublicados.Error -> {
                    val cache = estado.comerciosEnCache
                    if (cache != null) {
                        state.todosLosComercios = cache
                        state.errorComercios = null
                        state.comerciosCargados = true
                    } else {
                        try {
                            state.todosLosComercios = ComercioRepository.obtenerPublicados(
                                forzarRecarga = esReintentoManual
                            )
                            state.errorComercios = null
                        } catch (fallbackError: CancellationException) {
                            throw fallbackError
                        } catch (fallbackError: Exception) {
                            if (state.todosLosComercios.isEmpty()) {
                                state.errorComercios = fallbackError.message
                                    ?: estado.causa.message
                                    ?: getString(Res.string.mapa_error_cargar_comercios)
                            }
                        } finally {
                            state.comerciosCargados = true
                        }
                    }
                }
            }
        }
    }

    // Auto-selección inteligente al llegar al mapa con coordenadas (pueblo, comercio o atractivo público)
    var autoseleccionAplicadaPara by remember { mutableStateOf<Pair<Double, Double>?>(null) }

    LaunchedEffect(
        latInicial,
        lngInicial,
        state.cargando,
        state.lugaresTuristicos,
        state.atractivosPublicos,
        state.todosLosComercios
    ) {
        if (latInicial == null || lngInicial == null) {
            autoseleccionAplicadaPara = null
            return@LaunchedEffect
        }
        if (state.cargando) return@LaunchedEffect

        val objetivo = latInicial to lngInicial
        if (autoseleccionAplicadaPara == objetivo) return@LaunchedEffect

        val marcadorCoincidente = buscarMarcadorMasCercanoParaAutoseleccion(
            latObjetivo = latInicial,
            lngObjetivo = lngInicial,
            lugares = state.lugaresTuristicos,
            atractivosPublicos = state.atractivosPublicos,
            comerciosConCoordenadaPropia = state.comerciosConCoordenadaPropiaParaAutoseleccion()
        )
        if (marcadorCoincidente != null) {
            autoseleccionAplicadaPara = objetivo
            state.aplicarAutoseleccion(marcadorCoincidente)
        } else {
            state.asegurarVisibilidadParaFocoSinCoincidencia()
            if (state.errorCargaDetalle == null) {
                autoseleccionAplicadaPara = objetivo
            }
        }
    }

    LaunchedEffect(state.errorCargaDetalle, state.sinDatosPublicados) {
        val mensaje = state.errorCargaDetalle
            ?: if (state.sinDatosPublicados) getString(Res.string.mapa_sin_datos_publicados) else null
        mensaje?.let { state.snackbarHostState.showSnackbar(it) }
    }

    return state
}
