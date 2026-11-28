package com.turismap.app.data.cloudinary

/**
 * Stub temporal en iOS mientras se integra el selector nativo PHPicker y la subida
 * multipart equivalente con NSURLSession.
 */
actual object CloudinaryUploader {
    actual suspend fun subirImagen(uriLocal: String): String {
        throw crearExcepcionCloudinary(CloudinaryErrorTipo.NO_SOPORTADO)
    }
}
