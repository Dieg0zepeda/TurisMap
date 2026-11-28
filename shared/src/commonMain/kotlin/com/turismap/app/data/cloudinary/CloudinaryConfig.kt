package com.turismap.app.data.cloudinary

/**
 * Configuración pública para subir fotos de perfil y portada mediante un
 * Upload Preset Unsigned de Cloudinary.
 *
 * IMPORTANTE DE SEGURIDAD:
 * - [CLOUD_NAME] y [UPLOAD_PRESET] son identificadores públicos del preajuste Unsigned.
 *   El preajuste `turismap_usuarios` asigna automáticamente la carpeta `turismap/usuarios`
 *   y restringe formatos del lado de Cloudinary, por lo que el cliente solo envía `file`
 *   y `upload_preset` (nunca `folder`).
 * - NUNCA guardar `API_KEY` ni `API_SECRET` de Cloudinary en la aplicación cliente.
 *   Las operaciones firmadas (como el borrado físico de imágenes) deben ejecutarse
 *   exclusivamente desde el backend.
 */
object CloudinaryConfig {
    const val CLOUD_NAME = "hrtlurxv"
    const val UPLOAD_PRESET = "turismap_usuarios"
    const val UPLOAD_ENDPOINT = "https://api.cloudinary.com/v1_1/$CLOUD_NAME/image/upload"
    const val CONNECT_TIMEOUT_MS = 15_000
    const val READ_TIMEOUT_MS = 30_000
    const val MAX_UPLOAD_BYTES = 10L * 1024L * 1024L
}
