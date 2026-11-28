package com.turismap.app.data.repository

import com.turismap.app.components.eliminarArchivoTemporalSubida
import com.turismap.app.components.logDiagnosticoSubidaFoto
import com.turismap.app.components.normalizarUrlImagenHttps
import com.turismap.app.data.cloudinary.CloudinaryUploadException
import com.turismap.app.data.cloudinary.CloudinaryUploader
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.getString
import turismap.shared.generated.resources.Res
import turismap.shared.generated.resources.perfil_error_sin_sesion
import turismap.shared.generated.resources.repo_auth_error_cargar_perfil
import turismap.shared.generated.resources.repo_auth_error_nombre_longitud
import turismap.shared.generated.resources.repo_error_ruta_imagen_invalida
import turismap.shared.generated.resources.repo_error_sesion_actualizar_fotos
import turismap.shared.generated.resources.repo_error_sesion_favoritos
import turismap.shared.generated.resources.repo_error_sesion_historial_visitas
import turismap.shared.generated.resources.repo_usuario_error_actualizar_favoritos
import turismap.shared.generated.resources.repo_usuario_error_actualizar_perfil
import turismap.shared.generated.resources.repo_usuario_error_guardar_imagen
import turismap.shared.generated.resources.repo_usuario_error_registrar_visita

@Serializable
data class UsuarioBD(
    val email: String = "",
    val rol: String = "viajero",
    val nombre: String = "",
    val telefono: String = "",
    val favoritos: List<String> = emptyList(),
    val intereses: List<String> = emptyList(),
    val fotoPerfil: String = "",
    val fotoPortada: String = ""
)

/**
 * DTO interno tolerante a valores nulos explícitos y a campos extra en Firestore
 * (como `preferencias`), ignorados de forma segura al deserializar hacia [UsuarioBD].
 */
@Serializable
internal data class UsuarioBDFirestoreDto(
    val email: String? = null,
    val rol: String? = null,
    val nombre: String? = null,
    val telefono: String? = null,
    val favoritos: List<String?>? = null,
    val intereses: List<String?>? = null,
    val fotoPerfil: String? = null,
    val fotoPortada: String? = null
) {
    fun aUsuarioBD(): UsuarioBD = UsuarioBD(
        email = email.orEmpty(),
        rol = rol?.trim()?.takeIf(String::isNotEmpty) ?: "viajero",
        nombre = nombre.orEmpty(),
        telefono = telefono.orEmpty(),
        favoritos = favoritos.orEmpty().mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) },
        intereses = intereses.orEmpty().mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) },
        fotoPerfil = fotoPerfil.orEmpty(),
        fotoPortada = fotoPortada.orEmpty()
    )
}

object UsuarioRepository {
    private const val LIMITE_HISTORIAL_VISITAS = 200
    private const val TAMANO_LOTE_BORRADO = 400
    private const val MAX_LONGITUD_URL_FOTO = 1024
    private val firestore by lazy { Firebase.firestore }
    private val scopeObservacion by lazy {
        CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
    private val visitasPorUidCache = MutableStateFlow<Pair<String, Int>?>(null)
    private val perfilAseguradoUidCache = MutableStateFlow<String?>(null)
    private val visitasRegistradasSesionCache = MutableStateFlow<Pair<String, Set<String>>?>(null)

    private fun DocumentSnapshot.aUsuarioBDSeguro(): UsuarioBD? {
        if (!exists) return null
        return try {
            data(UsuarioBDFirestoreDto.serializer()).aUsuarioBD()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
    }

    internal fun construirIdDocumentoVisita(lugarId: String, tipoInteraccion: String): String {
        val tipoLimpio = tipoInteraccion.trim().lowercase().replace("/", "_").ifEmpty { "visita" }
        val lugarLimpio = lugarId.trim().replace("/", "_")
        return "${tipoLimpio}_${lugarLimpio}"
    }

    fun obtenerIdUsuarioActual(): String? = Firebase.auth.currentUser?.uid

    fun visitasEnCache(idUsuario: String?): Int? {
        val uidLimpio = idUsuario?.trim()?.takeIf(String::isNotEmpty) ?: return null
        return visitasPorUidCache.value?.takeIf { it.first == uidLimpio }?.second
    }

    fun perfilYaAsegurado(idUsuario: String?): Boolean {
        val uidLimpio = idUsuario?.trim()?.takeIf(String::isNotEmpty) ?: return false
        return perfilAseguradoUidCache.value == uidLimpio
    }

    fun limpiarCacheUsuario() {
        visitasPorUidCache.value = null
        perfilAseguradoUidCache.value = null
        visitasRegistradasSesionCache.value = null
    }

    // ==========================================
    // 1. OBSERVADORES EN TIEMPO REAL (FLOW)
    // ==========================================

    /**
     * Flujo único centralizado ligado al estado de sesión de Firebase Auth.
     * Evita crear múltiples listeners de Firestore en recomposiciones o pantallas concurrentes.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val usuarioActualFlow: StateFlow<UsuarioBD?> by lazy {
        Firebase.auth.authStateChanged
            .onStart { emit(Firebase.auth.currentUser) }
            .map { it?.uid }
            .distinctUntilChanged()
            .onEach { uid ->
                if (visitasPorUidCache.value?.first != uid) {
                    visitasPorUidCache.value = null
                }
                if (perfilAseguradoUidCache.value != uid) {
                    perfilAseguradoUidCache.value = null
                }
                if (visitasRegistradasSesionCache.value?.first != uid) {
                    visitasRegistradasSesionCache.value = null
                }
            }
            .flatMapLatest { uid ->
                if (uid.isNullOrBlank()) {
                    flowOf(null)
                } else {
                    firestore.collection("usuarios").document(uid).snapshots
                        .map { snapshot ->
                            snapshot.aUsuarioBDSeguro()
                        }
                        .catch { error ->
                            if (error is CancellationException) throw error
                            emit(null)
                        }
                }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(null)
            }
            .stateIn(
                scope = scopeObservacion,
                started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000L),
                initialValue = null
            )
    }

    /**
     * Devuelve el flujo compartido del usuario autenticado actual.
     */
    fun observarUsuarioActual(): StateFlow<UsuarioBD?> = usuarioActualFlow

    // ==========================================
    // 2. CONSULTAS PUNTUALES
    // ==========================================

    /**
     * Asegura la existencia del documento en Firestore.
     * Si el usuario es nuevo, lo crea con rol "viajero" y su foto de perfil.
     * Si ya existe pero no tenía foto, le asigna la foto traída de Google.
     */
    suspend fun asegurarPerfil(
        email: String,
        nombre: String = "",
        intereses: List<String> = emptyList(),
        fotoUrl: String? = null
    ) {
        val usuario = Firebase.auth.currentUser
            ?: throw IllegalStateException(getString(Res.string.perfil_error_sin_sesion))
        if (perfilAseguradoUidCache.value == usuario.uid &&
            usuarioActualFlow.value != null &&
            fotoUrl.isNullOrBlank()
        ) {
            return
        }
        val referencia = firestore.collection("usuarios").document(usuario.uid)
        val documento = referencia.get()

        if (!documento.exists) {
            val fotoInicial = fotoUrl
                ?.let(::normalizarUrlImagenHttps)
                ?.takeIf { it.length <= MAX_LONGITUD_URL_FOTO }
                .orEmpty()
            // Esquema cerrado permitido por firestore.rules (sin enviar campos no autorizados como telefono)
            referencia.set(
                mapOf(
                    "email" to email.trim().take(254),
                    "rol" to "viajero",
                    "nombre" to nombre.trim().take(120),
                    "favoritos" to emptyList<String>(),
                    "intereses" to intereses.take(30),
                    "fotoPerfil" to fotoInicial,
                    "fotoPortada" to ""
                )
            )
        } else {
            val usuarioBD = documento.aUsuarioBDSeguro()

            val fotoLimpia = fotoUrl
                ?.let(::normalizarUrlImagenHttps)
                ?.takeIf { it.length <= MAX_LONGITUD_URL_FOTO }
            if (usuarioBD != null && usuarioBD.fotoPerfil.isBlank() && !fotoLimpia.isNullOrBlank()) {
                referencia.update("fotoPerfil" to fotoLimpia)
            }
        }
        perfilAseguradoUidCache.value = usuario.uid
    }

    suspend fun obtenerUsuarioPorId(idUsuario: String): UsuarioBD? {
        return try {
            val documento = firestore.collection("usuarios").document(idUsuario).get()
            documento.aUsuarioBDSeguro()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            throw AutenticacionRepository.traducirErrorAuth(error, Res.string.repo_auth_error_cargar_perfil)
        }
    }

    // ==========================================
    // 3. MUTACIONES DE PERFIL Y FOTOS
    // ==========================================

    suspend fun actualizarPerfil(nombre: String) {
        val usuario = Firebase.auth.currentUser
            ?: throw IllegalStateException(getString(Res.string.perfil_error_sin_sesion))

        val nombreLimpio = nombre.trim()
        require(nombreLimpio.length in 2..120) {
            getString(Res.string.repo_auth_error_nombre_longitud)
        }

        try {
            val docRef = firestore.collection("usuarios").document(usuario.uid)
            docRef.update("nombre" to nombreLimpio)
            usuario.updateProfile(displayName = nombreLimpio)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            throw AutenticacionRepository.traducirErrorAuth(error, Res.string.repo_usuario_error_actualizar_perfil)
        }
    }

    internal fun esUrlFotoHttpsValida(url: String): Boolean {
        val urlNormalizada = normalizarUrlImagenHttps(url) ?: return false
        return urlNormalizada.length <= MAX_LONGITUD_URL_FOTO
    }

    /**
     * Sube la imagen local a Cloudinary (Upload Preset Unsigned) y persiste `secure_url`
     * en Firestore (`fotoPerfil` o `fotoPortada`).
     *
     * Nota: el borrado físico de imágenes anteriores o al eliminar cuenta en Cloudinary
     * requiere autenticación firmada y se conectará cuando el backend Spring Boot esté desplegado.
     */
    suspend fun subirYActualizarFoto(perfil: Boolean, uriLocal: String): String {
        obtenerIdUsuarioActual()
            ?: throw IllegalStateException(getString(Res.string.repo_error_sesion_actualizar_fotos))

        val uriLimpia = uriLocal.trim()
        require(uriLimpia.isNotBlank()) {
            getString(Res.string.repo_error_ruta_imagen_invalida)
        }

        val tipo = if (perfil) "perfil" else "portada"
        logDiagnosticoSubidaFoto("UsuarioRepo", "Iniciando subida de foto ($tipo)")

        val urlSegura = try {
            CloudinaryUploader.subirImagen(uriLimpia)
        } catch (error: CancellationException) {
            throw error
        } catch (error: CloudinaryUploadException) {
            logDiagnosticoSubidaFoto("UsuarioRepo", "CloudinaryUploader falló ($tipo): ${error.message}")
            throw error
        } catch (error: Exception) {
            logDiagnosticoSubidaFoto("UsuarioRepo", "Error inesperado al subir foto ($tipo)", error)
            throw AutenticacionRepository.traducirErrorAuth(error, Res.string.repo_usuario_error_guardar_imagen)
        } finally {
            eliminarArchivoTemporalSubida(uriLimpia)
        }

        actualizarFoto(perfil = perfil, url = urlSegura)
        return urlSegura
    }

    suspend fun actualizarFoto(perfil: Boolean, url: String) {
        val uid = obtenerIdUsuarioActual()
            ?: throw IllegalStateException(getString(Res.string.repo_error_sesion_actualizar_fotos))

        val urlLimpia = normalizarUrlImagenHttps(url)
            ?.takeIf { it.length <= MAX_LONGITUD_URL_FOTO }
            ?: throw IllegalArgumentException(getString(Res.string.repo_error_ruta_imagen_invalida))

        val campo = if (perfil) "fotoPerfil" else "fotoPortada"
        try {
            val referencia = firestore.collection("usuarios").document(uid)
            if (!perfilYaAsegurado(uid) && !referencia.get().exists) {
                val user = Firebase.auth.currentUser
                asegurarPerfil(
                    email = user?.email.orEmpty(),
                    nombre = user?.displayName.orEmpty(),
                    fotoUrl = if (perfil) urlLimpia else user?.photoURL
                )
                if (perfil) {
                    logDiagnosticoSubidaFoto("Firestore", "Documento de usuario creado con $campo inicial")
                    return
                }
            }
            // Cumple validUserUpdate en firestore.rules: actualiza únicamente fotoPerfil o fotoPortada
            referencia.update(campo to urlLimpia)
            logDiagnosticoSubidaFoto("Firestore", "Campo $campo actualizado correctamente")
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            logDiagnosticoSubidaFoto("Firestore", "Error al persistir $campo en Firestore", error)
            throw AutenticacionRepository.traducirErrorAuth(error, Res.string.repo_usuario_error_guardar_imagen)
        }
    }

    // ==========================================
    // 4. FAVORITOS Y RUTAS
    // ==========================================

    suspend fun cambiarFavorito(
        lugarId: String,
        guardar: Boolean,
        esComercio: Boolean = false
    ) {
        val uid = obtenerIdUsuarioActual()
            ?: throw IllegalStateException(getString(Res.string.repo_error_sesion_favoritos))
        val idLimpio = lugarId.trim()
        if (idLimpio.isEmpty()) return

        try {
            val referencia = firestore.collection("usuarios").document(uid)
            val documento = referencia.get()

            if (!documento.exists) {
                val user = Firebase.auth.currentUser
                asegurarPerfil(
                    email = user?.email.orEmpty(),
                    nombre = user?.displayName.orEmpty(),
                    fotoUrl = user?.photoURL
                )
            }

            val idBase = idLimpio.removePrefix("comercio:")
            val esComercioResuelto = esComercio || idLimpio.startsWith("comercio:")
            val operacion = if (guardar) {
                FieldValue.arrayUnion(idLimpio)
            } else if (esComercioResuelto) {
                FieldValue.arrayRemove(idBase, "comercio:$idBase")
            } else {
                FieldValue.arrayRemove(idLimpio)
            }
            referencia.update("favoritos" to operacion)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            throw AutenticacionRepository.traducirErrorAuth(error, Res.string.repo_usuario_error_actualizar_favoritos)
        }
    }

    suspend fun registrarVisita(lugarId: String, tipoInteraccion: String = "visita") {
        val uid = obtenerIdUsuarioActual()
            ?: throw IllegalStateException(getString(Res.string.repo_error_sesion_historial_visitas))
        val lugarLimpio = lugarId.trim().take(100)
        if (lugarLimpio.isEmpty()) return
        val tipoLimpio = tipoInteraccion.trim().ifEmpty { "visita" }.take(40)
        val docId = construirIdDocumentoVisita(lugarLimpio, tipoLimpio)

        val registradasActuales = visitasRegistradasSesionCache.value
            ?.takeIf { it.first == uid }
            ?.second
            .orEmpty()
        if (docId in registradasActuales) return

        try {
            firestore.collection("usuarios").document(uid)
                .collection("historial_rutas")
                .document(docId)
                .set(
                    mapOf(
                        "lugarId" to lugarLimpio,
                        "fechaVisita" to FieldValue.serverTimestamp,
                        "tipoInteraccion" to tipoLimpio
                    )
                )
            visitasRegistradasSesionCache.value = uid to (registradasActuales + docId)
            if (visitasPorUidCache.value?.first == uid) {
                visitasPorUidCache.value = null
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            throw AutenticacionRepository.traducirErrorAuth(error, Res.string.repo_usuario_error_registrar_visita)
        }
    }

    suspend fun contarVisitas(idUsuario: String, forzarRecarga: Boolean = false): Int {
        val uidLimpio = idUsuario.trim()
        if (uidLimpio.isEmpty()) return 0
        if (!forzarRecarga) {
            visitasEnCache(uidLimpio)?.let { return it }
        }
        return try {
            val total = firestore.collection("usuarios").document(uidLimpio)
                .collection("historial_rutas")
                .limit(LIMITE_HISTORIAL_VISITAS)
                .get()
                .documents
                .size
            visitasPorUidCache.value = uidLimpio to total
            total
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            visitasEnCache(uidLimpio) ?: 0
        }
    }

    // ==========================================
    // 5. ELIMINACIÓN DE DATOS DEL USUARIO (H-14)
    // ==========================================

    private suspend fun eliminarSubcoleccionUsuario(uid: String, subcoleccion: String) {
        val coleccion = firestore.collection("usuarios").document(uid).collection(subcoleccion)
        while (true) {
            val documentos = coleccion.limit(TAMANO_LOTE_BORRADO).get().documents
            if (documentos.isEmpty()) break
            val lote = firestore.batch()
            documentos.forEach { documento ->
                lote.delete(coleccion.document(documento.id))
            }
            lote.commit()
            if (documentos.size < TAMANO_LOTE_BORRADO) break
        }
    }

    /**
     * Elimina las subcolecciones del usuario en Firestore (`historial_rutas` y `notificaciones`)
     * y finalmente su documento `usuarios/{uid}`.
     *
     * Nota: el borrado físico de fotos de perfil/portada en Cloudinary requiere firma del lado
     * servidor y se conectará cuando el backend Spring Boot esté desplegado.
     */
    internal suspend fun eliminarDatosUsuarioActual(uid: String) {
        val uidLimpio = uid.trim()
        if (uidLimpio.isEmpty()) return

        // El borrado físico de las imágenes del usuario en Cloudinary se conectará
        // cuando el backend Spring Boot esté desplegado.
        eliminarSubcoleccionUsuario(uidLimpio, "historial_rutas")
        eliminarSubcoleccionUsuario(uidLimpio, "notificaciones")
        firestore.collection("usuarios").document(uidLimpio).delete()
        limpiarCacheUsuario()
    }
}