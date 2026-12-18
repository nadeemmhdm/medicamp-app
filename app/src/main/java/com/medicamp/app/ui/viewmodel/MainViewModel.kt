package com.medicamp.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medicamp.app.data.model.AppLanguage
import com.medicamp.app.data.model.StaffUser
import com.medicamp.app.data.repository.AuthRepository
import com.medicamp.app.data.repository.AuthResult
import com.medicamp.app.util.NetworkMonitor
import com.medicamp.app.util.TotpHelper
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
    data class RequiresTotp(val staff: StaffUser) : LoginUiState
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

    private val _totpVerifiedUid = MutableStateFlow<String?>(null)
    val totpVerifiedUid: StateFlow<String?> = _totpVerifiedUid.asStateFlow()

    private val _profileMessage = MutableStateFlow<String?>(null)
    val profileMessage: StateFlow<String?> = _profileMessage.asStateFlow()

    private val _profileBusy = MutableStateFlow(false)
    val profileBusy: StateFlow<Boolean> = _profileBusy.asStateFlow()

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
                is AuthResult.Success -> {
                    val staff = result.staff
                    if (staff.totpEnabled && !staff.totpSecret.isNullOrBlank()) {
                        _totpVerifiedUid.value = null
                        _loginState.value = LoginUiState.RequiresTotp(staff)
                    } else {
                        _totpVerifiedUid.value = staff.uid
                        _loginState.value = LoginUiState.Idle
                    }
                }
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

    fun verifyLoginTotp(code: String) {
        val staff = currentStaff.value
            ?: (_loginState.value as? LoginUiState.RequiresTotp)?.staff
            ?: return
        val secret = staff.totpSecret.orEmpty()
        if (TotpHelper.verifyCode(secret, code)) {
            _totpVerifiedUid.value = staff.uid
            _loginState.value = LoginUiState.Idle
        } else {
            _loginState.value = LoginUiState.Error("Invalid 6-digit authenticator code. Try again.")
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
        if (_loginState.value !is LoginUiState.RequiresTotp) {
            _loginState.value = LoginUiState.Idle
        }
    }

    fun changePassword(currentPassword: String, newPassword: String) {
        if (newPassword.length < 6) {
            _profileMessage.value = "New password must be at least 6 characters."
            return
        }
        viewModelScope.launch {
            _profileBusy.value = true
            authRepository.changePassword(currentPassword, newPassword)
                .onSuccess { _profileMessage.value = "Password updated successfully." }
                .onFailure { _profileMessage.value = it.localizedMessage ?: "Password update failed." }
            _profileBusy.value = false
        }
    }

    fun deleteAccount(currentPassword: String) {
        viewModelScope.launch {
            _profileBusy.value = true
            authRepository.deleteAccount(currentPassword)
                .onSuccess {
                    _totpVerifiedUid.value = null
                    _profileMessage.value = "Account deleted."
                }
                .onFailure { _profileMessage.value = it.localizedMessage ?: "Account deletion failed." }
            _profileBusy.value = false
        }
    }

    fun enableTotp(secret: String, verificationCode: String) {
        val staff = currentStaff.value ?: return
        if (!TotpHelper.verifyCode(secret, verificationCode)) {
            _profileMessage.value = "Invalid 6-digit TOTP code. Check your authenticator app time."
            return
        }
        viewModelScope.launch {
            _profileBusy.value = true
            authRepository.enableTotp(staff.uid, secret)
                .onSuccess {
                    _totpVerifiedUid.value = staff.uid
                    _profileMessage.value = "2FA Authenticator enabled successfully."
                }
                .onFailure { _profileMessage.value = it.localizedMessage ?: "Failed to enable 2FA." }
            _profileBusy.value = false
        }
    }

    fun disableTotp(verificationCode: String) {
        val staff = currentStaff.value ?: return
        val secret = staff.totpSecret.orEmpty()
        if (secret.isNotBlank() && !TotpHelper.verifyCode(secret, verificationCode)) {
            _profileMessage.value = "Invalid 6-digit TOTP code."
            return
        }
        viewModelScope.launch {
            _profileBusy.value = true
            authRepository.disableTotp(staff.uid)
                .onSuccess { _profileMessage.value = "2FA Authenticator disabled." }
                .onFailure { _profileMessage.value = it.localizedMessage ?: "Failed to disable 2FA." }
            _profileBusy.value = false
        }
    }

    fun clearProfileMessage() {
        _profileMessage.value = null
    }

    fun signOut() {
        authRepository.signOut()
        _totpVerifiedUid.value = null
        _loginState.value = LoginUiState.Idle
    }
}
