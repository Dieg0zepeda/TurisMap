package com.turismap.app.components

actual fun eliminarArchivoTemporalSubida(uri: String) {
    // No-op en iOS mientras el selector nativo no genere archivos temporales en disco
}

actual fun limpiarArchivosTemporalesSubida() {
    // No-op en iOS mientras el selector nativo no genere archivos temporales en disco
}

internal actual fun logDiagnosticoSubidaFoto(
    etapa: String,
    mensaje: String,
    error: Throwable?
) {
    // No-op en iOS
}
