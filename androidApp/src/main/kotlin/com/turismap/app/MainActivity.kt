package com.turismap.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.turismap.app.data.repository.AutenticacionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var callbackTokenGoogle: ((String?) -> Unit)? = null

    // Launcher que captura la respuesta del selector de Google
    private val googleSignInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { resultado ->
        val callback = callbackTokenGoogle
        callbackTokenGoogle = null
        if (resultado.resultCode == RESULT_OK) {
            val tarea = GoogleSignIn.getSignedInAccountFromIntent(resultado.data)
            try {
                val cuenta = tarea.getResult(ApiException::class.java)
                val idToken = cuenta.idToken?.takeIf { it.isNotBlank() }
                if (callback != null) {
                    callback.invoke(idToken)
                } else if (idToken != null) {
                    // Respaldo resiliente si la UI/Activity se recreó mientras el selector estaba abierto
                    lifecycleScope.launch {
                        try {
                            AutenticacionRepository.iniciarSesionConGoogle(idToken)
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Exception) {
                            // LoginScreen sigue visible para reintentar
                        }
                    }
                }
            } catch (_: ApiException) {
                callback?.invoke(null)
            } catch (_: Exception) {
                callback?.invoke(null)
            }
        } else {
            callback?.invoke(null)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Cliente Google Sign-In con el Web Client ID generado por google-services
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .requestProfile()
            .build()
        val googleClient = GoogleSignIn.getClient(this, gso)

        // Acción que pasamos directamente a App()
        val solicitarGoogleSignIn: ((String?) -> Unit) -> Unit = { callback ->
            callbackTokenGoogle = callback
            try {
                googleClient.signOut().addOnCompleteListener {
                    try {
                        googleSignInLauncher.launch(googleClient.signInIntent)
                    } catch (_: Exception) {
                        val pendiente = callbackTokenGoogle
                        callbackTokenGoogle = null
                        pendiente?.invoke(null)
                    }
                }
            } catch (_: Exception) {
                val pendiente = callbackTokenGoogle
                callbackTokenGoogle = null
                pendiente?.invoke(null)
            }
        }

        val cerrarSesionGoogle: () -> Unit = {
            try {
                googleClient.signOut()
            } catch (_: Exception) {
                // Ignorar si Google Play Services no tiene sesión activa
            }
        }

        setContent {
            var mostrarSplash by rememberSaveable { mutableStateOf(true) }

            if (mostrarSplash) {
                SplashVideoScreen(
                    onSplashFinished = { mostrarSplash = false }
                )
            } else {
                App(
                    onSolicitarGoogleSignIn = solicitarGoogleSignIn,
                    onCerrarSesion = cerrarSesionGoogle
                )
            }
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}