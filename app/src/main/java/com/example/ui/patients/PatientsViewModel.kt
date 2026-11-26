package com.example.ui.patients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.network.CabinetStreamSignal
import com.example.data.network.ClinicRealtimeClient
import com.example.data.network.MindCareResult
import com.example.data.repository.PatientsAndClinicalRepository
import com.example.domain.model.CreatePatientInput
import com.example.domain.model.PatientListItem
import com.example.domain.model.SimilarPatientCandidate
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PatientsListUiState(
  val query: String = "",
  val patients: List<PatientListItem> = emptyList(),
  val isLoading: Boolean = true,
  val showCreateDialog: Boolean = false,
  val similarCandidates: List<SimilarPatientCandidate> = emptyList(),
  val isSubmitting: Boolean = false,
  val errorMessage: String? = null,
)

class PatientsViewModel(
  private val patientsRepo: PatientsAndClinicalRepository,
  private val realtimeClient: ClinicRealtimeClient? = null,
) : ViewModel() {

  private val _uiState = MutableStateFlow(PatientsListUiState())
  val uiState: StateFlow<PatientsListUiState> = _uiState.asStateFlow()

  private var searchJob: Job? = null
  private var duplicateJob: Job? = null

  init {
    loadPatients("")
    realtimeClient?.let { rt ->
      viewModelScope.launch {
        rt.events.collect { sig ->
          when (sig) {
            is CabinetStreamSignal.ResyncRequired -> loadPatients(_uiState.value.query)
            is CabinetStreamSignal.Event -> {
              if (sig.kind.contains("patient") || sig.kind.contains("consultation")) {
                loadPatients(_uiState.value.query)
              }
            }
          }
        }
      }
    }
  }

  fun onQueryChange(newQuery: String) {
    _uiState.update { it.copy(query = newQuery) }
    searchJob?.cancel()
    searchJob = viewModelScope.launch {
      delay(280)
      loadPatients(newQuery)
    }
  }

  fun refresh() {
    loadPatients(_uiState.value.query)
  }

  private fun loadPatients(query: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true, errorMessage = null) }
      when (val res = patientsRepo.searchPatients(query = query, limit = 60, offset = 0)) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(isLoading = false, patients = res.data, errorMessage = null) }
        }
        is MindCareResult.Err -> {
          _uiState.update { it.copy(isLoading = false, errorMessage = res.error.message) }
        }
      }
    }
  }

  fun openCreateDialog() {
    _uiState.update { it.copy(showCreateDialog = true, similarCandidates = emptyList(), errorMessage = null) }
  }

  fun dismissCreateDialog() {
    _uiState.update { it.copy(showCreateDialog = false, similarCandidates = emptyList()) }
  }

  fun checkDuplicates(firstName: String, lastName: String, phone: String, birthDate: String) {
    if (firstName.trim().length < 2 && lastName.trim().length < 2 && phone.trim().length < 5) {
      _uiState.update { it.copy(similarCandidates = emptyList()) }
      return
    }
    duplicateJob?.cancel()
    duplicateJob = viewModelScope.launch {
      delay(300)
      when (
        val res = patientsRepo.findSimilarPatients(
          firstName = firstName,
          lastName = lastName,
          phone = phone,
          birthDate = birthDate,
        )
      ) {
        is MindCareResult.Ok -> _uiState.update { it.copy(similarCandidates = res.data) }
        is MindCareResult.Err -> Unit
      }
    }
  }

  fun createPatient(
    firstName: String,
    lastName: String,
    phone: String,
    birthDate: String?,
    sex: String?,
    maritalStatus: String?,
    notesAdmin: String?,
    onCreated: (String) -> Unit,
  ) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
      when (
        val res = patientsRepo.createPatient(
          CreatePatientInput(
            firstName = firstName,
            lastName = lastName,
            phone = phone,
            birthDate = birthDate,
            sex = sex,
            maritalStatus = maritalStatus,
            notesAdmin = notesAdmin,
          ),
        )
      ) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(isSubmitting = false, showCreateDialog = false) }
          refresh()
          onCreated(res.data)
        }
        is MindCareResult.Err -> {
          _uiState.update { it.copy(isSubmitting = false, errorMessage = res.error.message) }
        }
      }
    }
  }
}
