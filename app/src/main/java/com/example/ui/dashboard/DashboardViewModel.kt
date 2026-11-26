package com.example.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.network.CabinetStreamSignal
import com.example.data.network.ClinicRealtimeClient
import com.example.data.network.MindCareResult
import com.example.data.repository.AgendaAndConsultationRepository
import com.example.data.repository.ClinicAuthRepository
import com.example.data.repository.DashboardAndCollaborationRepository
import com.example.domain.model.AssistantCallInfo
import com.example.domain.model.DashboardToday
import com.example.domain.model.PractitionerProfile
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardUiState(
  val isLoading: Boolean = true,
  val profile: PractitionerProfile? = null,
  val dashboard: DashboardToday? = null,
  val unreadNotificationsCount: Int = 0,
  val unreadMessagesCount: Int = 0,
  val activeAssistantCall: AssistantCallInfo? = null,
  val callFeedback: String? = null,
  val errorMessage: String? = null,
)

class DashboardViewModel(
  private val dashboardRepo: DashboardAndCollaborationRepository,
  private val authRepo: ClinicAuthRepository,
  private val agendaRepo: AgendaAndConsultationRepository,
  private val realtimeClient: ClinicRealtimeClient,
) : ViewModel() {

  private val _uiState = MutableStateFlow(DashboardUiState())
  val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

  init {
    refresh()
    observeRealtime()
  }

  private fun observeRealtime() {
    viewModelScope.launch {
      realtimeClient.events.collect { signal ->
        when (signal) {
          is CabinetStreamSignal.ResyncRequired -> refresh(silent = true)
          is CabinetStreamSignal.Event -> {
            if (signal.kind.startsWith("appointment") ||
              signal.kind.startsWith("consultation") ||
              signal.kind.startsWith("payment") ||
              signal.kind.startsWith("notification") ||
              signal.kind.startsWith("internal_message") ||
              signal.kind.startsWith("assistant_call")
            ) {
              refresh(silent = true)
            }
          }
        }
      }
    }
  }

  fun refresh(silent: Boolean = false) {
    viewModelScope.launch {
      if (!silent) _uiState.update { it.copy(isLoading = true, errorMessage = null) }

      val profileRes = authRepo.getMyProfile()
      val dashRes = dashboardRepo.getDashboardToday()
      val notifRes = dashboardRepo.listNotifications()
      val msgRes = dashboardRepo.listInternalMessages(40)
      val callRes = dashboardRepo.getActiveAssistantCall()

      when (dashRes) {
        is MindCareResult.Ok -> {
          val unreadNotifs = (notifRes as? MindCareResult.Ok)?.data?.count { it.readAt == null } ?: 0
          val unreadMsgs = (msgRes as? MindCareResult.Ok)?.data?.count { it.unread } ?: 0
          _uiState.update {
            it.copy(
              isLoading = false,
              profile = (profileRes as? MindCareResult.Ok)?.data ?: it.profile,
              dashboard = dashRes.data,
              unreadNotificationsCount = unreadNotifs,
              unreadMessagesCount = unreadMsgs,
              activeAssistantCall = (callRes as? MindCareResult.Ok)?.data,
              errorMessage = null,
            )
          }
        }
        is MindCareResult.Err -> {
          _uiState.update {
            it.copy(
              isLoading = false,
              errorMessage = dashRes.error.message,
            )
          }
        }
      }
    }
  }

  fun callAssistant() {
    viewModelScope.launch {
      val res = dashboardRepo.callAssistant(UUID.randomUUID().toString())
      when (res) {
        is MindCareResult.Ok -> _uiState.update {
          it.copy(
            activeAssistantCall = res.data,
            callFeedback = "Signal envoyé à l'accueil du cabinet.",
          )
        }
        is MindCareResult.Err -> _uiState.update {
          it.copy(callFeedback = res.error.message)
        }
      }
    }
  }

  fun startConsultationForSlot(patientId: String, appointmentId: String, onOpened: (String) -> Unit) {
    viewModelScope.launch {
      when (val res = agendaRepo.startConsultation(patientId, appointmentId)) {
        is MindCareResult.Ok -> onOpened(res.data)
        is MindCareResult.Err -> _uiState.update { it.copy(callFeedback = res.error.message) }
      }
    }
  }

  fun clearFeedback() {
    _uiState.update { it.copy(callFeedback = null) }
  }
}
