package com.turismap.app.components

import dev.gitlive.firebase.storage.File

// Función para convertir la ruta local en un archivo compatible con GitLive Storage
expect fun getFirebaseFile(uri: String): File?

// Elimina un archivo temporal específico generado en la carpeta de subidas locales
expect fun eliminarArchivoTemporalSubida(uri: String)

// Elimina todos los archivos temporales pendientes en la carpeta de subidas locales
expect fun limpiarArchivosTemporalesSubida()