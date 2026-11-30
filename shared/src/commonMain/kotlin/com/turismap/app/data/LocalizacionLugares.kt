package com.turismap.app.data

import androidx.compose.runtime.Composable
import com.turismap.app.data.models.Lugar
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import turismap.shared.generated.resources.Res
import turismap.shared.generated.resources.atractivo_accion_como_llegar
import turismap.shared.generated.resources.atractivo_accion_conocer_mas
import turismap.shared.generated.resources.atractivo_accion_explorar
import turismap.shared.generated.resources.atractivo_accion_ver_atraccion
import turismap.shared.generated.resources.atractivo_accion_ver_detalles
import turismap.shared.generated.resources.atractivo_accion_ver_festividad
import turismap.shared.generated.resources.atractivo_accion_ver_fincas
import turismap.shared.generated.resources.atractivo_accion_ver_galerias
import turismap.shared.generated.resources.atractivo_accion_ver_gastronomia
import turismap.shared.generated.resources.atractivo_accion_ver_recorrido
import turismap.shared.generated.resources.atractivo_accion_ver_talleres
import turismap.shared.generated.resources.atractivo_accion_ver_tour
import turismap.shared.generated.resources.atractivo_tag_arte_cultura
import turismap.shared.generated.resources.atractivo_tag_artesanias
import turismap.shared.generated.resources.atractivo_tag_aventura
import turismap.shared.generated.resources.atractivo_tag_aventura_ocio
import turismap.shared.generated.resources.atractivo_tag_cafe
import turismap.shared.generated.resources.atractivo_tag_cascadas_pozas
import turismap.shared.generated.resources.atractivo_tag_cultura
import turismap.shared.generated.resources.atractivo_tag_gastronomia
import turismap.shared.generated.resources.atractivo_tag_mirador
import turismap.shared.generated.resources.atractivo_tag_naturaleza
import turismap.shared.generated.resources.atractivo_tag_senderismo
import turismap.shared.generated.resources.detalle_lugar_mejor_temporada_titulo
import turismap.shared.generated.resources.detalle_lugar_temporada_momento
import turismap.shared.generated.resources.detalle_lugar_temporada_tradicion
import turismap.shared.generated.resources.idioma_codigo_activo
import turismap.shared.generated.resources.lugar_apaneca_clima
import turismap.shared.generated.resources.lugar_apaneca_historia
import turismap.shared.generated.resources.lugar_apaneca_subtitulo
import turismap.shared.generated.resources.lugar_apaneca_temporada
import turismap.shared.generated.resources.lugar_ataco_clima
import turismap.shared.generated.resources.lugar_ataco_historia
import turismap.shared.generated.resources.lugar_ataco_subtitulo
import turismap.shared.generated.resources.lugar_ataco_temporada
import turismap.shared.generated.resources.lugar_juayua_clima
import turismap.shared.generated.resources.lugar_juayua_historia
import turismap.shared.generated.resources.lugar_juayua_subtitulo
import turismap.shared.generated.resources.lugar_juayua_temporada
import turismap.shared.generated.resources.lugar_nahuizalco_clima
import turismap.shared.generated.resources.lugar_nahuizalco_historia
import turismap.shared.generated.resources.lugar_nahuizalco_subtitulo
import turismap.shared.generated.resources.lugar_nahuizalco_temporada
import turismap.shared.generated.resources.lugar_salcoatitan_clima
import turismap.shared.generated.resources.lugar_salcoatitan_historia
import turismap.shared.generated.resources.lugar_salcoatitan_subtitulo
import turismap.shared.generated.resources.lugar_salcoatitan_temporada

private val REGEX_PREFIJO_TEMPERATURA = Regex("^(\\d+(?:[.,]\\d+)?\\s*°\\s*[CFcf])")

internal fun normalizarClaveLocalizacion(texto: String?): String {
    val limpio = texto
        ?.replace("→", " ")
        ?.replace("->", " ")
        ?.trim()
        ?.lowercase()
        .orEmpty()
    if (limpio.isEmpty()) return ""

    val sb = StringBuilder(limpio.length)
    var espacioPendiente = false
    for (caracter in limpio) {
        if (caracter.isWhitespace() || caracter == '_' || caracter == '-') {
            if (sb.isNotEmpty()) espacioPendiente = true
            continue
        }
        if (espacioPendiente) {
            sb.append(' ')
            espacioPendiente = false
        }
        sb.append(
            when (caracter) {
                'á', 'à', 'ä', 'â' -> 'a'
                'é', 'è', 'ë', 'ê' -> 'e'
                'í', 'ì', 'ï', 'î' -> 'i'
                'ó', 'ò', 'ö', 'ô' -> 'o'
                'ú', 'ù', 'ü', 'û' -> 'u'
                'ñ' -> 'n'
                else -> caracter
            }
        )
    }
    return sb.toString()
}

@Composable
internal fun esIdiomaInglesActivo(): Boolean =
    stringResource(Res.string.idioma_codigo_activo).equals("en", ignoreCase = true)

@Composable
internal fun resolverTextoNarrativoFirestore(
    textoFirestore: String?,
    recursoLocalizado: StringResource?,
    esIngles: Boolean = esIdiomaInglesActivo()
): String {
    val limpio = textoFirestore?.trim().orEmpty()
    return if (esIngles) {
        if (recursoLocalizado != null) stringResource(recursoLocalizado) else limpio
    } else {
        if (limpio.isNotEmpty()) limpio else recursoLocalizado?.let { stringResource(it) }.orEmpty()
    }
}

private enum class PuebloRutaCatalogado(
    val subtituloRes: StringResource,
    val climaRes: StringResource,
    val historiaRes: StringResource,
    val temporadaDescRes: StringResource
) {
    ATACO(
        subtituloRes = Res.string.lugar_ataco_subtitulo,
        climaRes = Res.string.lugar_ataco_clima,
        historiaRes = Res.string.lugar_ataco_historia,
        temporadaDescRes = Res.string.lugar_ataco_temporada
    ),
    APANECA(
        subtituloRes = Res.string.lugar_apaneca_subtitulo,
        climaRes = Res.string.lugar_apaneca_clima,
        historiaRes = Res.string.lugar_apaneca_historia,
        temporadaDescRes = Res.string.lugar_apaneca_temporada
    ),
    JUAYUA(
        subtituloRes = Res.string.lugar_juayua_subtitulo,
        climaRes = Res.string.lugar_juayua_clima,
        historiaRes = Res.string.lugar_juayua_historia,
        temporadaDescRes = Res.string.lugar_juayua_temporada
    ),
    SALCOATITAN(
        subtituloRes = Res.string.lugar_salcoatitan_subtitulo,
        climaRes = Res.string.lugar_salcoatitan_clima,
        historiaRes = Res.string.lugar_salcoatitan_historia,
        temporadaDescRes = Res.string.lugar_salcoatitan_temporada
    ),
    NAHUIZALCO(
        subtituloRes = Res.string.lugar_nahuizalco_subtitulo,
        climaRes = Res.string.lugar_nahuizalco_clima,
        historiaRes = Res.string.lugar_nahuizalco_historia,
        temporadaDescRes = Res.string.lugar_nahuizalco_temporada
    );

    companion object {
        fun desde(lugar: Lugar): PuebloRutaCatalogado? =
            porClave(lugar.id) ?: porClave(lugar.nombre)

        private fun porClave(referencia: String?): PuebloRutaCatalogado? {
            val clave = normalizarClaveLocalizacion(referencia)
            if (clave.isEmpty()) return null
            return when {
                clave == "ataco" || clave == "concepcion de ataco" || clave.contains("ataco") -> ATACO
                clave == "apaneca" || clave.contains("apaneca") -> APANECA
                clave == "juayua" || clave.contains("juayua") -> JUAYUA
                clave == "salcoatitan" || clave.contains("salcoatitan") -> SALCOATITAN
                clave == "nahuizalco" || clave.contains("nahuizalco") -> NAHUIZALCO
                else -> null
            }
        }
    }
}

@Composable
internal fun Lugar.subtituloLocalizado(): String =
    resolverTextoNarrativoFirestore(
        textoFirestore = subtitulo,
        recursoLocalizado = PuebloRutaCatalogado.desde(this)?.subtituloRes
    )

@Composable
internal fun Lugar.climaLocalizado(): String {
    val esIngles = esIdiomaInglesActivo()
    val pueblo = PuebloRutaCatalogado.desde(this)
    val limpio = clima.trim()
    if (!esIngles) {
        return limpio.ifEmpty { pueblo?.let { stringResource(it.climaRes) }.orEmpty() }
    }
    val recurso = pueblo?.climaRes ?: return limpio
    val baseIngles = stringResource(recurso)
    val tempViva = REGEX_PREFIJO_TEMPERATURA.find(limpio)?.value
    return if (tempViva != null && REGEX_PREFIJO_TEMPERATURA.containsMatchIn(baseIngles)) {
        REGEX_PREFIJO_TEMPERATURA.replaceFirst(baseIngles, tempViva.uppercase())
    } else {
        baseIngles
    }
}

@Composable
internal fun Lugar.historiaLocalizada(): String =
    resolverTextoNarrativoFirestore(
        textoFirestore = historia,
        recursoLocalizado = PuebloRutaCatalogado.desde(this)?.historiaRes
    )

@Composable
internal fun Lugar.mejorTemporadaDescLocalizada(): String =
    resolverTextoNarrativoFirestore(
        textoFirestore = mejorTemporadaDesc,
        recursoLocalizado = PuebloRutaCatalogado.desde(this)?.temporadaDescRes
    )

@Composable
internal fun Lugar.mejorTemporadaTituloLocalizado(): String {
    val norm = normalizarClaveLocalizacion(mejorTemporadaTitulo)
    val recurso = when {
        norm.isEmpty() || norm.contains("mejor temporada") || norm.contains("best season") ->
            Res.string.detalle_lugar_mejor_temporada_titulo
        norm.contains("momento ideal") || norm.contains("best time") ->
            Res.string.detalle_lugar_temporada_momento
        norm.contains("tradicion popular") || norm.contains("local tradition") ->
            Res.string.detalle_lugar_temporada_tradicion
        else -> null
    }
    return if (recurso != null) stringResource(recurso) else mejorTemporadaTitulo.trim()
}

@Composable
internal fun localizarEtiquetaAtractivo(etiqueta: String?): String {
    val limpia = etiqueta?.trim().orEmpty()
    val norm = normalizarClaveLocalizacion(limpia)
    if (norm.isEmpty()) return ""
    val recurso = when {
        norm.contains("aventura") && norm.contains("ocio") -> Res.string.atractivo_tag_aventura_ocio
        norm.contains("sender") || norm.contains("caminat") || norm.contains("hiking") ->
            Res.string.atractivo_tag_senderismo
        norm.contains("cascad") || norm.contains("poza") || norm.contains("posa") ->
            Res.string.atractivo_tag_cascadas_pozas
        norm.contains("aventura") || norm.contains("deport") || norm.contains("barranqu") || norm.contains("canopy") ->
            Res.string.atractivo_tag_aventura
        norm.contains("mirador") || norm.contains("panoram") || norm.contains("viewpoint") ->
            Res.string.atractivo_tag_mirador
        norm.contains("gastronom") || norm.contains("cocina") || norm.contains("culinar") ->
            Res.string.atractivo_tag_gastronomia
        norm.contains("cafe") || norm.contains("coffee") ->
            Res.string.atractivo_tag_cafe
        norm.contains("artesan") || norm.contains("telar") || norm.contains("mimbre") ||
            norm.contains("tradicion") || norm.contains("tradiccion") ->
            Res.string.atractivo_tag_artesanias
        norm.contains("arte") || norm.contains("mural") ->
            Res.string.atractivo_tag_arte_cultura
        norm.contains("cultur") || norm.contains("patrimoni") || norm.contains("arquitect") ||
            norm.contains("histori") || norm.contains("sagrado") || norm.contains("septiembre") ||
            norm.contains("festiv") ->
            Res.string.atractivo_tag_cultura
        norm.contains("naturalez") || norm.contains("reserva") || norm.contains("ecotur") || norm.contains("bosque") ->
            Res.string.atractivo_tag_naturaleza
        else -> null
    }
    return if (recurso != null) stringResource(recurso) else limpia
}

@Composable
internal fun localizarAccionAtractivo(accion: String?): String {
    val limpiaSinFlecha = accion
        ?.replace("→", "")
        ?.replace("->", "")
        ?.trim()
        .orEmpty()
    val norm = normalizarClaveLocalizacion(limpiaSinFlecha)
    val recurso = when {
        norm.isEmpty() || norm.contains("atracci") || norm.contains("attraction") ->
            Res.string.atractivo_accion_ver_atraccion
        norm.contains("recorrido") || norm.contains("sendero") || norm.contains("ruta") || norm.contains("trail") ->
            Res.string.atractivo_accion_ver_recorrido
        norm.contains("como llegar") || norm.contains("ubicacion") || norm.contains("directions") ->
            Res.string.atractivo_accion_como_llegar
        norm.contains("finca") -> Res.string.atractivo_accion_ver_fincas
        norm.contains("taller") -> Res.string.atractivo_accion_ver_talleres
        norm.contains("galeria") -> Res.string.atractivo_accion_ver_galerias
        norm.contains("tour") -> Res.string.atractivo_accion_ver_tour
        norm.contains("platillo") || norm.contains("menu") || norm.contains("puesto") || norm.contains("gastronom") ->
            Res.string.atractivo_accion_ver_gastronomia
        norm.contains("festividad") || norm.contains("evento") || norm.contains("festival") ->
            Res.string.atractivo_accion_ver_festividad
        norm.contains("conocer") || norm.contains("historia") || norm.contains("templo") ||
            norm.contains("monumento") || norm.contains("iglesia") ->
            Res.string.atractivo_accion_conocer_mas
        norm.contains("explorar") || norm.contains("explore") ->
            Res.string.atractivo_accion_explorar
        norm.contains("precio") || norm.contains("detalle") ->
            Res.string.atractivo_accion_ver_detalles
        else -> null
    }
    return if (recurso != null) stringResource(recurso) else limpiaSinFlecha
}
