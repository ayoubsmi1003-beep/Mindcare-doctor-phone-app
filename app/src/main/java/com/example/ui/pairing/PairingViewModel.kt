package com.example.ui.pairing

import android.content.Context
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.security.DiscoveredClinic
import com.example.core.security.LanDiscoveryAndPairing
import com.example.core.security.PairedClinicState
import com.example.data.repository.ClinicAuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PairingUiState(
  val isScanning: Boolean = false,
  val isProbingHost: Boolean = false,
  val isPairing: Boolean = false,
  val clinics: List<DiscoveredClinic> = emptyList(),
  val selectedClinic: DiscoveredClinic? = null,
  val probeHostInput: String = "",
  val invitationSecret: String = "",
  val deviceLabel: String = Build.MODEL?.takeIf { it.isNotBlank() } ?: "Téléphone médecin",
  val manualMode: Boolean = false,
  val manualHostIp: String = "",
  val manualPort: String = "43118",
  val manualCertPem: String = "",
  val manualDeviceToken: String = "",
  val errorMessage: String? = null,
  val pairedSuccess: PairedClinicState? = null,
)

class PairingViewModel(
  private val authRepository: ClinicAuthRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(PairingUiState())
  val uiState: StateFlow<PairingUiState> = _uiState.asStateFlow()

  fun scanLan(context: Context) {
    viewModelScope.launch {
      _uiState.update { it.copy(isScanning = true, errorMessage = null) }
      val found = authRepository.discoverClinics(context)
      _uiState.update { state ->
        state.copy(
          isScanning = false,
          clinics = found,
          selectedClinic = state.selectedClinic ?: found.firstOrNull(),
          errorMessage = if (found.isEmpty()) {
            "Aucun poste MindCare détecté en diffusion Wi-Fi. Saisissez l'IP du PC médecin ci-dessous (ex: 192.168.1.42) pour le sonder directement."
          } else {
            null
          },
        )
      }
    }
  }

  fun onProbeHostChange(value: String) {
    _uiState.update { it.copy(probeHostInput = value, errorMessage = null) }
  }

  fun probeByHost(context: Context) {
    val host = _uiState.value.probeHostInput.trim()
    if (host.isEmpty()) {
      _uiState.update { it.copy(errorMessage = "Saisissez l'adresse IP ou le nom réseau du poste Windows.") }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isProbingHost = true, errorMessage = null) }
      val found = authRepository.discoverClinicAtHost(host, context)
      _uiState.update { state ->
        val merged = (found + state.clinics).distinctBy { "${it.id}|${it.origin}" }
        state.copy(
          isProbingHost = false,
          clinics = merged,
          selectedClinic = found.firstOrNull() ?: state.selectedClinic,
          errorMessage = if (found.isEmpty()) {
            "Aucune réponse sur $host (port UDP 43119). Vérifiez que MindCare OS est ouvert sur le PC et sur le même Wi-Fi."
          } else {
            null
          },
        )
      }
    }
  }

  fun selectClinic(clinic: DiscoveredClinic) {
    _uiState.update { it.copy(selectedClinic = clinic, manualMode = false, errorMessage = null) }
  }

  fun onSecretChange(raw: String) {
    val clean = LanDiscoveryAndPairing.normalizeInvitationSecret(raw).take(24)
    _uiState.update { it.copy(invitationSecret = clean, errorMessage = null) }
  }

  fun onDeviceLabelChange(value: String) {
    _uiState.update { it.copy(deviceLabel = value.take(64)) }
  }

  fun toggleManualMode(enabled: Boolean) {
    _uiState.update { it.copy(manualMode = enabled, errorMessage = null) }
  }

  fun onManualHostIpChange(value: String) {
    _uiState.update { it.copy(manualHostIp = value, errorMessage = null) }
  }

  fun onManualPortChange(value: String) {
    _uiState.update { it.copy(manualPort = value.filter { ch -> ch.isDigit() }.take(5), errorMessage = null) }
  }

  fun onManualCertPemChange(value: String) {
    _uiState.update { it.copy(manualCertPem = value, errorMessage = null) }
  }

  fun onManualDeviceTokenChange(value: String) {
    _uiState.update { it.copy(manualDeviceToken = value, errorMessage = null) }
  }

  fun submitPairing(onPaired: () -> Unit) {
    val state = _uiState.value
    if (state.isPairing) return

    viewModelScope.launch {
      _uiState.update { it.copy(isPairing = true, errorMessage = null) }

      val result: Result<PairedClinicState> = if (state.manualMode) {
        val rawHost = state.manualHostIp.trim()
        val port = state.manualPort.toIntOrNull() ?: 43118
        val origin = if (rawHost.startsWith("https://", ignoreCase = true)) {
          rawHost
        } else {
          "https://$rawHost:$port"
        }
        authRepository.configureManualClinic(
          rawOrigin = origin,
          clinicId = "manual-lan",
          certificatePem = state.manualCertPem,
          deviceToken = state.manualDeviceToken,
        )
      } else {
        val target = state.selectedClinic
        if (target == null) {
          Result.failure(IllegalStateException("Sélectionnez d'abord un poste cabinet détecté."))
        } else if (state.invitationSecret.length != 24) {
          Result.failure(IllegalArgumentException("Le code d'invitation doit contenir 24 caractères."))
        } else {
          authRepository.pairWithClinic(
            clinic = target,
            invitationSecret = state.invitationSecret,
            deviceLabel = state.deviceLabel.ifBlank { "Téléphone médecin" },
          )
        }
      }

      result.fold(
        onSuccess = { paired ->
          _uiState.update { it.copy(isPairing = false, pairedSuccess = paired, errorMessage = null) }
          onPaired()
        },
        onFailure = { err ->
          _uiState.update {
            it.copy(
              isPairing = false,
              errorMessage = err.message ?: "Échec de l'appairage avec le poste cabinet.",
            )
          }
        },
      )
    }
  }
}
