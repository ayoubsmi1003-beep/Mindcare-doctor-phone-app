package com.example.ui.collaboration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.network.CabinetStreamSignal
import com.example.data.network.ClinicRealtimeClient
import com.example.data.network.MindCareResult
import com.example.data.repository.DashboardAndCollaborationRepository
import com.example.domain.model.AssistantCallInfo
import com.example.domain.model.InternalMessage
import com.example.domain.model.NotificationItem
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CollaborationUiState(
  val messages: List<InternalMessage> = emptyList(),
  val notifications: List<NotificationItem> = emptyList(),
  val activeCall: AssistantCallInfo? = null,
  val draftBody: String = "",
  val isLoading: Boolean = true,
  val isSending: Boolean = false,
  val feedback: String? = null,
)

class CollaborationViewModel(
  private val dashboardRepo: DashboardAndCollaborationRepository,
  private val realtimeClient: ClinicRealtimeClient,
) : ViewModel() {

  private val _uiState = MutableStateFlow(CollaborationUiState())
  val uiState: StateFlow<CollaborationUiState> = _uiState.asStateFlow()

  init {
    refresh()
    observeRealtime()
  }

  private fun observeRealtime() {
    viewModelScope.launch {
      realtimeClient.events.collect { sig ->
        if (sig is CabinetStreamSignal.ResyncRequired ||
          (sig is CabinetStreamSignal.Event &&
            (sig.kind.startsWith("internal_message") || sig.kind.startsWith("notification") || sig.kind.startsWith("assistant_call")))
        ) {
          refresh()
        }
      }
    }
  }

  fun refresh() {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true) }
      val msgs = (dashboardRepo.listInternalMessages(80) as? MindCareResult.Ok)?.data ?: emptyList()
      val notifs = (dashboardRepo.listNotifications() as? MindCareResult.Ok)?.data ?: emptyList()
      val call = (dashboardRepo.getActiveAssistantCall() as? MindCareResult.Ok)?.data
      if (msgs.any { it.unread }) {
        dashboardRepo.markInternalMessagesRead()
      }
      _uiState.update {
        it.copy(
          isLoading = false,
          messages = msgs,
          notifications = notifs,
          activeCall = call,
        )
      }
    }
  }

  fun onDraftChange(value: String) {
    _uiState.update { it.copy(draftBody = value) }
  }

  fun sendMessage() {
    val body = _uiState.value.draftBody.trim()
    if (body.isEmpty() || _uiState.value.isSending) return
    viewModelScope.launch {
      _uiState.update { it.copy(isSending = true) }
      when (val res = dashboardRepo.sendInternalMessage(UUID.randomUUID().toString(), body)) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(isSending = false, draftBody = "") }
          refresh()
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSending = false, feedback = res.error.message) }
      }
    }
  }

  fun markNotificationRead(id: String) {
    viewModelScope.launch {
      dashboardRepo.markNotificationRead(id)
      refresh()
    }
  }

  fun callAssistant() {
    viewModelScope.launch {
      when (val res = dashboardRepo.callAssistant(UUID.randomUUID().toString())) {
        is MindCareResult.Ok -> _uiState.update { it.copy(activeCall = res.data, feedback = "Appel envoyé au secrétariat.") }
        is MindCareResult.Err -> _uiState.update { it.copy(feedback = res.error.message) }
      }
    }
  }

  fun clearFeedback() {
    _uiState.update { it.copy(feedback = null) }
  }
}
