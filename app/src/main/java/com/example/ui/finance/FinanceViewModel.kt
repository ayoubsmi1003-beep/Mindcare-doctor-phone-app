package com.example.ui.finance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.network.CabinetStreamSignal
import com.example.data.network.ClinicRealtimeClient
import com.example.data.network.MindCareResult
import com.example.data.repository.AlgiersCalendar
import com.example.data.repository.FinanceAndDocumentsRepository
import com.example.domain.model.AnalysisDrilldownResult
import com.example.domain.model.AnalysisOverview
import com.example.domain.model.FinanceChargeRow
import com.example.domain.model.FinanceOverview
import com.example.domain.model.FinanceSessionRow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class FinancePeriodPreset(val label: String, val daysBack: Int) {
  SeptJours("7 jours", -6),
  TrenteJours("30 jours", -29),
  Trimestre("90 jours", -89),
}

enum class FinanceSubTab(val label: String) {
  Apercu("Vue d'ensemble"),
  Seances("Séances & caisse"),
  Charges("Charges"),
}

data class AnalysisDrilldownState(
  val isOpen: Boolean = false,
  val title: String = "",
  val subtitle: String = "",
  val isLoading: Boolean = false,
  val error: String? = null,
  val result: AnalysisDrilldownResult? = null,
)

data class FinanceUiState(
  val period: FinancePeriodPreset = FinancePeriodPreset.TrenteJours,
  val subTab: FinanceSubTab = FinanceSubTab.Apercu,
  val overview: FinanceOverview? = null,
  val sessions: List<FinanceSessionRow> = emptyList(),
  val charges: List<FinanceChargeRow> = emptyList(),
  val statsOverview: AnalysisOverview? = null,
  val drilldown: AnalysisDrilldownState = AnalysisDrilldownState(),
  val isLoading: Boolean = true,
  val isSubmitting: Boolean = false,
  val feedbackMessage: String? = null,
  val errorMessage: String? = null,
)

class FinanceViewModel(
  private val financeRepo: FinanceAndDocumentsRepository,
  private val realtimeClient: ClinicRealtimeClient? = null,
) : ViewModel() {

  private val _uiState = MutableStateFlow(FinanceUiState())
  val uiState: StateFlow<FinanceUiState> = _uiState.asStateFlow()

  init {
    refreshAll()
    realtimeClient?.let { rt ->
      viewModelScope.launch {
        rt.events.collect { sig ->
          when (sig) {
            is CabinetStreamSignal.ResyncRequired -> refreshAll()
            is CabinetStreamSignal.Event -> {
              if (
                sig.kind.contains("payment") ||
                sig.kind.contains("charge") ||
                sig.kind.contains("consultation") ||
                sig.kind.contains("appointment")
              ) {
                refreshAll()
              }
            }
          }
        }
      }
    }
  }

  fun selectPeriod(preset: FinancePeriodPreset) {
    _uiState.update { it.copy(period = preset) }
    refreshAll()
  }

  fun selectSubTab(tab: FinanceSubTab) {
    _uiState.update { it.copy(subTab = tab) }
  }

  fun refreshAll() {
    val preset = _uiState.value.period
    val endIso = AlgiersCalendar.todayIso()
    val startIso = AlgiersCalendar.dateIsoOffset(preset.daysBack)

    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true, errorMessage = null) }
      val finRes = financeRepo.getFinanceOverview(startIso, endIso)
      val sessionsRes = financeRepo.getSessionsPaymentsList(startIso, endIso)
      val chargesRes = financeRepo.getChargesList(startIso, endIso)
      val statsRes = financeRepo.getAnalysisOverview(startIso, endIso)

      when (finRes) {
        is MindCareResult.Ok -> {
          _uiState.update {
            it.copy(
              isLoading = false,
              overview = finRes.data,
              sessions = (sessionsRes as? MindCareResult.Ok)?.data ?: emptyList(),
              charges = (chargesRes as? MindCareResult.Ok)?.data ?: emptyList(),
              statsOverview = (statsRes as? MindCareResult.Ok)?.data,
              errorMessage = null,
            )
          }
        }
        is MindCareResult.Err -> {
          _uiState.update {
            it.copy(
              isLoading = false,
              statsOverview = (statsRes as? MindCareResult.Ok)?.data,
              errorMessage = finRes.error.message,
            )
          }
        }
      }
    }
  }

  fun collectSessionPayment(paymentId: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (val res = financeRepo.recordPaymentCollected(paymentId)) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Paiement encaissé.") }
          refreshAll()
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun createCharge(title: String, amountDzd: Long, category: String, type: String, frequency: String?) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      val today = AlgiersCalendar.todayIso()
      when (val res = financeRepo.createCharge(title, amountDzd, category, type, frequency, today)) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Charge ajoutée.") }
          refreshAll()
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun deactivateCharge(chargeId: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (val res = financeRepo.deactivateCharge(chargeId)) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Charge désactivée.") }
          refreshAll()
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun openDrilldown(kind: String, key: String?, title: String, subtitle: String = "") {
    val preset = _uiState.value.period
    val endIso = AlgiersCalendar.todayIso()
    val startIso = AlgiersCalendar.dateIsoOffset(preset.daysBack)

    _uiState.update {
      it.copy(
        drilldown = AnalysisDrilldownState(
          isOpen = true,
          title = title,
          subtitle = subtitle.ifBlank { preset.label },
          isLoading = true,
        ),
      )
    }
    viewModelScope.launch {
      when (
        val res = financeRepo.getAnalysisDrilldown(
          kind = kind,
          key = key,
          from = startIso,
          to = endIso,
          offset = 0,
          limit = 50,
        )
      ) {
        is MindCareResult.Ok -> {
          _uiState.update {
            it.copy(
              drilldown = it.drilldown.copy(
                isLoading = false,
                result = res.data,
                error = null,
              ),
            )
          }
        }
        is MindCareResult.Err -> {
          _uiState.update {
            it.copy(
              drilldown = it.drilldown.copy(
                isLoading = false,
                error = res.error.message,
              ),
            )
          }
        }
      }
    }
  }

  fun closeDrilldown() {
    _uiState.update { it.copy(drilldown = AnalysisDrilldownState()) }
  }

  fun clearFeedback() {
    _uiState.update { it.copy(feedbackMessage = null) }
  }
}
