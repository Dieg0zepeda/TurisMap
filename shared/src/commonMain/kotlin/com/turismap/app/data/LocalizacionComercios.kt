package com.turismap.app.data

import androidx.compose.runtime.Composable
import com.turismap.app.data.repository.PlanComercio
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import turismap.shared.generated.resources.Res
import turismap.shared.generated.resources.comercio_cat_artesanias_souvenirs
import turismap.shared.generated.resources.comercio_cat_aventura_ecoturismo
import turismap.shared.generated.resources.comercio_cat_bar
import turismap.shared.generated.resources.comercio_cat_cafeteria
import turismap.shared.generated.resources.comercio_cat_hostal_hotel_cabanas
import turismap.shared.generated.resources.comercio_cat_restaurante
import turismap.shared.generated.resources.comercio_cat_restaurante_cafe
import turismap.shared.generated.resources.comercio_cat_tours_experiencias
import turismap.shared.generated.resources.comercio_cat_transporte
import turismap.shared.generated.resources.guia_categoria_alojamientos
import turismap.shared.generated.resources.guia_categoria_artesanias
import turismap.shared.generated.resources.guia_categoria_experiencias
import turismap.shared.generated.resources.guia_categoria_restaurantes
import turismap.shared.generated.resources.planes_basico_beneficio_1
import turismap.shared.generated.resources.planes_basico_beneficio_2
import turismap.shared.generated.resources.planes_basico_beneficio_3
import turismap.shared.generated.resources.planes_desc_basico
import turismap.shared.generated.resources.planes_desc_premium
import turismap.shared.generated.resources.planes_desc_socio
import turismap.shared.generated.resources.planes_nombre_basico
import turismap.shared.generated.resources.planes_nombre_premium
import turismap.shared.generated.resources.planes_nombre_socio
import turismap.shared.generated.resources.planes_periodicidad_anio
import turismap.shared.generated.resources.planes_periodicidad_dia
import turismap.shared.generated.resources.planes_periodicidad_mes
import turismap.shared.generated.resources.planes_periodicidad_semana
import turismap.shared.generated.resources.planes_periodicidad_unico
import turismap.shared.generated.resources.planes_premium_beneficio_1
import turismap.shared.generated.resources.planes_premium_beneficio_2
import turismap.shared.generated.resources.planes_premium_beneficio_3
import turismap.shared.generated.resources.planes_premium_beneficio_4
import turismap.shared.generated.resources.planes_socio_beneficio_1
import turismap.shared.generated.resources.planes_socio_beneficio_2
import turismap.shared.generated.resources.planes_socio_beneficio_3
import turismap.shared.generated.resources.planes_socio_beneficio_4

internal fun recursoCategoriaComercio(id: String?, etiquetaFirestore: String): StringResource? {
    val idNorm = normalizarClaveLocalizacion(id)
    val etiquetaNorm = normalizarClaveLocalizacion(etiquetaFirestore)
    val combinado = listOf(idNorm, etiquetaNorm).filter(String::isNotEmpty).joinToString(" ")
    if (combinado.isEmpty()) return null
    val tokens = combinado.split(' ').filter(String::isNotEmpty).toSet()

    val esRestaurante = combinado.contains("restauran") || combinado.contains("gastronom") ||
        combinado.contains("comida") || combinado.contains("pupuser") ||
        combinado.contains("parrill") || combinado.contains("comedor")
    val esCafe = combinado.contains("cafe") || combinado.contains("panader") ||
        combinado.contains("postre") || combinado.contains("reposter")
    val esAlojamiento = combinado.contains("hotel") || combinado.contains("hostal") ||
        combinado.contains("alojam") || combinado.contains("hosped") ||
        combinado.contains("posada") || combinado.contains("cabana") || combinado.contains("glamping")
    val esArtesania = combinado.contains("artesan") || combinado.contains("souvenir") ||
        combinado.contains("tienda") || combinado.contains("mercado") ||
        combinado.contains("taller") || combinado.contains("galeria")
    val esExperiencia = combinado.contains("atractiv") || combinado.contains("experienc") ||
        combinado.contains("tour") || combinado.contains("aventura") ||
        combinado.contains("ecoturismo") || combinado.contains("guia")

    return when {
        esRestaurante && esCafe -> Res.string.comercio_cat_restaurante_cafe
        esCafe -> Res.string.comercio_cat_cafeteria
        esRestaurante -> if (etiquetaNorm == "restaurantes" || idNorm == "restaurantes") {
            Res.string.guia_categoria_restaurantes
        } else {
            Res.string.comercio_cat_restaurante
        }
        esAlojamiento && combinado.contains("hostal") &&
            (combinado.contains("hotel") || combinado.contains("cabana")) ->
            Res.string.comercio_cat_hostal_hotel_cabanas
        esAlojamiento -> Res.string.guia_categoria_alojamientos
        esArtesania && combinado.contains("artesan") && combinado.contains("souvenir") ->
            Res.string.comercio_cat_artesanias_souvenirs
        esArtesania -> Res.string.guia_categoria_artesanias
        esExperiencia && combinado.contains("aventura") && combinado.contains("ecoturismo") ->
            Res.string.comercio_cat_aventura_ecoturismo
        esExperiencia && combinado.contains("tour") &&
            (combinado.contains("experienc") || combinado.contains("guia")) ->
            Res.string.comercio_cat_tours_experiencias
        esExperiencia && combinado.contains("aventura") && !combinado.contains("experienc") ->
            Res.string.comercio_cat_aventura_ecoturismo
        esExperiencia -> Res.string.guia_categoria_experiencias
        tokens.contains("bar") || tokens.contains("bares") ||
            combinado.contains("cervecer") || combinado.contains("coctel") ->
            Res.string.comercio_cat_bar
        combinado.contains("transporte") || combinado.contains("traslado") ->
            Res.string.comercio_cat_transporte
        else -> null
    }
}

@Composable
fun resolverCategoriaComercioLocalizada(id: String?, etiquetaFirestore: String): String {
    val respaldo = etiquetaFirestore.trim().ifEmpty { id?.trim().orEmpty() }
    val recurso = recursoCategoriaComercio(id = id, etiquetaFirestore = etiquetaFirestore)
    return if (recurso != null) stringResource(recurso) else respaldo
}

internal enum class TipoPlanComercioUi(val prioridadVisual: Int) {
    SOCIO(0),
    PREMIUM(1),
    BASICO(2),
    OTRO(3)
}

internal fun clasificarPlanComercio(
    planId: String?,
    nombre: String = "",
    precio: Double? = null
): TipoPlanComercioUi {
    val idNorm = planId?.trim()?.lowercase().orEmpty()
    val nombreNorm = normalizarClaveLocalizacion(nombre)
    return when {
        idNorm == "socio_turismap" -> TipoPlanComercioUi.SOCIO
        idNorm == "socio_premium" -> TipoPlanComercioUi.PREMIUM
        idNorm == "presencia_basica" -> TipoPlanComercioUi.BASICO
        nombreNorm.contains("premium") || precio == 25.0 -> TipoPlanComercioUi.PREMIUM
        nombreNorm.contains("socio") || precio == 15.0 -> TipoPlanComercioUi.SOCIO
        nombreNorm.contains("basic") || nombreNorm.contains("presencia") || precio == 5.0 ->
            TipoPlanComercioUi.BASICO
        else -> TipoPlanComercioUi.OTRO
    }
}

internal fun clasificarPlanComercio(plan: PlanComercio): TipoPlanComercioUi =
    clasificarPlanComercio(
        planId = plan.documentId,
        nombre = plan.nombre,
        precio = plan.precio
    )

@Composable
internal fun localizarPeriodicidadPlan(periodicidad: String): String {
    val limpia = periodicidad.trim().lowercase()
    if (limpia.isEmpty()) return ""
    val norm = normalizarClaveLocalizacion(limpia)
    val recurso = when (norm) {
        "mes", "mensual", "meses", "month", "monthly" -> Res.string.planes_periodicidad_mes
        "ano", "anio", "anual", "year", "yearly", "annual" -> Res.string.planes_periodicidad_anio
        "semana", "semanal", "week", "weekly" -> Res.string.planes_periodicidad_semana
        "dia", "diario", "day", "daily" -> Res.string.planes_periodicidad_dia
        "unico", "pago unico", "one time", "onetime" -> Res.string.planes_periodicidad_unico
        else -> null
    }
    return if (recurso != null) stringResource(recurso) else limpia
}

@Composable
internal fun nombrePlanComercioLocalizado(
    tipo: TipoPlanComercioUi,
    nombreFirestore: String
): String {
    val recurso = when (tipo) {
        TipoPlanComercioUi.BASICO -> Res.string.planes_nombre_basico
        TipoPlanComercioUi.SOCIO -> Res.string.planes_nombre_socio
        TipoPlanComercioUi.PREMIUM -> Res.string.planes_nombre_premium
        TipoPlanComercioUi.OTRO -> null
    }
    return if (recurso != null) stringResource(recurso) else nombreFirestore.trim()
}

@Composable
internal fun descripcionPlanComercioLocalizada(
    tipo: TipoPlanComercioUi,
    descripcionPropiaFirestore: String?
): String? {
    val limpia = descripcionPropiaFirestore?.trim()?.takeIf(String::isNotEmpty) ?: return null
    val recurso = when (tipo) {
        TipoPlanComercioUi.BASICO -> Res.string.planes_desc_basico
        TipoPlanComercioUi.SOCIO -> Res.string.planes_desc_socio
        TipoPlanComercioUi.PREMIUM -> Res.string.planes_desc_premium
        TipoPlanComercioUi.OTRO -> null
    }
    return resolverTextoNarrativoFirestore(
        textoFirestore = limpia,
        recursoLocalizado = recurso
    ).takeIf(String::isNotBlank)
}

@Composable
internal fun beneficiosPlanComercioLocalizados(
    tipo: TipoPlanComercioUi,
    beneficiosFirestore: List<String>
): List<String> {
    val esIngles = esIdiomaInglesActivo()
    val recursosPlan = when (tipo) {
        TipoPlanComercioUi.BASICO -> listOf(
            Res.string.planes_basico_beneficio_1,
            Res.string.planes_basico_beneficio_2,
            Res.string.planes_basico_beneficio_3
        )
        TipoPlanComercioUi.SOCIO -> listOf(
            Res.string.planes_socio_beneficio_1,
            Res.string.planes_socio_beneficio_2,
            Res.string.planes_socio_beneficio_3,
            Res.string.planes_socio_beneficio_4
        )
        TipoPlanComercioUi.PREMIUM -> listOf(
            Res.string.planes_premium_beneficio_1,
            Res.string.planes_premium_beneficio_2,
            Res.string.planes_premium_beneficio_3,
            Res.string.planes_premium_beneficio_4
        )
        TipoPlanComercioUi.OTRO -> null
    }
    return if (esIngles) {
        recursosPlan?.map { stringResource(it) } ?: beneficiosFirestore
    } else {
        if (beneficiosFirestore.isNotEmpty()) {
            beneficiosFirestore
        } else {
            recursosPlan?.map { stringResource(it) }.orEmpty()
        }
    }
}
