package com.turismap.app.data.cloudinary

import com.turismap.app.components.normalizarUrlImagenHttps
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.getString
import turismap.shared.generated.resources.Res
import turismap.shared.generated.resources.repo_auth_error_sin_conexion
import turismap.shared.generated.resources.repo_cloudinary_error_archivo_grande
import turismap.shared.generated.resources.repo_cloudinary_error_demasiados_intentos
import turismap.shared.generated.resources.repo_cloudinary_error_formato_invalido
import turismap.shared.generated.resources.repo_cloudinary_error_no_soportado
import turismap.shared.generated.resources.repo_cloudinary_error_rechazada
import turismap.shared.generated.resources.repo_cloudinary_error_respuesta_invalida
import turismap.shared.generated.resources.repo_cloudinary_error_servicio
import turismap.shared.generated.resources.repo_error_ruta_imagen_invalida
import turismap.shared.generated.resources.repo_usuario_error_guardar_imagen

private val cloudinaryJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
}

@Serializable
internal data class CloudinaryUploadResponseDto(
    @SerialName("secure_url")
    val secureUrl: String? = null
)

@Serializable
internal data class CloudinaryErrorResponseDto(
    val error: CloudinaryErrorDetalleDto? = null
)

@Serializable
internal data class CloudinaryErrorDetalleDto(
    val message: String? = null
)

internal enum class CloudinaryErrorTipo {
    ARCHIVO_INVALIDO,
    ARCHIVO_MUY_GRANDE,
    FORMATO_NO_VALIDO,
    DEMASIADOS_INTENTOS,
    SERVICIO_NO_DISPONIBLE,
    RECHAZADA,
    RESPUESTA_INVALIDA,
    RED,
    NO_SOPORTADO,
    DESCONOCIDO
}

class CloudinaryUploadException(
    message: String,
    cause: Throwable? = null
) : IllegalStateException(message, cause)

internal sealed interface OrigenImagenLocal {
    data class ArchivoLocal(val rutaAbsoluta: String) : OrigenImagenLocal
    data class UriContenido(val uri: String) : OrigenImagenLocal
}

/**
 * Clasifica y normaliza la referencia local de una imagen aceptando:
 * - URIs `file://...` (incluyendo `file:///...`, `file://localhost/...` y `file:/...`)
 * - Rutas absolutas del sistema de archivos (`/data/...`)
 * - URIs `content://...` para lectura con `ContentResolver`
 */
internal fun resolverOrigenImagenLocal(uriLocal: String): OrigenImagenLocal? {
    val limpia = uriLocal.trim()
    if (limpia.isEmpty()) return null
    return when {
        limpia.startsWith("content://", ignoreCase = true) -> {
            if (limpia.length <= "content://".length) null else OrigenImagenLocal.UriContenido(limpia)
        }

        limpia.startsWith("file://", ignoreCase = true) -> {
            val sinEsquema = limpia.substring("file://".length)
            val sinAutoridadLocal = if (sinEsquema.startsWith("localhost/", ignoreCase = true)) {
                sinEsquema.substring("localhost".length)
            } else {
                sinEsquema
            }
            val ruta = decodificarPorcentajeRuta(
                sinAutoridadLocal.substringBefore('?').substringBefore('#')
            )
            ruta.takeIf { it.startsWith("/") && it.length > 1 }
                ?.let(OrigenImagenLocal::ArchivoLocal)
        }

        limpia.startsWith("file:/", ignoreCase = true) -> {
            val ruta = decodificarPorcentajeRuta(
                limpia.substring("file:".length).substringBefore('?').substringBefore('#')
            )
            ruta.takeIf { it.startsWith("/") && it.length > 1 }
                ?.let(OrigenImagenLocal::ArchivoLocal)
        }

        limpia.startsWith("/") -> {
            limpia.takeIf { it.length > 1 }?.let(OrigenImagenLocal::ArchivoLocal)
        }

        else -> null
    }
}

private fun decodificarPorcentajeRuta(ruta: String): String {
    if (!ruta.contains('%')) return ruta
    val resultado = StringBuilder(ruta.length)
    val bufferBytes = ArrayList<Byte>()
    fun volcarBytes() {
        if (bufferBytes.isNotEmpty()) {
            resultado.append(bufferBytes.toByteArray().decodeToString())
            bufferBytes.clear()
        }
    }
    var i = 0
    while (i < ruta.length) {
        if (ruta[i] == '%' && i + 2 < ruta.length) {
            val alto = ruta[i + 1].digitToIntOrNull(16)
            val bajo = ruta[i + 2].digitToIntOrNull(16)
            if (alto != null && bajo != null) {
                bufferBytes.add(((alto shl 4) or bajo).toByte())
                i += 3
                continue
            }
        }
        volcarBytes()
        resultado.append(ruta[i])
        i++
    }
    volcarBytes()
    return resultado.toString()
}

/**
 * Parsea la respuesta JSON de Cloudinary con `kotlinx.serialization`, extrae `secure_url`
 * y la valida mediante [normalizarUrlImagenHttps].
 */
internal fun extraerSecureUrlCloudinary(cuerpoRespuesta: String): String? {
    val cuerpoLimpio = cuerpoRespuesta.trim()
    if (cuerpoLimpio.isEmpty()) return null
    val dto = try {
        cloudinaryJson.decodeFromString(CloudinaryUploadResponseDto.serializer(), cuerpoLimpio)
    } catch (_: Exception) {
        return null
    }
    return dto.secureUrl?.let(::normalizarUrlImagenHttps)
}

internal fun extraerMensajeErrorCloudinary(cuerpoError: String?): String? {
    val cuerpoLimpio = cuerpoError?.trim()?.takeIf(String::isNotEmpty) ?: return null
    return try {
        cloudinaryJson
            .decodeFromString(CloudinaryErrorResponseDto.serializer(), cuerpoLimpio)
            .error
            ?.message
            ?.trim()
            ?.takeIf(String::isNotEmpty)
    } catch (_: Exception) {
        null
    }
}

/**
 * Clasifica un error HTTP de Cloudinary a partir del código de estado y del cuerpo de error,
 * evitando exponer detalles internos del servidor o del preset hacia la interfaz de usuario.
 */
internal fun clasificarErrorCloudinary(codigoHttp: Int, cuerpoError: String?): CloudinaryErrorTipo {
    val mensajeServidor = extraerMensajeErrorCloudinary(cuerpoError)
        ?.lowercase()
        .orEmpty()

    return when {
        codigoHttp == 413 ||
            mensajeServidor.contains("file size too large") ||
            mensajeServidor.contains("too large") ->
            CloudinaryErrorTipo.ARCHIVO_MUY_GRANDE

        mensajeServidor.contains("invalid image") ||
            mensajeServidor.contains("unsupported") ||
            mensajeServidor.contains("format") ||
            mensajeServidor.contains("empty file") ->
            CloudinaryErrorTipo.FORMATO_NO_VALIDO

        codigoHttp == 429 ||
            mensajeServidor.contains("rate limit") ||
            mensajeServidor.contains("too many") ->
            CloudinaryErrorTipo.DEMASIADOS_INTENTOS

        codigoHttp in 500..599 ->
            CloudinaryErrorTipo.SERVICIO_NO_DISPONIBLE

        codigoHttp in 400..499 ->
            CloudinaryErrorTipo.RECHAZADA

        else ->
            CloudinaryErrorTipo.DESCONOCIDO
    }
}

internal suspend fun crearExcepcionCloudinary(
    tipo: CloudinaryErrorTipo,
    causa: Throwable? = null
): CloudinaryUploadException {
    val recurso = when (tipo) {
        CloudinaryErrorTipo.ARCHIVO_INVALIDO -> Res.string.repo_error_ruta_imagen_invalida
        CloudinaryErrorTipo.ARCHIVO_MUY_GRANDE -> Res.string.repo_cloudinary_error_archivo_grande
        CloudinaryErrorTipo.FORMATO_NO_VALIDO -> Res.string.repo_cloudinary_error_formato_invalido
        CloudinaryErrorTipo.DEMASIADOS_INTENTOS -> Res.string.repo_cloudinary_error_demasiados_intentos
        CloudinaryErrorTipo.SERVICIO_NO_DISPONIBLE -> Res.string.repo_cloudinary_error_servicio
        CloudinaryErrorTipo.RECHAZADA -> Res.string.repo_cloudinary_error_rechazada
        CloudinaryErrorTipo.RESPUESTA_INVALIDA -> Res.string.repo_cloudinary_error_respuesta_invalida
        CloudinaryErrorTipo.RED -> Res.string.repo_auth_error_sin_conexion
        CloudinaryErrorTipo.NO_SOPORTADO -> Res.string.repo_cloudinary_error_no_soportado
        CloudinaryErrorTipo.DESCONOCIDO -> Res.string.repo_usuario_error_guardar_imagen
    }
    return CloudinaryUploadException(getString(recurso), causa)
}

/**
 * Servicio KMP liviano para subir imágenes de usuario a Cloudinary usando el Upload Preset Unsigned.
 */
expect object CloudinaryUploader {
    suspend fun subirImagen(uriLocal: String): String
}
