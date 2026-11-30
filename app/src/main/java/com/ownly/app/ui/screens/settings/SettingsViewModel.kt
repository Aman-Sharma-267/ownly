package com.ownly.app.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.ownly.app.OwnlyApplication
import com.ownly.app.data.prefs.SettingsStore
import com.ownly.app.reminders.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class SettingsViewModel(private val app: OwnlyApplication) : ViewModel() {

    private val store = SettingsStore(app)

    private val _user = MutableStateFlow(app.authRepository.currentUser())
    val user: StateFlow<FirebaseUser?> = _user.asStateFlow()

    private val _remindersEnabled = MutableStateFlow(store.remindersEnabled)
    val remindersEnabled: StateFlow<Boolean> = _remindersEnabled.asStateFlow()

    private val _leadDays = MutableStateFlow(store.leadDays)
    val leadDays: StateFlow<Int> = _leadDays.asStateFlow()

    /** Debug-only: the App Check token that must be registered in the console. */
    private val _appCheckToken = MutableStateFlow<String?>(null)
    val appCheckToken: StateFlow<String?> = _appCheckToken.asStateFlow()

    fun loadAppCheckToken() {
        _appCheckToken.value = null
        viewModelScope.launch {
            _appCheckToken.value = runCatching {
                Firebase.appCheck.getAppCheckToken(false).await().token
            }.getOrElse { "Could not get a token: ${it.message ?: "unknown error"}" }
        }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        store.remindersEnabled = enabled
        _remindersEnabled.value = enabled
        if (enabled) ReminderScheduler.schedule(app) else ReminderScheduler.cancel(app)
    }

    fun setLeadDays(days: Int) {
        store.leadDays = days
        _leadDays.value = days
    }

    /** Runs the daily warranty check immediately (handy for demos). */
    fun checkForRemindersNow() {
        ReminderScheduler.runCheckNow(app)
    }

    fun signOut() {
        viewModelScope.launch {
            app.authRepository.signOut()
            _user.value = null
        }
    }

    companion object {
        fun factory(app: OwnlyApplication): ViewModelProvider.Factory = viewModelFactory {
            initializer { SettingsViewModel(app) }
        }
    }
}
