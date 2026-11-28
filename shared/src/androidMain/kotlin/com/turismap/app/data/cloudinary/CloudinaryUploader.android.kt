package com.turismap.app.data.cloudinary

import android.content.Context
import android.net.Uri
import com.google.firebase.FirebaseApp
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

private class ArchivoLocalInvalidoException : Exception()
private class ArchivoDemasiadoGrandeException : Exception()

private sealed interface FuenteImagenLocal {
    val nombreArchivo: String
    val mimeType: String

    data class Archivo(
        val archivo: File,
        override val nombreArchivo: String,
        override val mimeType: String
    ) : FuenteImagenLocal

    data class Contenido(
        val abrirStream: () -> InputStream?,
        override val nombreArchivo: String,
        override val mimeType: String
    ) : FuenteImagenLocal
}

private data class RespuestaHttpCloudinary(
    val codigoHttp: Int,
    val cuerpo: String
)

actual object CloudinaryUploader {
    private const val TAMANO_BUFFER = 8 * 1024
    private const val MAX_BYTES_RESPUESTA = 64 * 1024

    actual suspend fun subirImagen(uriLocal: String): String {
        val uriLimpia = uriLocal.trim()
        if (uriLimpia.isEmpty()) {
            throw crearExcepcionCloudinary(CloudinaryErrorTipo.ARCHIVO_INVALIDO)
        }

        val respuesta = try {
            withContext(Dispatchers.IO) {
                currentCoroutineContext().ensureActive()
                val fuente = resolverFuenteImagen(uriLimpia)
                ejecutarSubidaMultipart(fuente)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: CloudinaryUploadException) {
            throw error
        } catch (_: ArchivoLocalInvalidoException) {
            throw crearExcepcionCloudinary(CloudinaryErrorTipo.ARCHIVO_INVALIDO)
        } catch (_: ArchivoDemasiadoGrandeException) {
            throw crearExcepcionCloudinary(CloudinaryErrorTipo.ARCHIVO_MUY_GRANDE)
        } catch (error: IOException) {
            throw crearExcepcionCloudinary(CloudinaryErrorTipo.RED, error)
        } catch (error: Exception) {
            throw crearExcepcionCloudinary(CloudinaryErrorTipo.DESCONOCIDO, error)
        }

        if (respuesta.codigoHttp !in 200..299) {
            val tipoError = clasificarErrorCloudinary(
                codigoHttp = respuesta.codigoHttp,
                cuerpoError = respuesta.cuerpo
            )
            throw crearExcepcionCloudinary(tipoError)
        }

        return extraerSecureUrlCloudinary(respuesta.cuerpo)
            ?: throw crearExcepcionCloudinary(CloudinaryErrorTipo.RESPUESTA_INVALIDA)
    }

    private fun resolverFuenteImagen(uriLimpia: String): FuenteImagenLocal {
        val parsedUri = Uri.parse(uriLimpia)
        val esquema = parsedUri.scheme?.lowercase()

        return when (esquema) {
            null, "", "file" -> {
                val ruta = if (esquema == "file") parsedUri.path else uriLimpia
                val archivo = ruta?.takeIf(String::isNotBlank)?.let(::File)
                    ?: throw ArchivoLocalInvalidoException()
                if (!archivo.exists() || !archivo.isFile || !archivo.canRead()) {
                    throw ArchivoLocalInvalidoException()
                }
                val tamano = archivo.length()
                if (tamano <= 0L) {
                    throw ArchivoLocalInvalidoException()
                }
                if (tamano > CloudinaryConfig.MAX_UPLOAD_BYTES) {
                    throw ArchivoDemasiadoGrandeException()
                }
                val nombreSeguro = sanitizarNombreArchivo(archivo.name)
                FuenteImagenLocal.Archivo(
                    archivo = archivo,
                    nombreArchivo = nombreSeguro,
                    mimeType = resolverMimeTypePorNombre(nombreSeguro)
                )
            }

            "content" -> {
                val context = obtenerContextoAplicacion() ?: throw ArchivoLocalInvalidoException()
                val contentResolver = context.contentResolver
                val mime = contentResolver.getType(parsedUri)
                    ?.lowercase()
                    ?.takeIf { it.startsWith("image/") }
                    ?: "image/jpeg"
                val extension = when (mime) {
                    "image/png" -> "png"
                    "image/webp" -> "webp"
                    else -> "jpg"
                }
                FuenteImagenLocal.Contenido(
                    abrirStream = { contentResolver.openInputStream(parsedUri) },
                    nombreArchivo = "imagen.$extension",
                    mimeType = mime
                )
            }

            else -> throw ArchivoLocalInvalidoException()
        }
    }

    private fun ejecutarSubidaMultipart(fuente: FuenteImagenLocal): RespuestaHttpCloudinary {
        val boundary = "----TurisMapBoundary${UUID.randomUUID().toString().replace("-", "")}"
        val crlf = "\r\n"

        // Solo enviar `upload_preset` y `file`. El preset Unsigned `turismap_usuarios`
        // define la carpeta destino en Cloudinary; no incluir `folder` en el formulario.
        val prefijoBytes = buildString {
            append("--").append(boundary).append(crlf)
            append("Content-Disposition: form-data; name=\"upload_preset\"").append(crlf)
            append(crlf)
            append(CloudinaryConfig.UPLOAD_PRESET).append(crlf)
            append("--").append(boundary).append(crlf)
            append("Content-Disposition: form-data; name=\"file\"; filename=\"")
                .append(fuente.nombreArchivo)
                .append("\"")
                .append(crlf)
            append("Content-Type: ").append(fuente.mimeType).append(crlf)
            append(crlf)
        }.toByteArray(Charsets.UTF_8)

        val sufijoBytes = "$crlf--$boundary--$crlf".toByteArray(Charsets.UTF_8)

        val connection = (URL(CloudinaryConfig.UPLOAD_ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doInput = true
            doOutput = true
            useCaches = false
            instanceFollowRedirects = false
            connectTimeout = CloudinaryConfig.CONNECT_TIMEOUT_MS
            readTimeout = CloudinaryConfig.READ_TIMEOUT_MS
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            setRequestProperty("Accept", "application/json")
        }

        return try {
            when (fuente) {
                is FuenteImagenLocal.Archivo -> {
                    val longitudTotal =
                        prefijoBytes.size.toLong() + fuente.archivo.length() + sufijoBytes.size.toLong()
                    connection.setFixedLengthStreamingMode(longitudTotal)
                    BufferedOutputStream(connection.outputStream).use { output ->
                        output.write(prefijoBytes)
                        FileInputStream(fuente.archivo).use { input ->
                            copiarConLimite(input, output, CloudinaryConfig.MAX_UPLOAD_BYTES)
                        }
                        output.write(sufijoBytes)
                        output.flush()
                    }
                }

                is FuenteImagenLocal.Contenido -> {
                    val inputStream = fuente.abrirStream() ?: throw ArchivoLocalInvalidoException()
                    connection.setChunkedStreamingMode(TAMANO_BUFFER)
                    inputStream.use { input ->
                        BufferedOutputStream(connection.outputStream).use { output ->
                            output.write(prefijoBytes)
                            val totalEscrito = copiarConLimite(input, output, CloudinaryConfig.MAX_UPLOAD_BYTES)
                            if (totalEscrito <= 0L) {
                                throw ArchivoLocalInvalidoException()
                            }
                            output.write(sufijoBytes)
                            output.flush()
                        }
                    }
                }
            }

            val codigoHttp = connection.responseCode
            val streamRespuesta = if (codigoHttp in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }
            val cuerpo = leerStreamAcotado(streamRespuesta, MAX_BYTES_RESPUESTA)
            RespuestaHttpCloudinary(codigoHttp = codigoHttp, cuerpo = cuerpo)
        } finally {
            connection.disconnect()
        }
    }

    private fun copiarConLimite(
        input: InputStream,
        output: BufferedOutputStream,
        maxBytes: Long
    ): Long {
        val buffer = ByteArray(TAMANO_BUFFER)
        var total = 0L
        while (true) {
            val leidos = input.read(buffer)
            if (leidos == -1) break
            total += leidos
            if (total > maxBytes) {
                throw ArchivoDemasiadoGrandeException()
            }
            output.write(buffer, 0, leidos)
        }
        return total
    }

    private fun leerStreamAcotado(stream: InputStream?, maxBytes: Int): String {
        if (stream == null) return ""
        return stream.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(4096)
            var total = 0
            while (total < maxBytes) {
                val maxLeer = minOf(buffer.size, maxBytes - total)
                val leidos = input.read(buffer, 0, maxLeer)
                if (leidos == -1) break
                out.write(buffer, 0, leidos)
                total += leidos
            }
            String(out.toByteArray(), Charsets.UTF_8)
        }
    }

    private fun sanitizarNombreArchivo(nombreOriginal: String): String {
        val filtrado = nombreOriginal
            .filter { it.isLetterOrDigit() || it == '.' || it == '_' || it == '-' }
            .trim('.')
        return if (filtrado.isBlank()) "imagen.jpg" else filtrado.take(80)
    }

    private fun resolverMimeTypePorNombre(nombreArchivo: String): String {
        val nombreLower = nombreArchivo.lowercase()
        return when {
            nombreLower.endsWith(".png") -> "image/png"
            nombreLower.endsWith(".webp") -> "image/webp"
            else -> "image/jpeg"
        }
    }

    private fun obtenerContextoAplicacion(): Context? = try {
        FirebaseApp.getInstance().applicationContext
    } catch (_: Throwable) {
        null
    }
}
