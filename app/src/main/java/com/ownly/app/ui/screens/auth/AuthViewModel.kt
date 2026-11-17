package com.ownly.app.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ownly.app.data.repo.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Which half of the single auth screen is active. */
enum class AuthMode { LOGIN, SIGN_UP }

data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val busy: Boolean = false,
    val error: String? = null,
)

class AuthViewModel(private val auth: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun setMode(mode: AuthMode) = _uiState.update { it.copy(mode = mode, error = null) }

    fun submit(name: String, email: String, password: String) {
        val mode = _uiState.value.mode
        if (email.isBlank() || password.isBlank() || (mode == AuthMode.SIGN_UP && name.isBlank())) return
        if (password.length < 6) {
            _uiState.update { it.copy(error = "Password must be at least 6 characters") }
            return
        }
        _uiState.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            val result = if (mode == AuthMode.SIGN_UP) {
                auth.signUp(name, email, password)
            } else {
                auth.signIn(email, password)
            }
            result.fold(
                onSuccess = {
                    // AuthState flow in OwnlyApp picks up the signed-in user automatically.
                    _uiState.update { it.copy(busy = false) }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(busy = false, error = friendlyMessage(e)) }
                },
            )
        }
    }

    private fun friendlyMessage(e: Throwable): String = when {
        e.message?.contains("email address is already in use", ignoreCase = true) == true ->
            "This email already has an account. Try signing in."
        e.message?.contains("password is invalid", ignoreCase = true) == true ->
            "Wrong email or password."
        e.message?.contains("no user record", ignoreCase = true) == true ->
            "No account with this email. Sign up first."
        e.message?.contains("network", ignoreCase = true) == true ->
            "Network problem — check your connection and retry."
        else -> e.message ?: "Something went wrong. Please try again."
    }
}
