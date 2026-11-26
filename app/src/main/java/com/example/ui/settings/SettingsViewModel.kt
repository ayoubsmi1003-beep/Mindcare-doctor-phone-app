package com.example.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.security.PairedClinicState
import com.example.data.network.MindCareResult
import com.example.data.repository.ClinicAuthRepository
import com.example.domain.model.CabinetInfo
import com.example.domain.model.PractitionerProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
  val pairedClinic: PairedClinicState? = null,
  val cabinet: CabinetInfo? = null,
  val profile: PractitionerProfile? = null,
  val cabinetNameInput: String = "",
  val cabinetAddressInput: String = "",
  val cabinetPhoneInput: String = "",
  val fullNameInput: String = "",
  val specialityInput: String = "",
  val orderNumberInput: String = "",
  val phoneInput: String = "",
  val isLoading: Boolean = true,
  val isSaving: Boolean = false,
  val feedback: String? = null,
)

class SettingsViewModel(
  private val authRepo: ClinicAuthRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(SettingsUiState())
  val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

  init {
    refresh()
  }

  fun refresh() {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true) }
      val paired = authRepo.getPairedState()
      val cab = (authRepo.getMyCabinet() as? MindCareResult.Ok)?.data
      val prof = (authRepo.getMyProfile() as? MindCareResult.Ok)?.data
      _uiState.update {
        it.copy(
          isLoading = false,
          pairedClinic = paired,
          cabinet = cab,
          profile = prof,
          cabinetNameInput = cab?.name.orEmpty(),
          cabinetAddressInput = cab?.address.orEmpty(),
          cabinetPhoneInput = cab?.phone.orEmpty(),
          fullNameInput = prof?.fullName.orEmpty(),
          specialityInput = prof?.specialityFr.orEmpty(),
          orderNumberInput = prof?.orderNumber.orEmpty(),
          phoneInput = prof?.phone.orEmpty(),
        )
      }
    }
  }

  fun updateFields(
    cabName: String? = null,
    cabAddr: String? = null,
    cabPhone: String? = null,
    fullName: String? = null,
    speciality: String? = null,
    orderNo: String? = null,
    phone: String? = null,
  ) {
    _uiState.update {
      it.copy(
        cabinetNameInput = cabName ?: it.cabinetNameInput,
        cabinetAddressInput = cabAddr ?: it.cabinetAddressInput,
        cabinetPhoneInput = cabPhone ?: it.cabinetPhoneInput,
        fullNameInput = fullName ?: it.fullNameInput,
        specialityInput = speciality ?: it.specialityInput,
        orderNumberInput = orderNo ?: it.orderNumberInput,
        phoneInput = phone ?: it.phoneInput,
      )
    }
  }

  fun saveAll() {
    val st = _uiState.value
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      val r1 = authRepo.updateCabinet(st.cabinetNameInput, st.cabinetAddressInput, st.cabinetPhoneInput)
      val r2 = authRepo.updateProfile(
        fullName = st.fullNameInput,
        title = st.profile?.title,
        specialityFr = st.specialityInput,
        orderNumber = st.orderNumberInput,
        phone = st.phoneInput,
      )
      val msg = if (r1 is MindCareResult.Ok && r2 is MindCareResult.Ok) {
        "Paramètres enregistrés."
      } else {
        (r1 as? MindCareResult.Err)?.error?.message
          ?: (r2 as? MindCareResult.Err)?.error?.message
          ?: "Impossible d'enregistrer."
      }
      _uiState.update { it.copy(isSaving = false, feedback = msg) }
      refresh()
    }
  }

  fun signOut(onSignedOut: () -> Unit) {
    viewModelScope.launch {
      authRepo.signOut()
      onSignedOut()
    }
  }

  fun unpairClinic(onUnpaired: () -> Unit) {
    viewModelScope.launch {
      authRepo.unpairClinic()
      onUnpaired()
    }
  }

  fun clearFeedback() {
    _uiState.update { it.copy(feedback = null) }
  }
}
