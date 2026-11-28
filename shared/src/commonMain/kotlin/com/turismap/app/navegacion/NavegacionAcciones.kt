package com.turismap.app.navegacion

import androidx.navigation.NavHostController

enum class PestanaPrincipal(
    val indice: Int,
    val rutaNavegacion: String,
    val rutaPatron: String
) {
    EXPLORAR(
        indice = 0,
        rutaNavegacion = Pantalla.Explorar.ruta,
        rutaPatron = Pantalla.Explorar.ruta
    ),
    MAPA(
        indice = 1,
        rutaNavegacion = Pantalla.Mapa.ruta,
        rutaPatron = Pantalla.Mapa.rutaPatron
    ),
    GUIA(
        indice = 2,
        rutaNavegacion = Pantalla.Guia.ruta,
        rutaPatron = Pantalla.Guia.ruta
    ),
    PERFIL(
        indice = 3,
        rutaNavegacion = Pantalla.Perfil.ruta,
        rutaPatron = Pantalla.Perfil.ruta
    );

    companion object {
        fun desdeIndice(indice: Int): PestanaPrincipal =
            entries.firstOrNull { it.indice == indice } ?: EXPLORAR

        fun desdeRuta(ruta: String?): PestanaPrincipal? {
            val rutaLimpia = ruta?.trim()?.takeIf(String::isNotEmpty) ?: return null
            return when {
                rutaLimpia == Pantalla.Explorar.ruta -> EXPLORAR
                esRutaMapa(rutaLimpia) -> MAPA
                rutaLimpia == Pantalla.Guia.ruta -> GUIA
                rutaLimpia == Pantalla.Perfil.ruta -> PERFIL
                else -> null
            }
        }
    }
}

internal enum class AccionNavegacionPestana {
    NINGUNA,
    VOLVER_A_EXPLORAR,
    VOLVER_A_PESTANA_EN_PILA,
    NAVEGAR_A_PESTANA
}

internal fun esRutaMapa(ruta: String?): Boolean {
    val rutaLimpia = ruta?.trim() ?: return false
    return rutaLimpia == Pantalla.Mapa.ruta ||
        rutaLimpia == Pantalla.Mapa.rutaPatron ||
        rutaLimpia.startsWith("${Pantalla.Mapa.ruta}?")
}

internal fun esRutaPestanaPrincipal(ruta: String?): Boolean =
    PestanaPrincipal.desdeRuta(ruta) != null

internal fun debeMostrarBarraInferior(ruta: String?): Boolean =
    ruta == null || esRutaPestanaPrincipal(ruta)

internal fun resolverIndiceBarraInferior(ruta: String?): Int =
    PestanaPrincipal.desdeRuta(ruta)?.indice ?: PestanaPrincipal.EXPLORAR.indice

internal fun resolverAccionNavegacionPestana(
    rutaActual: String?,
    destino: PestanaPrincipal,
    destinoPresenteEnPila: Boolean
): AccionNavegacionPestana {
    val pestanaActual = PestanaPrincipal.desdeRuta(rutaActual)
    if (pestanaActual == destino) {
        return AccionNavegacionPestana.NINGUNA
    }
    return when {
        destino == PestanaPrincipal.EXPLORAR -> AccionNavegacionPestana.VOLVER_A_EXPLORAR
        destinoPresenteEnPila -> AccionNavegacionPestana.VOLVER_A_PESTANA_EN_PILA
        else -> AccionNavegacionPestana.NAVEGAR_A_PESTANA
    }
}

/**
 * Cambia entre las 4 pestañas principales sin usar `saveState`/`restoreState` sobre un grafo plano,
 * evitando que `NavController` restaure pilas contaminadas o destruya/reutilice la entrada de Mapa.
 */
internal fun navegarAPestana(
    controlador: NavHostController,
    destino: PestanaPrincipal
) {
    val rutaActual = controlador.currentDestination?.route
    val accion = resolverAccionNavegacionPestana(
        rutaActual = rutaActual,
        destino = destino,
        destinoPresenteEnPila = false
    )
    if (accion == AccionNavegacionPestana.NINGUNA) {
        return
    }

    if (destino == PestanaPrincipal.EXPLORAR) {
        val volvioAExplorar = controlador.popBackStack(
            route = Pantalla.Explorar.ruta,
            inclusive = false
        )
        if (!volvioAExplorar) {
            controlador.navigate(Pantalla.Explorar.ruta) {
                popUpTo(Pantalla.Explorar.ruta) {
                    inclusive = true
                    saveState = false
                }
                launchSingleTop = true
                restoreState = false
            }
        }
        return
    }

    // Si el usuario estaba en un detalle sobre esta misma pestaña, hace pop limpio a su raíz
    val volvioAPestanaEnPila = controlador.popBackStack(
        route = destino.rutaPatron,
        inclusive = false
    )
    if (volvioAPestanaEnPila) {
        return
    }

    controlador.navigate(destino.rutaNavegacion) {
        popUpTo(Pantalla.Explorar.ruta) {
            inclusive = false
            saveState = false
        }
        launchSingleTop = true
        restoreState = false
    }
}

/**
 * Abre la pestaña Mapa enfocando coordenadas explícitas desde pantallas de detalle
 * (`DetalleLugarScreen`, `DetalleExperienciaScreen`) limpiando la pila hasta `Explorar`
 * para no apilar `Mapa` encima de `Explorar` ni de `Guía`.
 */
internal fun navegarAMapaConFoco(
    controlador: NavHostController,
    lat: Double,
    lng: Double,
    zoom: Float? = null
) {
    val rutaMapa = Pantalla.Mapa.crearRuta(
        lat = lat,
        lng = lng,
        zoom = zoom
    )
    controlador.navigate(rutaMapa) {
        popUpTo(Pantalla.Explorar.ruta) {
            inclusive = false
            saveState = false
        }
        launchSingleTop = true
        restoreState = false
    }
}
