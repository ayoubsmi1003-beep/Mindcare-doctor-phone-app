package com.example.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.security.PairedClinicState
import com.example.data.network.MindCareResult
import com.example.data.repository.ClinicAuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
  val pairedClinic: PairedClinicState? = null,
  val email: String = "",
  val password: String = "",
  val passwordVisible: Boolean = false,
  val isLoading: Boolean = false,
  val isServerReachable: Boolean? = null,
  val errorMessage: String? = null,
)

class LoginViewModel(
  private val authRepository: ClinicAuthRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(LoginUiState())
  val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

  fun refreshClinicBanner() {
    viewModelScope.launch {
      val paired = authRepository.getPairedState()
      _uiState.update { it.copy(pairedClinic = paired) }
      if (paired != null) {
        val health = authRepository.checkHealth()
        _uiState.update {
          it.copy(isServerReachable = health is MindCareResult.Ok && health.data)
        }
      }
    }
  }

  fun onEmailChange(value: String) {
    _uiState.update { it.copy(email = value, errorMessage = null) }
  }

  fun onPasswordChange(value: String) {
    _uiState.update { it.copy(password = value, errorMessage = null) }
  }

  fun togglePasswordVisibility() {
    _uiState.update { it.copy(passwordVisible = !it.passwordVisible) }
  }

  fun signIn(onAuthenticated: () -> Unit) {
    val state = _uiState.value
    if (state.isLoading) return
    val cleanEmail = state.email.trim()
    if (cleanEmail.isEmpty() || state.password.isEmpty()) {
      _uiState.update { it.copy(errorMessage = "Saisissez votre identifiant praticienne et mot de passe.") }
      return
    }
    if (state.password.toByteArray(Charsets.UTF_8).size > 72) {
      _uiState.update { it.copy(errorMessage = "Le mot de passe dépasse la limite de 72 octets.") }
      return
    }

    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true, errorMessage = null) }
      when (val res = authRepository.signIn(cleanEmail, state.password)) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(isLoading = false, password = "", errorMessage = null) }
          onAuthenticated()
        }
        is MindCareResult.Err -> {
          _uiState.update { it.copy(isLoading = false, errorMessage = res.error.message) }
        }
      }
    }
  }

  fun unpair(onUnpaired: () -> Unit) {
    viewModelScope.launch {
      authRepository.unpairClinic()
      onUnpaired()
    }
  }
}
