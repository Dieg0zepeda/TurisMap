package com.turismap.app.navegacion

sealed class Pantalla(val ruta: String) {
    object Explorar : Pantalla("explorar")
    object Mapa : Pantalla("mapa") {
        const val rutaPatron = "mapa?lat={lat}&lng={lng}&zoom={zoom}"

        fun crearRuta(
            lat: Double? = null,
            lng: Double? = null,
            zoom: Float? = null
        ): String {
            if (lat == null || lng == null || !lat.isFinite() || !lng.isFinite()) {
                return ruta
            }
            val zoomValido = zoom?.takeIf(Float::isFinite)
            return if (zoomValido != null) {
                "$ruta?lat=$lat&lng=$lng&zoom=$zoomValido"
            } else {
                "$ruta?lat=$lat&lng=$lng"
            }
        }
    }
    object Guia : Pantalla("guia")
    object Perfil : Pantalla("perfil")
    object Notificaciones : Pantalla("notificaciones")
    object PlanesComercio : Pantalla("planes_comercio")
    object RegistroComercio : Pantalla("registro_comercio/{planId}") {
        fun crearRuta(planId: String) = "registro_comercio/$planId"
    }

    // RUTA DINÁMICA
    object DetalleLugar : Pantalla("detalle_lugar/{lugarId}") {
        fun crearRuta(lugarId: String) = "detalle_lugar/$lugarId"
    }

    object DetalleExperiencia : Pantalla("detalle_experiencia/{comercioId}") {
        fun crearRuta(comercioId: String) = "detalle_experiencia/$comercioId"
    }
}