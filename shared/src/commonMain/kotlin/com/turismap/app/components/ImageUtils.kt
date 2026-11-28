package com.turismap.app.components

// Elimina un archivo temporal específico generado en la carpeta de subidas locales
expect fun eliminarArchivoTemporalSubida(uri: String)

// Elimina todos los archivos temporales pendientes en la carpeta de subidas locales
expect fun limpiarArchivosTemporalesSubida()

// Log diagnóstico de subida de fotos (solo activo en builds debug en Android; no imprime secretos)
internal expect fun logDiagnosticoSubidaFoto(
    etapa: String,
    mensaje: String,
    error: Throwable? = null
)