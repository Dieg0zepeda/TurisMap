package com.turismap.app.components

import android.content.Context
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.util.Log
import com.google.firebase.FirebaseApp
import java.io.File as JavaFile

internal const val CARPETA_TEMPORAL_UPLOADS = "turismap_uploads"
private const val TAG_DIAGNOSTICO_FOTO = "TurisMapFoto"

@Volatile
private var directorioCacheBase: JavaFile? = null

@Volatile
private var contextoAplicacionUploads: Context? = null

internal fun registrarContextoAplicacionUploads(context: Context) {
    val appContext = context.applicationContext
    contextoAplicacionUploads = appContext
    directorioCacheBase = appContext.cacheDir
}

internal fun registrarDirectorioCacheUploads(cacheDir: JavaFile) {
    directorioCacheBase = cacheDir
}

internal fun obtenerContextoAplicacionUploads(): Context? {
    contextoAplicacionUploads?.let { return it }
    return try {
        FirebaseApp.getInstance().applicationContext.also { appContext ->
            contextoAplicacionUploads = appContext
        }
    } catch (_: Throwable) {
        null
    }
}

private fun esBuildDebuggable(): Boolean {
    val context = obtenerContextoAplicacionUploads() ?: return false
    return (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
}

private fun obtenerCarpetaTemporalUploads(): JavaFile? {
    val cacheDir = directorioCacheBase ?: obtenerContextoAplicacionUploads()?.cacheDir
    return cacheDir?.let { JavaFile(it, CARPETA_TEMPORAL_UPLOADS) }
}

actual fun eliminarArchivoTemporalSubida(uri: String) {
    try {
        val limpia = uri.trim()
        if (limpia.isEmpty()) return
        val parsed = Uri.parse(limpia)
        val esquema = parsed.scheme
        val ruta = when {
            esquema.equals("file", ignoreCase = true) -> parsed.path
            esquema.isNullOrBlank() && limpia.startsWith("/") -> limpia
            else -> null
        } ?: return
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

internal actual fun logDiagnosticoSubidaFoto(
    etapa: String,
    mensaje: String,
    error: Throwable?
) {
    if (!esBuildDebuggable()) return
    val linea = "[$etapa] $mensaje"
    if (error != null) {
        Log.e(TAG_DIAGNOSTICO_FOTO, linea, error)
    } else {
        Log.d(TAG_DIAGNOSTICO_FOTO, linea)
    }
}