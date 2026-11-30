package com.turismap.app.data

import androidx.compose.runtime.Composable
import com.turismap.app.data.models.Atractivo
import com.turismap.app.data.models.AtractivoPublico
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import turismap.shared.generated.resources.Res
import turismap.shared.generated.resources.atractivo_canopy_apaneca_desc
import turismap.shared.generated.resources.atractivo_canopy_apaneca_titulo
import turismap.shared.generated.resources.atractivo_ceiba_salcoatitan_desc
import turismap.shared.generated.resources.atractivo_ceiba_salcoatitan_titulo
import turismap.shared.generated.resources.atractivo_cerro_aguila_desc
import turismap.shared.generated.resources.atractivo_cerro_aguila_titulo
import turismap.shared.generated.resources.atractivo_chorros_calera_desc
import turismap.shared.generated.resources.atractivo_chorros_calera_titulo
import turismap.shared.generated.resources.atractivo_cordillera_apaneca_desc
import turismap.shared.generated.resources.atractivo_cordillera_apaneca_titulo
import turismap.shared.generated.resources.atractivo_cristo_negro_desc
import turismap.shared.generated.resources.atractivo_cristo_negro_titulo
import turismap.shared.generated.resources.atractivo_farolitos_desc
import turismap.shared.generated.resources.atractivo_farolitos_titulo
import turismap.shared.generated.resources.atractivo_festival_gastronomico_desc
import turismap.shared.generated.resources.atractivo_festival_gastronomico_titulo
import turismap.shared.generated.resources.atractivo_festival_yuca_desc
import turismap.shared.generated.resources.atractivo_festival_yuca_titulo
import turismap.shared.generated.resources.atractivo_fincas_miradores_desc
import turismap.shared.generated.resources.atractivo_fincas_miradores_titulo
import turismap.shared.generated.resources.atractivo_galerias_esculturas_desc
import turismap.shared.generated.resources.atractivo_galerias_esculturas_titulo
import turismap.shared.generated.resources.atractivo_golondrinera_desc
import turismap.shared.generated.resources.atractivo_golondrinera_titulo
import turismap.shared.generated.resources.atractivo_iglesia_san_juan_desc
import turismap.shared.generated.resources.atractivo_iglesia_san_juan_titulo
import turismap.shared.generated.resources.atractivo_laberinto_cipreses_desc
import turismap.shared.generated.resources.atractivo_laberinto_cipreses_titulo
import turismap.shared.generated.resources.atractivo_laguna_ninfas_desc
import turismap.shared.generated.resources.atractivo_laguna_ninfas_titulo
import turismap.shared.generated.resources.atractivo_laguna_verde_desc
import turismap.shared.generated.resources.atractivo_laguna_verde_titulo
import turismap.shared.generated.resources.atractivo_mercado_nocturno_desc
import turismap.shared.generated.resources.atractivo_mercado_nocturno_titulo
import turismap.shared.generated.resources.atractivo_mirador_la_cruz_desc
import turismap.shared.generated.resources.atractivo_mirador_la_cruz_titulo
import turismap.shared.generated.resources.atractivo_murales_ataco_desc
import turismap.shared.generated.resources.atractivo_murales_ataco_titulo
import turismap.shared.generated.resources.atractivo_parque_central_desc
import turismap.shared.generated.resources.atractivo_parque_central_titulo
import turismap.shared.generated.resources.atractivo_piscinas_atzumpa_desc
import turismap.shared.generated.resources.atractivo_piscinas_atzumpa_titulo
import turismap.shared.generated.resources.atractivo_siete_cascadas_desc
import turismap.shared.generated.resources.atractivo_siete_cascadas_titulo
import turismap.shared.generated.resources.atractivo_talleres_mimbre_desc
import turismap.shared.generated.resources.atractivo_talleres_mimbre_titulo
import turismap.shared.generated.resources.atractivo_telares_palanca_desc
import turismap.shared.generated.resources.atractivo_telares_palanca_titulo
import turismap.shared.generated.resources.atractivo_templo_san_miguel_desc
import turismap.shared.generated.resources.atractivo_templo_san_miguel_titulo

private enum class AtractivoCatalogado(
    val tituloRes: StringResource,
    val descRes: StringResource
) {
    CORDILLERA_APANECA(Res.string.atractivo_cordillera_apaneca_titulo, Res.string.atractivo_cordillera_apaneca_desc),
    MIRADOR_LA_CRUZ(Res.string.atractivo_mirador_la_cruz_titulo, Res.string.atractivo_mirador_la_cruz_desc),
    LAGUNA_VERDE(Res.string.atractivo_laguna_verde_titulo, Res.string.atractivo_laguna_verde_desc),
    CHORROS_CALERA(Res.string.atractivo_chorros_calera_titulo, Res.string.atractivo_chorros_calera_desc),
    CERRO_EL_AGUILA(Res.string.atractivo_cerro_aguila_titulo, Res.string.atractivo_cerro_aguila_desc),
    MURALES_ATACO(Res.string.atractivo_murales_ataco_titulo, Res.string.atractivo_murales_ataco_desc),
    FINCAS_MIRADORES(Res.string.atractivo_fincas_miradores_titulo, Res.string.atractivo_fincas_miradores_desc),
    TELARES_PALANCA(Res.string.atractivo_telares_palanca_titulo, Res.string.atractivo_telares_palanca_desc),
    PISCINAS_ATZUMPA(Res.string.atractivo_piscinas_atzumpa_titulo, Res.string.atractivo_piscinas_atzumpa_desc),
    FAROLITOS(Res.string.atractivo_farolitos_titulo, Res.string.atractivo_farolitos_desc),
    LABERINTO_CIPRESES(Res.string.atractivo_laberinto_cipreses_titulo, Res.string.atractivo_laberinto_cipreses_desc),
    LAGUNA_NINFAS(Res.string.atractivo_laguna_ninfas_titulo, Res.string.atractivo_laguna_ninfas_desc),
    CANOPY_APANECA(Res.string.atractivo_canopy_apaneca_titulo, Res.string.atractivo_canopy_apaneca_desc),
    FESTIVAL_GASTRONOMICO(Res.string.atractivo_festival_gastronomico_titulo, Res.string.atractivo_festival_gastronomico_desc),
    SIETE_CASCADAS(Res.string.atractivo_siete_cascadas_titulo, Res.string.atractivo_siete_cascadas_desc),
    CRISTO_NEGRO(Res.string.atractivo_cristo_negro_titulo, Res.string.atractivo_cristo_negro_desc),
    CEIBA_SALCOATITAN(Res.string.atractivo_ceiba_salcoatitan_titulo, Res.string.atractivo_ceiba_salcoatitan_desc),
    FESTIVAL_YUCA(Res.string.atractivo_festival_yuca_titulo, Res.string.atractivo_festival_yuca_desc),
    TEMPLO_SAN_MIGUEL(Res.string.atractivo_templo_san_miguel_titulo, Res.string.atractivo_templo_san_miguel_desc),
    GALERIAS_ESCULTURAS(Res.string.atractivo_galerias_esculturas_titulo, Res.string.atractivo_galerias_esculturas_desc),
    MERCADO_NOCTURNO(Res.string.atractivo_mercado_nocturno_titulo, Res.string.atractivo_mercado_nocturno_desc),
    TALLERES_MIMBRE(Res.string.atractivo_talleres_mimbre_titulo, Res.string.atractivo_talleres_mimbre_desc),
    IGLESIA_SAN_JUAN(Res.string.atractivo_iglesia_san_juan_titulo, Res.string.atractivo_iglesia_san_juan_desc),
    GOLONDRINERA(Res.string.atractivo_golondrinera_titulo, Res.string.atractivo_golondrinera_desc),
    PARQUE_CENTRAL(Res.string.atractivo_parque_central_titulo, Res.string.atractivo_parque_central_desc);

    companion object {
        fun buscar(id: String?, titulo: String?): AtractivoCatalogado? {
            val idNorm = normalizarClaveLocalizacion(id)
            when (idNorm) {
                "seed cordillera apaneca" -> return CORDILLERA_APANECA
                "seed mirador la cruz ataco" -> return MIRADOR_LA_CRUZ
                "seed laguna verde apaneca" -> return LAGUNA_VERDE
                "seed chorros la calera juayua" -> return CHORROS_CALERA
                "seed cerro el aguila juayua" -> return CERRO_EL_AGUILA
            }

            val t = normalizarClaveLocalizacion(titulo)
            if (t.isEmpty()) return null

            return when {
                t.contains("laberinto") || t.contains("albania") -> LABERINTO_CIPRESES
                t.contains("laguna verde") -> LAGUNA_VERDE
                t.contains("ninfa") -> LAGUNA_NINFAS
                t.contains("tirolesa") || t.contains("tirolina") || t.contains("canopy") -> CANOPY_APANECA
                t.contains("cordillera") && t.contains("apaneca") -> CORDILLERA_APANECA
                t.contains("mirador") && t.contains("cruz") -> MIRADOR_LA_CRUZ
                t.contains("calera") -> CHORROS_CALERA
                t.contains("cerro") && t.contains("aguila") -> CERRO_EL_AGUILA
                t.contains("mural") || t.contains("empedrad") -> MURALES_ATACO
                (t.contains("finca") && (t.contains("mirador") || t.contains("cafe"))) ||
                    t == "el carmen" || t.contains("beneficio el carmen") -> FINCAS_MIRADORES
                t.contains("telar") -> TELARES_PALANCA
                t.contains("atzumpa") -> PISCINAS_ATZUMPA
                t.contains("farolito") -> FAROLITOS
                (t.contains("festival") || t.contains("feria")) && t.contains("gastronom") -> FESTIVAL_GASTRONOMICO
                t.contains("siete cascadas") || t.contains("7 cascadas") -> SIETE_CASCADAS
                t.contains("cristo negro") || t.contains("santa lucia") -> CRISTO_NEGRO
                t.contains("ceiba") -> CEIBA_SALCOATITAN
                t.contains("yuca") -> FESTIVAL_YUCA
                t.contains("san miguel") -> TEMPLO_SAN_MIGUEL
                t.contains("galeria") || t.contains("escultura") || t.contains("mosaico") -> GALERIAS_ESCULTURAS
                t.contains("mercado nocturno") -> MERCADO_NOCTURNO
                t.contains("mimbre") || t.contains("tule") -> TALLERES_MIMBRE
                t.contains("san juan") -> IGLESIA_SAN_JUAN
                t.contains("golondrinera") -> GOLONDRINERA
                t.contains("parque central") || t.contains("fray rafael campos") -> PARQUE_CENTRAL
                else -> null
            }
        }
    }
}

@Composable
internal fun Atractivo.tituloLocalizado(): String =
    resolverTextoNarrativoFirestore(
        textoFirestore = titulo,
        recursoLocalizado = AtractivoCatalogado.buscar(id = id, titulo = titulo)?.tituloRes
    )

@Composable
internal fun Atractivo.descripcionLocalizada(): String =
    resolverTextoNarrativoFirestore(
        textoFirestore = descripcion,
        recursoLocalizado = AtractivoCatalogado.buscar(id = id, titulo = titulo)?.descRes
    )

@Composable
internal fun Atractivo.etiquetaLocalizada(): String =
    localizarEtiquetaAtractivo(etiqueta)

@Composable
internal fun Atractivo.accionLocalizada(): String =
    localizarAccionAtractivo(accion)

@Composable
internal fun AtractivoPublico.nombreLocalizado(): String =
    resolverTextoNarrativoFirestore(
        textoFirestore = nombre,
        recursoLocalizado = AtractivoCatalogado.buscar(id = id, titulo = nombre)?.tituloRes
    )

@Composable
internal fun AtractivoPublico.descripcionLocalizada(respaldoVacio: String): String {
    val esIngles = esIdiomaInglesActivo()
    val catalogado = AtractivoCatalogado.buscar(id = id, titulo = nombre)
    val limpia = descripcion.trim()
    return if (esIngles) {
        if (catalogado != null) {
            stringResource(catalogado.descRes)
        } else {
            limpia.ifBlank { respaldoVacio }
        }
    } else {
        limpia.ifBlank {
            catalogado?.let { stringResource(it.descRes) } ?: respaldoVacio
        }
    }
}
