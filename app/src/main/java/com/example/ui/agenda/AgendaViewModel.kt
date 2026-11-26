package com.example.ui.agenda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.network.CabinetStreamSignal
import com.example.data.network.ClinicRealtimeClient
import com.example.data.network.MindCareResult
import com.example.data.repository.AgendaAndConsultationRepository
import com.example.data.repository.AlgiersCalendar
import com.example.data.repository.ClinicAuthRepository
import com.example.data.repository.DayPillInfo
import com.example.data.repository.PatientsAndClinicalRepository
import com.example.domain.model.AgendaEntry
import com.example.domain.model.CreateAppointmentInput
import com.example.domain.model.PatientListItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AgendaUiState(
  val selectedDateIso: String = AlgiersCalendar.todayIso(),
  val weekDays: List<DayPillInfo> = AlgiersCalendar.weekDaysStartingFrom(AlgiersCalendar.todayIso()),
  val statusFilter: String? = null, // null = Tous
  val entries: List<AgendaEntry> = emptyList(),
  val practitionerId: String? = null,
  val selectedEntry: AgendaEntry? = null,
  val isLoading: Boolean = true,
  val isSubmitting: Boolean = false,
  val showCreateDialog: Boolean = false,
  val patientSearchQuery: String = "",
  val patientResults: List<PatientListItem> = emptyList(),
  val feedbackMessage: String? = null,
  val errorMessage: String? = null,
)

class AgendaViewModel(
  private val agendaRepo: AgendaAndConsultationRepository,
  private val authRepo: ClinicAuthRepository,
  private val patientsRepo: PatientsAndClinicalRepository,
  private val realtimeClient: ClinicRealtimeClient,
) : ViewModel() {

  private val _uiState = MutableStateFlow(AgendaUiState())
  val uiState: StateFlow<AgendaUiState> = _uiState.asStateFlow()

  init {
    loadPractitionerAndAgenda()
    observeRealtime()
  }

  private fun observeRealtime() {
    viewModelScope.launch {
      realtimeClient.events.collect { signal ->
        when (signal) {
          is CabinetStreamSignal.ResyncRequired -> refresh(silent = true)
          is CabinetStreamSignal.Event -> {
            if (signal.kind.startsWith("appointment") || signal.kind.startsWith("consultation")) {
              refresh(silent = true)
            }
          }
        }
      }
    }
  }

  private fun loadPractitionerAndAgenda() {
    viewModelScope.launch {
      val profile = (authRepo.getMyProfile() as? MindCareResult.Ok)?.data
      _uiState.update { it.copy(practitionerId = profile?.id) }
      refresh()
    }
  }

  fun selectDate(isoDate: String) {
    _uiState.update {
      it.copy(
        selectedDateIso = isoDate,
        weekDays = AlgiersCalendar.weekDaysStartingFrom(isoDate),
      )
    }
    refresh()
  }

  fun selectStatusFilter(status: String?) {
    _uiState.update { it.copy(statusFilter = status) }
    refresh()
  }

  fun refresh(silent: Boolean = false) {
    val state = _uiState.value
    viewModelScope.launch {
      if (!silent) _uiState.update { it.copy(isLoading = true, errorMessage = null) }
      val statuses = state.statusFilter?.let { listOf(it) }
      when (
        val res = agendaRepo.listAgenda(
          fromIso = AlgiersCalendar.dayRangeStartIso(state.selectedDateIso),
          toIso = AlgiersCalendar.dayRangeEndIso(state.selectedDateIso),
          statuses = statuses,
        )
      ) {
        is MindCareResult.Ok -> {
          val sorted = res.data.sortedBy { it.startsAt }
          val refreshedSelection = state.selectedEntry?.id?.let { selId ->
            sorted.firstOrNull { it.id == selId }
          }
          _uiState.update {
            it.copy(
              isLoading = false,
              entries = sorted,
              selectedEntry = refreshedSelection,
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

  fun openEntryDetail(entry: AgendaEntry) {
    _uiState.update { it.copy(selectedEntry = entry) }
  }

  fun closeEntryDetail() {
    _uiState.update { it.copy(selectedEntry = null) }
  }

  fun confirmEntry(id: String) = runAction {
    when (val res = agendaRepo.confirmAppointment(id)) {
      is MindCareResult.Ok -> {
        val msg = if (res.data) "Rendez-vous confirmé." else "Créneau indisponible ou déjà traité."
        _uiState.update { it.copy(feedbackMessage = msg) }
        refresh(silent = true)
      }
      is MindCareResult.Err -> _uiState.update { it.copy(feedbackMessage = res.error.message) }
    }
  }

  fun markArrived(id: String) = runAction {
    when (val res = agendaRepo.markAppointmentArrived(id)) {
      is MindCareResult.Ok -> {
        _uiState.update { it.copy(feedbackMessage = "Arrivée du patient enregistrée.") }
        refresh(silent = true)
      }
      is MindCareResult.Err -> _uiState.update { it.copy(feedbackMessage = res.error.message) }
    }
  }

  fun markNoShow(id: String) = runAction {
    when (val res = agendaRepo.markAppointmentNoShow(id)) {
      is MindCareResult.Ok -> {
        _uiState.update { it.copy(feedbackMessage = "Absence enregistrée.") }
        refresh(silent = true)
      }
      is MindCareResult.Err -> _uiState.update { it.copy(feedbackMessage = res.error.message) }
    }
  }

  fun cancelAppointment(id: String, reason: String) = runAction {
    if (reason.trim().isEmpty()) {
      _uiState.update { it.copy(feedbackMessage = "Indiquez un motif d'annulation.") }
      return@runAction
    }
    when (val res = agendaRepo.cancelAppointment(id, reason)) {
      is MindCareResult.Ok -> {
        _uiState.update { it.copy(feedbackMessage = "Rendez-vous annulé.", selectedEntry = null) }
        refresh(silent = true)
      }
      is MindCareResult.Err -> _uiState.update { it.copy(feedbackMessage = res.error.message) }
    }
  }

  fun startConsultation(patientId: String, appointmentId: String, onOpened: (String) -> Unit) = runAction {
    when (val res = agendaRepo.startConsultation(patientId, appointmentId)) {
      is MindCareResult.Ok -> {
        _uiState.update { it.copy(selectedEntry = null) }
        onOpened(res.data)
      }
      is MindCareResult.Err -> _uiState.update { it.copy(feedbackMessage = res.error.message) }
    }
  }

  fun openCreateDialog() {
    _uiState.update { it.copy(showCreateDialog = true, patientSearchQuery = "", patientResults = emptyList()) }
    searchPatientsForRdv("")
  }

  fun dismissCreateDialog() {
    _uiState.update { it.copy(showCreateDialog = false) }
  }

  fun searchPatientsForRdv(query: String) {
    _uiState.update { it.copy(patientSearchQuery = query) }
    viewModelScope.launch {
      when (val res = patientsRepo.searchPatients(query = query, limit = 15, offset = 0)) {
        is MindCareResult.Ok -> _uiState.update { it.copy(patientResults = res.data) }
        is MindCareResult.Err -> Unit
      }
    }
  }

  fun createAppointment(
    patientId: String,
    dateIso: String,
    timeHHmm: String,
    durationMinutes: Int,
    kind: String,
    notesAdmin: String?,
  ) {
    val practId = _uiState.value.practitionerId
    if (practId.isNullOrBlank()) {
      _uiState.update { it.copy(feedbackMessage = "Profil praticienne non chargé.") }
      return
    }
    val startsAt = "${dateIso}T${timeHHmm}:00+01:00"
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (
        val res = agendaRepo.createAppointment(
          CreateAppointmentInput(
            patientId = patientId,
            practitionerId = practId,
            startsAt = startsAt,
            durationMinutes = durationMinutes,
            notesAdmin = notesAdmin,
            kind = kind,
          ),
        )
      ) {
        is MindCareResult.Ok -> {
          _uiState.update {
            it.copy(
              isSubmitting = false,
              showCreateDialog = false,
              selectedDateIso = dateIso,
              weekDays = AlgiersCalendar.weekDaysStartingFrom(dateIso),
              feedbackMessage = "Rendez-vous planifié.",
            )
          }
          refresh()
        }
        is MindCareResult.Err -> {
          _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
        }
      }
    }
  }

  fun clearFeedback() {
    _uiState.update { it.copy(feedbackMessage = null) }
  }

  private fun runAction(block: suspend () -> Unit) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      try {
        block()
      } finally {
        _uiState.update { it.copy(isSubmitting = false) }
      }
    }
  }
}
