package com.ownly.app.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.auth.FirebaseUser
import com.ownly.app.OwnlyApplication
import com.ownly.app.data.repo.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(private val auth: AuthRepository) : ViewModel() {

    private val _user = MutableStateFlow(auth.currentUser())
    val user: StateFlow<FirebaseUser?> = _user.asStateFlow()

    fun signOut() {
        viewModelScope.launch {
            auth.signOut()
            _user.value = null
        }
    }

    companion object {
        fun factory(app: OwnlyApplication): ViewModelProvider.Factory = viewModelFactory {
            initializer { SettingsViewModel(app.authRepository) }
        }
    }
}
