package com.turismap.app

import com.turismap.app.data.cloudinary.CloudinaryConfig
import com.turismap.app.data.cloudinary.CloudinaryErrorTipo
import com.turismap.app.data.cloudinary.clasificarErrorCloudinary
import com.turismap.app.data.cloudinary.extraerSecureUrlCloudinary
import com.turismap.app.data.cloudinary.normalizarUrlImagenHttps
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CloudinaryUploaderTest {

    @Test
    fun configuracionUsaPresetUnsignedYEndpointCorrecto() {
        assertEquals("hrtlurxv", CloudinaryConfig.CLOUD_NAME)
        assertEquals("turismap_usuarios", CloudinaryConfig.UPLOAD_PRESET)
        assertEquals(
            "https://api.cloudinary.com/v1_1/hrtlurxv/image/upload",
            CloudinaryConfig.UPLOAD_ENDPOINT
        )
    }

    @Test
    fun normalizarUrlImagenHttpsAceptaUrlSeguraYNormalizaEsquema() {
        val url = normalizarUrlImagenHttps(
            "  HTTPS://res.cloudinary.com/hrtlurxv/image/upload/v1700000000/turismap/usuarios/foto.jpg  "
        )
        assertEquals(
            "https://res.cloudinary.com/hrtlurxv/image/upload/v1700000000/turismap/usuarios/foto.jpg",
            url
        )
    }

    @Test
    fun normalizarUrlImagenHttpsRechazaEsquemasInsegurosOLocales() {
        assertNull(normalizarUrlImagenHttps("http://res.cloudinary.com/hrtlurxv/foto.jpg"))
        assertNull(normalizarUrlImagenHttps("file:///data/user/0/cache/foto.jpg"))
        assertNull(normalizarUrlImagenHttps("content://media/external/images/1"))
        assertNull(normalizarUrlImagenHttps("https://res.cloudinary.com/con espacio.jpg"))
        assertNull(normalizarUrlImagenHttps("https://"))
        assertNull(normalizarUrlImagenHttps(""))
        assertNull(normalizarUrlImagenHttps(null))
    }

    @Test
    fun extraerSecureUrlCloudinaryParseaRespuestaValidaEIgnoraCamposExtra() {
        val respuesta = """
            {
              "asset_id": "abc123",
              "public_id": "turismap/usuarios/img_1",
              "version": 1700000000,
              "format": "jpg",
              "secure_url": "https://res.cloudinary.com/hrtlurxv/image/upload/v1700000000/turismap/usuarios/img_1.jpg"
            }
        """.trimIndent()

        assertEquals(
            "https://res.cloudinary.com/hrtlurxv/image/upload/v1700000000/turismap/usuarios/img_1.jpg",
            extraerSecureUrlCloudinary(respuesta)
        )
    }

    @Test
    fun extraerSecureUrlCloudinaryDevuelveNullSiFaltaOEsHttp() {
        assertNull(extraerSecureUrlCloudinary("""{"url":"http://res.cloudinary.com/img.jpg"}"""))
        assertNull(extraerSecureUrlCloudinary("""{"secure_url":"http://res.cloudinary.com/img.jpg"}"""))
        assertNull(extraerSecureUrlCloudinary("no-es-json"))
        assertNull(extraerSecureUrlCloudinary(""))
    }

    @Test
    fun clasificarErrorCloudinaryMapeaErroresComunesSinExponerDetalles() {
        assertEquals(
            CloudinaryErrorTipo.ARCHIVO_MUY_GRANDE,
            clasificarErrorCloudinary(400, """{"error":{"message":"File size too large. Got 15000000."}}""")
        )
        assertEquals(
            CloudinaryErrorTipo.FORMATO_NO_VALIDO,
            clasificarErrorCloudinary(400, """{"error":{"message":"Invalid image file"}}""")
        )
        assertEquals(
            CloudinaryErrorTipo.DEMASIADOS_INTENTOS,
            clasificarErrorCloudinary(429, """{"error":{"message":"Rate limit exceeded"}}""")
        )
        assertEquals(
            CloudinaryErrorTipo.SERVICIO_NO_DISPONIBLE,
            clasificarErrorCloudinary(503, "Service Unavailable")
        )
        assertEquals(
            CloudinaryErrorTipo.RECHAZADA,
            clasificarErrorCloudinary(400, """{"error":{"message":"Upload preset not found"}}""")
        )
    }
}
