package com.ownly.app.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.ownly.app.data.repo.AuthRepository
import com.ownly.app.data.repo.WrongPasswordException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val busy: Boolean = false,
    val error: String? = null,
)

class AuthViewModel(private val auth: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun submit(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) return
        if (password.length < 6) {
            _uiState.update { it.copy(error = "Password must be at least 6 characters") }
            return
        }
        _uiState.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            auth.signInOrCreate(email, password).fold(
                onSuccess = { _uiState.update { it.copy(busy = false) } },
                onFailure = { e -> _uiState.update { it.copy(busy = false, error = friendlyMessage(e)) } },
            )
        }
    }

    fun submitGoogle(idToken: String) {
        _uiState.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            auth.signInWithGoogle(idToken).fold(
                onSuccess = { _uiState.update { it.copy(busy = false) } },
                onFailure = { e -> _uiState.update { it.copy(busy = false, error = friendlyMessage(e)) } },
            )
        }
    }

    fun showError(message: String) = _uiState.update { it.copy(busy = false, error = message) }

    private fun friendlyMessage(e: Throwable): String = when {
        e is WrongPasswordException ->
            "Wrong password for this email."
        e is FirebaseAuthWeakPasswordException ->
            "Password must be at least 6 characters."
        e.message?.contains("different sign-in", ignoreCase = true) == true ||
            e.message?.contains("different credential", ignoreCase = true) == true ->
            "This email already signs in with a password. Use the password field above."
        e is FirebaseAuthUserCollisionException ->
            "That email already has an account."
        e is FirebaseAuthInvalidCredentialsException ->
            "Wrong email or password."
        e.message?.contains("network", ignoreCase = true) == true ->
            "Network problem — check your connection and retry."
        e.message?.contains("badly formatted", ignoreCase = true) == true ->
            "That doesn't look like a valid email address."
        else -> e.message ?: "Something went wrong. Please try again."
    }
}
