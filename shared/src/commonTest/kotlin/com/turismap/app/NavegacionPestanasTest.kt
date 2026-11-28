package com.turismap.app

import com.turismap.app.data.models.AtractivoPublico
import com.turismap.app.data.models.CategoriaAtractivoPublico
import com.turismap.app.data.models.Coordenada
import com.turismap.app.data.models.Lugar
import com.turismap.app.data.repository.Comercio
import com.turismap.app.navegacion.AccionNavegacionPestana
import com.turismap.app.navegacion.Pantalla
import com.turismap.app.navegacion.PestanaPrincipal
import com.turismap.app.navegacion.debeMostrarBarraInferior
import com.turismap.app.navegacion.esRutaMapa
import com.turismap.app.navegacion.esRutaPestanaPrincipal
import com.turismap.app.navegacion.resolverAccionNavegacionPestana
import com.turismap.app.navegacion.resolverIndiceBarraInferior
import com.turismap.app.screens.mapa.EstadoFiltrosMapa
import com.turismap.app.screens.mapa.FiltroMarcadoresMapa
import com.turismap.app.screens.mapa.MapaFiltrosCache
import com.turismap.app.screens.mapa.MarcadorMapa
import com.turismap.app.screens.mapa.filtrarMarcadoresPorCapa
import com.turismap.app.screens.mapa.resolverFiltrosParaFocoSinMarcador
import com.turismap.app.screens.mapa.resolverFiltrosParaMarcador
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NavegacionPestanasTest {

    @Test
    fun crearRutaMapaValidaCoordenadasYZoom() {
        assertEquals(
            "mapa?lat=13.8744&lng=-89.8453&zoom=16.5",
            Pantalla.Mapa.crearRuta(lat = 13.8744, lng = -89.8453, zoom = 16.5f)
        )
        assertEquals(
            "mapa?lat=13.8744&lng=-89.8453",
            Pantalla.Mapa.crearRuta(lat = 13.8744, lng = -89.8453, zoom = null)
        )
        assertEquals(
            "mapa?lat=13.8744&lng=-89.8453",
            Pantalla.Mapa.crearRuta(lat = 13.8744, lng = -89.8453, zoom = Float.NaN)
        )
        assertEquals("mapa", Pantalla.Mapa.crearRuta())
        assertEquals("mapa", Pantalla.Mapa.crearRuta(lat = Double.NaN, lng = -89.8453, zoom = 16f))
        assertEquals("mapa", Pantalla.Mapa.crearRuta(lat = 13.8744, lng = Double.POSITIVE_INFINITY, zoom = 16f))
    }

    @Test
    fun resuelvePestanaActivaYVisibilidadBarraInferiorSinFalsosPositivosPorPrefijo() {
        assertEquals(PestanaPrincipal.EXPLORAR, PestanaPrincipal.desdeRuta("explorar"))
        assertEquals(PestanaPrincipal.MAPA, PestanaPrincipal.desdeRuta("mapa"))
        assertEquals(PestanaPrincipal.MAPA, PestanaPrincipal.desdeRuta(Pantalla.Mapa.rutaPatron))
        assertEquals(
            PestanaPrincipal.MAPA,
            PestanaPrincipal.desdeRuta("mapa?lat=13.8744&lng=-89.8453&zoom=16.5")
        )
        assertEquals(PestanaPrincipal.GUIA, PestanaPrincipal.desdeRuta("guia"))
        assertEquals(PestanaPrincipal.PERFIL, PestanaPrincipal.desdeRuta("perfil"))

        // Rutas secundarias y posibles colisiones de prefijo NO deben resolverse como pestaña principal
        assertNull(PestanaPrincipal.desdeRuta(Pantalla.DetalleLugar.ruta))
        assertNull(PestanaPrincipal.desdeRuta(Pantalla.DetalleExperiencia.ruta))
        assertNull(PestanaPrincipal.desdeRuta(Pantalla.Notificaciones.ruta))
        assertNull(PestanaPrincipal.desdeRuta("mapa_extra"))
        assertNull(PestanaPrincipal.desdeRuta("explorar_detalle"))
        assertNull(PestanaPrincipal.desdeRuta("guia_filtro"))
        assertNull(PestanaPrincipal.desdeRuta("perfil_editar"))

        assertTrue(esRutaMapa("mapa"))
        assertTrue(esRutaMapa(Pantalla.Mapa.rutaPatron))
        assertTrue(esRutaMapa("mapa?lat=13.87&lng=-89.84&zoom=16.5"))
        assertFalse(esRutaMapa("mapa_extra"))
        assertFalse(esRutaMapa("detalle_lugar/ataco"))

        assertTrue(esRutaPestanaPrincipal("mapa?lat=13.87&lng=-89.84"))
        assertFalse(esRutaPestanaPrincipal("detalle_lugar/ataco"))
        assertTrue(debeMostrarBarraInferior(null))
        assertTrue(debeMostrarBarraInferior("mapa?lat=13.87&lng=-89.84"))
        assertFalse(debeMostrarBarraInferior("detalle_experiencia/cafe-1"))

        assertEquals(1, resolverIndiceBarraInferior("mapa?lat=13.87&lng=-89.84&zoom=16.5"))
        assertEquals(2, resolverIndiceBarraInferior("guia"))
        assertEquals(3, resolverIndiceBarraInferior("perfil"))
        assertEquals(0, resolverIndiceBarraInferior("detalle_lugar/ataco"))
    }

    @Test
    fun resuelveAccionesNavegacionDesdeMapaConArgumentosYDesdeDetalles() {
        val rutaMapaConFoco = "mapa?lat=13.8744&lng=-89.8453&zoom=16.5"

        // Estando en Mapa (con foco desde Explorar o Guía), pulsar cualquier otra pestaña siempre redirige
        assertEquals(
            AccionNavegacionPestana.VOLVER_A_EXPLORAR,
            resolverAccionNavegacionPestana(
                rutaActual = rutaMapaConFoco,
                destino = PestanaPrincipal.EXPLORAR,
                destinoPresenteEnPila = true
            )
        )
        assertEquals(
            AccionNavegacionPestana.NAVEGAR_A_PESTANA,
            resolverAccionNavegacionPestana(
                rutaActual = rutaMapaConFoco,
                destino = PestanaPrincipal.GUIA,
                destinoPresenteEnPila = false
            )
        )
        assertEquals(
            AccionNavegacionPestana.NAVEGAR_A_PESTANA,
            resolverAccionNavegacionPestana(
                rutaActual = rutaMapaConFoco,
                destino = PestanaPrincipal.PERFIL,
                destinoPresenteEnPila = false
            )
        )
        assertEquals(
            AccionNavegacionPestana.NINGUNA,
            resolverAccionNavegacionPestana(
                rutaActual = rutaMapaConFoco,
                destino = PestanaPrincipal.MAPA,
                destinoPresenteEnPila = true
            )
        )

        // Estando en un detalle sobre Guía o Explorar, pulsar la misma pestaña hace pop limpio a su raíz
        assertEquals(
            AccionNavegacionPestana.VOLVER_A_PESTANA_EN_PILA,
            resolverAccionNavegacionPestana(
                rutaActual = Pantalla.DetalleExperiencia.ruta,
                destino = PestanaPrincipal.GUIA,
                destinoPresenteEnPila = true
            )
        )
        assertEquals(
            AccionNavegacionPestana.VOLVER_A_EXPLORAR,
            resolverAccionNavegacionPestana(
                rutaActual = Pantalla.DetalleLugar.ruta,
                destino = PestanaPrincipal.EXPLORAR,
                destinoPresenteEnPila = true
            )
        )
    }

    @Test
    fun resolverFiltrosGarantizaVisibilidadDePinesAlEnfocarMarcadorYConservaCapasCoherentes() {
        val destinoAtaco = MarcadorMapa.Destino(
            Lugar(
                id = "ataco",
                nombre = "Concepción de Ataco",
                ubicacionCoordenadas = Coordenada(13.8703, -89.8483)
            )
        )
        val comercioCafe = MarcadorMapa.Comercio(
            comercio = Comercio(
                id = "cafe-1",
                lugarId = "ataco",
                nombre = "Café del Portal",
                categoria = "cafeteria",
                coordenadas = Coordenada(13.8708, -89.8479)
            ),
            etiquetaCategoria = "Cafetería",
            nombreMunicipio = "Concepción de Ataco",
            coordenadas = Coordenada(13.8708, -89.8479)
        )
        val atractivoMirador = MarcadorMapa.AtractivoPublico(
            AtractivoPublico(
                id = "mirador-cruz",
                nombre = "Mirador de La Cruz",
                categoria = CategoriaAtractivoPublico.MIRADOR.claveFirestore,
                coordenadas = Coordenada(13.8744, -89.8453),
                municipio = "Concepción de Ataco",
                lugarId = "ataco"
            )
        )

        // Si el usuario estaba filtrando solo DESTINOS y abre "Ver en Mapa" de un comercio, amplía a TODOS
        val filtroParaComercio = resolverFiltrosParaMarcador(
            estadoActual = EstadoFiltrosMapa(FiltroMarcadoresMapa.DESTINOS),
            marcador = comercioCafe
        )
        assertEquals(EstadoFiltrosMapa(FiltroMarcadoresMapa.TODOS, null), filtroParaComercio)

        // Si el usuario ya filtraba COMERCIOS, mantiene su filtro real porque el comercio ya es visible
        val filtroComerciosCoherente = resolverFiltrosParaMarcador(
            estadoActual = EstadoFiltrosMapa(FiltroMarcadoresMapa.COMERCIOS),
            marcador = comercioCafe
        )
        assertEquals(EstadoFiltrosMapa(FiltroMarcadoresMapa.COMERCIOS, null), filtroComerciosCoherente)

        // Si filtraba ATRACTIVOS -> LAGUNA y enfoca un MIRADOR, conserva capa ATRACTIVOS y limpia la subcategoría
        val filtroSubcategoriaAjustada = resolverFiltrosParaMarcador(
            estadoActual = EstadoFiltrosMapa(
                filtro = FiltroMarcadoresMapa.ATRACTIVOS,
                categoriaAtractivo = CategoriaAtractivoPublico.LAGUNA
            ),
            marcador = atractivoMirador
        )
        assertEquals(
            EstadoFiltrosMapa(FiltroMarcadoresMapa.ATRACTIVOS, null),
            filtroSubcategoriaAjustada
        )

        val pinesVisibles = filtrarMarcadoresPorCapa(
            destinos = listOf(destinoAtaco),
            comercios = listOf(comercioCafe),
            atractivos = listOf(atractivoMirador),
            filtroCapa = filtroSubcategoriaAjustada.filtro,
            categoriaAtractivo = filtroSubcategoriaAjustada.categoriaAtractivo
        )
        assertTrue(pinesVisibles.any { it.idUnico == atractivoMirador.idUnico })

        // Sin coincidencia exacta (p. ej. atractivo embebido de municipio), abre capa TODOS para no dejar mapa vacío
        assertEquals(
            EstadoFiltrosMapa(FiltroMarcadoresMapa.TODOS, null),
            resolverFiltrosParaFocoSinMarcador(
                EstadoFiltrosMapa(FiltroMarcadoresMapa.COMERCIOS)
            )
        )
    }

    @Test
    fun mapaFiltrosCachePreservaPorUidYAislaEntreSesiones() {
        MapaFiltrosCache.limpiar()
        assertEquals(EstadoFiltrosMapa(), MapaFiltrosCache.obtener("uid-1"))

        val filtroUsuario1 = EstadoFiltrosMapa(
            filtro = FiltroMarcadoresMapa.ATRACTIVOS,
            categoriaAtractivo = CategoriaAtractivoPublico.MIRADOR
        )
        MapaFiltrosCache.guardar("uid-1", filtroUsuario1)

        assertEquals(filtroUsuario1, MapaFiltrosCache.obtener("uid-1"))
        assertEquals(EstadoFiltrosMapa(), MapaFiltrosCache.obtener("uid-2"))

        MapaFiltrosCache.limpiar()
        assertEquals(EstadoFiltrosMapa(), MapaFiltrosCache.obtener("uid-1"))
    }
}
