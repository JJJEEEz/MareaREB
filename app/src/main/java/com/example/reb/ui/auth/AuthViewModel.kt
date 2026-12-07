package com.example.reb.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.reb.data.remote.SupabaseClientProvider
import io.github.jan.supabase.gotrue.SessionStatus
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.providers.Google
import io.github.jan.supabase.gotrue.providers.builtin.Email
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isLoginMode: Boolean = true,
    val isLoading: Boolean = false,
    val isCheckingSession: Boolean = true,
    val isAuthenticated: Boolean = false,
    val isNewRegistration: Boolean = false,
    val isGuest: Boolean = false,
    val currentUserId: String? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class AuthViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState

    init {
        observeSessionStatus()
    }

    private fun observeSessionStatus() {
        val client = SupabaseClientProvider.client
        if (client == null) {
            _uiState.value = _uiState.value.copy(isCheckingSession = false)
            return
        }
        viewModelScope.launch {
            client.auth.sessionStatus.collect { status ->
                when (status) {
                    is SessionStatus.Authenticated -> {
                        val userId = status.session.user?.id
                        _uiState.value = _uiState.value.copy(
                            isAuthenticated = true,
                            isGuest = false,
                            currentUserId = userId,
                            isLoading = false,
                            isCheckingSession = false
                        )
                    }
                    is SessionStatus.NotAuthenticated -> {
                        if (!_uiState.value.isGuest) {
                            _uiState.value = _uiState.value.copy(
                                isAuthenticated = false,
                                currentUserId = null,
                                isLoading = false,
                                isCheckingSession = false
                            )
                        } else {
                            _uiState.value = _uiState.value.copy(isCheckingSession = false)
                        }
                    }
                    is SessionStatus.LoadingFromStorage -> {
                        _uiState.value = _uiState.value.copy(isCheckingSession = true)
                    }
                    else -> {
                        _uiState.value = _uiState.value.copy(isCheckingSession = false)
                    }
                }
            }
        }
    }

    fun handleDeepLink(intent: android.content.Intent?) {
        val data: android.net.Uri? = intent?.data
        if (data != null && data.scheme == "reb" && data.host == "login-callback") {
            viewModelScope.launch {
                _uiState.value = _uiState.value.copy(isLoading = true)
                try {
                    val client = SupabaseClientProvider.client
                    if (client != null) {
                        val code = data.getQueryParameter("code")
                        if (!code.isNullOrEmpty()) {
                            client.auth.exchangeCodeForSession(code)
                        } else {
                            val fragment = data.fragment ?: ""
                            val params = fragment.split("&").associate {
                                val parts = it.split("=")
                                if (parts.size == 2) parts[0] to parts[1] else "" to ""
                            }
                            val accessToken = params["access_token"]
                            val refreshToken = params["refresh_token"]
                            if (!accessToken.isNullOrEmpty() && !refreshToken.isNullOrEmpty()) {
                                client.auth.importAuthToken(accessToken, refreshToken)
                            } else {
                                client.auth.retrieveUserForCurrentSession()
                            }
                        }
                        val session = client.auth.currentSessionOrNull()
                        val userId = session?.user?.id ?: client.auth.currentUserOrNull()?.id
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isAuthenticated = true,
                            isGuest = false,
                            currentUserId = userId,
                            successMessage = "¡Sesión iniciada con Google!"
                        )
                    }
                } catch (e: Exception) {
                    _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = "Error al completar inicio de sesión con Google: ${e.localizedMessage}")
                }
            }
        }
    }

    fun onNameChange(name: String) {
        _uiState.value = _uiState.value.copy(name = name, errorMessage = null)
    }

    fun onEmailChange(email: String) {
        _uiState.value = _uiState.value.copy(email = email, errorMessage = null)
    }

    fun onPasswordChange(password: String) {
        _uiState.value = _uiState.value.copy(password = password, errorMessage = null)
    }

    fun onConfirmPasswordChange(confirmPassword: String) {
        _uiState.value = _uiState.value.copy(confirmPassword = confirmPassword, errorMessage = null)
    }

    fun toggleAuthMode() {
        _uiState.value = _uiState.value.copy(
            isLoginMode = !_uiState.value.isLoginMode,
            errorMessage = null,
            successMessage = null
        )
    }

    fun authenticate() {
        val name = _uiState.value.name.trim()
        val email = _uiState.value.email.trim()
        val password = _uiState.value.password.trim()
        val confirmPassword = _uiState.value.confirmPassword.trim()

        if (!_uiState.value.isLoginMode) {
            if (name.isEmpty()) {
                _uiState.value = _uiState.value.copy(errorMessage = "Por favor ingresa tu nombre completo.")
                return
            }
            if (password != confirmPassword) {
                _uiState.value = _uiState.value.copy(errorMessage = "Las contraseñas no coinciden.")
                return
            }
        }

        if (email.isEmpty() || password.isEmpty()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Por favor completa correo y contraseña.")
            return
        }

        val client = SupabaseClientProvider.client
        if (client == null) {
            _uiState.value = _uiState.value.copy(
                isAuthenticated = true,
                isNewRegistration = !_uiState.value.isLoginMode,
                successMessage = "Modo Offline Activo"
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, successMessage = null)
            try {
                if (_uiState.value.isLoginMode) {
                    client.auth.signInWith(Email) {
                        this.email = email
                        this.password = password
                    }
                    val userId = client.auth.currentSessionOrNull()?.user?.id ?: client.auth.currentUserOrNull()?.id
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isAuthenticated = true,
                        isNewRegistration = false,
                        currentUserId = userId,
                        successMessage = "¡Sesión iniciada con éxito!"
                    )
                } else {
                    client.auth.signUpWith(Email) {
                        this.email = email
                        this.password = password
                    }
                    val session = client.auth.currentSessionOrNull()
                    if (session != null) {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isAuthenticated = true,
                            isNewRegistration = true,
                            currentUserId = session.user?.id,
                            successMessage = "¡Registro exitoso!"
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isAuthenticated = false,
                            isLoginMode = true,
                            successMessage = "Cuenta creada. Revisa tu correo para confirmarla y luego inicia sesión."
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "Error al autenticar"
                )
            }
        }
    }

    fun loginWithGoogle() {
        val client = SupabaseClientProvider.client
        if (client == null) {
            _uiState.value = _uiState.value.copy(
                isAuthenticated = true,
                successMessage = "Modo Offline Activo"
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            try {
                // signInWith launches browser flow and suspends until browser intent is launched
                client.auth.signInWith(Google, redirectUrl = "reb://login-callback")
                // Do NOT set isAuthenticated = true here immediately; wait for browser redirect via DeepLink
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "Error al iniciar sesión con Google"
                )
            }
        }
    }

    fun continueAsGuest(onGuest: (suspend () -> Unit)? = null) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            onGuest?.invoke()
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                isAuthenticated = true,
                isGuest = true,
                currentUserId = "guest",
                successMessage = "Modo Invitado Activo"
            )
        }
    }

    fun logout(
        onBeforeSignOut: (suspend () -> Unit)? = null,
        onLogout: (suspend () -> Unit)? = null
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                onBeforeSignOut?.invoke()
            } catch (_: Exception) {}
            try {
                SupabaseClientProvider.client?.auth?.signOut()
            } catch (e: Exception) {
                e.printStackTrace()
            }
            onLogout?.invoke()
            _uiState.value = AuthUiState(isCheckingSession = false, isAuthenticated = false)
        }
    }
}
