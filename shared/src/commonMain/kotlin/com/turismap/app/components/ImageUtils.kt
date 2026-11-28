package com.turismap.app.components

// Elimina un archivo temporal específico generado en la carpeta de subidas locales
expect fun eliminarArchivoTemporalSubida(uri: String)

// Elimina todos los archivos temporales pendientes en la carpeta de subidas locales
expect fun limpiarArchivosTemporalesSubida()