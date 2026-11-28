package com.turismap.app.components

import android.net.Uri
import com.google.firebase.FirebaseApp
import dev.gitlive.firebase.storage.File
import java.io.File as JavaFile

internal const val CARPETA_TEMPORAL_UPLOADS = "turismap_uploads"

@Volatile
private var directorioCacheBase: JavaFile? = null

internal fun registrarDirectorioCacheUploads(cacheDir: JavaFile) {
    directorioCacheBase = cacheDir
}

private fun obtenerCarpetaTemporalUploads(): JavaFile? {
    val cacheDir = directorioCacheBase ?: try {
        FirebaseApp.getInstance().applicationContext.cacheDir
    } catch (_: Throwable) {
        null
    }
    return cacheDir?.let { JavaFile(it, CARPETA_TEMPORAL_UPLOADS) }
}

actual fun getFirebaseFile(uri: String): File? {
    return try {
        // En Android, GitLive Storage crea el File a partir de un Uri nativo
        File(Uri.parse(uri))
    } catch (_: Exception) {
        null
    }
}

actual fun eliminarArchivoTemporalSubida(uri: String) {
    try {
        val parsed = Uri.parse(uri.trim())
        if (!parsed.scheme.equals("file", ignoreCase = true)) return
        val ruta = parsed.path ?: return
        val archivo = JavaFile(ruta)
        val carpetaUploads = obtenerCarpetaTemporalUploads()
        val perteneceACarpetaUploads = if (carpetaUploads != null) {
            archivo.canonicalPath.startsWith(carpetaUploads.canonicalPath + JavaFile.separator)
        } else {
            archivo.parentFile?.name == CARPETA_TEMPORAL_UPLOADS
        }
        if (perteneceACarpetaUploads && archivo.isFile) {
            archivo.delete()
        }
    } catch (_: Throwable) {
        // Ignorar errores de limpieza de archivos temporales
    }
}

actual fun limpiarArchivosTemporalesSubida() {
    try {
        val carpeta = obtenerCarpetaTemporalUploads() ?: return
        if (!carpeta.exists() || !carpeta.isDirectory) return
        carpeta.listFiles()?.forEach { archivo ->
            if (archivo.isFile) {
                archivo.delete()
            }
        }
    } catch (_: Throwable) {
        // Ignorar errores de limpieza de archivos temporales
    }
}