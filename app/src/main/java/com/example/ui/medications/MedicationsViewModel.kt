package com.example.ui.medications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.network.CabinetStreamSignal
import com.example.data.network.ClinicRealtimeClient
import com.example.data.network.MindCareResult
import com.example.data.repository.AlgiersCalendar
import com.example.data.repository.PatientsAndClinicalRepository
import com.example.domain.model.MedicationCatalogItem
import com.example.domain.model.MedicationVariant
import com.example.domain.model.MedicationWorkloadFilter
import com.example.domain.model.MedicationWorkloadRow
import com.example.domain.model.MedicationWorkloadSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MedicationsSubTab(val label: String) {
  Suivi("Suivi patients"),
  Catalogue("Catalogue DCI"),
}

data class MedicationsUiState(
  val activeTab: MedicationsSubTab = MedicationsSubTab.Suivi,
  val query: String = "",
  val filter: MedicationWorkloadFilter = MedicationWorkloadFilter.Tout,
  val summary: MedicationWorkloadSummary = MedicationWorkloadSummary(0, 0, 0, 0),
  val rows: List<MedicationWorkloadRow> = emptyList(),
  val total: Int = 0,
  val restricted: Boolean = false,
  val catalogQuery: String = "Sertraline",
  val catalogItems: List<MedicationCatalogItem> = emptyList(),
  val catalogTotal: Int = 0,
  val selectedCatalogItem: MedicationCatalogItem? = null,
  val selectedVariants: List<MedicationVariant> = emptyList(),
  val isLoading: Boolean = true,
  val isCatalogLoading: Boolean = false,
  val isSubmitting: Boolean = false,
  val feedbackMessage: String? = null,
  val errorMessage: String? = null,
)

class MedicationsViewModel(
  private val patientsRepo: PatientsAndClinicalRepository,
  private val realtimeClient: ClinicRealtimeClient? = null,
) : ViewModel() {

  private val _uiState = MutableStateFlow(MedicationsUiState())
  val uiState: StateFlow<MedicationsUiState> = _uiState.asStateFlow()

  init {
    refreshWorkload()
    searchCatalog(_uiState.value.catalogQuery)
    realtimeClient?.let { rt ->
      viewModelScope.launch {
        rt.events.collect { sig ->
          when (sig) {
            is CabinetStreamSignal.ResyncRequired -> refreshWorkload(silent = true)
            is CabinetStreamSignal.Event -> {
              if (sig.kind.contains("treatment") || sig.kind.contains("medication")) {
                refreshWorkload(silent = true)
              }
            }
          }
        }
      }
    }
  }

  fun selectTab(tab: MedicationsSubTab) {
    _uiState.update { it.copy(activeTab = tab) }
  }

  fun updateQuery(q: String) {
    _uiState.update { it.copy(query = q) }
    refreshWorkload(silent = true)
  }

  fun selectFilter(filter: MedicationWorkloadFilter) {
    _uiState.update { it.copy(filter = filter) }
    refreshWorkload(silent = true)
  }

  fun refreshWorkload(silent: Boolean = false) {
    val st = _uiState.value
    viewModelScope.launch {
      if (!silent) _uiState.update { it.copy(isLoading = true, errorMessage = null) }
      when (val res = patientsRepo.getMedicationWorkload(st.query, limit = 40, offset = 0, filter = st.filter)) {
        is MindCareResult.Ok -> {
          val data = res.data
          _uiState.update {
            it.copy(
              isLoading = false,
              summary = data.resume,
              rows = data.rows,
              total = data.total,
              restricted = data.restricted,
              errorMessage = null,
            )
          }
        }
        is MindCareResult.Err -> {
          _uiState.update { it.copy(isLoading = false, errorMessage = res.error.message) }
        }
      }
    }
  }

  fun searchCatalog(query: String) {
    _uiState.update { it.copy(catalogQuery = query) }
    viewModelScope.launch {
      if (query.trim().isEmpty()) {
        _uiState.update { it.copy(catalogItems = emptyList(), catalogTotal = 0, isCatalogLoading = false) }
        return@launch
      }
      _uiState.update { it.copy(isCatalogLoading = true) }
      when (val res = patientsRepo.searchMedicationsPage(query, limit = 30, offset = 0)) {
        is MindCareResult.Ok -> {
          _uiState.update {
            it.copy(
              isCatalogLoading = false,
              catalogItems = res.data.rows,
              catalogTotal = res.data.total,
            )
          }
        }
        is MindCareResult.Err -> {
          _uiState.update { it.copy(isCatalogLoading = false, feedbackMessage = res.error.message) }
        }
      }
    }
  }

  fun openVariants(item: MedicationCatalogItem) {
    _uiState.update { it.copy(selectedCatalogItem = item, selectedVariants = emptyList()) }
    viewModelScope.launch {
      when (val res = patientsRepo.getMedicationVariants(item.id)) {
        is MindCareResult.Ok -> _uiState.update { it.copy(selectedVariants = res.data) }
        is MindCareResult.Err -> _uiState.update { it.copy(feedbackMessage = res.error.message) }
      }
    }
  }

  fun closeVariants() {
    _uiState.update { it.copy(selectedCatalogItem = null, selectedVariants = emptyList()) }
  }

  fun pauseTreatment(treatmentId: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (val res = patientsRepo.pauseTreatment(treatmentId, expectedVersion = 1)) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Traitement mis en pause.") }
          refreshWorkload(silent = true)
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun resumeTreatment(treatmentId: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (val res = patientsRepo.resumeTreatment(treatmentId, expectedVersion = 1)) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Traitement repris.") }
          refreshWorkload(silent = true)
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun renewTreatment30Days(treatmentId: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      val nextEnd = AlgiersCalendar.dateIsoOffset(30)
      when (val res = patientsRepo.renewTreatment(treatmentId, expectedVersion = 1, endDate = nextEnd)) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Traitement renouvelé pour 30 jours.") }
          refreshWorkload(silent = true)
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun stopTreatment(treatmentId: String, reason: String, notes: String?) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (val res = patientsRepo.stopTreatment(treatmentId, expectedVersion = 1, reason = reason, notes = notes)) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Traitement arrêté.") }
          refreshWorkload(silent = true)
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun clearFeedback() {
    _uiState.update { it.copy(feedbackMessage = null) }
  }
}
