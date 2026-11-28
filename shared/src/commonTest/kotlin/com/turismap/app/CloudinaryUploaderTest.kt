package com.turismap.app

import com.turismap.app.components.normalizarUrlImagenHttps
import com.turismap.app.data.cloudinary.CloudinaryConfig
import com.turismap.app.data.cloudinary.CloudinaryErrorTipo
import com.turismap.app.data.cloudinary.OrigenImagenLocal
import com.turismap.app.data.cloudinary.clasificarErrorCloudinary
import com.turismap.app.data.cloudinary.extraerSecureUrlCloudinary
import com.turismap.app.data.cloudinary.resolverOrigenImagenLocal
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
    fun normalizarUrlImagenHttpsAceptaUrlRealDeCloudinaryYNormalizaEsquema() {
        val url = normalizarUrlImagenHttps(
            "  HTTPS://res.cloudinary.com/hrtlurxv/image/upload/v1732828123/turismap/usuarios/foto_perfil.jpg  "
        )
        assertEquals(
            "https://res.cloudinary.com/hrtlurxv/image/upload/v1732828123/turismap/usuarios/foto_perfil.jpg",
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
        assertNull(normalizarUrlImagenHttps("   "))
    }

    @Test
    fun resolverOrigenImagenLocalSoportaFileUriRutaAbsolutaYContentUri() {
        assertEquals(
            OrigenImagenLocal.ArchivoLocal("/data/user/0/com.turismap.app/cache/turismap_uploads/upload_123.jpg"),
            resolverOrigenImagenLocal("file:///data/user/0/com.turismap.app/cache/turismap_uploads/upload_123.jpg")
        )
        assertEquals(
            OrigenImagenLocal.ArchivoLocal("/data/user/0/cache/mi foto café.jpg"),
            resolverOrigenImagenLocal("file:///data/user/0/cache/mi%20foto%20caf%C3%A9.jpg")
        )
        assertEquals(
            OrigenImagenLocal.ArchivoLocal("/data/user/0/cache/foto.jpg"),
            resolverOrigenImagenLocal("file://localhost/data/user/0/cache/foto.jpg")
        )
        assertEquals(
            OrigenImagenLocal.ArchivoLocal("/data/user/0/cache/foto.jpg"),
            resolverOrigenImagenLocal("file:/data/user/0/cache/foto.jpg")
        )
        assertEquals(
            OrigenImagenLocal.ArchivoLocal("/data/user/0/com.turismap.app/cache/turismap_uploads/upload_123.jpg"),
            resolverOrigenImagenLocal("/data/user/0/com.turismap.app/cache/turismap_uploads/upload_123.jpg")
        )
        assertEquals(
            OrigenImagenLocal.UriContenido("content://media/picker/0/com.android.providers.media.photopicker/media/42"),
            resolverOrigenImagenLocal("content://media/picker/0/com.android.providers.media.photopicker/media/42")
        )
    }

    @Test
    fun resolverOrigenImagenLocalRechazaEntradasInvalidasORemotas() {
        assertNull(resolverOrigenImagenLocal(""))
        assertNull(resolverOrigenImagenLocal("   "))
        assertNull(resolverOrigenImagenLocal("file://"))
        assertNull(resolverOrigenImagenLocal("content://"))
        assertNull(resolverOrigenImagenLocal("https://res.cloudinary.com/hrtlurxv/foto.jpg"))
        assertNull(resolverOrigenImagenLocal("ruta/relativa/foto.jpg"))
    }

    @Test
    fun extraerSecureUrlCloudinaryParseaRespuestaRealistaConMultiplesCamposExtra() {
        val respuesta = """
            {
              "asset_id": "b5e6d2b39ba3e0869d67141ba7269f0e",
              "public_id": "turismap/usuarios/img_1732828123",
              "version": 1732828123,
              "version_id": "a1b2c3d4e5f67890",
              "signature": "0123456789abcdef0123456789abcdef",
              "width": 1280,
              "height": 960,
              "format": "jpg",
              "resource_type": "image",
              "created_at": "2026-11-28T20:15:23Z",
              "tags": ["perfil", "usuario"],
              "bytes": 148290,
              "type": "upload",
              "etag": "abcdef1234567890",
              "placeholder": false,
              "url": "http://res.cloudinary.com/hrtlurxv/image/upload/v1732828123/turismap/usuarios/img_1732828123.jpg",
              "secure_url": "https://res.cloudinary.com/hrtlurxv/image/upload/v1732828123/turismap/usuarios/img_1732828123.jpg",
              "asset_folder": "turismap/usuarios",
              "display_name": "imagen",
              "access_mode": "public",
              "original_filename": "imagen",
              "eager": [
                {
                  "transformation": "c_limit,w_800",
                  "width": 800,
                  "height": 600,
                  "secure_url": "https://res.cloudinary.com/hrtlurxv/image/upload/c_limit,w_800/v1732828123/turismap/usuarios/img_1732828123.jpg"
                }
              ]
            }
        """.trimIndent()

        assertEquals(
            "https://res.cloudinary.com/hrtlurxv/image/upload/v1732828123/turismap/usuarios/img_1732828123.jpg",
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
