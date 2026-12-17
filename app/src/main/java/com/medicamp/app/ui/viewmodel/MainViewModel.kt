package com.medicamp.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medicamp.app.data.model.AppLanguage
import com.medicamp.app.data.model.StaffUser
import com.medicamp.app.data.repository.AuthRepository
import com.medicamp.app.data.repository.AuthResult
import com.medicamp.app.util.NetworkMonitor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface LoginUiState {
    data object Idle : LoginUiState
    data object Loading : LoginUiState
    data class Error(val message: String) : LoginUiState
    data class ResetSent(val email: String) : LoginUiState
}

@HiltViewModel
class MainViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    networkMonitor: NetworkMonitor
) : ViewModel() {

    val currentStaff: StateFlow<StaffUser?> = authRepository.observeAuthStaff()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    private val _language = MutableStateFlow(AppLanguage.EN)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _darkMode = MutableStateFlow(false)
    val darkMode: StateFlow<Boolean> = _darkMode.asStateFlow()

    private val _loginState = MutableStateFlow<LoginUiState>(LoginUiState.Idle)
    val loginState: StateFlow<LoginUiState> = _loginState.asStateFlow()

    fun toggleLanguage() {
        _language.value = if (_language.value == AppLanguage.EN) AppLanguage.ML else AppLanguage.EN
    }

    fun toggleDarkMode() {
        _darkMode.value = !_darkMode.value
    }

    fun signIn(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _loginState.value = LoginUiState.Error("Email and password are required.")
            return
        }
        viewModelScope.launch {
            _loginState.value = LoginUiState.Loading
            when (val result = authRepository.signIn(email, password)) {
                is AuthResult.Success -> _loginState.value = LoginUiState.Idle
                AuthResult.Unauthorized -> _loginState.value = LoginUiState.Error(
                    "Access denied. Your account is not authorized as MEDICAMP staff."
                )
                AuthResult.Disabled -> _loginState.value = LoginUiState.Error(
                    "Your staff account has been disabled by an Administrator."
                )
                is AuthResult.Error -> _loginState.value = LoginUiState.Error(result.message)
            }
        }
    }

    fun sendPasswordReset(email: String) {
        if (email.isBlank()) {
            _loginState.value = LoginUiState.Error("Enter your email address first.")
            return
        }
        viewModelScope.launch {
            _loginState.value = LoginUiState.Loading
            authRepository.sendPasswordReset(email)
                .onSuccess { _loginState.value = LoginUiState.ResetSent(email.trim()) }
                .onFailure { _loginState.value = LoginUiState.Error(it.localizedMessage ?: "Reset failed") }
        }
    }

    fun clearLoginMessage() {
        _loginState.value = LoginUiState.Idle
    }

    fun signOut() {
        authRepository.signOut()
        _loginState.value = LoginUiState.Idle
    }
}
